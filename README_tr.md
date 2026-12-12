[🇺🇸 English](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README.md) | [🇹🇷 Türkçe](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_tr.md) | [🇷🇺 Русский](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_ru.md) | [🇩🇪 Deutsch](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_de.md) | [🇨🇳 中文](https://github.com/knutolof06/hypixel-skyblock-npc-and-items-translate/blob/main/README_zh.md)

---

# 🌍 Hypixel Skyblock ve Daha Fazlası İçin NPC & Eşya Çevirici

Favori sunucularınızda oynarken dil engeli artık bir sorun olmamalı. **NPC & Eşya Çevirici (NPC & Items Translator)**; NPC sohbet mesajlarını, eşya açıklamalarını ve GUI ipuçlarını anında kendi dilinize çeviren, akıllı yapay zeka desteği, kafa üstü konuşma balonları ve sesli okuma (TTS) özelliklerine sahip, tamamen özelleştirilebilir bir istemci tabanlı (client-side) Fabric modudur!

Özellikle **Hypixel SkyBlock** gibi yoğun RPG/MMO oyun modları için tasarlanmış olup, karmaşık renk kodlarını, dinamik verileri (Bazaar fiyatları vb.), etkileşimli sohbet mesajlarını ve 17 farklı dil arayüzünü mükemmel şekilde işler.

---

## ✨ Temel Özellikler

### 🗨️ Doğal Sohbet Balonları (Kafa Üstü Diyaloglar)
![Bir NPC konuşuyor, sözlerinin çevirisi başının üstünde beliriyor](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/talk.webp)

NPC diyaloglarını okumak için sohbet kutusuna bakmanıza gerek yok! Çevrilen mesajlar doğrudan oyun dünyasında karakterlerin başının üzerinde belirir:
- **Üst Üste Biriken Balonlar (Çizgi Roman / RPG Stili):** NPC arka arkaya birkaç cümle kurduğunda önceki cümleler kaybolmaz! Eski balonlar zarifçe yukarı doğru kayarak sıralı bir yığın oluşturur, böylece tüm diyaloğu kronolojik sırada rahatça okuyabilirsiniz.
- **Dinamik Okuma Süresi:** Balonun ekranda kalma süresi metnin uzunluğuna göre dinamik olarak hesaplanır (`4s + her harf için 65ms`). Çeviri tamamlandığında balona otomatik ek okuma süresi tanınır; böylece cümleyi bitiremeden balon asla yok olmaz.
- **Arayüzüne Uyan Balonlar:** Düz koyu kutu, isim etiketi gibi satırlar, çizgi roman balonu, yapışkan not, tele asılı telgraf şeridi, ışıklı radyo camı, saçaklı dokuma, istasyon yaprakları, rulo parşömen ya da eski oyunlardaki diyalog kutusu. Balonlar, ayarlar için seçtiğin tasarıma uyar.
- **Gelişmiş Ayarlar:** Menüden açıp kapatabilir, temel gösterim süresini (3s - 15s), sadece NPC'ler filtresini ve maksimum görünürlük mesafesini (6m - 32m) kolayca ayarlayabilirsiniz.

### 💬 Etkileşimli Sohbet Çevirisi
Sürekli tarayıcıya metin kopyalamaktan sıkıldınız mı? Sohbet mesajlarının yanında küçük bir **[Çevir]** butonu otomatik olarak belirecektir.  
Mesajı anında çevirmek için butona tıklamanız yeterli!

- **Özelleştirilebilir Buton Konumu:** `[Çevir]` butonunu mesajın **Başında** (varsayılan) veya **Sonunda** gösterebilir ya da tamamen gizleyebilirsiniz.
- **Otomatik Çeviri Seçeneği:** Sohbet mesajlarını tıklama gerektirmeden otomatik olarak çevirir.
- **Sadece NPC'leri Çevir:** Sadece NPC diyaloglarını otomatik çevirir, normal oyuncu sohbetini bozmaz.
- **Tamamen Geri Döndürülebilir & Güvenli:** Metni orijinal haline döndürmek için **[TR]** veya **[Çevrildi]** etiketine tıklamanız yeterlidir. Orijinal etkileşimli tıklama özellikleri (*"Auction House açmak için tıklayın"* vb.) tamamen korunur!

### 🗣️ Entegre Sesli Okuma (TTS - Metin Okuma)
NPC diyaloglarını ve sohbeti kendi dilinizde sesli olarak dinleyin!
- **Doğal Ses Çıkışı:** Çevrilen NPC mesajlarını yüksek kaliteli Google TTS motoru ile otomatik olarak seslendirir.
- **Detaylı Ayarlar:** **Konuşma Hızı** (0.25x - 2.00x) ve **Ses Tonu / Kalınlık** (0.60x - 1.40x) ayarlarını menüden anlık olarak ayarlayabilirsiniz.
- **Çoklu Platform & Güvenli (Sıfır PowerShell):**
  - **Windows:** Doğrudan Windows Multimedia (`winmm.dll`) C API çağrısı. PowerShell, komut istemi veya harici betik kesinlikle çalıştırılmaz; antivirüs uyarısı vermez.
  - **macOS (MacBook / iMac):** Apple'ın yerleşik CoreAudio (`/usr/bin/afplay`) oynatıcısı ile tam uyumlu; harici hiçbir kurulum gerektirmez ve hız ayarını (`-r`) anlık uygular.
  - **Linux:** Yaygın sistem ses akışları (`ffplay`, `mpv`, `play`) ile otomatik entegrasyon.
- **Akıllı Kuyruk Sistemi:** Hızlı akan diyaloglar birbiri üzerine binmeden sırayla ve pürüzsüzce seslendirilir.

### 📦 İsteğe Bağlı Eşya Açıklaması Çevirisi
![Bir eşya açıklaması İngilizceden Türkçeye, İspanyolcaya ve Almancaya çevriliyor](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/items.webp)

Herhangi bir eşyanın üzerine gelin ve onu tercih ettiğiniz motorla çevirmek için kısayol tuşuna basın:
- **`G`** — **Google Translate** ile Çevir (Ücretsiz, Anında)
- **`X`** — **Gemini API** ile Çevir (Akıllı, Yüksek Kalite)
- **`C`** — **Groq API** ile Çevir (Aşırı Hızlı Yapay Zeka)
- **`[Tuş Atanabilir]`** — **Mistral API** ile Çevir *(Ayarlar > Kontroller kısmından atanabilir)*
- **`[Tuş Atanabilir]`** — **OpenRouter API** ile Çevir *(Ayarlar > Kontroller kısmından atanabilir)*
- **`[Tuş Atanabilir]`** — **Ollama** ile Çevir *(Ayarlar > Kontroller kısmından atanabilir)*
- **`V`** — Çeviriyi geri al (Orijinale dön)

*Not: Çeviri yaptığınız tuşa tekrar basmak, çeviriyi kapatır ve orijinaline döndürür.*

### 📖 Defter
**`N`** tuşuna bas ya da ayarlarda **Defter**'e tıkla:
- **Konuşmalar:** NPC'lerin bugün sana söylediği her şey. Ara, yeniden oku, dinle ya da ne yapman gerektiğini sor. Oyuncuların yazdıkları hiçbir zaman kaydedilmez.
- **Kelimeler:** Konuşmadaki İngilizce kelimeye tıkla, kelime listene girsin. Dört kelime olunca küçük bir sınav başlar.
- **İsimler:** Bir ismin hep nasıl çevrileceğini ya da İngilizce kalacağını seç. Yaygın SkyBlock isimleri tek tıkla korunur.
- **Dosyalar:** Çevirilerini arkadaşın için dosyaya yaz ya da onunkini pencereye sürükle.
- **Ayarlar:** İngilizcesini de göster, eşyalarda satırlara bölünen cümleleri birleştir, her NPC'ye ayrı ses, NPC susunca kısa görev notu ve NPC'lerin konuşma tarzı: düz, kibar, sokak ağzı, masal.

### 🪧 Tabela, Kitap ve Havadaki Yazılar
![Bir tabela H tuşuyla çevriliyor](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/sign.webp)

Tabelaya ya da havada duran yazıya bak, **`H`** tuşuna bas. Çevirisi tam orada belirir. Açık bir kitapta `H` ilk 40 sayfayı çevirir, tekrar basınca orijinaline döner.

### ✍️ İngilizce Cevap Ver
Kendi dilinde yaz, **`F7`** tuşuna ya da sohbet kutusunun yanındaki butona bas. İngilizcesi kutuya gelir. Okuyup Enter'a sen basarsın; mod kendisi hiçbir şey göndermez. `/pc`, `/msg isim` gibi komutlar olduğu gibi kalır.

### 🎨 Kusursuz Renk Kodu Koruması
Minecraft formatlarını bozan basit çevirmenlerin aksine, bu mod `§` renk kodlarını çıkarır, ham anlamı çevirir ve orijinal renkleri harika bir şekilde metne geri yerleştirir.  
**Destansı (Epic)** eşyalarınız mor, **Efsanevi (Legendary)** eşyalarınız turuncu kalmaya devam eder!

### 🛡️ Akıllı Hata Yakalama & Limitte Otomatik Model Değişimi
- API anahtarı girilmediğinde veya hatalı olduğunda doğrudan eşya açıklamasında net bir uyarı görünür.
- **Limitte Otomatik Geçiş:** Eğer bir model kota aşımına (429) takılırsa, çökerse ya da kapatılmışsa, mod çeviriyi yarıda bırakmaz; arka planda aynı sağlayıcının **bir sonraki uygun modeline** otomatik geçer!

---

## 🌐 17 Dil Desteği (Arayüz & Çeviri)

Mod, hem arayüz hem de hedef çeviri dili olarak **17 farklı dili** tam olarak destekler:

| Dil | Kod | Orijinal İsim |
| :--- | :--- | :--- |
| 🇬🇧 İngilizce | `en_us` | English |
| 🇹🇷 Türkçe | `tr_tr` | Türkçe |
| 🇨🇳 Çince (Basitleştirilmiş) | `zh_cn` | 简体中文 |
| 🇪🇸 İspanyolca | `es_es` | Español |
| 🇮🇳 Hintçe | `hi_in` | हिन्दी |
| 🇸🇦 Arapça | `ar_sa` | العربية |
| 🇫🇷 Fransızca | `fr_fr` | Français |
| 🇷🇺 Rusça | `ru_ru` | Русский |
| 🇧🇷 Portekizce (Brezilya) | `pt_br` | Português (Brasil) |
| 🇮🇩 Endonezce | `id_id` | Bahasa Indonesia |
| 🇩🇪 Almanca | `de_de` | Deutsch |
| 🇯🇵 Japonca | `ja_jp` | 日本語 |
| 🇰🇷 Korece | `ko_kr` | 한국어 |
| 🇻🇳 Vietnamca | `vi_vn` | Tiếng Việt |
| 🇮🇹 İtalyanca | `it_it` | Italiano |
| 🇵🇱 Lehçe | `pl_pl` | Polski |
| 🇺🇦 Ukraynaca | `uk_ua` | Українська |

---

## ⚙️ Çeviri Motorları

Ayarlar menüsü (`/translate`, ModMenu veya **Z** tuşu) üzerinden çeviri motorunu dilediğiniz gibi seçebilirsiniz.

| Motor | Açıklama |
|---|---|
| 🤖 **Gemini API** | Google'ın en yeni Gemini modelleri (Gemini 3.5 Flash-Lite, 3.8 Flash vb.). [Google AI Studio](https://aistudio.google.com) üzerinden ücretsiz anahtar alınabilir. |
| ⚡ **Groq API** | Minecraft terimlerini bağlam içinde anlamak için aşırı hızlı dil modelleri (GPT OSS 120B, Qwen3.8). [console.groq.com](https://console.groq.com) üzerinden ücretsiz anahtar alınabilir. |
| 🌪️ **Mistral API** | Mistral'in yüksek performanslı modelleri (Mistral Small, Mistral Large vb.). [console.mistral.ai](https://console.mistral.ai) üzerinden ücretsiz anahtar alınabilir. |
| 🌍 **OpenRouter API** | Tek API ile ücretsiz modeller (Gemma, Nemotron ve OpenRouter'ın otomatik seçtikleri). Ayrıca DeepSeek, Qwen, GLM, MiniMax ve Kimi; bunlar için OpenRouter hesabında bakiye gerekir. [openrouter.ai](https://openrouter.ai) üzerinden anahtar alınabilir. |
| 🌐 **Google Translate** | API anahtarı gerekmez! Sınırsız, hızlı ve tamamen ücretsiz. |
| 🏠 **Ollama** | Kendi bilgisayarında çalışır: anahtar, sınır ve internet yok. [Ollama](https://ollama.com)'yı kur, bir model indir, Ollama kartından seç. |

---

## 🔧 Yapılandırma & Komutlar

![Ayarların on görünümü](https://raw.githubusercontent.com/knutolof06/hypixel-skyblock-npc-and-items-translate/main/docs/images/looks.webp)

- **On Arayüz:** İlk girişte mod sana on canlı ayar ekranı gösterir, birini seçersin. Dördü hızlı günlük kullanım için: Sade (sekmeler ve açıklamalar), Koyu liste (her şey tek sayfada), Büyük düğmeler ve Not defteri (tik atılan liste). Altısı keyif için: Santral, Radyo, Kilim tezgâhı, İstasyon, Deniz haritası, El konsolu. Ayarlardaki **Arayüz** düğmesiyle istediğin zaman değiştirirsin.
- **Oyun İçi Menü:** `/translate` komutu, **`Z`** kısayolu veya `ESC → Seçenekler → Mods → NPC & Items Translator`
- **Dinamik Dil:** İster mevcut Minecraft dilinize otomatik çevirir, isterseniz sabit bir Hedef Dil seçebilirsiniz.
- **Kısayollar:** `Seçenekler → Kontroller → Tuş Atamaları → NPC & Items Translator`
- **Sözlük Sıfırlama:** `/translate DeleteDict` veya ayarlardaki Unut düğmesinden sözlüğü temizleyebilirsiniz.

---

## 📦 Uyumluluk & Gereksinimler

- **Yükleyici:** Fabric
- **Desteklenen Minecraft Sürümleri:** `1.21.11`, `26.1`, `26.2`, `26.3`, `26.4`
- **Gerekli Modlar:** 
  - [Fabric API](https://modrinth.com/mod/fabric-api)
  - [ModMenu](https://modrinth.com/mod/modmenu) (isteğe bağlı)
- **Taraf:** YALNIZCA İstemci Taraflı (Client-side) — Hypixel dahil hiçbir sunucuda ban riski taşımaz!

---

## 📄 Lisans

MIT Lisansı
