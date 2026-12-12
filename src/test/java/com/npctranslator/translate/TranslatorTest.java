package com.npctranslator.translate;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.OpenRouterModel;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.translate.TranslateException.Reason;
import com.npctranslator.translate.Translator.Reply;
import com.npctranslator.translate.Translator.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Flow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslatorTest {

    private static final Target TURKISH = new Target("tr", "Turkish");
    private static final String SECRET = "secret-key-123";

    private final ModConfig config = new ModConfig();
    private final Deque<Reply> replies = new ArrayDeque<>();
    private final List<HttpRequest> sent = new ArrayList<>();
    private final Translator translator = new Translator(() -> config, request -> {
        sent.add(request);
        if (replies.isEmpty()) throw new IOException("no network");
        return replies.poll();
    });

    private void giveEveryEngineAKey() {
        for (TranslationProvider provider : TranslationProvider.values()) config.setApiKey(provider, SECRET);
        config.ollamaModel = "llama3.2";
    }

    private static Reply answer(TranslationProvider provider, String text) {
        String json = text.replace("\n", "\\n");
        return new Reply(200, switch (provider) {
            case GOOGLE -> "[[[\"" + json + "\",\"source\",null]],null,\"en\"]";
            case GEMINI -> "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"hmm\",\"thought\":true},{\"text\":\"" + json + "\"}]}}]}";
            case OLLAMA -> "{\"message\":{\"role\":\"assistant\",\"content\":\"" + json + "\"}}";
            default -> "{\"choices\":[{\"message\":{\"content\":\"" + json + "\"}}]}";
        });
    }

    private static String body(HttpRequest request) {
        StringBuilder text = new StringBuilder();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer item) {
                text.append(StandardCharsets.UTF_8.decode(item));
            }

            @Override
            public void onError(Throwable error) {
            }

            @Override
            public void onComplete() {
            }
        });
        return text.toString();
    }

    @ParameterizedTest
    @EnumSource(TranslationProvider.class)
    void everyEngineTranslatesItems(TranslationProvider provider) throws Exception {
        giveEveryEngineAKey();
        replies.add(answer(provider, "Here you go:\n0|§aKılıç\n1|Hasar"));
        assertEquals(Arrays.asList("§aKılıç", "Hasar", null), translator.itemLines(List.of("§aSword", "Damage", "Lost"), TURKISH, provider));
        if (provider != TranslationProvider.GOOGLE) assertTrue(body(sent.get(0)).contains("ID|"), "the engine must be told the line format");
    }

    @ParameterizedTest
    @EnumSource(TranslationProvider.class)
    void keysNeverTravelInTheAddress(TranslationProvider provider) throws Exception {
        giveEveryEngineAKey();
        replies.add(answer(provider, "Merhaba"));
        translator.chatLine("Hello", TURKISH, provider);
        assertFalse(sent.get(0).uri().toString().contains(SECRET));
    }

    @Test
    void aRetiredModelHandsOverToTheNextOne() throws Exception {
        giveEveryEngineAKey();
        replies.add(new Reply(404, "{\"error\":\"model not found\"}"));
        replies.add(new Reply(503, ""));
        replies.add(answer(TranslationProvider.GROQ, "Merhaba"));
        assertEquals("Merhaba", translator.chatLine("Hello", TURKISH, TranslationProvider.GROQ));
        assertEquals(3, sent.size());
        assertFalse(translator.hasFault(TranslationProvider.GROQ));
    }

    @Test
    void aWrongKeyIsReportedAtOnce() {
        giveEveryEngineAKey();
        replies.add(new Reply(400, "{\"error\":{\"details\":[{\"reason\":\"API_KEY_INVALID\"}],\"message\":\"model\"}}"));
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.GEMINI));
        assertEquals(Reason.BAD_KEY, error.reason);
        assertEquals(1, sent.size());
        assertTrue(translator.hasFault(TranslationProvider.GEMINI));
    }

    @Test
    void aKeyWithALineBreakIsNotLeakedInTheError() {
        config.setApiKey(TranslationProvider.GROQ, "secret\nkey");
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.GROQ));
        assertEquals(Reason.BAD_KEY, error.reason);
        assertFalse(error.getMessage().contains("secret"));
    }

    @Test
    void withoutAKeyNothingIsSent() {
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.MISTRAL));
        assertEquals(Reason.NO_KEY, error.reason);
        assertTrue(sent.isEmpty());
    }

    @Test
    void noNetworkIsCalledOffline() {
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.GOOGLE));
        assertEquals(Reason.OFFLINE, error.reason);
        assertEquals(3, sent.size());
    }

    @Test
    void googleIsAskedWithoutMarksWhenItLosesOne() throws Exception {
        Terms.change("tr", "Bazaar", "");
        replies.add(answer(TranslationProvider.GOOGLE, "Oraya git."));
        replies.add(answer(TranslationProvider.GOOGLE, "Pazara git."));
        assertEquals("Pazara git.", translator.chatLine("Go to the Bazaar.", TURKISH, TranslationProvider.GOOGLE));
        assertTrue(sent.get(1).uri().toString().contains("Bazaar"));
        Terms.change("tr", "Bazaar", null);
    }

    @Test
    void anEmptyGoogleReplyTriesTheNextAddress() {
        replies.add(new Reply(200, ""));
        replies.add(new Reply(200, "[{}]"));
        replies.add(new Reply(200, "null"));
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.GOOGLE));
        assertEquals(Reason.FAILED, error.reason);
        assertEquals(3, sent.size());
    }

    @Test
    void nothingCostsMoneyUnlessThePlayerChoseIt() {
        giveEveryEngineAKey();
        for (OpenRouterModel model : OpenRouterModel.values()) {
            config.openRouterModel = model;
            sent.clear();
            for (int i = 0; i < 4; i++) replies.add(new Reply(429, ""));
            assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.OPENROUTER));
            assertEquals(4, sent.size());
            assertTrue(body(sent.get(0)).contains("\"" + model.id() + "\""));
            for (HttpRequest standIn : sent.subList(1, 4)) {
                assertTrue(body(standIn).contains("free\""), body(standIn));
                assertFalse(body(standIn).contains("reasoning"));
            }
        }
    }

    @Test
    void aPaidModelIsToldNotToThinkLong() throws Exception {
        giveEveryEngineAKey();
        config.openRouterModel = OpenRouterModel.DEEPSEEK_V4_1_FLASH;
        replies.add(answer(TranslationProvider.OPENROUTER, "Merhaba"));
        assertEquals("Merhaba", translator.chatLine("Hello", TURKISH, TranslationProvider.OPENROUTER));
        assertTrue(body(sent.get(0)).contains("\"reasoning\":{\"effort\":\"none\"}"));
        assertTrue(body(sent.get(0)).contains("\"max_tokens\":1010"));
    }

    @Test
    void missingCreditIsNamedAndNotHidden() {
        giveEveryEngineAKey();
        config.openRouterModel = OpenRouterModel.KIMI_K3_1_PRO;
        replies.add(new Reply(402, "{}"));
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.OPENROUTER));
        assertEquals(Reason.NO_CREDIT, error.reason);
        assertEquals(1, sent.size());
    }

    @Test
    void ollamaStaysOnThisComputer() throws Exception {
        replies.add(new Reply(200, "{\"models\":[{\"name\":\"llama3.2:latest\",\"size\":1},{\"name\":\"gemma3:4b\"}]}"));
        assertEquals(List.of("llama3.2:latest", "gemma3:4b"), translator.ollamaModels());
        assertEquals(Reason.NO_KEY, assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.OLLAMA)).reason);
        config.ollamaModel = "gemma3:4b";
        replies.add(answer(TranslationProvider.OLLAMA, "Merhaba"));
        assertEquals("Merhaba", translator.chatLine("Hello", TURKISH, TranslationProvider.OLLAMA));
        assertTrue(sent.stream().allMatch(request -> request.uri().getHost().equals("127.0.0.1")));
        assertTrue(body(sent.get(1)).contains("gemma3:4b"));
    }

    @Test
    void anAnswerThatIsNotOllamasIsAFault() {
        replies.add(new Reply(404, "not found"));
        assertEquals(Reason.FAILED, assertThrows(TranslateException.class, translator::ollamaModels).reason);
        config.ollamaAddress = "http://not a host";
        assertEquals(Reason.FAILED, assertThrows(TranslateException.class, translator::ollamaModels).reason);
    }

    @Test
    void theMannerOfSpeechReachesTheEngine() throws Exception {
        giveEveryEngineAKey();
        replies.add(answer(TranslationProvider.GROQ, "Selam"));
        translator.npcLine("Hello", TURKISH, TranslationProvider.GROQ, ModConfig.Dialect.TALE);
        assertTrue(body(sent.get(0)).contains(ModConfig.Dialect.TALE.wish.strip()));
    }

    @Test
    void longBooksGoOutInPieces() throws Exception {
        replies.add(answer(TranslationProvider.GOOGLE, "0|Bir"));
        replies.add(answer(TranslationProvider.GOOGLE, "0|İki"));
        assertEquals(List.of("Bir", "İki"), translator.itemLines(List.of("a".repeat(3000), "b".repeat(3000)), TURKISH, TranslationProvider.GOOGLE));
        assertEquals(2, sent.size());
    }

    @Test
    void reasoningAndCodeFencesAreRemoved() {
        assertEquals("Merhaba", Translator.tidy("<think>The user wants\nTurkish</think>\n```text\nMerhaba\n```"));
        assertEquals("§aKılıç", Translator.tidy("§ aKılıç"));
    }

    @Test
    void readsMinecraftLocales() {
        assertEquals("tr", Languages.codeFor("tr_tr"));
        assertEquals("zh-TW", Languages.codeFor("zh_tw"));
        assertEquals("de", Languages.codeFor("nds_de"));
    }
}
