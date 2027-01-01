# Satranç Asistanı

Gerçek fiziksel satranç tahtasını telefon kamerasıyla analiz etmeyi amaçlayan Android uygulaması. Uygulama içinde sanal satranç oyunu oynatmak yerine gerçek tahta görüntüsü takip edilir.

## Sürüm 0.6.0 — Yasal hamle takibi temeli

- Chesslib ile yasal hamle üretimi ve konum geçişleri eklendi.
- Yeni tanınan tahta, önceki kabul edilmiş konumdan tam olarak bir yasal hamleyle elde edilebiliyorsa kabul edilir.
- Değişmeyen, kurallara uymayan veya birden fazla hamleyle açıklanabilen görüntüler oyun geçmişini değiştirmez.
- Hamle geçmişi UCI biçiminde saklanır.
- Fotoğraftan oyun geçmişi bilinmediği için standart başlangıç konumu dışında rok ve geçerken alma hakları başlangıçta güvenli biçimde kapatılır.
- Tanınan konumlar ardışık fotoğraflar arasında karşılaştırılır; yalnızca tek bir yasal hamleyle açıklanan değişiklikler oyun geçmişine kaydedilir.
- Stockfish 19, Android ARM64 ve ARMv7 için CI sırasında derlenip ayrı UCI süreci olarak APK'ya eklenir; en iyi hamle ve en fazla üç ana varyasyon ekrandan istenebilir.
- Sürekli canlı kamera takibi ve taktik motifleri doğal dille açıklama henüz eklenmemiştir; bu sürümde bir sonraki konum için yeni fotoğraf çekilir.

## Sürüm 0.4.2 — İlk fiziksel taş tanıma prototipi

- CameraX canlı kamera önizlemesi ve deneysel tahta sınırı takibi.
- Fotoğraf çekildiğinde ONNX fiziksel tahta köşe modeliyle köşe algılama.
- Otomatik köşe tespiti başarısız olursa OpenCV ve manuel dört köşe seçimi yedeği.
- Fiziksel taş dedektörü ile fotoğraf içindeki taş kutularını bulma.
- Fiziksel sınıflandırıcıyla 12 taş türü/renk sınıfını tanıma; boş kareler ayrı kabul edilir.
- Taşları 64 kareye yerleştirme ve FEN üretme.
- Düşük güvenli kareleri kullanıcıya bildirme.
- ONNX modelleri çevrimdışı cihaz içinde çalışır; GitHub Actions modelleri sabitlenmiş upstream revizyonundan indirir ve SHA doğrular.

**Henüz mevcut değil:** Sürekli canlı taş/hamle takibi, Stockfish analizi, taktik değerlendirme ve renkli AR hamle önerileri. Bu sürüm fotoğraf üzerinde ilk taş tanıma prototipidir; farklı fiziksel tahta setlerinde gerçek cihaz testi gerektirir.

## Kullanım

1. Kamerayı tahtaya çevir ve fotoğraf çek.
2. Otomatik tahta ve taş tanıma sonucunu kontrol et.
3. Otomatik köşe bulma başarısızsa dört köşeyi elle işaretle ve **TAHTAYI VE TAŞLARI TANI** düğmesine bas.
4. 8×8 tanıma görünümünü, FEN'i ve düşük güvenli kareleri kontrol et.

Yön seçimi (Beyaz altta/Siyah altta) ve hamledeki renk FEN üretimine etki eder.

## Derleme

GitHub Actions, önce fiziksel ONNX modellerini sabitlenmiş GitHub revizyonundan indirip Git blob SHA'larıyla doğrular; sonra `testDebugUnitTest assembleDebug` çalıştırır. Artifact: `satranc-asistani-debug-apk`.

## Üçüncü taraf bileşen

Fiziksel tahta algılama ve sınıflandırma kaynak kodu/model varlıkları MIT lisanslı Let It Chessify Android projesinden uyarlanmıştır. Atıf ve lisans metni `THIRD_PARTY_LICENSES/` ve `THIRD_PARTY_NOTICES.md` içindedir.

## Geliştirme ilkeleri

- Bir aşama CI'dan geçmeden tamamlandı sayılmaz.
- Gerçek cihaz testi yapılmadan kamera/model doğruluğu onaylanmaz.
- Model güveni yetersizse uygulama tahmin yürütmek yerine belirsiz kareleri işaretlemelidir.
- Hatalar `docs/BUG_LOG.md`, ilerleme `docs/SESSION_LOG.md` dosyasında tutulur.

## 0.4.2 — Taş algılama duyarlılığı ve tanılama

- Daha düşük dedektör güven eşiği ve daha az agresif NMS ile düşük görünürlüklü taşlar için recall iyileştirmesi.
- Tahta kadrajın küçük bölümünü kaplıyorsa tahta ROI üzerinde ikinci dedektör geçişi.
- İki geçişin sonuçlarını tekrar kutuları birleştirerek tek listeye indirme.
- Sonuç ekranında dedektör/kare eşleme/sınıflandırma sayaçları.
- Algılanmayan kareler artık yüksek güvenli boş tahmin gibi gösterilmez.
- Doğruluk artışı gerçek cihazda aynı fotoğrafla önce/sonra test edilmelidir.


## 0.4.2 — Taş-kare eşleme iyileştirmesi

- Dedektör kutusunun geometrik merkezinin yerine taşın alt-orta temas noktası kullanılır.
- Temas noktası tahtanın dışında kalırsa kutu merkezi bir kez yedek olarak denenir.
- Tahta dışında kalan tespitler, aynı kareye çakışan tespitler ve merkez-yedeği ayrı sayılır.
- Sonuç ekranı bu sayaçları göstererek 29 dedektör kutusundan yalnızca 26'sının yerleşmesi gibi durumların nedenini teşhis eder.
- Gerçek cihazdaki taş takımı üzerinde doğrulama gereklidir.


## 0.5.0 — Taşlardan tahta geometrisi (başlangıç dizilişi)

- Canlı kamera önizlemesi artık eski tahta-sınırı analizini çalıştırmaz; yalnızca görüntüyü gösterir.
- Fotoğraf çekildiğinde önce taş dedektörü çalışır.
- Başlangıç dizilişi modu seçildiğinde önce taş dedektörü çalışır.
- 32 taşın 4 dolu sıra × 8 sütun yerleşiminden, taş taban noktaları kullanılarak 8×8 tahta homografisi çıkarılır.
- Tam tahta sınırı modeli yalnızca bu parça-temelli ızgara başarısızsa veya oyun ortası modu seçilmişse yedek olur.
- İlk dedektör kutuları yeniden kullanılacağı için kare sınıflandırmasına geçerken aynı fotoğrafın tamamı ikinci kez gereksiz yere taranmaz.
- Bu yöntem yalnızca standart başlangıç dizilişi içindir; oyun ortasında taş dizilimi seyrek olduğundan kenar/ızgara kalibrasyonu yedeği korunur.
- Gerçek cihaz testi ve farklı açı/tahta koşullarında homografi kararlılığı henüz doğrulanmalı.


## 0.5.1 — Fotoğraf belleği, OpenCV başlatması ve CI uyarıları

- OpenCV yerel kütüphanesi taş dedektörü/ızgara hesabından önce açıkça başlatılır. Canlı analiz bileşeni kaldırıldığında kaybolan önceki başlatma yan etkisi ortadan kaldırıldı.
- JPEG örneklemeli çözülür; çalışma fotoğrafı 1400px ile sınırlandırılır.
- Taş dedektörü 1100px bitmap üzerinde çalışır; kutu koordinatları kaynak fotoğrafa geri ölçeklenir.
- Hata mesajı fotoğraf çözme, taş dedektörü, ızgara çıkarma veya sınıflandırma aşamasını belirtir.
- GitHub Actions eylemleri checkout@v7, setup-java@v6, setup-gradle@v6 ve upload-artifact@v7 sürümlerine yükseltildi.
