# NPC Translator v1.7.0

For Minecraft 1.21.11, 26.1, 26.2 and 26.3 (Fabric). Pick the jar that matches your game version.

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
- On 1.21.11, bubbles no longer slide around while you sprint or draw a bow.

## Dependencies

Fabric API. Mod Menu is optional. YetAnotherConfigLib is no longer needed. Your old settings and API keys are kept.
