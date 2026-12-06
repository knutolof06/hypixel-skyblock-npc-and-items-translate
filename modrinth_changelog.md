# NPC Translator v1.6.0

For Minecraft 1.21.11, 26.1, 26.2 and 26.3 (Fabric). Pick the jar that matches your game version.

## The switchboard

The settings screen is now an old telephone exchange. Five lines, five translation engines.

- The red cord decides who translates your chat. Pull it out and plug it in somewhere else.
- Yellow cords switch item translation on for each engine, with its key written next to the socket.
- Click a name plate for that engine's card: paste an API key, pick a model, try the line.
- The knife switch turns the whole mod off.
- Works with Tab, arrow keys and Enter too.

Speech bubbles are strips of ticker tape hanging above the NPC, and the welcome screen is a telegram.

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
- A server could replace your Groq key with a clickable chat message (`/npc_setkey`). The command no longer stores keys; it opens the switchboard.

**Voice**
- Lines longer than 200 characters are read out in full.
- Text that was not translated is read in English, not with your language's voice.

**Bubbles**
- On 1.21.11, bubbles no longer slide around while you sprint or draw a bow.

## Dependencies

Fabric API. Mod Menu is optional. YetAnotherConfigLib is no longer needed. Your old settings and API keys are kept.
