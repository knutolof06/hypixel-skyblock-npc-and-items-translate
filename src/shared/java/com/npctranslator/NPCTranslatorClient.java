package com.npctranslator;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.npctranslator.chat.CallLog;
import com.npctranslator.chat.ChatTranslator;
import com.npctranslator.chat.ReplyLine;
import com.npctranslator.chat.WordBook;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.chatbubble.ChatBubbleRenderer;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.item.ItemKeys;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.speech.Speech;
import com.npctranslator.translate.Languages;
import com.npctranslator.translate.SharedLines;
import com.npctranslator.translate.Terms;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.translate.Translator;
import com.npctranslator.ui.BookScreen;
import com.npctranslator.ui.Desk;
import com.npctranslator.world.BookReader;
import com.npctranslator.world.WorldReader;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class NPCTranslatorClient implements ClientModInitializer {

    public static final String MOD_ID = "hypixel-npc-and-items-translate";
    public static final Logger LOGGER = LoggerFactory.getLogger("NPC Translator");
    /** Network calls wait here instead of blocking the pool the game itself uses. */
    public static final ExecutorService WORKERS = threads(4);
    /** Ollama takes its time, one line after the other. Nothing else should have to wait for it. */
    private static final ExecutorService LOCAL = threads(1);
    public static final Translator TRANSLATOR = new Translator(() -> ModConfig.INSTANCE, Translator.internet());

    public static final Map<TranslationProvider, KeyMapping> itemKeys = new EnumMap<>(TranslationProvider.class);
    public static KeyMapping revertKey;
    public static KeyMapping menuKey;
    public static KeyMapping bookKey;
    public static KeyMapping readKey;
    public static KeyMapping replyKey;

    private static boolean boardWanted;
    private static boolean bookWanted;
    private static int ticks;

    private static ExecutorService threads(int count) {
        return Executors.newFixedThreadPool(count, task -> {
            Thread thread = new Thread(task, "NPC Translator");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Runs something that asks this engine. */
    public static void work(TranslationProvider provider, Runnable task) {
        (provider == TranslationProvider.OLLAMA ? LOCAL : WORKERS).execute(task);
    }

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        TranslationDictionary.load();
        Terms.load();
        SharedLines.load();
        CallLog.load();
        WordBook.load();
        Speech.start();
        registerKeys();
        registerCommands();
        Game.drawUnderHud(ChatBubbleRenderer::render);

        ClientReceiveMessageEvents.MODIFY_GAME.register(ChatTranslator::onMessage);
        ClientTickEvents.END_CLIENT_TICK.register(NPCTranslatorClient::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(ChatBubbleManager::clear));
        // The dictionary lives as long as the visit to a server.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            forgetTranslations();
            ChatBubbleManager.clear();
            Speech.stop();
            CallLog.save();
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CallLog.save());
    }

    private static void registerKeys() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("npctranslator", "keys"));
        int none = InputConstants.UNKNOWN.getValue();
        itemKeys.put(TranslationProvider.GOOGLE, key("translate.google", InputConstants.KEY_G, category));
        itemKeys.put(TranslationProvider.GEMINI, key("translate.gemini", InputConstants.KEY_X, category));
        itemKeys.put(TranslationProvider.GROQ, key("translate.groq", InputConstants.KEY_C, category));
        itemKeys.put(TranslationProvider.MISTRAL, key("translate.mistral", none, category));
        itemKeys.put(TranslationProvider.OPENROUTER, key("translate.openrouter", none, category));
        itemKeys.put(TranslationProvider.OLLAMA, key("translate.ollama", none, category));
        revertKey = key("translate.revert", InputConstants.KEY_V, category);
        menuKey = key("menu", InputConstants.KEY_Z, category);
        bookKey = key("book", InputConstants.KEY_N, category);
        readKey = key("read", InputConstants.KEY_H, category);
        replyKey = key("reply", InputConstants.KEY_F7, category);
        ItemKeys.register();
        ReplyLine.register();
        BookReader.register();
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        KeyMapping mapping = new KeyMapping("key.npctranslator." + name, code, category);
        Game.register(mapping);
        return mapping;
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> dispatcher.register(literal("translate")
                .executes(context -> {
                    boardWanted = true;
                    return 1;
                })
                .then(literal("book").executes(context -> {
                    bookWanted = true;
                    return 1;
                }))
                .then(literal("DeleteDict").executes(context -> clearDictionary()))
                .then(literal("Delete").then(literal("dictionary").executes(context -> clearDictionary())))));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String word) {
        return LiteralArgumentBuilder.literal(word);
    }

    private static int clearDictionary() {
        int count = TranslationDictionary.size();
        forgetTranslations();
        Game.addChatLine(Component.translatable("npctranslator.dict_cleared", count));
        return 1;
    }

    public static void forgetTranslations() {
        TranslationDictionary.clear();
        ItemTranslator.forgetAll();
    }

    /** Commands the mod answers itself. Returns false for everything the server should get. */
    public static boolean onCommand(String command) {
        // Up to 1.5 this stored a key, which let any server swap it through a chat link. It only opens the
        // board now, but is still caught: a key typed out of habit must not end up at the server.
        if (command.startsWith("npc_setkey")) {
            boardWanted = true;
            return true;
        }
        return ChatTranslator.onCommand(command);
    }

    private static void tick(Minecraft client) {
        ItemKeys.tick();
        while (menuKey.consumeClick()) boardWanted = true;
        while (bookKey.consumeClick()) bookWanted = true;
        while (readKey.consumeClick()) WorldReader.read();
        if (++ticks % 20 == 0) CallLog.tick();
        if (Game.screen() != null || client.player == null) return;
        // Chat closes itself after a command, so screens have to wait for that. Servers like to close
        // screens too, so a player without a look is asked until there is an answer.
        if (boardWanted || ModConfig.INSTANCE.design == null) {
            boardWanted = false;
            Game.setScreen(Desk.open(null));
        } else if (bookWanted) {
            bookWanted = false;
            Game.setScreen(new BookScreen(null));
        }
    }

    /** What went wrong, in the player's language. */
    public static MutableComponent explain(TranslateException error) {
        if (error.provider == TranslationProvider.OLLAMA && error.reason == TranslateException.Reason.OFFLINE) return Component.translatable("npctranslator.error.ollama_off");
        if (error.provider == TranslationProvider.OLLAMA && error.reason == TranslateException.Reason.NO_KEY) return Component.translatable("npctranslator.error.ollama_model");
        return Component.translatable(error.reason.key, error.provider.displayName, menuKey.getTranslatedKeyMessage());
    }

    public static Translator.Target target() {
        return Languages.target(ModConfig.INSTANCE, Minecraft.getInstance().options.languageCode);
    }
}
