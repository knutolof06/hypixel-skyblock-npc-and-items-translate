[🇺🇸 English](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README.md) | [🇹🇷 Türkçe](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_tr.md) | [🇷🇺 Русский](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_ru.md) | [🇩🇪 Deutsch](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_de.md) | [🇨🇳 中文](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_zh.md)

---

# 🌍 NPC & Items Translator für Hypixel Skyblock & Mehr

Die Sprachbarriere sollte kein Hindernis mehr sein, um Ihre Lieblings-Minecraft-Server zu genießen. **NPC & Items Translator** ist ein vollständig anpassbarer, intelligenter clientseitiger Fabric-Mod, der NPC-Dialoge, Item-Beschreibungen und GUI-Tooltips nahtlos mit KI-Genauigkeit, schwebenden Sprechblasen und realistischer Sprachausgabe (TTS) in Ihre bevorzugte Sprache übersetzt!

Speziell für anspruchsvolle RPG/MMO-Spielmodi wie **Hypixel SkyBlock** entwickelt, verarbeitet dieser Mod komplexe Farbcodes, dynamische Texte (wie Live-Bazaar-Preise), interaktive Chatnachrichten und die UI-Lokalisierung für 17 Sprachen perfekt.

---

## ✨ Hauptfunktionen

### 🗨️ Natürliche Sprechblasen (Über dem Kopf)
![Ein NPC spricht, und die Übersetzung erscheint über seinem Kopf](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/talk.webp)

Lesen Sie Dialoge genau dort, wo Sie hinsehen! Übersetzte Nachrichten erscheinen direkt über den Köpfen der Charaktere in der 3D-Welt:
- **Gestapelte Dialoge (Comic-/RPG-Stil):** Wenn ein NPC mehrere Sätze hintereinander sagt, verschwinden vorherige Sätze nicht! Ältere Sprechblasen gleiten sanft nach oben in einen vertikalen Stapel, sodass Sie alles in chronologischer Reihenfolge lesen können.
- **Dynamische Lesedauer:** Die Anzeigedauer berechnet sich dynamisch anhand der Textlänge (`4s + 65ms pro Zeichen`). Nach Abschluss der Übersetzung wird zusätzliche Lesezeit gewährt, damit kein Text vorzeitig verschwindet.
- **Sprechblasen passend zum Design:** Schlichte dunkle Kästen, Zeilen wie Namensschilder, Comicblasen, Haftnotizen, Lochstreifen am Draht, beleuchtetes Radioglas, gewebter Streifen mit Fransen, Bahnhofsklappen, gerolltes Pergament oder eine Dialogbox wie in alten Spielen. Sie richten sich nach dem Design, das du für die Einstellungen gewählt hast.
- **Vollständige Konfiguration:** Ein-/Ausschaltbar, Basisdauer (3s - 15s), Nur-NPC-Filter und maximale Sichtweite (6m - 32m) im Einstellungsmenü anpassbar.

### 💬 Interaktive Chat-Übersetzung
Haben Sie es satt, Texte in Ihren Browser zu kopieren? Eine saubere Schaltfläche **[Translate]** (Übersetzen) erscheint automatisch neben Chatnachrichten.  
Klicken Sie darauf, um Dialoge sofort in Ihre Sprache zu übersetzen!

- **Anpassbare Schaltflächenposition:** Platzieren Sie die Schaltfläche am **Anfang** (Standard) oder **Ende** der Chat-Nachricht oder blenden Sie sie ganz aus.
- **Automatische Übersetzung:** Übersetzt alle eingehenden Chatnachrichten automatisch ohne Klick.
- **Nur NPCs übersetzen:** Übersetzt nur NPC-Dialoge, während der normale Spielerchat unberührt bleibt.
- **Sicher & Reversibel:** Klicken Sie jederzeit auf das Sprach-Tag (`[DE]`, `[TR]` usw.), um den Originaltext wiederherzustellen. Alle interaktiven Klick-Ereignisse (*"Klicken, um Auktionshaus zu öffnen"* usw.) bleiben vollständig erhalten!

### 🗣️ Integrierte Sprachausgabe (TTS - Text-to-Speech)
Hören Sie NPC-Dialoge laut in Ihrer Sprache!
- **Natürliche Sprachausgabe:** Liest übersetzte NPC-Nachrichten mithilfe der hochwertigen Google TTS-Engine automatisch vor.
- **Vollständige Anpassung:** Passen Sie **Sprechgeschwindigkeit** (0.25x - 2.00x) und **Tonhöhe / Stimmlage** (0.60x - 1.40x) direkt im Menü an.
- **Plattformübergreifend & Sicher (Kein PowerShell):**
  - **Windows:** Nativer Windows-Multimedia-Aufruf (`winmm.dll`). Kein PowerShell, keine externen Skripte und keine Antivirus-Fehlalarme.
  - **macOS (MacBook / iMac):** Nativer Apple CoreAudio (`/usr/bin/afplay`) Player mit Echtzeit-Geschwindigkeitssteuerung (`-r`). Funktioniert ohne zusätzliche Installationen.
  - **Linux:** Automatische native Audioweiterleitung (`ffplay`, `mpv`, `play`).
- **Intelligente Warteschlange:** Schnelle Dialogfolgen werden flüssig, nacheinander und ohne Überlappungen vorgelesen.

### 📦 Item-Tooltip-Übersetzung per Tastendruck
![Eine Gegenstandsbeschreibung wird aus dem Englischen ins Türkische, Spanische und Deutsche übersetzt](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/items.webp)

Fahren Sie mit der Maus über ein beliebiges Item und drücken Sie benutzerdefinierte Tasten, um die Item-Beschreibung mit Ihrer bevorzugten Übersetzungs-Engine zu übersetzen:
- **`G`** — Übersetzen via **Google Translate** (Kostenlos, Sofort)
- **`X`** — Übersetzen via **Gemini AI** (Intelligent, Hohe Qualität)
- **`C`** — Übersetzen via **Groq AI** (Ultraschnelles LLM)
- **`[Belegbar]`** — Übersetzen via **Mistral API** *(In Steuerung belegbar)*
- **`[Belegbar]`** — Übersetzen via **OpenRouter API** *(In Steuerung belegbar)*
- **`[Belegbar]`** — Übersetzen via **Ollama** *(In Steuerung belegbar)*
- **`V`** — Übersetzung auf Original zurücksetzen

*Hinweis: Wenn Sie dieselbe Übersetzungstaste zweimal drücken, wird die Übersetzung zurückgesetzt.*

### 📖 Das Buch
Drück **`N`** oder klick in den Einstellungen auf **Buch**:
- **Gespräche:** alles, was NPCs dir heute gesagt haben. Durchsuchen, noch mal lesen, anhören oder fragen, was zu tun ist. Was Spieler schreiben, wird nie gespeichert.
- **Wörter:** Klick in einem Gespräch auf ein englisches Wort, dann steht es in deiner Wortliste. Ab vier Wörtern gibt es ein kleines Quiz.
- **Namen:** Leg fest, wie ein Name immer übersetzt wird oder dass er englisch bleibt. Ein Klick behält die üblichen SkyBlock-Namen.
- **Dateien:** Pack deine Übersetzungen für einen Freund in eine Datei oder zieh seine auf das Fenster.
- **Optionen:** auch das Englische zeigen, auf mehrere Zeilen verteilte Sätze verbinden, eigene Stimme je NPC, kurze Aufgabennotiz und wie NPCs sprechen: schlicht, höflich, Straße oder Märchen.

### 🪧 Schilder, Bücher und schwebender Text
![Ein Schild wird mit der Taste H übersetzt](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/sign.webp)

Schau auf ein Schild oder schwebenden Text und drück **`H`**. Die Übersetzung erscheint genau dort. In einem offenen Buch übersetzt `H` die ersten 40 Seiten und wechselt zurück zum Original.

### ✍️ Auf Englisch antworten
Schreib in deiner Sprache und drück **`F7`** oder den Knopf neben dem Chatfeld. Das Englische steht dann im Feld. Lies es und drück Enter; der Mod schickt nie selbst etwas ab. `/pc`, `/msg Name` und ähnliche Befehle bleiben, wie sie sind.

### 🎨 Makellose Farberhaltung
Im Gegensatz zu einfachen Übersetzern, die Minecraft-Formatierungen beschädigen, extrahiert dieser Mod `§`-Farbcodes, übersetzt den reinen Text und stellt die Originalfarben wieder her.  
Ihre **Epischen (Epic)** Items bleiben lila, Ihre **Legendären (Legendary)** Items bleiben orange!

### 🛡️ Intelligente Fehlerbehandlung & Automatischer Modell-Wechsel
- Wenn ein API-Schlüssel fehlt oder ungültig ist, wird eine klare Warnung direkt im Item-Tooltip oder im Chat angezeigt.
- **Automatischer Fallback bei Limit-Überschreitung:** Wenn ein Modell auf Ratenbegrenzungen (429) stößt, ausfällt oder abgeschaltet wurde, schlägt die Übersetzung nicht fehl; der Mod wechselt im Hintergrund automatisch zum **nächsten verfügbaren Modell** desselben Anbieters!

---

## 🌐 17 Unterstützte Sprachen (UI & Übersetzung)

Der Mod bietet vollständige Lokalisierung der Benutzeroberfläche und Übersetzungsunterstützung für **17 Hauptsprachen**:

| Sprache | Code | Name in Landessprache |
| :--- | :--- | :--- |
| 🇬🇧 Englisch | `en_us` | English |
| 🇹🇷 Türkisch | `tr_tr` | Türkçe |
| 🇨🇳 Chinesisch (Vereinfacht) | `zh_cn` | 简体中文 |
| 🇪🇸 Spanisch | `es_es` | Español |
| 🇮🇳 Hindi | `hi_in` | हिन्दी |
| 🇸🇦 Arabisch | `ar_sa` | العربية |
| 🇫🇷 Französisch | `fr_fr` | Français |
| 🇷🇺 Russisch | `ru_ru` | Русский |
| 🇧🇷 Portugiesisch (Brasilien) | `pt_br` | Português (Brasil) |
| 🇮🇩 Indonesisch | `id_id` | Bahasa Indonesia |
| 🇩🇪 Deutsch | `de_de` | Deutsch |
| 🇯🇵 Japanisch | `ja_jp` | 日本語 |
| 🇰🇷 Koreanisch | `ko_kr` | 한국어 |
| 🇻🇳 Vietnamesisch | `vi_vn` | Tiếng Việt |
| 🇮🇹 Italienisch | `it_it` | Italiano |
| 🇵🇱 Polnisch | `pl_pl` | Polski |
| 🇺🇦 Ukrainisch | `uk_ua` | Українська |

---

## ⚙️ Übersetzungs-Engines

Wählen Sie Ihre bevorzugte Engine im Konfigurationsmenü (`/translate`, ModMenu oder Taste **Z**).

| Engine | Beschreibung |
|---|---|
| 🤖 **Gemini AI** | Googles neueste Gemini-Modelle (Gemini 3.5 Flash-Lite, 3.8 Flash usw.). Kostenloser API-Schlüssel auf [Google AI Studio](https://aistudio.google.com). |
| ⚡ **Groq AI** | Extrem schnelle LLMs (GPT OSS 120B, Qwen3.8) für optimales Minecraft-Kontextverständnis. Kostenloser API-Schlüssel auf [console.groq.com](https://console.groq.com). |
| 🌪️ **Mistral AI** | Leistungsstarke Modelle von Mistral (Mistral Small, Mistral Large usw.). Kostenloser API-Schlüssel auf [console.mistral.ai](https://console.mistral.ai). |
| 🌍 **OpenRouter AI** | Kostenlose Modelle (Gemma, Nemotron und die automatische Auswahl von OpenRouter) über eine einzige API. Dazu DeepSeek, Qwen, GLM, MiniMax und Kimi, die Guthaben auf deinem OpenRouter-Konto brauchen. Schlüssel erhältlich auf [openrouter.ai](https://openrouter.ai). |
| 🌐 **Google Translate** | Kein API-Schlüssel erforderlich! Unbegrenzt, schnell und völlig kostenlos. |
| 🏠 **Ollama** | Läuft auf deinem eigenen Computer: kein Schlüssel, kein Limit, kein Internet. [Ollama](https://ollama.com) installieren, ein Modell laden und auf der Ollama-Karte auswählen. |

---

## 🔧 Konfiguration & Befehle

![Die zehn Designs der Einstellungen](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/looks.webp)

- **Zehn Designs:** Beim ersten Betreten zeigt der Mod zehn lebendige Einstellungsmenüs und du wählst eines aus. Vier sind für den schnellen Alltag: Schlicht (Reiter und Erklärungen), Dunkle Liste (alles auf einer Seite), Große Knöpfe und Notizblock (zum Abhaken). Sechs sind zum Spaß: Telefonvermittlung, Radio, Webstuhl, Abfahrtstafel, Seekarte und Handheld. Im Menü kannst du das Design jederzeit wechseln.
- **Menü im Spiel:** Befehl `/translate`, Taste **`Z`** oder `ESC → Mods → NPC & Items Translator`
- **Dynamische Sprache:** Automatisch in Ihre Minecraft-Sprache übersetzen oder eine feste Zielsprache wählen.
- **Tastenbelegungen:** `Optionen → Steuerung → Tastenbelegung → NPC & Items Translator`
- **Wörterbuch zurücksetzen:** `/translate DeleteDict` oder über die Einstellungen.

---

## 📦 Kompatibilität & Voraussetzungen

- **Mod-Loader:** Fabric
- **Unterstützte Minecraft-Versionen:** `1.21.11`, `26.1`, `26.2`, `26.3`, `26.4`
- **Benötigte Mods:** 
  - [Fabric API](https://modrinth.com/mod/fabric-api)
  - [ModMenu](https://modrinth.com/mod/modmenu) (optional)
- **Seite:** AUSSCHLIESSLICH clientseitig — 100% sicher auf Multiplayer-Servern wie Hypixel!

---

## 📄 Lizenz

MIT-Lizenz
