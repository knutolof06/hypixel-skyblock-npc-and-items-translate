package com.npctranslator.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.ui.BookScreen;
import com.npctranslator.ui.Desk;
import com.npctranslator.ui.GalleryScreen;
import com.npctranslator.ui.SwitchboardScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Plays with the boards in a real client and leaves screenshots in build/run/clientGameTest/screenshots.
 * Set NPCTRANSLATOR_LIVE=1 to also ask Google for real translations.
 */
public final class BoardGameTest implements FabricClientGameTest {

    private static final boolean LIVE = System.getenv("NPCTRANSLATOR_LIVE") != null;
    private static final List<String> LANGUAGES = List.of("ar_sa", "de_de", "es_es", "fr_fr", "hi_in", "id_id", "it_it", "ja_jp",
            "ko_kr", "pl_pl", "pt_br", "ru_ru", "uk_ua", "vi_vn", "zh_cn", "tr_tr", "en_us");

    private ClientGameTestContext game;

    @Override
    public void runTest(ClientGameTestContext context) {
        game = context;
        ModConfig config = ModConfig.INSTANCE;
        config.useGameLanguage = false;
        config.targetLanguage = ModConfig.TranslationLanguage.TURKISH;
        config.setApiKey(TranslationProvider.GROQ, "not-a-real-key-0000");

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitFor(client -> client.player != null && Game.screen() instanceof GalleryScreen, 1200);
            String film = System.getenv("NPCTRANSLATOR_FILM");
            if (film != null) {
                new Film(game, world, Path.of(film)).shoot();
                return;
            }
            firstChoice(config);
            context.runOnClient(client -> client.player.connection.sendCommand("npc_setkey stolen"));
            context.waitFor(client -> Game.screen() instanceof SwitchboardScreen);
            check(config.apiKey(TranslationProvider.GROQ).equals("not-a-real-key-0000"), "no command may change a key");
            context.runOnClient(client -> Game.setScreen(null));

            switchboard(config);
            otherBoards(config);
            items(world);
            bubbles(world);
            if (LIVE) liveChat(world);
            new BookGameTest(game, world, this).run();

            bigWindow();
            context.getInput().resizeWindow(640, 480);
            context.runOnClient(client -> Game.setScreen(Desk.open(null)));
            context.waitTicks(5);
            context.takeScreenshot("board-small-window");
            context.runOnClient(client -> Game.setScreen(new GalleryScreen(null)));
            context.waitTicks(30);
            context.takeScreenshot("gallery-small-window");
            context.runOnClient(client -> Game.setScreen(null));
            context.getInput().resizeWindow(854, 480);
        }
        // Outside the world: reloading the language files can deadlock with the test server.
        languages();
    }

    /** A small GUI scale must not make the board small. */
    private void bigWindow() {
        game.runOnClient(client -> client.options.guiScale().set(2));
        game.getInput().resizeWindow(1920, 1080);
        for (Design design : List.of(Design.SWITCHBOARD, Design.PLAIN)) {
            ModConfig.INSTANCE.design = design;
            game.runOnClient(client -> Game.setScreen(Desk.open(null)));
            point(design == Design.PLAIN ? 358 : 20, design == Design.PLAIN ? 102 : 168);
            game.waitTicks(15);
            game.takeScreenshot("big-window-" + design.name().toLowerCase(Locale.ROOT));
        }
        ModConfig.INSTANCE.design = Design.SWITCHBOARD;
        game.runOnClient(client -> Game.setScreen(new GalleryScreen(null)));
        game.waitTicks(30);
        game.takeScreenshot("big-window-gallery");
        game.runOnClient(client -> {
            Game.setScreen(null);
            client.options.guiScale().set(0);
        });
    }

    /** A new player is asked once, then shown how the mod works. */
    private void firstChoice(ModConfig config) {
        pointOnScreen(2, 2);
        game.waitTicks(40);
        game.takeScreenshot("gallery");
        // The tenth, in a last row of two.
        int[] last = game.computeOnClient(client -> {
            int row = (client.getWindow().getGuiScaledHeight() - 30) / 3;
            return new int[]{client.getWindow().getGuiScaledWidth() / 2 + ((row - 21) * 404 / 230 + 6) / 2, 30 + row * 5 / 2};
        });
        pointOnScreen(last[0], last[1]);
        game.waitTicks(10);
        game.takeScreenshot("gallery-lifted");
        game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        game.waitTicks(10);
        check(config.design == Design.HANDHELD, "a click must choose the look: " + config.design);
        check(config.hasSeenWelcomeScreen, "the tips must come with the first board");
        game.takeScreenshot("tips");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTicks(2);
        check(game.computeOnClient(client -> Game.screen() == null), "escape must close the tips and then the board");

        config.design = null;
        game.waitFor(client -> Game.screen() instanceof GalleryScreen);
        game.runOnClient(client -> client.player.clientSideCloseContainer());
        game.waitTicks(3);
        check(game.computeOnClient(client -> Game.screen() instanceof GalleryScreen), "the question must come back when the server closes it");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTicks(2);
        check(config.design == Design.PLAIN, "leaving without a choice must give the plain board");
        config.design = Design.SWITCHBOARD;
    }

    private void switchboard(ModConfig config) {
        game.getInput().pressKey(NPCTranslatorClient.menuKey);
        game.waitFor(client -> Game.screen() instanceof SwitchboardScreen);
        point(202, 226);
        game.waitTicks(10);
        game.takeScreenshot("board");

        // Carry the red plug from Google to Groq.
        point(38, 82);
        game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        game.waitTicks(2);
        point(120, 110);
        game.waitTicks(3);
        game.takeScreenshot("board-carrying");
        point(142, 84);
        game.waitTicks(2);
        game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        game.waitTicks(10);
        check(config.chatTranslationProvider == TranslationProvider.GROQ, "dragging the plug must choose the engine");
        click(38, 82);
        check(config.chatTranslationProvider == TranslationProvider.GOOGLE, "clicking a socket must choose the engine");

        click(90, 105);
        check(!config.enableGeminiItem, "clicking an item socket must unplug it");
        game.waitTicks(15);
        game.takeScreenshot("board-item-unplugged");
        click(90, 105);
        check(config.enableGeminiItem, "clicking again must plug it back");

        click(20, 168);
        check(config.autoTranslateChat, "a toggle must flip");
        click(20, 168);
        int duration = config.chatBubbleDuration;
        point(320, 196);
        game.waitTicks(1);
        game.getInput().scroll(1);
        game.waitTicks(1);
        check(config.chatBubbleDuration == duration + 1, "the wheel must turn a dial");
        game.waitTicks(12);
        game.takeScreenshot("board-note");

        click(366, 80);
        check(!config.enabled, "the knife switch must turn the mod off");
        game.waitTicks(2);
        game.takeScreenshot("board-off");
        click(366, 80);

        click(142, 60);
        point(5, 5);
        game.waitTicks(12);
        game.takeScreenshot("card-groq");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        click(38, 60);
        game.waitTicks(12);
        if (LIVE) {
            click(84 + 20, 32 + 127);
            game.waitTicks(80);
        }
        game.takeScreenshot("card-google");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        click(240, 22);
        game.waitTicks(12);
        game.takeScreenshot("card-language");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        for (int i = 0; i < 18; i++) game.getInput().pressKey(InputConstants.KEY_TAB);
        point(5, 225);
        game.waitTicks(3);
        game.takeScreenshot("board-keyboard");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTicks(2);
        check(game.computeOnClient(client -> Game.screen() == null), "escape must leave the board");
    }

    private void otherBoards(ModConfig config) {
        // The button on the board leads to the gallery and escape leads back.
        game.getInput().pressKey(NPCTranslatorClient.menuKey);
        game.waitFor(client -> Game.screen() instanceof SwitchboardScreen);
        click(73, 22);
        check(game.computeOnClient(client -> Game.screen() instanceof GalleryScreen), "the brass plate must open the gallery");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTick();
        check(game.computeOnClient(client -> Game.screen() instanceof SwitchboardScreen), "escape must lead back to the board");

        // For each: chat from Google to Groq by hand, an item switch, a toggle, the power and the first card.
        play(Design.PLAIN, null, new int[]{240, 102}, new int[]{298, 68}, null, new int[]{57, 212}, new int[]{358, 102});
        play(Design.LIST, null, new int[]{50, 73}, new int[]{95, 58}, new int[]{200, 13}, new int[]{69, 209}, new int[]{118, 73});
        play(Design.RADIO, new int[]{43, 76}, new int[]{83, 32}, new int[]{61, 182}, new int[]{200, 43}, new int[]{35, 208}, new int[]{86, 49});
        play(Design.LOOM, new int[]{75, 94}, new int[]{183, 94}, new int[]{121, 76}, new int[]{90, 119}, new int[]{32, 44}, new int[]{183, 55});
        play(Design.STATION, null, new int[]{40, 76}, new int[]{240, 64}, new int[]{70, 125}, new int[]{20, 22}, new int[]{130, 76});
        play(Design.CHART, new int[]{96, 112}, new int[]{242, 66}, new int[]{170, 42}, new int[]{20, 31}, new int[]{246, 190}, new int[]{236, 80});
        play(Design.HANDHELD, null, new int[]{177, 65}, new int[]{260, 50}, null, new int[]{42, 25}, new int[]{205, 65});

        config.design = Design.PLAIN;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        for (int tab = 1; tab < 5; tab++) {
            click(57, 31 + tab * 21);
            game.waitTicks(2);
            game.takeScreenshot("plain-page-" + tab);
        }
        int duration = config.chatBubbleDuration;
        click(382, 137);
        check(config.chatBubbleDuration == duration + 1, "plus must add one");
        click(303, 137);
        check(config.chatBubbleDuration == duration, "minus must take one away");
        click(150, 137);
        game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        game.waitTick();
        check(config.chatBubbleDuration == duration, "a click on the text must not change a number");

        config.design = Design.LIST;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        click(388, 204);
        check(config.chatBubbleDuration == duration + 1, "the right arrow must add one");
        click(317, 204);
        click(200, 204);
        check(config.chatBubbleDuration == duration, "the left arrow must take one away");

        config.design = Design.TILES;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        point(202, 228);
        game.waitTicks(5);
        game.takeScreenshot("tiles");
        click(356, 170);
        check(!config.enabled, "tiles: the power switch must work");
        game.takeScreenshot("tiles-off");
        click(356, 170);
        click(47, 50);
        click(170, 95);
        check(config.chatTranslationProvider == TranslationProvider.GROQ, "tiles: chat must move to Groq");
        click(278, 56);
        check(!config.enableGeminiItem, "tiles: the item switch must turn off");
        game.takeScreenshot("tiles-engines");
        click(278, 56);
        config.chatTranslationProvider = TranslationProvider.GOOGLE;
        click(360, 95);
        point(5, 5);
        game.waitTicks(12);
        game.takeScreenshot("tiles-card");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        click(47, 115);
        click(47, 170);
        click(219, 209);
        check(config.chatBubbleDuration == duration + 1, "tiles: plus must add one");
        click(140, 209);
        check(config.chatBubbleDuration == duration, "tiles: minus must take one away");
        point(202, 115);
        game.waitTicks(12);
        game.takeScreenshot("tiles-page");

        config.design = Design.NOTEPAD;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        point(202, 228);
        game.waitTicks(5);
        game.takeScreenshot("notepad");
        click(150, 48);
        check(!config.enabled, "notepad: the power line must work");
        click(150, 71);
        check(config.autoTranslateChat, "notepad: a toggle must flip");
        game.takeScreenshot("notepad-off");
        click(150, 48);
        click(150, 71);
        click(150, 163);
        click(120, 117);
        check(config.chatTranslationProvider == TranslationProvider.GROQ, "notepad: chat must move to Groq");
        click(228, 94);
        check(!config.enableGeminiItem, "notepad: the item box must untick");
        game.takeScreenshot("notepad-engines");
        click(228, 94);
        config.chatTranslationProvider = TranslationProvider.GOOGLE;
        click(320, 117);
        point(5, 5);
        game.waitTicks(12);
        game.takeScreenshot("notepad-card");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        click(340, 211);
        click(340, 211);
        click(343, 140);
        check(config.chatBubbleDuration == duration + 1, "notepad: the right arrow must add one");
        click(272, 140);
        check(config.chatBubbleDuration == duration, "notepad: the left arrow must take one away");
        game.waitTicks(12);
        game.takeScreenshot("notepad-page");
        game.runOnClient(client -> Game.setScreen(null));

        config.design = Design.HANDHELD;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        click(120, 46);
        game.waitTicks(2);
        click(200, 38);
        check(config.autoTranslateChat, "a toggle on the chat page must flip");
        click(200, 38);
        for (int i = 0; i < 2; i++) click(40, 117);
        game.waitTicks(40);
        game.takeScreenshot("handheld-page");
        click(349, 112);
        check(game.computeOnClient(client -> Game.screen() == null), "B must leave the handheld");
        config.design = Design.SWITCHBOARD;
    }

    private void play(Design design, int[] marker, int[] groq, int[] geminiItem, int[] autoChat, int[] power, int[] groqName) {
        ModConfig config = ModConfig.INSTANCE;
        String name = design.name().toLowerCase(Locale.ROOT);
        config.design = design;
        game.runOnClient(client -> Game.setScreen(Desk.open(null)));
        point(202, 228);
        game.waitTicks(40);
        game.takeScreenshot(name);
        if (marker == null) {
            click(groq[0], groq[1]);
        } else {
            point(marker[0], marker[1]);
            game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            game.waitTicks(2);
            point((marker[0] + groq[0]) / 2, (marker[1] + groq[1]) / 2);
            game.waitTicks(3);
            game.takeScreenshot(name + "-carrying");
            point(groq[0], groq[1]);
            game.waitTicks(2);
            game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        }
        game.waitTicks(3);
        check(config.chatTranslationProvider == TranslationProvider.GROQ, name + ": chat must move to Groq");
        click(geminiItem[0], geminiItem[1]);
        check(!config.enableGeminiItem, name + ": the item switch must turn off");
        game.waitTicks(30);
        game.takeScreenshot(name + "-groq");
        click(geminiItem[0], geminiItem[1]);
        if (autoChat != null) {
            click(autoChat[0], autoChat[1]);
            check(config.autoTranslateChat, name + ": a toggle must flip");
            game.waitTicks(12);
            game.takeScreenshot(name + "-note");
            click(autoChat[0], autoChat[1]);
        }
        click(power[0], power[1]);
        check(!config.enabled, name + ": the power switch must work");
        game.waitTicks(10);
        game.takeScreenshot(name + "-off");
        click(power[0], power[1]);
        click(groqName[0], groqName[1]);
        point(5, 5);
        game.waitTicks(12);
        game.takeScreenshot(name + "-card");
        config.chatTranslationProvider = TranslationProvider.GOOGLE;
        game.runOnClient(client -> Game.setScreen(null));
    }

    private void items(TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("give @a minecraft:diamond_sword[minecraft:custom_name={text:'Aspect of the End',color:'blue',italic:false},"
                + "minecraft:lore=[{text:'Damage: +100',color:'gray',italic:false},'',{text:'Teleports you 8 blocks.',color:'gray',italic:false}]]");
        game.waitTicks(10);
        game.runOnClient(client -> Game.setScreen(new InventoryScreen(client.player)));
        int[] slot = game.computeOnClient(client -> new int[]{
                (client.getWindow().getGuiScaledWidth() - 176) / 2 + 16, (client.getWindow().getGuiScaledHeight() - 166) / 2 + 150});
        pointOnScreen(slot[0], slot[1]);
        game.waitTicks(5);
        game.takeScreenshot("item-original");

        game.runOnClient(client -> {
            TranslationDictionary.put("§9Aspect of the End", "§9Son'un Görünüşü", "tr", TranslationProvider.GOOGLE);
            TranslationDictionary.put("§7Damage: +100", "§7Hasar: +100", "tr", TranslationProvider.GOOGLE);
            TranslationDictionary.put("§7Teleports you 8 blocks.", "§7Seni 8 blok ışınlar.", "tr", TranslationProvider.GOOGLE);
        });
        game.getInput().pressKey(NPCTranslatorClient.itemKeys.get(TranslationProvider.GOOGLE));
        game.waitTicks(LIVE ? 60 : 5);
        game.takeScreenshot("item-translated");
        List<String> shown = tooltip();
        check(shown.contains("Son'un Görünüşü") && shown.contains("Seni 8 blok ışınlar."), "the tooltip must be translated: " + shown);
        check(shown.contains(""), "the blank separator line must survive: " + shown);

        game.getInput().pressKey(NPCTranslatorClient.revertKey);
        game.waitTicks(5);
        check(tooltip().contains("Aspect of the End"), "the revert key must bring the original back");
        game.runOnClient(client -> Game.setScreen(null));
    }

    /** What the player would see for the first hotbar slot. */
    private List<String> tooltip() {
        return game.computeOnClient(client -> ItemTranslator.onTooltip(Screen.getTooltipFromItem(client, client.player.getInventory().getItem(0)))
                .stream().map(Component::getString).toList());
    }

    private void bubbles(TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode creative @a");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        world.getServer().runCommand("execute at @p run summon minecraft:villager ~1 ~ ~6 {NoAI:1b,CustomName:'Bartender',Rotation:[180f,0f]}");
        game.waitTicks(10);
        say(world, "§e[NPC] §fBartender§f: Welcome to the Village, traveler!");
        say(world, "§e[NPC] §fBartender§f: The Crypt Ghouls keep scaring my guests away. Slay 10 of them for me and I will make it worth your time.");
        say(world, "[MVP+] Steve: 12");
        for (Design design : Design.values()) {
            ModConfig.INSTANCE.design = design;
            game.waitTicks(2);
            game.takeScreenshot("bubbles-" + design.name().toLowerCase(Locale.ROOT));
        }
        ModConfig.INSTANCE.design = Design.SWITCHBOARD;
    }

    void say(TestSingleplayerContext world, String text) {
        world.getServer().runOnServer(server -> server.getPlayerList().broadcastSystemMessage(Component.literal(text), false));
        game.waitTicks(3);
    }

    private void liveChat(TestSingleplayerContext world) {
        ModConfig.INSTANCE.autoTranslateChat = true;
        say(world, "§e[NPC] §fBartender§f: Bring me three apples.");
        game.waitTicks(80);
        game.takeScreenshot("chat-live");
        ModConfig.INSTANCE.autoTranslateChat = false;
    }

    private void languages() {
        for (String language : LANGUAGES) {
            CompletableFuture<Void> reload = game.computeOnClient(client -> {
                client.getLanguageManager().setSelected(language);
                client.options.languageCode = language;
                return client.reloadResourcePacks();
            });
            game.waitFor(client -> reload.isDone(), 1200);
            game.waitTicks(50); // The loading overlay fades out.
            for (Design design : Design.values()) {
                ModConfig.INSTANCE.design = design;
                game.runOnClient(client -> Game.setScreen(Desk.open(null)));
                point(202, 228);
                game.waitTicks(design == Design.STATION || design == Design.HANDHELD ? 50 : 3);
                game.takeScreenshot("lang-" + language + "-" + design.name().toLowerCase(Locale.ROOT));
            }
            game.runOnClient(client -> Game.setScreen(new BookScreen(null)));
            for (int tab = 0; tab < 5; tab++) {
                click(54 + tab * 74, 12);
                if (tab == 4) point(60, 56);
                game.waitTicks(2);
                game.takeScreenshot("lang-" + language + "-book-" + tab);
            }
            ModConfig.INSTANCE.design = Design.PLAIN;
            game.runOnClient(client -> Game.setScreen(Desk.open(null)));
            for (int tab = 1; tab < 5; tab++) {
                click(57, 31 + tab * 21);
                game.waitTicks(2);
                game.takeScreenshot("lang-" + language + "-plain-" + tab);
            }
            ModConfig.INSTANCE.design = Design.TILES;
            for (int page = 0; page < 5; page++) {
                game.runOnClient(client -> Game.setScreen(Desk.open(null)));
                click(47 + page % 4 * 103, 55 + page / 4 * 119);
                game.waitTicks(2);
                game.takeScreenshot("lang-" + language + "-tiles-" + page);
            }
            ModConfig.INSTANCE.design = Design.NOTEPAD;
            game.runOnClient(client -> Game.setScreen(Desk.open(null)));
            for (int page = 1; page < 4; page++) {
                click(340, 211);
                game.waitTicks(2);
                game.takeScreenshot("lang-" + language + "-notepad-" + page);
            }
            ModConfig.INSTANCE.design = Design.SWITCHBOARD;
            ModConfig.INSTANCE.hasSeenWelcomeScreen = false;
            game.runOnClient(client -> Game.setScreen(Desk.open(null)));
            game.waitTicks(10);
            game.takeScreenshot("lang-" + language + "-tips");
            game.getInput().pressKey(InputConstants.KEY_ESCAPE);
            click(142, 60);
            game.waitTicks(10);
            game.takeScreenshot("lang-" + language + "-card");
            game.runOnClient(client -> Game.setScreen(new GalleryScreen(null)));
            game.waitTicks(3);
            game.takeScreenshot("lang-" + language + "-gallery");
            game.runOnClient(client -> Game.setScreen(null));
        }
    }

    // ---- hands --------------------------------------------------------------------------

    void click(int boardX, int boardY) {
        point(boardX, boardY);
        game.waitTick();
        game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        game.waitTick();
    }

    void point(int boardX, int boardY) {
        int[] window = game.computeOnClient(client -> new int[]{client.getWindow().getWidth(), client.getWindow().getHeight()});
        // Where the board is, worked out apart from the screen's own code.
        double fit = Math.min(window[0] / 404.0, window[1] / 230.0);
        double size = fit < 2 ? fit : fit < 3 ? 2 : Math.floor(fit * 0.92);
        game.getInput().setCursorPos((window[0] - 404 * size) / 2 + (boardX + 0.5) * size, (window[1] - 230 * size) / 2 + (boardY + 0.5) * size);
    }

    private void pointOnScreen(int x, int y) {
        double scale = game.computeOnClient(client -> (double) client.getWindow().getGuiScale());
        game.getInput().setCursorPos((x + 0.5) * scale, (y + 0.5) * scale);
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
