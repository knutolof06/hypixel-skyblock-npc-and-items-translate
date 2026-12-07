# On arayüz planı

**Başlangıç:** 2026-12-07
**Durum:** tamamlandı
**Hedef sürüm:** 1.7.0

## Sonraki Adım

Kullanıcı 1.7.0 jar'larını oyunda dener, beğenirse push eder. 26.3 bu bilgisayarda açılmadığı için oyun içinde denenmedi.

## Karar Geçmişi

- 2026-12-07: Kullanıcı altı farklı arayüz istedi. Modu ilk kez kullanan kişi bunları görüp seçecek, sonra ayarlardan değiştirebilecek.
- Santral altıdan biri sayıldı; beş yeni tasarım yapılıyor.
- 1.6.0 yayınlanmadığı için seçim ekranı, eski sürümden gelen oyunculara da bir kez çıkar (`design` ayarı boşsa).
- 2026-12-07: Kullanıcı bir de normal, düz, kolay kullanımlı tasarım istedi. "Sade" eklendi, toplam yedi oldu. Seçmeden çıkan oyuncu Sade alır.
- 2026-12-07: Kullanıcı mevcut yedi tasarımın kalmasını ve üç kolay tasarım daha eklenmesini istedi: Koyu liste, Büyük düğmeler, Not defteri. Toplam 10.
- Tasarım seçimi konuşma balonlarını da değiştirir.
- Telgraf karşılama ekranı kalkıyor; ipuçları seçilen arayüzün kartında çıkıyor.

## Tasarımlar

| Ad | Görünüş | Sohbet motoru nasıl seçilir | Eşya çevirisi | Balon |
|----|---------|------------------------------|---------------|-------|
| Sade | oyunun kendi menüleri gibi, sekmeli | düğme | düğme | düz koyu kutu |
| Koyu liste | tek koyu sayfa, sekme yok | yuvarlak işaret | kutu | isim etiketi gibi satırlar |
| Büyük düğmeler | eşya simgeli kocaman düğmeler | düğme | düğme | çizgi roman balonu |
| Not defteri | telli bloknot, tik listesi | yuvarlak işaret | tik | yapışkan not |
| Santral | yeşil emaye, meşe, pirinç | kırmızı kablo takılır | sarı kablolar | telgraf şeridi |
| Radyo | ceviz kasa, ışıklı cam kadran | ibre istasyona çekilir | fildişi tuşlar | ışıklı cam |
| Kilim tezgâhı | çözgü ipleri, yün yumakları, kilim | mekik yumağın altına atılır | dokunan motifler | saçaklı dokuma |
| İstasyon tabelası | siyah yapraklı tabela, saat | satır seçilir, yapraklar döner | yaprak | tabela satırı |
| Deniz haritası | adalar, pusula, deniz feneri | gemi adaya yelken açar | adaya dikilen bayrak | rulo parşömen |
| El konsolu | plastik kasa, dört renkli ekran | menüden | menüden | oyun diyalog kutusu |

Kurallar 1.6.0 ile aynı: 1:1 piksel, degrade, parlama ve neon yok. Her ekran fare ve klavyeyle kullanılır. 17 dilde taşma kontrolü yapılır.

## Yapı

- `Setting`: bir ayarın adı, değeri ve değişmesi. Görünüşü bilmez.
- `Desk`: ortak ekran (ölçek, odak, sürükleme, kart, not, kayıt). Tasarımlar bundan türer.
- `EasyDesk`: kolay tasarımların ortak eksi/artı davranışı.
- `Look`: kart ve not kâğıdının renkleri ve dokusu.
- `GalleryScreen`: on ekranı canlı, küçültülmüş gösterir; tıklanan seçilir.

## Fazlar

- [x] Faz 1: ortak altyapı, santral buna taşınır
- [x] Faz 2: dokular
- [x] Faz 3: beş ekran
- [x] Faz 4: seçim ekranı, ayar düğmesi, balonlar
- [x] Faz 5: 17 dil, oyun içi görüntülerle kontrol
- [x] Faz 6: inceleme, dört sürüm, README, commit (push yok)
