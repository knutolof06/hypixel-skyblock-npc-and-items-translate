package com.npctranslator.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.item.ItemTranslator;
import com.npctranslator.platform.Game;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.ui.SwitchboardScreen;
import com.npctranslator.ui.WelcomeScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Plays with the board in a real client and leaves screenshots in build/run/clientGameTest/screenshots.
 * Set NPCTRANSLATOR_LIVE=1 to also ask Google for real translations.
 */
public final class SwitchboardGameTest implements FabricClientGameTest {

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
            context.waitFor(client -> client.player != null && Game.screen() instanceof WelcomeScreen, 1200);
            context.waitTicks(40);
            context.takeScreenshot("welcome");
            context.runOnClient(client -> Game.setScreen(null));

            context.runOnClient(client -> client.player.connection.sendCommand("npc_setkey stolen"));
            context.waitFor(client -> Game.screen() instanceof SwitchboardScreen);
            check(config.apiKey(TranslationProvider.GROQ).equals("not-a-real-key-0000"), "no command may change a key");
            context.runOnClient(client -> Game.setScreen(null));

            board(config);
            items(world);
            bubbles(world);
            if (LIVE) liveChat(world);

            context.getInput().resizeWindow(640, 480);
            context.runOnClient(client -> Game.setScreen(new SwitchboardScreen(null)));
            context.waitTicks(5);
            context.takeScreenshot("board-small-window");
            context.runOnClient(client -> Game.setScreen(null));
            context.getInput().resizeWindow(854, 480);
        }
        // Outside the world: reloading the language files can deadlock with the test server.
        languages();
    }

    private void board(ModConfig config) {
        game.getInput().pressKey(NPCTranslatorClient.menuKey);
        game.waitFor(client -> Game.screen() instanceof SwitchboardScreen);
        point(202, 226);
        game.waitTicks(10);
        game.takeScreenshot("board");

        // Carry the red plug from Google to Groq.
        point(50, 82);
        game.getInput().holdMouse(0);
        game.waitTicks(2);
        point(120, 110);
        game.waitTicks(3);
        game.takeScreenshot("board-carrying");
        point(180, 84);
        game.waitTicks(2);
        game.getInput().releaseMouse(0);
        game.waitTicks(10);
        check(config.chatTranslationProvider == TranslationProvider.GROQ, "dragging the plug must choose the engine");
        click(50, 82);
        check(config.chatTranslationProvider == TranslationProvider.GOOGLE, "clicking a socket must choose the engine");

        click(115, 105);
        check(!config.enableGeminiItem, "clicking an item socket must unplug it");
        game.waitTicks(15);
        game.takeScreenshot("board-item-unplugged");
        click(115, 105);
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

        click(176, 60);
        point(5, 5);
        game.waitTicks(12);
        game.takeScreenshot("card-groq");
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        click(46, 60);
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
        game.waitTicks(15);
        game.takeScreenshot("bubbles");
    }

    private void say(TestSingleplayerContext world, String text) {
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
            game.runOnClient(client -> Game.setScreen(new SwitchboardScreen(null)));
            point(202, 226);
            game.waitTicks(3);
            game.takeScreenshot("lang-" + language);
            click(176, 60);
            game.waitTicks(10);
            game.takeScreenshot("lang-" + language + "-card");
            game.runOnClient(client -> Game.setScreen(new WelcomeScreen()));
            game.waitTicks(2);
            game.takeScreenshot("lang-" + language + "-welcome");
            game.runOnClient(client -> Game.setScreen(null));
        }
    }

    // ---- hands --------------------------------------------------------------------------

    private void click(int boardX, int boardY) {
        point(boardX, boardY);
        game.waitTick();
        game.getInput().pressMouse(0);
        game.waitTick();
    }

    private void point(int boardX, int boardY) {
        int[] corner = game.computeOnClient(client -> new int[]{
                (client.getWindow().getGuiScaledWidth() - 404) / 2, (client.getWindow().getGuiScaledHeight() - 230) / 2});
        pointOnScreen(corner[0] + boardX, corner[1] + boardY);
    }

    private void pointOnScreen(int x, int y) {
        double scale = game.computeOnClient(client -> (double) client.getWindow().getGuiScale());
        game.getInput().setCursorPos((x + 0.5) * scale, (y + 0.5) * scale);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
