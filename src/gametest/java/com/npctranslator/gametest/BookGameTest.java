package com.npctranslator.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chat.CallLog;
import com.npctranslator.chat.WordBook;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.platform.Game;
import com.npctranslator.translate.SharedLines;
import com.npctranslator.translate.Terms;
import com.npctranslator.ui.BookScreen;
import com.npctranslator.ui.Desk;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.npctranslator.gametest.BoardGameTest.check;

/** Everything around the book, with a stand-in for Ollama that knows a few sentences. */
final class BookGameTest {

    private static final Gson GSON = new Gson();
    private static final Map<String, String> TURKISH = Map.ofEntries(
            Map.entry("Welcome to the Village, traveler!", "Köye hoş geldin gezgin!"),
            Map.entry("Slay 10 Crypt Ghouls for me and I will make it worth your time.", "Benim için 10 Crypt Ghoul öldür, karşılığını alırsın."),
            Map.entry("traveler", "gezgin"),
            Map.entry("Village", "köy"),
            Map.entry("slay", "öldürmek"),
            Map.entry("worth", "değer"),
            Map.entry("merhaba millet", "hi everyone"),
            Map.entry("The forge is closed until spring.", "Demirhane bahara kadar kapalı."),
            Map.entry("Click to open the Bazaar", "Bazaar'ı açmak için tıkla"),
            Map.entry("Once upon a time there was a miner who never slept.", "Bir varmış bir yokmuş, hiç uyumayan bir madenci varmış."),
            Map.entry("The end.", "Son."));

    private final ClientGameTestContext game;
    private final TestSingleplayerContext world;
    private final BoardGameTest hands;
    private final ModConfig config = ModConfig.INSTANCE;
    private final AtomicReference<String> lastPrompt = new AtomicReference<>("");

    BookGameTest(ClientGameTestContext game, TestSingleplayerContext world, BoardGameTest hands) {
        this.game = game;
        this.world = world;
        this.hands = hands;
    }

    void run() {
        HttpServer ollama = ollama();
        config.ollamaAddress = "http://127.0.0.1:" + ollama.getAddress().getPort();
        try {
            card();
            talk();
            calls();
            words();
            terms();
            share();
            more();
            reply();
            world();
        } finally {
            ollama.stop(0);
            config.chatTranslationProvider = TranslationProvider.GOOGLE;
            config.dialect = ModConfig.Dialect.PLAIN;
            config.autoTranslateChat = false;
            config.showOriginal = false;
            config.questNotes = false;
        }
    }

    private HttpServer ollama() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/api/tags", exchange -> send(exchange, "{\"models\":[{\"name\":\"gemma3:4b\"},{\"name\":\"llama3.2:latest\"}]}"));
            server.createContext("/api/chat", exchange -> {
                JsonObject body = GSON.fromJson(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
                JsonArray messages = body.getAsJsonArray("messages");
                String prompt = messages.get(0).getAsJsonObject().get("content").getAsString();
                lastPrompt.set(prompt);
                JsonObject message = new JsonObject();
                message.addProperty("content", answer(prompt, messages.get(1).getAsJsonObject().get("content").getAsString()));
                JsonObject reply = new JsonObject();
                reply.add("message", message);
                send(exchange, GSON.toJson(reply));
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void send(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String answer(String prompt, String asked) {
        if (prompt.contains("what the player has to do")) return "10 Crypt Ghoul öldür.";
        if (prompt.contains("'ID|'")) {
            return asked.lines().map(line -> line.substring(0, line.indexOf('|') + 1) + translate(line.substring(line.indexOf('|') + 1))).collect(Collectors.joining("\n"));
        }
        return translate(asked.lines().findFirst().orElse(""));
    }

    private static String translate(String text) {
        String plain = text.replaceAll("§.", "").strip();
        return TURKISH.getOrDefault(plain, "?" + plain);
    }

    private void card() {
        game.getInput().pressKey(NPCTranslatorClient.menuKey);
        game.waitFor(client -> Game.screen() instanceof Desk);
        hands.point(202, 226);
        game.waitTicks(3);
        game.takeScreenshot("ollama-no-model");
        hands.click(311, 60);
        game.waitTicks(20);
        game.takeScreenshot("ollama-card");
        hands.click(84 + 60, 32 + 63);
        game.waitTicks(5);
        game.takeScreenshot("ollama-card-chosen");
        check(config.ollamaModel.equals("gemma3:4b"), "a click must choose the model: " + config.ollamaModel);
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        hands.click(246, 60);
        game.waitTicks(5);
        hands.click(84 + 132, 32 + 63);
        game.waitTicks(12);
        game.takeScreenshot("openrouter-card");
        check(config.openRouterModel == ModConfig.OpenRouterModel.DEEPSEEK_V4_1_FLASH, "the second column must work: " + config.openRouterModel);
        config.openRouterModel = ModConfig.OpenRouterModel.OPENROUTER_FREE;
        game.runOnClient(client -> Game.setScreen(null));
        config.chatTranslationProvider = TranslationProvider.OLLAMA;
    }

    private void talk() {
        config.autoTranslateChat = true;
        config.showOriginal = true;
        config.questNotes = true;
        config.dialect = ModConfig.Dialect.TALE;
        hands.say(world, "§e[NPC] §fBartender§f: Welcome to the Village, traveler!");
        hands.say(world, "§e[NPC] §fBartender§f: Slay 10 Crypt Ghouls for me and I will make it worth your time.");
        hands.say(world, "[MVP+] Steve: my secret");
        game.waitTicks(15);
        game.takeScreenshot("talk-both-languages");
        CallLog.Call call = game.computeOnClient(client -> CallLog.calls().get(0));
        check(call.speaker.equals("Bartender") && call.lines.size() >= 2, "the talk must be in the log");
        check(call.lines.get(call.lines.size() - 1).translated.startsWith("Benim için 10"), "with its translation");
        check(game.computeOnClient(client -> CallLog.calls().stream().noneMatch(each -> each.matches("secret"))), "players must not be written down");
        game.waitFor(client -> call.task != null, 400);
        game.waitTicks(5);
        check(call.task.equals("10 Crypt Ghoul öldür."), "the task must be noted: " + call.task);
        game.takeScreenshot("talk-task");
        config.autoTranslateChat = false;
        config.dialect = ModConfig.Dialect.PLAIN;
    }

    private void calls() {
        game.getInput().pressKey(NPCTranslatorClient.bookKey);
        game.waitFor(client -> Game.screen() instanceof BookScreen);
        hands.point(202, 226);
        game.waitTicks(3);
        game.takeScreenshot("book-calls");
        hands.click(60, 44);
        game.waitTicks(10);
        game.takeScreenshot("book-call");
        // Search, and leave the field without closing the book.
        hands.click(60, 32);
        game.getInput().typeChars("zzz");
        game.waitTicks(2);
        game.takeScreenshot("book-search-nothing");
        for (int i = 0; i < 3; i++) game.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTick();
        check(game.computeOnClient(client -> Game.screen() instanceof BookScreen), "escape must first leave the search field");
        game.getInput().pressKey(NPCTranslatorClient.bookKey);
        game.waitTicks(2);
        check(game.computeOnClient(client -> Game.screen() == null), "the key must close the book again");
    }

    private void words() {
        game.runOnClient(client -> {
            for (String word : List.of("traveler!", "Village,", "slay", "worth")) {
                WordBook.learn(word, "Welcome to the Village, traveler!", learned -> { }, error -> {
                    throw new AssertionError(error);
                });
            }
        });
        game.waitFor(client -> WordBook.words("tr").size() == 4);
        game.runOnClient(client -> Game.setScreen(new BookScreen(null)));
        hands.click(54 + 74, 12);
        game.waitTicks(3);
        game.takeScreenshot("book-words-quiz");
        hands.click(260, 29 + 7 * 12 + 2);
        game.waitTicks(3);
        game.takeScreenshot("book-words-answered");
        hands.click(60, 32);
        hands.point(202, 226);
        game.waitTicks(3);
        game.takeScreenshot("book-word");
    }

    private void terms() {
        hands.click(54 + 148, 12);
        game.waitTicks(2);
        game.takeScreenshot("book-terms-empty");
        game.runOnClient(client -> Terms.addSkyBlockNames("tr"));
        hands.click(54 + 148, 12);
        hands.click(60, 32);
        game.waitTicks(2);
        game.takeScreenshot("book-terms");
        check(Terms.own("tr").containsKey("Bazaar"), "SkyBlock names must be in the list");
    }

    private void share() {
        hands.click(54 + 222, 12);
        game.waitTicks(2);
        game.takeScreenshot("book-share-empty");
        Path dropped;
        Path other;
        try {
            dropped = Files.writeString(Files.createTempFile("friend", ".json"), "{\"language\":\"tr\",\"terms\":{\"Jerry\":\"\"},\"lines\":{\"Hello there\":\"Selam\"}}");
            other = Files.writeString(Files.createTempFile("other", ".json"), "[1,2,3]");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        game.runOnClient(client -> Game.screen().onFilesDrop(List.of(dropped, other)));
        game.waitTicks(2);
        check(SharedLines.entries().size() == 1, "one of the two files is a translation file: " + SharedLines.entries());
        game.takeScreenshot("book-share");
        Path written = game.computeOnClient(client -> SharedLines.export("tr"));
        check(written != null && Files.exists(written), "the own translations must be written to a file");
        try {
            check(!Files.readString(written).contains("secret"), "without what players said");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void more() {
        hands.click(54 + 296, 12);
        hands.point(202, 226);
        game.waitTicks(2);
        game.takeScreenshot("book-more");
        hands.click(80, 32);
        check(!config.showOriginal, "a click must untick the box");
        hands.click(80, 32 + 5 * 24);
        check(config.dialect == ModConfig.Dialect.FORMAL, "a click must change the manner of speech: " + config.dialect);
        game.waitTicks(2);
        game.takeScreenshot("book-more-dialect");
        config.dialect = ModConfig.Dialect.PLAIN;
        config.showOriginal = true;
        game.runOnClient(client -> Game.setScreen(null));
    }

    private void reply() {
        game.getInput().pressKey(options -> options.keyChat);
        game.waitFor(client -> Game.screen() instanceof ChatScreen);
        game.getInput().typeChars("merhaba millet");
        int[] button = game.computeOnClient(client -> new int[]{client.getWindow().getWidth(), client.getWindow().getHeight(), client.getWindow().getGuiScale()});
        game.getInput().setCursorPos(button[0] - 15 * button[2], button[1] - 24 * button[2]);
        game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        game.waitTicks(15);
        game.takeScreenshot("reply-button");
        check(typed().equals("hi everyone"), "the button must do it too: " + typed());
        game.getInput().typeChars("!");
        check(typed().equals("hi everyone!"), "the keyboard must stay with the chat box: " + typed());
        for (int i = 0; i < 12; i++) game.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        game.getInput().typeChars("/pc merhaba millet");
        game.getInput().pressKey(NPCTranslatorClient.replyKey);
        game.waitTicks(15);
        game.takeScreenshot("reply");
        check(typed().equals("/pc hi everyone"), "the English must be in the box: " + typed());
        check(lastPrompt.get().contains("to English"), "the engine must be asked for English: " + lastPrompt);
        game.getInput().pressKey(NPCTranslatorClient.replyKey);
        game.waitTicks(2);
        check(typed().equals("/pc merhaba millet"), "the same key must bring the own words back: " + typed());
        game.runOnClient(client -> Game.setScreen(null));
    }

    private String typed() {
        return game.computeOnClient(client -> ((EditBox) Game.screen().children().stream().filter(EditBox.class::isInstance).findFirst().orElseThrow()).getValue());
    }

    private void world() {
        game.waitTicks(220); // The bubbles of the talk are gone by then.
        world.getServer().runCommand("kill @e[type=minecraft:villager]");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        world.getServer().runCommand("execute at @p run setblock ~ ~ ~3 minecraft:stone");
        world.getServer().runCommand("execute at @p run setblock ~ ~1 ~3 minecraft:oak_sign[rotation=8]{front_text:{messages:['The forge is','closed until','spring.','']}}");
        game.waitTicks(10);
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        game.waitTicks(5);
        game.getInput().pressKey(NPCTranslatorClient.readKey);
        game.waitTicks(15);
        game.takeScreenshot("read-sign");
        checkBubble("Demirhane bahara kadar kapalı.");
        world.getServer().runCommand("execute at @p run setblock ~ ~1 ~3 minecraft:air");
        world.getServer().runCommand("execute at @p run setblock ~ ~ ~3 minecraft:air");
        world.getServer().runCommand("execute at @p run summon minecraft:text_display ~ ~1.5 ~4 {text:'Click to open the Bazaar',billboard:'center'}");
        game.waitTicks(120);
        game.getInput().pressKey(NPCTranslatorClient.readKey);
        game.waitTicks(15);
        game.takeScreenshot("read-hologram");
        checkBubble("Bazaar'ı açmak için tıkla");
        world.getServer().runCommand("kill @e[type=minecraft:text_display]");
        game.waitTicks(5);
        game.getInput().pressKey(NPCTranslatorClient.readKey);
        game.waitTicks(5);
        game.takeScreenshot("read-nothing");

        game.runOnClient(client -> Game.setScreen(new BookViewScreen(new BookViewScreen.BookAccess(List.of(
                Component.literal("Once upon a time there was"), Component.literal("a miner who never slept."), Component.literal("The end."))))));
        game.waitTicks(3);
        game.takeScreenshot("read-book-original");
        game.getInput().pressKey(NPCTranslatorClient.readKey);
        game.waitTicks(15);
        game.takeScreenshot("read-book");
        check(game.computeOnClient(client -> button(Game.screen()).contains("Original")), "the button must offer the original now");
        game.getInput().pressKey(NPCTranslatorClient.readKey);
        game.waitTicks(3);
        check(game.computeOnClient(client -> button(Game.screen()).contains("Translate")), "and the translation again");
        game.runOnClient(client -> Game.setScreen(null));
    }

    private void checkBubble(String text) {
        String shown = game.computeOnClient(client -> ChatBubbleManager.getActiveBubbleStacks().stream().flatMap(List::stream).map(bubble -> bubble.text).collect(Collectors.joining("|")));
        check(shown.equals(text), "the translation must hang in the world: " + shown);
    }

    private static String button(Screen screen) {
        return screen.children().stream().filter(Button.class::isInstance)
                .map(child -> ((Button) child).getMessage().getString()).collect(Collectors.joining("|"));
    }
}
