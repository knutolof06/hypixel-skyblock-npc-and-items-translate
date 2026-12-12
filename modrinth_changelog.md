# NPC Translator v1.8.2

- **Minecraft 26.4** is supported.
- **Reading aloud:** the voice no longer says the NPC's name before every line. You hear it when a talk starts, when somebody else begins to speak, and after a minute of silence.
- **Linux:** if no sound player is installed, the chat now says what to install instead of staying silent.
- **Chinese AI models:** DeepSeek, Qwen, GLM, MiniMax and Kimi are on the OpenRouter card, with one key for all. They are marked with $ because OpenRouter charges for them. The mod never switches to a paid model by itself, and automatic chat translation sends a paid model at most 20 lines a minute.

# NPC Translator v1.8.1

**Minecraft 26.3:** mouse clicks work again. You could not choose a look, and in the settings a left click went the wrong way. The other game versions did not have this problem.

# NPC Translator v1.8.0

For Minecraft 1.21.11, 26.1, 26.2 and 26.3 (Fabric). Pick the jar that matches your game version.

## The Book

Press N, or click Book in the settings.

- **Talks**: what NPCs told you today. Search it, read it again, listen to it, or ask what you have to do. Player chat is never written down.
- **Words**: click an English word to learn it. Four words start a quiz.
- **Names**: choose how a name is always translated, or keep it in English.
- **Files**: share your translations as a file. Drop a friend's file on the window to use it.

## More to translate

- **Signs and floating text**: look at them and press H.
- **Books**: press H in an open book. It translates up to 40 pages and switches back.
- **Your own messages**: type in your language, press F7 or the button next to the chat box, and the English is in the box. You press Enter yourself.
- **Ollama** is the sixth engine. It runs on your own computer, without a key or a limit.

## Better translations

- Item texts are translated sentence by sentence, not line by line.
- Show the English too, under chat lines, bubbles and item names.
- Each NPC is read aloud in a tone of its own.
- A short note can tell you what an NPC wants once it stops talking.
- NPCs can speak plainly, politely, like the street or like a fairy tale. This needs an engine other than Google.

## Larger settings

The settings now fill most of the window, whatever your GUI scale is.

## Ten looks

The settings screen was redrawn from scratch, ten times. The first time you join, all ten are shown side by side, running live. Click the one you like. You can switch at any time with the Look button in the settings.

Four for every day:

- **Simple**: tabs, full names and an explanation under every setting.
- **Dark list**: everything on one dark page. No tabs.
- **Big buttons**: buttons too big to miss, with item pictures from your own resource pack.
- **Notepad**: a checklist. What you change most is on the first page.

Six for fun:

- **Switchboard**: an old telephone exchange. Plug the red cord into the engine that should translate your chat.
- **Radio**: pull the needle to a station. The ivory keys switch item translation on.
- **Loom**: throw the shuttle under a ball of wool and watch the next row start.
- **Departures**: a split-flap station board. The clock shows your real time.
- **Sea chart**: send the ship to an island. Engines without an API key are still uncharted.
- **Handheld**: four shades of green, and a villager who reads the help out to you. The buttons work.

Speech bubbles follow the look you pick. Every screen also works with Tab, arrow keys and Enter.

## Fixed

**Chat**
- [Translate] could change a different message, or write over an empty line.
- A failed translation now says why instead of doing nothing.
- NPC names are no longer translated by Google.

**Items**
- Mistral and OpenRouter item translation never worked. It does now.
- Blank lines between item stats stay where they are.
- Typing G, X or C in a search box no longer translates the item under the mouse.
- Items with live prices no longer send a new request every time a number changes.
- Changing your language no longer brings back translations in the old one.

**Engines**
- Most AI models in the lists had been shut down by their providers. The lists are up to date.
- If a model is retired or down, the mod moves on to the next one.
- A hanging connection no longer leaves an item on "Translating" forever.

**Security**
- A server could replace your Groq key with a clickable chat message (`/npc_setkey`). The command no longer stores keys; it opens the settings.

**Voice**
- Lines longer than 200 characters are read out in full.
- Text that was not translated is read in English, not with your language's voice.

**Bubbles**
- Some bubbles never showed up, most often on fast computers.
- On 1.21.11, bubbles no longer slide around while you sprint or draw a bow.

## Dependencies

Fabric API. Mod Menu is optional. YetAnotherConfigLib is no longer needed. Your old settings and API keys are kept.
