# On iki özellik planı (1.8.0)

**Başlangıç:** 2026-12-07
**Durum:** closed (1.8.0)

## Karar Geçmişi

- 2026-12-07: Kullanıcı `2026-12-07-santral.md` bölüm 4'teki 12 fikrin hepsini istedi.
- On arayüzün hepsi 16 ayara göre çizildiği için yeni ayarlar tabloya girmiyor. Yeni bir ekran var: **Defter** (`BookScreen`). Her arayüzde sohbet grubunun dördüncü satırından, N tuşundan ve `/translate book` komutundan açılır. "Düğme yeri" ayarı deftere taşındı.
- Ollama gerçek altıncı motor: on arayüzün hepsinde yeri var.
- 2026-12-07: Kullanıcı panelleri küçük buldu. Panel artık GUI ölçeğinden bağımsız, pencerenin yaklaşık %85'ini kaplıyor (`Desk.scale`); galeri ve notlar da aynı ölçekle büyüyor.

## Özellikler

| # | Özellik | Nasıl |
|---|---|---|
| 1 | Cümle birleştirme | `text/Sentences`: bölünmüş satırları bulur, birleştirip çevirir, eski genişliğe sarar |
| 2 | NPC'ye özel ses | `SpeechText.voice(isim)`: isimden sabit hız ve ton |
| 3 | Terim defteri | `translate/Terms`: Google'a yer tutucu (⟦0⟧, 17 dilde ölçüldü; işaret kaybolursa terimsiz yeniden sorar), AI motorlarına talimat |
| 4 | Çift dilli mod | Sohbette alt satır, balonda küçük yazı, eşyada yalnız orijinal isim (tooltip taşmasın) |
| 5 | Kelime defteri | Çift dilli satırda veya arama kaydında kelimeye tıkla; defterde dört şıklı sınav |
| 6 | Ters hat | Sohbet kutusunda düğme veya F7; İngilizcesi kutuya yazılır, Enter'a oyuncu basar |
| 7 | Arama kaydı | `chat/CallLog`: yalnız NPC, yalnız bugün; aranır, dinlenir |
| 8 | Paylaşılan sözlük | `translate/SharedLines`: `config/npc_translator_shared/*.json`; ekrana sürükle bırak |
| 9 | Tabela, kitap, hologram | `world/WorldReader`, `world/BookReader`: H tuşu; tabela ve hologram balonda, kitap kendi sayfasında |
| 10 | Görev özeti | `chat/Quest`: AI motoru özetler, Google'da iş bildiren cümleler seçilir |
| 11 | Çevrimdışı hat | `TranslationProvider.OLLAMA`, `http://127.0.0.1:11434` |
| 12 | Lehçe düğmesi | `ModConfig.Dialect`; yalnız AI motorlarında |

## Review sonrası düzeltilenler

- Boş kutuyla "Sil" bütün sözlüğü siliyordu; terim artık yalnız satır metninde aranıyor.
- Kötü niyetli kitap sayfası renk kodlarını katlayarak oyunu dondurabiliyordu.
- Oyuncunun yazdığı `[NPC]` artık NPC sayılmıyor.
- Paylaşılan satırlar lehçe seçiliyken de geçerli; yeni paylaşılan terimler eski çevirileri unutturuyor.
- Ollama kendi iş parçacığında çalışıyor, öbür motorları bekletmiyor.
- 40 sayfadan uzun kitabın kalanı İngilizce olarak duruyor, kaybolmuyor.

## Güvenlik sınırları

- Sunucunun gönderebileceği tıklama komutları yalnız moddaki kayıtlı satır numaralarını kullanır.
- Ters hat mesajı kendisi göndermez; `§` ve baştaki `/` temizlenir.
- Paylaşılan dosyada boyut, satır sayısı ve metin uzunluğu sınırlı; metin yalnız düz yazı olarak çizilir.
- Arama kaydına ve sözlüğe oyuncu sohbeti yazılmaz.

## Sonraki Adım

GitHub'a gönderildi, Modrinth'te yayında (7 Aralık 2026). 1.8.1 (26.3'te fare tıkları) hazır, yalnız 26.3 için yüklenecek. 26.3 oyun testi `-Dmax.bg.threads=1` ile burada çalışıyor ve geçiyor. Gerçek Ollama ve Linux'ta ses tonu denenmedi.

**1.8.2 (12 Aralık 2026):** Minecraft 26.4 desteği ve sesli okumada NPC adının tekrarlanmaması. Beş sürüm derlendi; oyun testi 1.21.11, 26.3 ve 26.4'te geçti, 26.1 ve 26.2'de bu sürümle çalıştırılmadı. 26.4 testi OpenGL ile çalışıyor: Vulkan'da pencere büyüyünce NVIDIA sürücüsü (621.47) oyunun kendi ekranlarında da çöküyor. Ayrıca Linux'ta ses programı yoksa uyarı ve OpenRouter'da beş ücretli Çinli model (DeepSeek, Qwen, GLM, MiniMax, Kimi); anahtar olmadığı için gerçek çeviriyle denenmedi. Bu eklerle oyun testi 26.4 ve 1.21.11'de geçti. GitHub, Modrinth ve CurseForge'da yayında (12 Aralık 2026). Yükleme: `publish-modrinth.ps1`, `publish-curseforge.ps1`; CurseForge sayfası ve galerisi sitede elle.

## Açık Sorular / Bekleyen Onaylar

- [x] 1.7.0 ve 1.8.0 push
- [x] Modrinth'e yükleme
