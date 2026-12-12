package com.npctranslator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.npctranslator.text.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static ModConfig INSTANCE = new ModConfig();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("npc_translator.json");
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            ModConfig loaded = fromJson(Files.readString(file));
            if (loaded != null) INSTANCE = loaded;
        } catch (Exception e) {
            // Keep the unreadable file: it may hold API keys the player still needs.
            SafeFiles.setAside(file);
            INSTANCE = new ModConfig();
        }
    }

    public static ModConfig fromJson(String json) {
        ModConfig loaded = GSON.fromJson(json, ModConfig.class);
        if (loaded != null) loaded.validate();
        return loaded;
    }

    public void validate() {
        if (chatTranslationProvider == null) chatTranslationProvider = TranslationProvider.GOOGLE;
        if (mistralModel == null) mistralModel = MistralModel.MISTRAL_SMALL_LATEST;
        if (openRouterModel == null) openRouterModel = OpenRouterModel.OPENROUTER_FREE;
        if (groqModel == null) groqModel = GroqModel.GPT_OSS_120B;
        if (geminiModel == null) geminiModel = GeminiModel.GEMINI_3_5_FLASH_LITE;
        if (targetLanguage == null) targetLanguage = TranslationLanguage.TURKISH;
        if (ttsMode == null) ttsMode = TtsMode.NPC_ONLY;
        if (ttsSpeed <= 0.1f) ttsSpeed = 1.0f;
        if (ttsPitch <= 0.1f) ttsPitch = 1.0f;
        if (buttonPosition == null) buttonPosition = ButtonPosition.START;
        if (dialect == null) dialect = Dialect.PLAIN;
        if (ollamaModel == null) ollamaModel = "";
        if (ollamaAddress == null || !ollamaAddress.matches("https?://[^/].*")) ollamaAddress = OLLAMA_HERE;
        ollamaAddress = ollamaAddress.replaceFirst("/+$", "");
        if (chatBubbleDuration <= 0) chatBubbleDuration = 6;
        if (chatBubbleMaxDistance <= 0) chatBubbleMaxDistance = 16;
        chatBubbleDuration = Math.clamp(chatBubbleDuration, 3, 15);
        chatBubbleMaxDistance = Math.clamp(chatBubbleMaxDistance, 6, 32);
        ttsSpeed = Math.clamp(ttsSpeed, 0.25f, 2.0f);
        ttsPitch = Math.clamp(ttsPitch, 0.6f, 1.4f);
    }

    public static void save() {
        INSTANCE.validate();
        SafeFiles.write(file(), GSON.toJson(INSTANCE));
    }

    public String apiKey(TranslationProvider provider) {
        String key = switch (provider) {
            case GOOGLE, OLLAMA -> "";
            case GEMINI -> geminiApiKey;
            case GROQ -> groqApiKey;
            case MISTRAL -> mistralApiKey;
            case OPENROUTER -> openRouterApiKey;
        };
        return key == null ? "" : key.trim();
    }

    public void setApiKey(TranslationProvider provider, String key) {
        switch (provider) {
            case GOOGLE, OLLAMA -> { }
            case GEMINI -> geminiApiKey = key;
            case GROQ -> groqApiKey = key;
            case MISTRAL -> mistralApiKey = key;
            case OPENROUTER -> openRouterApiKey = key;
        }
    }

    public boolean isReady(TranslationProvider provider) {
        return switch (provider) {
            case GOOGLE -> true;
            case OLLAMA -> !ollamaModel.isEmpty();
            default -> !apiKey(provider).isEmpty();
        };
    }

    public boolean itemEnabled(TranslationProvider provider) {
        return switch (provider) {
            case GOOGLE -> enableGoogleItem;
            case GEMINI -> enableGeminiItem;
            case GROQ -> enableGroqItem;
            case MISTRAL -> enableMistralItem;
            case OPENROUTER -> enableOpenRouterItem;
            case OLLAMA -> enableOllamaItem;
        };
    }

    public void setItemEnabled(TranslationProvider provider, boolean value) {
        switch (provider) {
            case GOOGLE -> enableGoogleItem = value;
            case GEMINI -> enableGeminiItem = value;
            case GROQ -> enableGroqItem = value;
            case MISTRAL -> enableMistralItem = value;
            case OPENROUTER -> enableOpenRouterItem = value;
            case OLLAMA -> enableOllamaItem = value;
        }
    }

    /** Models of a provider in fallback order. Google has none, and Ollama has what the player installed. */
    public static Model[] models(TranslationProvider provider) {
        return switch (provider) {
            case GOOGLE, OLLAMA -> new Model[0];
            case GEMINI -> GeminiModel.values();
            case GROQ -> GroqModel.values();
            case MISTRAL -> MistralModel.values();
            case OPENROUTER -> OpenRouterModel.values();
        };
    }

    public Model model(TranslationProvider provider) {
        return switch (provider) {
            case GOOGLE, OLLAMA -> null;
            case GEMINI -> geminiModel;
            case GROQ -> groqModel;
            case MISTRAL -> mistralModel;
            case OPENROUTER -> openRouterModel;
        };
    }

    /** Whether every request to this engine costs the player money. */
    public boolean isPaid(TranslationProvider provider) {
        Model model = model(provider);
        return model != null && model.paid();
    }

    public void setModel(Model model) {
        if (model instanceof GeminiModel m) geminiModel = m;
        else if (model instanceof GroqModel m) groqModel = m;
        else if (model instanceof MistralModel m) mistralModel = m;
        else if (model instanceof OpenRouterModel m) openRouterModel = m;
    }

    public interface Model {
        String id();
        String label();

        /** Costs the player money with every request. */
        default boolean paid() {
            return false;
        }
    }

    public boolean hasSeenWelcomeScreen = false;
    /** Null until the player has picked one. */
    public Design design = null;

    public enum Design {
        PLAIN,
        LIST,
        TILES,
        NOTEPAD,
        SWITCHBOARD,
        RADIO,
        LOOM,
        STATION,
        CHART,
        HANDHELD
    }

    public boolean enabled = true;
    public TranslationProvider chatTranslationProvider = TranslationProvider.GOOGLE;
    public boolean enableGoogleItem = true;
    public boolean enableGeminiItem = true;
    public boolean enableGroqItem = true;
    public boolean enableMistralItem = true;
    public boolean enableOpenRouterItem = true;
    public boolean enableOllamaItem = true;
    public boolean autoFallbackOnLimit = true;
    public String groqApiKey = "";
    public String geminiApiKey = "";
    
    public String mistralApiKey = "";
    public MistralModel mistralModel = MistralModel.MISTRAL_SMALL_LATEST;
    
    public String openRouterApiKey = "";
    public OpenRouterModel openRouterModel = OpenRouterModel.OPENROUTER_FREE;
    public GroqModel groqModel = GroqModel.GPT_OSS_120B;
    public GeminiModel geminiModel = GeminiModel.GEMINI_3_5_FLASH_LITE;
    private static final String OLLAMA_HERE = "http://127.0.0.1:11434";
    /** Only in the file: for an Ollama on another computer at home. */
    public String ollamaAddress = OLLAMA_HERE;
    public String ollamaModel = "";
    public boolean useGameLanguage = true;
    public TranslationLanguage targetLanguage = TranslationLanguage.TURKISH;
    public boolean autoTranslateChat = false;
    public boolean onlyTranslateNpcChat = true;
    public boolean showTranslateButton = true;
    public ButtonPosition buttonPosition = ButtonPosition.START;
    public boolean autoTranslateItems = false;

    public enum ButtonPosition {
        START,
        END
    }

    // The book
    public boolean joinSentences = true;
    public boolean showOriginal = false;
    public boolean npcVoices = true;
    public boolean questNotes = false;
    public boolean replyButton = true;
    public Dialect dialect = Dialect.PLAIN;

    /** How NPCs talk. Only engines that can follow an instruction know the difference. */
    public enum Dialect {
        PLAIN(""),
        FORMAL(" Let the speaker talk very formally and politely, like an official."),
        STREET(" Let the speaker talk in casual street slang, without swearing."),
        TALE(" Let the speaker talk like the narrator of an old fairy tale.");

        public final String wish;

        Dialect(String wish) {
            this.wish = wish;
        }
    }

    public boolean enableTts = false;
    public TtsMode ttsMode = TtsMode.NPC_ONLY;
    public float ttsSpeed = 1.0f;
    public float ttsPitch = 1.0f;

    // Chat bubbles
    public boolean enableChatBubbles = true;
    public int chatBubbleDuration = 6;
    public boolean chatBubbleNpcOnly = true;
    public int chatBubbleMaxDistance = 16;

    public enum TtsMode {
        NPC_ONLY,
        ALL_CHAT,
        TRANSLATED_ONLY
    }

    public enum TranslationProvider {
        GOOGLE("Google Translate", "Google"),
        GEMINI("Gemini AI", "Gemini"),
        GROQ("Groq AI", "Groq"),
        MISTRAL("Mistral AI", "Mistral"),
        OPENROUTER("OpenRouter AI", "OpenRouter"),
        /** Runs on the player's own computer. */
        OLLAMA("Ollama", "Ollama");

        public final String displayName;
        public final String shortName;

        TranslationProvider(String displayName, String shortName) {
            this.displayName = displayName;
            this.shortName = shortName;
        }
    }

    // Checked against the providers' own lists on 2026-12-07. A saved model that is no
    // longer here loads as null and falls back to the default in validate().

    public enum GroqModel implements Model {
        GPT_OSS_120B("openai/gpt-oss-120b", "GPT OSS 120B"),
        GPT_OSS_20B("openai/gpt-oss-20b", "GPT OSS 20B"),
        QWEN3_8_27B("qwen/qwen3.8-27b", "Qwen3.8 27B");

        public final String modelId;
        public final String displayName;

        GroqModel(String modelId, String displayName) {
            this.modelId = modelId;
            this.displayName = displayName;
        }

        @Override
        public String id() {
            return modelId;
        }

        @Override
        public String label() {
            return displayName;
        }
    }

    public enum GeminiModel implements Model {
        GEMINI_3_5_FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite"),
        GEMINI_3_8_FLASH("gemini-3.8-flash", "Gemini 3.8 Flash"),
        GEMINI_3_6_FLASH("gemini-3.6-flash", "Gemini 3.6 Flash"),
        GEMINI_3_1_FLASH_LITE("gemini-3.1-flash-lite", "Gemini 3.1 Flash-Lite"),
        GEMINI_FLASH_LATEST("gemini-flash-latest", "Gemini Flash (latest)");

        public final String modelId;
        public final String displayName;

        GeminiModel(String modelId, String displayName) {
            this.modelId = modelId;
            this.displayName = displayName;
        }

        @Override
        public String id() {
            return modelId;
        }

        @Override
        public String label() {
            return displayName;
        }
    }

    public enum MistralModel implements Model {
        MISTRAL_SMALL_LATEST("mistral-small-latest", "Mistral Small"),
        MINISTRAL_14B_LATEST("ministral-14b-latest", "Ministral 14B"),
        MINISTRAL_3B_LATEST("ministral-3b-latest", "Ministral 3B"),
        MISTRAL_MEDIUM_LATEST("mistral-medium-latest", "Mistral Medium"),
        MISTRAL_LARGE_2512("mistral-large-2512", "Mistral Large 3");

        public final String modelId;
        public final String displayName;

        MistralModel(String modelId, String displayName) {
            this.modelId = modelId;
            this.displayName = displayName;
        }

        @Override
        public String id() {
            return modelId;
        }

        @Override
        public String label() {
            return displayName;
        }
    }

    public enum OpenRouterModel implements Model {
        OPENROUTER_FREE("openrouter/free", "Auto (free)"),
        GEMMA_4_31B("google/gemma-4-31b-it:free", "Gemma 4 31B"),
        GEMMA_4_26B("google/gemma-4-26b-a4b-it:free", "Gemma 4 26B"),
        NEMOTRON_3_ULTRA("nvidia/nemotron-3-ultra-550b-a55b:free", "Nemotron 3 Ultra"),
        NEMOTRON_3_5_LIGHTNING("nvidia/nemotron-3.5-lightning:free", "Nemotron 3.5"),
        // From China, checked on 2026-12-12. OpenRouter has none of them for free.
        DEEPSEEK_V4_1_FLASH("deepseek/deepseek-v4.1-flash", "DeepSeek V4.1 $", "none"),
        QWEN4_35B("qwen/qwen4-35b-a3b", "Qwen4 35B $", "none"),
        GLM_5_3_FLASH("z-ai/glm-5.3-flash", "GLM 5.3 Flash $", "low"),
        MINIMAX_M3_1_FLASH("minimax/minimax-m3.1-flash", "MiniMax M3.1 $", "low"),
        KIMI_K3_1_PRO("moonshotai/kimi-k3.1-pro", "Kimi K3.1 Pro $", "none");

        public final String modelId;
        public final String displayName;
        /** The least thinking a paid model allows. A translation needs none, and it costs time and money. Null for free ones. */
        public final String thinking;

        OpenRouterModel(String modelId, String displayName) {
            this(modelId, displayName, null);
        }

        OpenRouterModel(String modelId, String displayName, String thinking) {
            this.modelId = modelId;
            this.displayName = displayName;
            this.thinking = thinking;
        }

        @Override
        public boolean paid() {
            return thinking != null;
        }

        @Override
        public String id() {
            return modelId;
        }

        @Override
        public String label() {
            return displayName;
        }
    }

    public enum TranslationLanguage {
        TURKISH("tr", "Turkish (Türkçe)"),
        ENGLISH("en", "English"),
        CHINESE("zh-CN", "Chinese (中文)"),
        SPANISH("es", "Spanish (Español)"),
        HINDI("hi", "Hindi (हिन्दी)"),
        ARABIC("ar", "Arabic (العربية)"),
        FRENCH("fr", "French (Français)"),
        RUSSIAN("ru", "Russian (Русский)"),
        PORTUGUESE("pt", "Portuguese (Português)"),
        INDONESIAN("id", "Indonesian (Bahasa Indonesia)"),
        GERMAN("de", "German (Deutsch)"),
        JAPANESE("ja", "Japanese (日本語)"),
        KOREAN("ko", "Korean (한국어)"),
        VIETNAMESE("vi", "Vietnamese (Tiếng Việt)"),
        ITALIAN("it", "Italian (Italiano)"),
        POLISH("pl", "Polish (Polski)"),
        UKRAINIAN("uk", "Ukrainian (Українська)");

        public final String code;
        public final String englishName;

        TranslationLanguage(String code, String englishName) {
            this.code = code;
            this.englishName = englishName;
        }

        @Override
        public String toString() {
            return englishName;
        }
    }
}
