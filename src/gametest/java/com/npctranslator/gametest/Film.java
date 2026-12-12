package com.npctranslator.gametest;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationLanguage;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.ui.Desk;
import com.npctranslator.ui.GalleryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shoots the moving pictures for the README. Not a test: it runs instead of them when NPCTRANSLATOR_FILM names a folder,
 * and the translations come from Google. docs/images/film.py turns the frames into pictures.
 */
final class Film {

    private final ClientGameTestContext game;
    private final TestSingleplayerContext world;
    private final Path folder;
    private final ModConfig config = ModConfig.INSTANCE;

    private Path scene;
    private List<String> frames;
    private long start;
    /** What the viewer cannot see in a screenshot: the cursor, the key that goes down, the language. */
    private int cursorX = -1;
    private int cursorY = -1;
    private String key = "";
    private int keyFrames;
    private String caption = "";

    Film(ClientGameTestContext game, TestSingleplayerContext world, Path folder) {
        this.game = game;
        this.world = world;
        this.folder = folder;
    }

    void shoot() {
        config.hasSeenWelcomeScreen = true;
        config.setApiKey(TranslationProvider.GROQ, "");
        config.design = Design.PLAIN;
        game.runOnClient(client -> Game.setScreen(null));
        items();
        stage();
        talk();
        sign();
        looks();
    }

    private void items() {
        command("gamemode survival @a");
        command("time set 1000");
        command("give @a minecraft:diamond_sword[minecraft:custom_name={text:'Aspect of the End',color:'blue',italic:false},minecraft:attribute_modifiers=[],"
                + "minecraft:lore=[" + lore("gray", "Damage: +100") + "," + lore("gray", "Strength: +100") + ",''," + lore("gold", "Ability: Instant Transmission") + ","
                + lore("gray", "Teleports you forward and") + "," + lore("gray", "makes you faster for 3 seconds.") + ",''," + lore("blue", "RARE SWORD") + "]]");
        game.waitTicks(10);
        game.runOnClient(client -> Game.setScreen(new InventoryScreen(client.player)));
        int[] slot = game.computeOnClient(client -> {
            int scale = (int) client.getWindow().getGuiScale();
            return new int[]{((client.getWindow().getGuiScaledWidth() - 176) / 2 + 16) * scale, ((client.getWindow().getGuiScaledHeight() - 166) / 2 + 150) * scale};
        });
        config.targetLanguage = TranslationLanguage.TURKISH;
        begin("items");
        move(slot[0] + 260, slot[1] - 170, slot[0], slot[1], 10);
        caption = "English";
        hold(16);
        for (Map.Entry<TranslationLanguage, String> language : List.of(Map.entry(TranslationLanguage.TURKISH, "Türkçe"),
                Map.entry(TranslationLanguage.SPANISH, "Español"), Map.entry(TranslationLanguage.GERMAN, "Deutsch"))) {
            config.targetLanguage = language.getKey();
            press(NPCTranslatorClient.itemKeys.get(TranslationProvider.GOOGLE), "G");
            for (int i = 0; i < 200 && !isTranslated(); i++) frame();
            caption = language.getValue();
            hold(24);
        }
        end();
        game.runOnClient(client -> Game.setScreen(null));
        command("clear @a");
    }

    private static String lore(String color, String text) {
        return "{text:'" + text + "',color:'" + color + "',italic:false}";
    }

    private boolean isTranslated() {
        return game.computeOnClient(client -> {
            List<Component> shown = ItemTranslator.onTooltip(Screen.getTooltipFromItem(client, client.player.getInventory().getItem(0)));
            return shown.get(shown.size() - 1).getContents() instanceof TranslatableContents contents && contents.getKey().equals("npctranslator.tooltip.done");
        });
    }

    /** A bar, so the NPC does not stand on an empty plain. */
    private void stage() {
        command("gamemode creative @a");
        command("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        for (String block : List.of("fill ~-6 ~ ~8 ~6 ~5 ~8 minecraft:spruce_planks", "fill ~-6 ~ ~7 ~-6 ~5 ~8 minecraft:stripped_spruce_log",
                "fill ~6 ~ ~7 ~6 ~5 ~8 minecraft:stripped_spruce_log", "fill ~-6 ~5 ~6 ~6 ~5 ~8 minecraft:dark_oak_slab", "fill ~-6 ~-1 ~2 ~6 ~-1 ~8 minecraft:oak_planks",
                "fill ~-4 ~ ~7 ~-2 ~1 ~7 minecraft:barrel[facing=north]", "fill ~3 ~ ~7 ~5 ~ ~7 minecraft:barrel[facing=north]", "setblock ~4 ~1 ~7 minecraft:potted_poppy",
                "setblock ~-3 ~4 ~6 minecraft:lantern[hanging=true]", "setblock ~3 ~4 ~6 minecraft:lantern[hanging=true]", "fill ~-1 ~2 ~7 ~1 ~2 ~7 minecraft:bookshelf")) {
            command("execute at @p run " + block);
        }
        command("execute at @p run summon minecraft:villager ~ ~ ~5 {NoAI:1b,CustomName:'Bartender',Rotation:[180f,0f],VillagerData:{profession:'minecraft:butcher',level:2,type:'minecraft:plains'}}");
        game.waitTicks(240); // Until chat has faded.
    }

    private void talk() {
        config.design = Design.TILES;
        config.targetLanguage = TranslationLanguage.SPANISH;
        config.autoTranslateChat = true;
        command("execute as @a at @s run tp @s ~ ~ ~ 0 -8");
        game.waitTicks(5);
        begin("talk");
        caption = "Español";
        hold(8);
        for (String said : List.of("Welcome to the village, traveler!", "The wolves took my last barrel of apples.", "Bring me 10 apples and I will pay you well.")) {
            world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal("§e[NPC] §fBartender§f: " + said), false));
            hold(32);
        }
        hold(20);
        end();
        config.autoTranslateChat = false;
        command("kill @e[type=minecraft:villager]");
    }

    private void sign() {
        config.targetLanguage = TranslationLanguage.TURKISH;
        config.design = Design.NOTEPAD;
        game.waitFor(client -> ChatBubbleManager.getActiveBubbleStacks().isEmpty(), 600);
        game.waitTicks(240);
        command("execute at @p run setblock ~ ~ ~3 minecraft:spruce_fence");
        command("execute at @p run setblock ~ ~1 ~3 minecraft:oak_sign[rotation=8]{front_text:{messages:['The shop is','closed until','spring.','']}}");
        command("execute as @a at @s run tp @s ~ ~ ~ 0 2");
        game.waitTicks(10);
        begin("sign");
        hold(16);
        press(NPCTranslatorClient.readKey, "H");
        for (int i = 0; i < 200 && game.computeOnClient(client -> ChatBubbleManager.getActiveBubbleStacks().isEmpty()); i++) frame();
        caption = "Türkçe";
        hold(34);
        end();
    }

    private void looks() {
        game.waitFor(client -> ChatBubbleManager.getActiveBubbleStacks().isEmpty(), 600);
        game.getInput().setCursorPos(3, 3);
        begin("looks");
        game.runOnClient(client -> Game.setScreen(new GalleryScreen(null)));
        hold(18);
        for (Design design : Design.values()) {
            config.design = design;
            game.runOnClient(client -> Game.setScreen(Desk.open(null)));
            hold(design == Design.STATION ? 20 : 11);
        }
        end();
        game.runOnClient(client -> Game.setScreen(null));
    }

    // ---- the camera -----------------------------------------------------------------------

    private void begin(String name) {
        scene = folder.resolve(name);
        frames = new ArrayList<>();
        caption = "";
        cursorX = -1;
        start = System.nanoTime();
    }

    private void end() {
        try {
            Files.write(scene.resolve("frames.tsv"), frames);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void hold(int count) {
        for (int i = 0; i < count; i++) frame();
    }

    private void frame() {
        game.waitTick();
        String name = "%04d".formatted(frames.size());
        // Bubbles and flaps move by the clock, so every frame remembers when it was taken.
        long at = (System.nanoTime() - start) / 1_000_000;
        game.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(scene));
        frames.add(String.join("\t", name, String.valueOf(at), String.valueOf(cursorX), String.valueOf(cursorY), keyFrames-- > 0 ? key : "", caption));
    }

    private void press(KeyMapping mapping, String label) {
        key = label;
        keyFrames = 8;
        game.getInput().pressKey(mapping);
    }

    private void move(int fromX, int fromY, int toX, int toY, int steps) {
        for (int i = 0; i <= steps; i++) {
            double way = 1 - Math.pow(1 - i / (double) steps, 2);
            cursorX = (int) (fromX + (toX - fromX) * way);
            cursorY = (int) (fromY + (toY - fromY) * way);
            game.getInput().setCursorPos(cursorX, cursorY);
            frame();
        }
    }

    private void command(String command) {
        world.getServer().runCommand(command);
    }
}
