# Oturum Günlüğü

## 2027-01-01 — Oturum 001
- GitHub deposu doğrulandı.
- Android Kotlin + Jetpack Compose + CameraX iskeleti eklendi.
- Kamera izin akışı ve 8×8 görsel kılavuz eklendi.
- GitHub Actions debug APK derleme iş akışı eklendi.
- Kodun bulut derlemesi ve gerçek cihaz testi bekleniyor.

## 2027-01-01 — Oturum 002 / 0.3.2 geliştirmesi

- GitHub deposu ve `main` dalı doğrudan doğrulandı; son temel commit: `d8120af`.
- Mevcut uygulamanın taş tanıma modeli içermediği yeniden doğrulandı.
- `BoardRectifier`, canlı kamera analizine bağlandı: kararlı köşelerden en fazla 400 ms aralıkla 512×512 PNG görüntü üretiliyor.
- Kamera ekranında perspektif düzeltme durum bilgisi eklendi; model yokken hamle önerisi gösterilmiyor.
- Siyah taraf altta olduğunda dosya ve rank yönlerinin ikisinin de çevrilmesi düzeltildi.
- FEN öneki, beyaz/siyah yön eşlemesi ve boş kareler için JUnit testleri eklendi.
- Workflow, pull request üzerinde birim testlerini ve APK derlemesini çalıştıracak şekilde güncellendi.
- Değişiklikler ayrı `feature/live-board-rectification-0.3.2` dalında tutuluyor; gerçek cihaz testi ve model entegrasyonu hâlâ bekliyor.

## 2027-01-01 — Oturum 003 / fotoğrafla algılama yedeği

- Canlı kare ve fotoğraf için ortak `BoardCornerDetector` eklendi.
- Fotoğraf çözünürlüğü algılama için en fazla 1280 piksele küçültülerek işleme yükü sınırlandı; bulunan koordinatlar kaynak fotoğrafa geri ölçekleniyor.
- CameraX ImageCapture ile yüksek kaliteli fotoğraf çekme akışı eklendi.
- Fotoğraf üzerinden otomatik tahta köşesi bulma eklendi.
- Otomatik bulma başarısız olursa kullanıcı fotoğraf üzerinde dört köşeyi elle seçebiliyor.
- Seçilen köşeler `BoardRectifier` ile 512×512 görüntüye dönüştürülüyor.
- Fotoğraf akışının gerçek cihaz testi ve CI derlemesi bekleniyor; taş tanıma modeli hâlâ bağlı değil.

- Ortak algılayıcıdaki Array/List tür uyuşmazlığı CI günlüğünden tespit edilip düzeltildi (BUG-007).
- GitHub Actions #37 başarılı: `testDebugUnitTest assembleDebug` tamamlandı.
- Test APK artifact ID: `18408187679`; dosya adı `satranc-asistani-0.3.3-debug-apk.zip`.
- Üretilen APK sürümü 0.3.3 (versionCode 7). Gerçek cihaz/fotoğraf akışı testi henüz yapılmadı.

- Universal APK'nın x86/x86_64 OpenCV kitaplıkları nedeniyle 148 MB olduğu görüldü; fiziksel Android telefon hedefi için APK arm64-v8a ve armeabi-v7a ile sınırlandırıldı.
- Bu paketleme iyileştirmesi uygulama sürümünü 0.3.4 / versionCode 8 yaptı; yeni boyutlandırılmış APK için CI doğrulaması bekleniyor.

## 2027-01-01 — Oturum 004 / fiziksel taş tanıma prototipi 0.4.0

- Önceki 0.3.x sürümlerinin yalnızca fotoğraf geometrisini düzelttiği, taş sınıflandırmadığı teyit edildi.
- MIT lisanslı Let-It-Chessify Android projesindeki fiziksel tahta ONNX pipeline'ı incelendi ve atıf/lisans kaydı eklendi.
- Köşe YOLO modeli, fiziksel taş dedektörü, 12 sınıflı fiziksel classifier, OpenCV grid/ön işleme/FEN Kotlin kodu ayrı package altında projeye uyarlanmak üzere eklendi.
- Fotoğraf çekiminden sonra model köşeleri buluyor; ardından taş kutularını 64 kareye eşleyip FEN ve güven bilgisi üretiyor.
- Model köşesi başarısızsa OpenCV dış sınır bulucu ve manuel köşe seçimi yedeği korunuyor.
- Modeller CI'da sabit upstream commit'inden indirilip Git blob SHA'larıyla doğrulanıyor; binary ağırlıklar repo history'sine eklenmiyor.
- Bu aşama fotoğraf tabanlı tanıma prototipidir. Sürekli canlı hamle takibi ve Stockfish analizi henüz eklenmedi.
- CI derlemesi ve gerçek telefon testi bekleniyor.

- GitHub Actions #44 başarılı: model indirme ve Git blob SHA doğrulaması, `testDebugUnitTest assembleDebug`, APK artifact yükleme tamamlandı.
- 0.4.0 test APK artifact ID: `18409284217`; ARM ABI'leri arm64-v8a ve armeabi-v7a.
- Paket içeriğinde corner_detector, piece_detector, physical_classifier, external-data companion ve physical label map doğrulandı.
- APK gerçek Android telefon ve farklı fiziksel satranç takımı üzerinde henüz test edilmedi; doğruluk kabulü için kullanıcı saha testi gerekiyor.

## 2027-01-01 — Oturum 005 / taş kaçırma iyileştirmesi 0.4.1

- Kullanıcı bazı fiziksel taşların fotoğrafta bulunamadığını bildirdi; görüntü yükleme kotası dolduğu için yeni fotoğraf alınamadı.
- Kod incelemesi: fiziksel akış tek YOLO kutu dedektörüne dayanıyor; güven eşiği 0.25, NMS 0.45. Bulunmayan taşlar boş kareye atanıp 1.0 güven gösteriliyordu.
- Dedektör güven eşiği 0.12, NMS 0.60 yapıldı.
- Tahta fotoğrafın %92'sinden azını kaplıyorsa, tahta ROI üzerinde ikinci algılama geçişi eklenip iki sonuç birleştiriliyor.
- Dedektör kutusu, atanan kare ve sınıflandırılan kare sayaçları arayüze eklendi.
- Tespit edilmeyen karelerin güveni 0.0 olarak ayarlandı; boş kare artık doğrulanmış bir görsel sınıf gibi sunulmuyor.
- 0.4.1 CI ve saha testi bekliyor. Daha düşük eşik yanlış pozitif oluşturabilir; sonuç gerçek cihaz fotoğrafıyla ölçülmeli.

## 2027-01-01 — Oturum 006 / taş-kare eşleme iyileştirmesi 0.4.2

- Kullanıcı saha ölçümü: dedektör 29 kutu, kareye yerleşen 26, sınıflandırılan 26.
- Sınıflandırıcı tüm eşlenmiş kareleri işliyor; ilk kayıp eşleme aşamasında (3 kutu).
- Önceki BoardMapper taşın tam kutu merkezini kareye atıyordu. Uzun taşlarda kutu merkezi taşın bastığı kareden kayabiliyor.
- Eşleme artık kutunun alt-orta temas noktasını kullanıyor; temas noktası tahta dışında kalırsa kutu merkezi yedek olarak deneniyor.
- Tahta dışına düşen kutu, aynı kareye çakışan kutu ve merkez-yedeği sayıları artık ayrıca ekranda gösteriliyor.
- 0.4.2 CI ve aynı fotoğrafla tekrar saha testi bekliyor.

## 2027-01-01 — Oturum 007 / parça-temelli tahta geometrisi 0.5.0

- Kullanıcı başlangıç dizilişinde 29 dedektör kutusundan 26'sının kareye yerleştiğini bildirdi.
- Ürün yaklaşımı değiştirildi: başlangıç dizilişinde birincil geometri kaynağı artık tahta çerçevesi değil taşların 4 sıra × 8 sütunluk ızgarası.
- Taş dedektörü köşe/tahta modeli çağrısından önce çalıştırılıyor.
- Her kutunun alt-orta taban noktası üzerinden PCA eksenleri, 8 dosya kümesi ve [1,5,1] sıra boşluk oranı çıkarılıyor; RANSAC homografisiyle tam 8×8 dış köşeler hesaplanıyor.
- İlk taş kutuları kare sınıflandırma aşamasına tekrar kullanılıyor.
- Oyun ortası için parça dizilimi seyrek olduğundan köşe modeli yalnızca yedek olarak korunuyor.
- Sürüm 0.5.0 / versionCode 12. CI ve saha testi bekliyor.

- GitHub Actions #50 başarılı: parça-temelli 4×8 ızgara ilk prototipi model indirme, Kotlin derleme, JUnit ve APK üretimini geçti.
- Son UI düzenlemesinde canlı önizlemeden eski ImageAnalysis/tahta-sınırı arama yolu kaldırıldı. Fotoğraf çekiminde taş dedektörü ilk adımdır; başlangıç dizilişinde grid taş noktalarından çıkarılır, köşe modeli yalnızca yedektir.
- 4 sütun kümesinde tek tespit kalması da kabul edildi; 29/32 içinde üç tespit aynı dosyada eksik olsa bile RANSAC yeterli inlier varsa grid kurabilsin.
- Bu son UI/algoritma toleransı güncellemesi için yeni CI bekleniyor.


## 2027-01-01 — Oturum 008 / fotoğraf sonrası çökme ve CI uyarıları 0.5.1

- GitHub Actions #51: BUILD SUCCESSFUL; artifact yüklendi. Node.js 20 uyarıları derleme hatası değil, eski action sürümlerinin deprecation bildirimleriydi.
- Kod incelemesi: eski kamera önizlemesindeki BoardDetectionAnalyzer constructor'ı OpenCVLoader.initLocal() çağırıyordu. Piece-first 0.5.0'da ImageAnalysis kaldırılınca bu başlatma yan etkisi de kayboldu. StartingPositionGridEstimator doğrudan OpenCV Calib3d/Core çağırdığı için OpenCV'nin native library'si yüklenmeden UnsatisfiedLinkError oluşması güçlü bir çökme adayıdır.
- PhysicalBoardRecognizer içine thread-safe OpenCVLoader.initLocal() kontrolü eklendi; taş algılama, geometri çıkarma, köşe yedeği ve sınıflandırma öncesinde açıkça doğrulanıyor.
- Fotoğraf JPEG'i örneklemeli decode ile alınıp 1400px çalışma boyutuna sınırlandı; dedektör ayrıca 1100px'e indirip koordinatları geriye ölçekliyor.
- OOM ve LinkageError ayrı yakalanıp işlem aşamasıyla birlikte gösterilir.
- Actions güncellendi: checkout@v7, setup-java@v6, setup-gradle@v6, upload-artifact@v7.
- 0.5.1 CI ve gerçek telefon testi bekliyor.


## 2027-01-01 — Oturum 009 / yasal hamle takibi temeli 0.6.0

- Kullanıcının nihai hedefi fotoğrafta taş sınıflandırmanın ötesinde, fiziksel tahtayı otomatik takip edip hamle/taktik önermek olarak netleştirildi.
- Mevcut uygulama kodu incelendi: kamera yalnızca fotoğraf çekiyor; sürekli konum takibi ve Stockfish bağlantısı yok.
- Chesslib 1.3.7 eklendi; hamle kuralları uygulama içine yeniden yazılmadı.
- ChessMoveTracker eklendi: yeni gözlem yalnızca önceki kabul edilen durumdan tam bir yasal hamleyle oluşuyorsa kaydedilir.
- Değişmeyen, geçersiz veya birden fazla hamleyle eşleşen gözlem oyun durumunu değiştirmez.
- Hamle geçmişi UCI notasyonuyla tutulur; oyun akışı içindeki rok/geçerken alma hakları kabul edilmiş hamlelerden korunur.
- Fotoğrafın geçmişi kanıtlayamayacağı için başlangıç konumunda yalnızca tam standart diziliş + beyaz hamlede durumunda başlangıç hakları açılır; diğer başlangıç görüntülerinde rok/geçerken alma hakları güvenli biçimde kapatılır.
- ChessMoveTracker için başlangıç, birden fazla hamle, değişmeyen görüntü, geçersiz hamle ve reset testleri eklendi.
- Chesslib Apache 2.0 lisansı ve üçüncü taraf bildirimi eklendi.
- Bu adım henüz kameranın sürekli kare akışına bağlanmadı; Stockfish motoru da henüz projeye eklenmedi. CI sonucu bekleniyor.


- Stockfish 19 UCI süreci için Kotlin sarmalayıcı eklendi; FEN doğrulaması, UCI el sıkışması, analiz derinliği, MultiPV, en iyi hamle ve varyasyon ayrıştırması yapılıyor.
- Stockfish 19 Android ARM64 ve ARMv7 kaynak/build revizyonu sabitlendi; CI NDK 27 ile ayrı motor yürütülebilir dosyalarını derliyor.
- Stockfish NNUE ağı sabit dosya adı ve SHA-256 ile CI'da doğrulanıyor; ağ uygulama varlıklarından çalışma klasörüne çıkarılıyor.
- Android uygulamasına Stockfish analiz düğmesi eklendi; tanınmış ve düşük güvenli karesi bulunmayan konumda en iyi hamle ile üç ana varyasyon istenebiliyor.
- UCI ayrıştırıcısı için birim testleri eklendi.
- Stockfish GPL-3.0 lisansı, karşılık gelen kaynak/build deposu ve sabit commit üçüncü taraf bildirimlerine eklendi.
- Kamera henüz canlı ImageAnalysis akışında sürekli tarama yapmıyor. Bu sürümde ardışık fotoğraflar üzerinden hamle izleme var; canlı takip ve doğal dil taktik açıklamaları sonraki aşamada.
