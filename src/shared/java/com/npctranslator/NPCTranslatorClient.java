package com.npctranslator;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.npctranslator.chat.ChatTranslator;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.chatbubble.ChatBubbleRenderer;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.item.ItemKeys;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.speech.Speech;
import com.npctranslator.translate.Languages;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.translate.Translator;
import com.npctranslator.ui.SwitchboardScreen;
import com.npctranslator.ui.WelcomeScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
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
    public static final ExecutorService WORKERS = Executors.newFixedThreadPool(4, task -> {
        Thread thread = new Thread(task, "NPC Translator");
        thread.setDaemon(true);
        return thread;
    });
    public static final Translator TRANSLATOR = new Translator(() -> ModConfig.INSTANCE, Translator.internet());

    public static final Map<TranslationProvider, KeyMapping> itemKeys = new EnumMap<>(TranslationProvider.class);
    public static KeyMapping revertKey;
    public static KeyMapping menuKey;

    private static boolean boardWanted;
    private static boolean telegramWaiting;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        TranslationDictionary.load();
        Speech.start();
        registerKeys();
        registerCommands();
        Game.drawUnderHud(ChatBubbleRenderer::render);

        ClientReceiveMessageEvents.MODIFY_GAME.register(ChatTranslator::onMessage);
        ClientTickEvents.END_CLIENT_TICK.register(NPCTranslatorClient::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
            ChatBubbleManager.clear();
            telegramWaiting = !ModConfig.INSTANCE.hasSeenWelcomeScreen;
        }));
        // The dictionary lives as long as the visit to a server.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            forgetTranslations();
            ChatBubbleManager.clear();
            Speech.stop();
        }));
    }

    private static void registerKeys() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("npctranslator", "keys"));
        int none = InputConstants.UNKNOWN.getValue();
        itemKeys.put(TranslationProvider.GOOGLE, key("translate.google", InputConstants.KEY_G, category));
        itemKeys.put(TranslationProvider.GEMINI, key("translate.gemini", InputConstants.KEY_X, category));
        itemKeys.put(TranslationProvider.GROQ, key("translate.groq", InputConstants.KEY_C, category));
        itemKeys.put(TranslationProvider.MISTRAL, key("translate.mistral", none, category));
        itemKeys.put(TranslationProvider.OPENROUTER, key("translate.openrouter", none, category));
        revertKey = key("translate.revert", InputConstants.KEY_V, category);
        menuKey = key("menu", InputConstants.KEY_Z, category);
        ItemKeys.register();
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
        if (Game.screen() != null || client.player == null) return;
        // Chat closes itself after a command, so screens have to wait for that.
        if (boardWanted) {
            boardWanted = false;
            Game.setScreen(new SwitchboardScreen(null));
        } else if (telegramWaiting) {
            telegramWaiting = false;
            Game.setScreen(new WelcomeScreen());
        }
    }

    /** What went wrong, in the player's language. */
    public static MutableComponent explain(TranslateException error) {
        return Component.translatable(error.reason.key, error.provider.displayName, menuKey.getTranslatedKeyMessage());
    }

    public static Translator.Target target() {
        return Languages.target(ModConfig.INSTANCE, Minecraft.getInstance().options.languageCode);
    }
}
