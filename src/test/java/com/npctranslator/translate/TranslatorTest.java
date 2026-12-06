package com.npctranslator.translate;

import com.npctranslator.config.ModConfig;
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
    }

    private static Reply answer(TranslationProvider provider, String text) {
        String json = text.replace("\n", "\\n");
        return new Reply(200, switch (provider) {
            case GOOGLE -> "[[[\"" + json + "\",\"source\",null]],null,\"en\"]";
            case GEMINI -> "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"hmm\",\"thought\":true},{\"text\":\"" + json + "\"}]}}]}";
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
    void anEmptyGoogleReplyTriesTheNextAddress() {
        replies.add(new Reply(200, ""));
        replies.add(new Reply(200, "[{}]"));
        replies.add(new Reply(200, "null"));
        TranslateException error = assertThrows(TranslateException.class, () -> translator.chatLine("Hello", TURKISH, TranslationProvider.GOOGLE));
        assertEquals(Reason.FAILED, error.reason);
        assertEquals(3, sent.size());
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
