# NPC & Items Translator

Reads what NPCs, items, signs and books say on an English server, and shows it in your language. Made with Hypixel SkyBlock in mind, but it works on any server and in singleplayer.

It runs only on your side: the server needs nothing. Google Translate works right away, without an account or a key.

![An NPC speaks, and its words appear translated above its head](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/talk.webp)

## What it translates

- **NPC chat.** Click **[Translate]** next to a line, or let the mod do it by itself. Click the language tag to get the original back. Links in the line keep working.
- **Speech bubbles.** What an NPC says also hangs above its head, newest line at the bottom.
- **Items.** Point at an item and press **G**. Colours, numbers and blank lines stay as they are. **V** brings the original back.
- **Signs and floating text.** Look at them and press **H**.
- **Books.** Press **H** in an open book. It translates the first 40 pages.
- **Your own messages.** Type in your language and press **F7**. The English lands in the chat box, and you press Enter yourself. The mod never sends a chat message by itself.

![An item description turns from English into Turkish, Spanish and German](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/items.webp)

![A sign is translated with the H key](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/sign.webp)

## More than translation

- **Reading aloud.** NPCs can speak in your language, each in a tone of its own.
- **The Book.** Press **N** to read today's NPC talks again, search them, or ask what you have to do.
- **Learn words.** Click an English word in a talk to save it. Four words start a small quiz.
- **Names stay names.** Decide how a name is always translated, or keep it in English.
- **Share.** Put your translations in a file for a friend, or drop theirs on the window.

## Settings in ten looks

Press **Z**. The first time you join, you pick how the settings look. Four looks are made for quick everyday use, six are for fun. You can change it at any time.

![The ten looks of the settings](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/looks.webp)

## Translation engines

| Engine | What you need |
|---|---|
| Google Translate | Nothing. This is the default. |
| Gemini, Groq, Mistral | Your own API key |
| OpenRouter | Your own API key. Some models are free. DeepSeek, Qwen, GLM, MiniMax and Kimi are marked with $ and use credit from your OpenRouter account. |
| Ollama | Ollama on your own computer. No key and no internet needed. |

The text you translate is sent to the engine you chose. With Ollama on your own computer it stays there. Reading aloud uses Google's voice, so those lines go to Google.

## Languages

The menus and the translations come in 17 languages: English, Turkish, Chinese (Simplified), Spanish, Hindi, Arabic, French, Russian, Portuguese (Brazil), Indonesian, German, Japanese, Korean, Vietnamese, Italian, Polish and Ukrainian.

## Keys

| Key | What it does |
|---|---|
| Z | Settings |
| N | The Book |
| G, X, C | Translate the item with Google, Gemini or Groq |
| V | Back to the original |
| H | Translate a sign, floating text or an open book |
| F7 | Turn what you typed into English |

All keys can be changed under Options, Controls, Key Binds. Mistral, OpenRouter and Ollama have keys there too, which are not set at first.

## Requirements

- Minecraft 1.21.11, 26.1, 26.2, 26.3 or 26.4. Pick the file for your version.
- Fabric Loader and Fabric API
- Mod Menu is optional
- On Linux, reading aloud needs mpv, ffmpeg or sox

**Minecraft 26.4 closes when you enlarge the window?** In the video settings, set Graphics API to Prefer OpenGL and restart the game. We saw this with an NVIDIA card, also while none of the mod's screens were open.

This mod is not made by or connected with Hypixel or Mojang.

---

### Links

- [Source code and bug reports](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate)
- This page in other languages: [Türkçe](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_tr.md), [Deutsch](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_de.md), [Русский](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_ru.md), [中文](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_zh.md)
- API keys: [Gemini](https://aistudio.google.com/app/apikey), [Groq](https://console.groq.com/keys), [Mistral](https://console.mistral.ai/api-keys/), [OpenRouter](https://openrouter.ai/settings/keys)
- [Ollama](https://ollama.com/download)
