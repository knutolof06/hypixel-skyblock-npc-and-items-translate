package com.npctranslator.translate;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Dialect;
import com.npctranslator.config.ModConfig.Model;
import com.npctranslator.config.ModConfig.OpenRouterModel;
import com.npctranslator.config.ModConfig.TranslationProvider;
import com.npctranslator.translate.TranslateException.Reason;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Talks to the translation engines. Blocking: call it from a worker thread. */
public final class Translator {

    public record Reply(int status, String body) {
    }

    /** The network, replaceable in tests. */
    public interface Wire {
        Reply send(HttpRequest request) throws IOException, InterruptedException;
    }

    public record Target(String code, String name) {
    }

    private static final int MAX_MODELS_PER_REQUEST = 4;
    private static final Duration QUICK = Duration.ofSeconds(5);
    private static final Duration PATIENT = Duration.ofSeconds(20);
    /** A model on the player's own computer first has to be loaded from the disk. */
    private static final Duration LOCAL = Duration.ofSeconds(120);
    /** Google gets its text in the address, which must not grow too long. */
    private static final int BATCH = 1500;
    private static final Target ENGLISH = new Target("en", "English");
    private static final String BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36";
    private static final String PROJECT = "https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate";

    private static final Pattern THINKING = Pattern.compile("(?s)<think>.*?(?:</think>|$)");
    private static final Pattern FENCE = Pattern.compile("(?m)^```\\w*\\s*$\\n?");
    private static final Pattern LOOSE_CODE = Pattern.compile("§[  ]+(?=[0-9a-fk-orA-FK-OR])");

    private static final String CHAT_PROMPT = """
            Translate Minecraft NPC chat to %s. Keep every Minecraft § formatting code (such as §e, §l) attached to the words it colours. \
            Do not translate speaker names, player names or prefixes in brackets; translate only what is said. \
            Output only the translated line.""";
    private static final String ITEM_PROMPT = """
            Translate a Minecraft item tooltip to %s. Keep every Minecraft § formatting code attached to the words it colours and keep all numbers as written. \
            Each input line starts with 'ID|'. Return every line on its own line, starting with the same 'ID|'. Output only those lines.""";
    private static final String REPLY_PROMPT = """
            Translate a Minecraft player's chat message to %s, the way a player would type it: short and natural. \
            Leave player names and item names as they are. Output only the message.""";
    private static final String TASK_PROMPT = """
            These are the words of a Minecraft NPC. Say in %s, in one short sentence, what the player has to do now. \
            Name amounts, items, people and places. Output only that sentence, or a single dash if there is nothing to do.""";
    private static final String WORD_PROMPT = """
            The first line is an English word, the second line a sentence that uses it. Output only the meaning the word has in that sentence, \
            in %s, as a dictionary would give it: one to three words.""";

    private final Gson gson = new Gson();
    private final Set<TranslationProvider> faults = ConcurrentHashMap.newKeySet();
    private final Supplier<ModConfig> config;
    private final Wire wire;

    public Translator(Supplier<ModConfig> config, Wire wire) {
        this.config = config;
        this.wire = wire;
    }

    public static Wire internet() {
        HttpClient client = HttpClient.newBuilder().connectTimeout(QUICK).build();
        return request -> {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Reply(response.statusCode(), response.body());
        };
    }

    public String chatLine(String line, Target target, TranslationProvider provider) throws TranslateException {
        return run(line, target, provider, CHAT_PROMPT, "");
    }

    /** What an NPC says, in the manner the player chose. */
    public String npcLine(String line, Target target, TranslationProvider provider, Dialect dialect) throws TranslateException {
        return run(line, target, provider, CHAT_PROMPT, dialect.wish);
    }

    /** The player's own words, for others to read. */
    public String reply(String message, TranslationProvider provider) throws TranslateException {
        return run(message, ENGLISH, provider, REPLY_PROMPT, "");
    }

    /** What an NPC wants, in one sentence. Not for Google, which can only translate. */
    public String task(String talk, Target target, TranslationProvider provider) throws TranslateException {
        return run(talk, target, provider, TASK_PROMPT, "");
    }

    public String meaning(String word, String sentence, Target target, TranslationProvider provider) throws TranslateException {
        return run(provider == TranslationProvider.GOOGLE ? word : word + "\n" + sentence, target, provider, WORD_PROMPT, "");
    }

    /** Translates tooltip lines in one request. Lines the engine dropped are null in the result. */
    public List<String> itemLines(List<String> lines, Target target, TranslationProvider provider) throws TranslateException {
        List<String> translated = new ArrayList<>(lines.size());
        while (translated.size() < lines.size()) {
            StringBuilder batch = new StringBuilder();
            int count = 0;
            for (String line : lines.subList(translated.size(), lines.size())) {
                if (count > 0 && batch.length() + line.length() > BATCH) break;
                batch.append(count++).append('|').append(line).append('\n');
            }
            translated.addAll(readBatch(run(batch.toString(), target, provider, ITEM_PROMPT, ""), count));
        }
        return translated;
    }

    static List<String> readBatch(String reply, int count) {
        List<String> out = new ArrayList<>(java.util.Collections.nCopies(count, (String) null));
        for (String line : reply.split("\\R")) {
            int bar = line.indexOf('|');
            if (bar < 1) continue;
            try {
                int id = Integer.parseInt(line.substring(0, bar).trim());
                String text = line.substring(bar + 1).strip();
                if (id >= 0 && id < count && !text.isEmpty()) out.set(id, text);
            } catch (NumberFormatException ignored) {
                // Chatter around the batch, not one of our lines.
            }
        }
        return out;
    }

    private String run(String content, Target target, TranslationProvider provider, String prompt, String wish) throws TranslateException {
        ModConfig settings = config.get();
        if (!settings.isReady(provider)) throw new TranslateException(Reason.NO_KEY, provider, "");
        try {
            String clean;
            if (provider == TranslationProvider.GOOGLE) {
                Terms.Hidden hidden = Terms.hide(content, target.code());
                String answer = tidy(google(hidden.text(), target.code()));
                clean = hidden.isWhole(answer) ? hidden.restore(answer) : tidy(google(content, target.code()));
            } else {
                String order = prompt.formatted(target.name()) + wish + Terms.advice(content, target.code());
                clean = tidy(provider == TranslationProvider.OLLAMA ? ollama(content, order, settings) : throughModels(content, order, provider, settings));
            }
            if (clean.isEmpty()) throw new TranslateException(Reason.FAILED, provider, "empty reply");
            faults.remove(provider);
            return clean;
        } catch (TranslateException e) {
            faults.add(provider);
            throw e;
        }
    }

    /** True while the engine's last answer was a failure; the board shows it as a red lamp. */
    public boolean hasFault(TranslationProvider provider) {
        return faults.contains(provider);
    }

    public void forgetFault(TranslationProvider provider) {
        faults.remove(provider);
    }

    static String tidy(String reply) {
        String text = THINKING.matcher(reply).replaceAll("");
        text = FENCE.matcher(text).replaceAll("");
        return LOOSE_CODE.matcher(text).replaceAll("§").strip();
    }

    // ---- AI engines ---------------------------------------------------------------------

    private String throughModels(String content, String prompt, TranslationProvider provider, ModConfig settings) throws TranslateException {
        TranslateException last = null;
        for (Model model : candidates(provider, settings)) {
            HttpRequest request = provider == TranslationProvider.GEMINI
                    ? geminiRequest(model, prompt, content, settings)
                    : chatRequest(provider, model, prompt, content, settings);
            Reply reply = send(request, provider);
            if (reply.status() == 200) {
                return provider == TranslationProvider.GEMINI ? geminiText(reply.body()) : chatText(reply.body(), provider);
            }
            last = new TranslateException(reply.status() == 402 && provider == TranslationProvider.OPENROUTER ? Reason.NO_CREDIT : reasonFor(reply),
                    provider, "HTTP " + reply.status() + ", " + model.id());
            if (!anotherModelMayWork(reply)) break;
        }
        throw last;
    }

    /** The chosen model, then those that may stand in for it. Never one that costs money: only the player may choose that. */
    private static List<Model> candidates(TranslationProvider provider, ModConfig settings) {
        Model[] models = ModConfig.models(provider);
        int first = ((Enum<?>) settings.model(provider)).ordinal();
        List<Model> candidates = new ArrayList<>(List.of(models[first]));
        if (!settings.autoFallbackOnLimit) return candidates;
        for (int i = 1; i < models.length && candidates.size() < MAX_MODELS_PER_REQUEST; i++) {
            Model model = models[(first + i) % models.length];
            if (!model.paid()) candidates.add(model);
        }
        return candidates;
    }

    /** Busy, over its limit, or retired by the provider. */
    private static boolean anotherModelMayWork(Reply reply) {
        int status = reply.status();
        return status == 404 || status == 429 || status >= 500 || (status == 400 && reply.body().contains("model") && !isKeyProblem(reply));
    }

    private static boolean isKeyProblem(Reply reply) {
        // Gemini answers a wrong key with 400, not 401.
        return reply.status() == 401 || reply.status() == 403 || (reply.status() == 400 && reply.body().contains("API_KEY_INVALID"));
    }

    private static Reason reasonFor(Reply reply) {
        if (isKeyProblem(reply)) return Reason.BAD_KEY;
        return reply.status() == 429 ? Reason.LIMIT : Reason.FAILED;
    }

    private HttpRequest chatRequest(TranslationProvider provider, Model model, String prompt, String content, ModConfig settings) throws TranslateException {
        JsonObject body = conversation(model.id(), prompt, content);
        if (model instanceof OpenRouterModel routed && routed.thinking != null) {
            JsonObject reasoning = new JsonObject();
            reasoning.addProperty("effort", routed.thinking);
            body.add("reasoning", reasoning);
            // Room for a translation and a little thinking. Without a limit OpenRouter wants credit for the longest answer possible.
            body.addProperty("max_tokens", 1000 + 2 * content.length());
        }
        String url = switch (provider) {
            case GROQ -> "https://api.groq.com/openai/v1/chat/completions";
            case MISTRAL -> "https://api.mistral.ai/v1/chat/completions";
            case OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions";
            default -> throw new IllegalArgumentException(provider.name());
        };
        String key = "Bearer " + settings.apiKey(provider);
        Map<String, String> headers = provider == TranslationProvider.OPENROUTER
                ? Map.of("Authorization", key, "HTTP-Referer", PROJECT, "X-Title", "Minecraft NPC Translator Mod")
                : Map.of("Authorization", key);
        return post(url, headers, body, provider, PATIENT);
    }

    private static JsonObject conversation(String model, String prompt, String content) {
        JsonArray messages = new JsonArray();
        messages.add(message("system", prompt));
        messages.add(message("user", content));
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.add("messages", messages);
        return body;
    }

    private static JsonObject message(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }

    private String chatText(String body, TranslationProvider provider) throws TranslateException {
        try {
            return gson.fromJson(body, JsonObject.class).getAsJsonArray("choices").get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString();
        } catch (RuntimeException e) {
            throw new TranslateException(Reason.FAILED, provider, "unreadable reply");
        }
    }

    private HttpRequest geminiRequest(Model model, String prompt, String content, ModConfig settings) throws TranslateException {
        JsonObject user = parts(content);
        user.addProperty("role", "user");
        JsonArray contents = new JsonArray();
        contents.add(user);
        JsonArray safety = new JsonArray();
        for (String category : List.of("HARASSMENT", "HATE_SPEECH", "SEXUALLY_EXPLICIT", "DANGEROUS_CONTENT")) {
            JsonObject setting = new JsonObject();
            setting.addProperty("category", "HARM_CATEGORY_" + category);
            setting.addProperty("threshold", "BLOCK_NONE");
            safety.add(setting);
        }
        JsonObject body = new JsonObject();
        body.add("systemInstruction", parts(prompt));
        body.add("contents", contents);
        body.add("safetySettings", safety);
        // The key goes in a header: addresses end up in logs and error messages.
        return post("https://generativelanguage.googleapis.com/v1beta/models/" + model.id() + ":generateContent",
                Map.of("x-goog-api-key", settings.apiKey(TranslationProvider.GEMINI)), body, TranslationProvider.GEMINI, PATIENT);
    }

    private static JsonObject parts(String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject holder = new JsonObject();
        holder.add("parts", parts);
        return holder;
    }

    private String geminiText(String body) throws TranslateException {
        try {
            StringBuilder text = new StringBuilder();
            for (JsonElement element : gson.fromJson(body, JsonObject.class).getAsJsonArray("candidates").get(0).getAsJsonObject()
                    .getAsJsonObject("content").getAsJsonArray("parts")) {
                JsonObject part = element.getAsJsonObject();
                boolean thought = part.has("thought") && part.get("thought").getAsBoolean();
                if (!thought && part.has("text")) text.append(part.get("text").getAsString());
            }
            return text.toString();
        } catch (RuntimeException e) {
            throw new TranslateException(Reason.FAILED, TranslationProvider.GEMINI, "unreadable reply");
        }
    }

    private HttpRequest post(String url, Map<String, String> headers, JsonObject body, TranslationProvider provider, Duration patience) throws TranslateException {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(patience)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)));
            headers.forEach(builder::header);
            return builder.build();
        } catch (IllegalArgumentException e) {
            // A pasted key with a line break or other illegal character. The message would contain it.
            throw new TranslateException(Reason.BAD_KEY, provider, "key has illegal characters");
        }
    }

    private Reply send(HttpRequest request, TranslationProvider provider) throws TranslateException {
        try {
            return wire.send(request);
        } catch (IOException e) {
            throw new TranslateException(Reason.OFFLINE, provider, e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TranslateException(Reason.OFFLINE, provider, "interrupted");
        }
    }

    // ---- Ollama, on the player's own computer --------------------------------------------

    private String ollama(String content, String prompt, ModConfig settings) throws TranslateException {
        JsonObject body = conversation(settings.ollamaModel, prompt, content);
        body.addProperty("stream", false);
        body.addProperty("think", false);
        Reply reply = send(post(settings.ollamaAddress + "/api/chat", Map.of(), body, TranslationProvider.OLLAMA, LOCAL), TranslationProvider.OLLAMA);
        if (reply.status() != 200) throw new TranslateException(Reason.FAILED, TranslationProvider.OLLAMA, "HTTP " + reply.status());
        try {
            return gson.fromJson(reply.body(), JsonObject.class).getAsJsonObject("message").get("content").getAsString();
        } catch (RuntimeException e) {
            throw new TranslateException(Reason.FAILED, TranslationProvider.OLLAMA, "unreadable reply");
        }
    }

    /** The models the player has installed. */
    public List<String> ollamaModels() throws TranslateException {
        try {
            Reply reply = send(HttpRequest.newBuilder(URI.create(config.get().ollamaAddress + "/api/tags")).timeout(QUICK).GET().build(), TranslationProvider.OLLAMA);
            List<String> names = new ArrayList<>();
            for (JsonElement model : gson.fromJson(reply.body(), JsonObject.class).getAsJsonArray("models")) {
                names.add(model.getAsJsonObject().get("name").getAsString());
            }
            return names;
        } catch (RuntimeException e) {
            throw new TranslateException(Reason.FAILED, TranslationProvider.OLLAMA, "unreadable list of models");
        }
    }

    // ---- Google -------------------------------------------------------------------------

    private String google(String content, String language) throws TranslateException {
        String query = URLEncoder.encode(content, StandardCharsets.UTF_8);
        List<String> mirrors = List.of(
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=" + language + "&q=" + query,
                "https://translate.googleapis.com/translate_a/single?client=dict-chrome-ex&sl=auto&dt=t&tl=" + language + "&q=" + query,
                "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=" + language + "&q=" + query);
        TranslateException last = null;
        for (String url : mirrors) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(QUICK)
                    .header("User-Agent", BROWSER).header("Accept", "*/*").GET().build();
            try {
                Reply reply = send(request, TranslationProvider.GOOGLE);
                if (reply.status() == 200) return googleText(gson.fromJson(reply.body(), JsonArray.class));
                last = new TranslateException(reasonFor(reply), TranslationProvider.GOOGLE, "HTTP " + reply.status());
            } catch (TranslateException e) {
                last = e;
            } catch (RuntimeException e) {
                last = new TranslateException(Reason.FAILED, TranslationProvider.GOOGLE, "unreadable reply");
            }
        }
        throw last;
    }

    private static String googleText(JsonArray reply) {
        JsonElement first = reply.get(0);
        if (first.isJsonPrimitive()) return first.getAsString();
        StringBuilder text = new StringBuilder();
        for (JsonElement element : first.getAsJsonArray()) {
            // The short form is ["text", "en"]; the long form is a list of sentences.
            if (element.isJsonPrimitive()) return element.getAsString();
            JsonElement sentence = element.getAsJsonArray().get(0);
            if (!sentence.isJsonNull()) text.append(sentence.getAsString());
        }
        return text.toString();
    }
}
