# Taş Tanıma ve Satranç Koçu — Uygulama Tasarımı

## Kullanıcı hedefi

Kullanıcı telefonu gerçek satranç tahtasına çevirdiğinde uygulama:
1. Tahtayı ve yönünü bulur.
2. 64 karenin her birindeki boş/taş durumunu ve 12 taş türü-renk sınıfını tanır.
3. Sonraki karelerde değişimi izleyerek gerçek hamleyi çıkarır.
4. Pozisyonun yasal ve tutarlı olduğunu kontrol eder.
5. Stockfish ile en iyi hamleleri ve taktikleri analiz eder.
6. Sonucu Türkçe, anlaşılır ve görsel işaretlerle gösterir.

Fotoğraf çekimi yalnızca ilk kalibrasyon veya canlı algılamanın zorlandığı durumlar için yedek olmalıdır. Fotoğrafı perspektif düzeltmek kullanıcı hedefinin kendisi değildir.

## Önerilen mimari

### 1. Tahta geometrisi ve yön

- Mevcut OpenCV dış sınır bulucu yalnızca deneysel başlangıç noktasıdır.
- Dört köşe, homografi ile üstten görünüşe dönüştürülür.
- Tahtanın hangi kenarının Beyaz tarafı olduğu belirlenmelidir. İlk prototipte kullanıcıya bir kez "Beyaz taşlar bana yakın" yön onayı sorulabilir; daha sonra köşe semantiği ve konum tutarlılığıyla doğrulanır.
- Normalize görüntüde 8×8 hücre kırpımları üretilir.

### 2. 13 sınıflı kare modeli

Sınıflar:
- EMPTY
- WHITE_KING, WHITE_QUEEN, WHITE_ROOK, WHITE_BISHOP, WHITE_KNIGHT, WHITE_PAWN
- BLACK_KING, BLACK_QUEEN, BLACK_ROOK, BLACK_BISHOP, BLACK_KNIGHT, BLACK_PAWN

İlk pratik yaklaşım: her kareyi bağımsız sınıflandıran küçük bir görüntü ağı. 64 kırpım toplu halde modele gönderilir. Bu yaklaşım prototiplemesi ve hata analizi kolay olduğu için seçildi; end-to-end modelle ayrıca karşılaştırılmalıdır.

### 3. Veri ve eğitim

Birincil araştırma veri kaynağı ChessReD:
- 10.800 gerçek telefon fotoğrafı.
- Her görüntü için FEN/cebirsel kare konumu etiketleri.
- 2.078 görüntülük ChessReD2K alt kümesinde parça kutuları ve köşe anotasyonları.
- Oyun bazlı train/validation/test ayrımı korunmalı; aynı oyunun ardışık kareleri farklı bölümlere sızmamalı.
- Veri setinin kendi lisansı ve yeniden dağıtım koşulları indirmeden önce ayrıca doğrulanmalı.

Eğitim ölçümleri:
- Kare başına 13 sınıf doğruluğu, precision/recall ve confusion matrix.
- 64 karenin tamamı doğru olan tam-konum doğruluğu.
- Beyaz/siyah taş ve boş kare sınıfları için ayrı ölçümler.
- Farklı fiziksel satranç takımları ve kullanıcı telefonlarıyla ayrı saha testleri.

Sadece sentetik veri veya tek bir tahta setiyle eğitilen model üretime hazır sayılmayacak.

### 4. Android çalışma zamanı

- Önce model masaüstü eğitim ortamında eğitilir ve doğrulanır.
- Model LiteRT uyumlu biçimde dışa aktarılır; Android Kotlin uygulaması cihaz içinde inference yapar.
- Başlangıç hedefi CPU uyumlu quantized modeldir; daha sonra uygun cihazlarda GPU/NPU hızlandırma ölçülür.
- Model asset'i, giriş boyutu, normalizasyon, sınıf sırası ve model SHA-256 değeri kodda kayıtlı olmalıdır.
- Model yoksa veya güven düşükse pozisyon kabul edilmemeli; "tahtayı netleştir" durumu gösterilmelidir.

### 5. Canlı hamle takibi

- Başlangıç görüntüsünden ilk pozisyon çıkarılır. Kullanıcı ilk prototipte kimin hamlede olduğunu seçebilir.
- Ardışık normalize karelerde 64 kare için olasılıklar zamansal olarak birleştirilir.
- Bir değişiklik birden fazla karede kararlı kalmadan hamle sayılmaz.
- Önceki ve yeni pozisyon arasındaki fark, yasal satranç hamleleriyle karşılaştırılır.
- Rok, geçerken alma, terfi, taş kaldırıp geri koyma ve geçici kapanmalar ayrıca ele alınmalıdır.
- Tek fotoğraf tek başına hamle sırası, rok hakları veya en passant geçmişini kanıtlamaz; oyun geçmişi takip edilmelidir.

### 6. Satranç koçu ve taktik analizi

- Konum doğrulandıktan sonra FEN ve hamle geçmişi motor katmanına verilir.
- Stockfish UCI üzerinden bestmove, MultiPV, skor ve varyasyonlar alınır.
- Açıklama katmanı en iyi hamlenin amacını, tehditleri, korunmayan taşları, şah/ mat tehditlerini ve taktik motifleri Türkçe açıklar.
- Görsel katman kaynak kare/ hedef kare/ tehdit altındaki kareleri renklerle gösterir.
- Motor lisansı ve dağıtım koşulları, APK içine motor eklenmeden önce karşılanmalıdır.

## Sürüm kabul kapıları

### Aşama A — İlk gerçek taş modeli
- [ ] 13 sınıflı model eğitildi.
- [ ] Oyun bazlı ayrılmış test kümesinde sonuçlar raporlandı.
- [ ] Model Android içinde LiteRT ile çalıştı.
- [ ] Kullanıcı fotoğrafında 64 karelik tahmin gösterimi eklendi (sanal tahta UI'da gizli kalabilir; debug görünümü test menüsünde olabilir).

### Aşama B — Canlı pozisyon
- [ ] Birden çok ardışık karede pozisyon kararlılığı sağlandı.
- [ ] En az bir hamle doğru çıkarılıp yasal hamleyle doğrulandı.
- [ ] Belirsiz karelerde yanlış hamle yayınlanmadı.
- [ ] Açılış, oyun ortası ve oyun sonu pozisyonlarında cihaz testi yapıldı.

### Aşama C — Koç
- [ ] Stockfish Android cihazında çevrimdışı açıldı.
- [ ] En iyi hamle ve en az üç aday varyasyon üretildi.
- [ ] Türkçe açıklama ve görsel ok/renk katmanı çalıştı.
- [ ] Yanlış algılanan pozisyonlar motor analizi olarak sunulmadı.

## 0.4.0 uygulanan prototip

Fotoğraf tabanlı ilk fiziksel tanıma akışı projeye uyarlanmıştır:
- YOLO pose köşe modeli, 12 sınıflı physical piece detector ve physical classifier.
- OpenCV grid oluşturma, homografiyle kutu merkezlerini karelere atama, taş kırpımı/ön işleme ve FEN üretimi.
- Fotoğraf çekiminden sonra otomatik tanıma; köşe modeli başarısızsa OpenCV ve elle dört köşe yedeği.
- 8×8 tanınan konum, FEN, eksik şah uyarıları ve düşük güvenli kareler ekranda gösterilir.
- Model dosyaları CI sırasında sabitlenmiş MIT lisanslı upstream commit'inden indirilir ve Git blob SHA ile doğrulanır.

Bu entegrasyon henüz bizim hedef telefonumuzda/tahtamızda test edilmedi. Upstream modelin rapor ettiği metrikler bu uygulamanın doğruluğu olarak kabul edilmez.

## Şu anki gerçek durum

0.4.0 fotoğraf üzerinden taşları tanımayı ve FEN üretmeyi hedefleyen prototiptir. Sürekli canlı hamle takibi, Stockfish motoru, Türkçe taktik/strateji koçluğu ve kamera üstü renkli AR hamleleri henüz yoktur. Fotoğraftan çıkan konum kullanıcı tahtasında doğrulanana kadar deneysel kabul edilmelidir.
