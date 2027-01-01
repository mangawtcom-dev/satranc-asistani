# Test Planı

## Otomatik birim testleri

- [x] Beyaz taraf altta iken görüntü koordinatlarının standart satranç karelerine eşlenmesi.
- [x] Siyah taraf altta iken her iki eksenin 180° döndürülmesi.
- [x] Başlangıç dizilişinin FEN önekinin doğrulanması.
- [x] Boş kare sorgusunun null döndürmesi.

## Aşama 1 — Kamera ve kılavuz

- [ ] Uygulama açılıyor ve kapanmıyor.
- [ ] İlk açılışta kamera izni soruluyor.
- [ ] İzin verildiğinde arka kamera görüntüsü geliyor.
- [ ] Kamera ekranındaki dış sınır göstergesi görüntü üzerinde doğru duruyor.
- [ ] Uygulamaya dönme sonrası çökme olmuyor.
- [ ] En az iki farklı ışık koşulunda tahta çerçeveye hizalanabiliyor.

## Aşama 2 — Perspektif düzeltme

- [ ] Tahta sınırı bulunduğunda uygulama içi normalize görüntü sürekli üretilebiliyor.
- [ ] Telefon hareket ettirildiğinde düzeltilmiş görüntü tahtayı takip ediyor.
- [ ] Tahta kaybolduğunda yanlış konum yayınlanmıyor.
- [ ] Farklı kamera açıları ve iki oyuncu yönüyle doğru koordinat yönü belirleniyor.

## Test yöntemi

Gerçek Android cihaz üzerinde yapılmalı. Emülatör kamera testi fiziksel tahta hizalamasının yerine geçmez. CI birim testleri kamera kalibrasyonunun veya gerçek tahta tanımanın yerine geçmez.

## Fotoğrafla tahta bulma

- [ ] Kamera ekranından yüksek kaliteli fotoğraf çekilebiliyor.
- [ ] Fotoğraf döndürme bilgisi doğru uygulanıyor.
- [ ] Fotoğrafta otomatik köşe algılama canlı kareden bağımsız çalışıyor.
- [ ] Otomatik algılama başarısız olduğunda dört köşe elle işaretlenebiliyor.
- [ ] Dört köşe seçildiğinde 512×512 perspektif düzeltme yapılabiliyor.
- [ ] Tekrar fotoğraf çekme akışı uygulamayı çökertmiyor.
- [ ] Düşük ışık, parlama ve eğik açılarda yanlış köşeler sessizce onaylanmıyor.

## CI doğrulaması

- [x] 2027-01-01, GitHub Actions #37 — `testDebugUnitTest assembleDebug` başarılı (commit `cc72f9b`).
- [ ] Fotoğraf çekme, otomatik/manuel köşe seçimi ve perspektif düzeltme gerçek Android telefonda denenmeli.

- [ ] 0.3.4 APK'nın arm64-v8a ve armeabi-v7a cihazlarda kurulması ve açılması.

## 0.4.0 — Fotoğraftan fiziksel taş tanıma

- [ ] CI'nın tüm 5 ONNX model/etiket dosyasını doğru SHA ile indirmesi.
- [ ] ONNX Runtime modelleri Android cihazda yükleyebiliyor.
- [ ] Fotoğraf köşe modeli doğru dört köşeyi döndürüyor.
- [ ] Fiziksel taş dedektörü taş kutularını buluyor.
- [ ] Sınıflandırıcı 12 taş sınıfını ve boş kareleri üretiyor.
- [ ] 64 karelik konum ve FEN ekranda gösteriliyor.
- [ ] Düşük güvenli kareler ayrıca işaretleniyor.
- [ ] Beyaz altta / Siyah altta yön dönüşümü doğru.
- [ ] En az üç farklı fiziksel tahta/ışık koşulunda tam konum değerlendirmesi yapılması.

## Bilinçli olarak sonraya bırakılanlar

- [ ] Kamera açıkken sürekli taş konumu ve hamle takibi.
- [ ] Hamle değişimlerinin satranç kurallarıyla doğrulanması.
- [ ] Stockfish en iyi hamle, varyasyon ve taktik analizi.
- [ ] Kamera üzerinde yeşil/kırmızı/mavi/mor hamle işaretleri.

## 0.4.0 CI sonucu

- [x] GitHub Actions #44 model dosyalarını sabit upstream SHA'ları ile indirdi ve doğruladı.
- [x] `testDebugUnitTest assembleDebug` başarılı.
- [x] APK artifact üretildi ve beş model/etiket asset'i pakete alındı.
- [ ] Gerçek Android cihazda ilk fotoğraftan taş tanıma ve FEN sonucu test edilmeli.
- [ ] Kullanıcının fiziksel taş setinde doğruluk ve düşük güvenli kareler ölçülmeli.

## 0.4.1 — Fiziksel taş kaçırma iyileştirmesi

- [ ] Tam kare + tahta ROI çift dedektör geçişi derleniyor.
- [ ] İki geçişin kutuları NMS ile birleştiriliyor; aynı karede çift taş üretmiyor.
- [ ] Güven eşiği azaltıldığında yanlış pozitifler ve düşük güvenli kareler gözlemleniyor.
- [ ] Dedektör, kareye yerleştirme ve sınıflandırma sayaçları ekranda tutarlı.
- [ ] Tespit edilmeyen kareler sıfır güvenle gösteriliyor; kesin boş diye sunulmuyor.
- [ ] Aynı fotoğrafla 0.4.0 ve 0.4.1 sayıları kıyaslanıyor.

## 0.4.1 CI / saha kıyaslaması

- [ ] Yeni çift geçişli dedektör CI'da derleniyor.
- [ ] Aynı fotoğrafta önceki sürüme göre dedektör kutusu sayısı artıyor veya aynı kalıyor.
- [ ] Yakın taşlarda çift kutu oluşmuyor.
- [ ] Düşük güvenli yanlış pozitifler arayüzde görünür.
- [ ] Sayaçlar birbiriyle tutarlı (sınıflandırılan kare <= atanan kare <= dedektör kutusu).
- [ ] Gerçek cihazda farklı ışık ve tahta setlerinde kontrol.

## 0.4.2 — Taş-kare eşleme

- [ ] Uzun taşların alt-orta temas noktası kare eşlemesinde kullanılıyor.
- [ ] Temas noktası dışarıdaysa merkez yedeği uygulanıyor.
- [ ] Tahta dışında kalan kutu sayısı ekranda gösteriliyor.
- [ ] Aynı kareye çakışan tespit sayısı ekranda gösteriliyor.
- [ ] Kullanıcının aynı fotoğrafında 29 dedektör kutusundan daha fazlası karelere doğru yerleşiyor veya kaybolma nedeni sayımla açıklanıyor.
- [ ] Yeni kod CI test ve APK derlemesini geçiyor.

## 0.5.0 — Taşlardan tahta çıkarma

- [ ] Başlangıç dizilişi modunda dedektör köşe modelinden önce çalışır.
- [ ] 22+ taş taban noktası bulunduğunda 4×8 kafes çıkarılır.
- [ ] RANSAC homografisi tam 8×8 dış köşeleri üretir.
- [ ] Sınıflandırma ilk taş dedektörü kutularını tekrar kullanır.
- [ ] Ekran geometri kaynağını "taşlardan çıkarıldı" olarak gösterir.
- [ ] Yetersiz/karışık tespitlerde köşe modeli yedeğine düşer.
- [ ] Oyun ortası seçeneğinde parça-temelli başlangıç ızgarası kullanılmaz.
- [ ] Sentetik ve gerçek telefon fotoğraflarında yön/perspektif doğrulanır.

- [ ] Canlı kamera önizlemesi tahta kenarı aramaz; kullanıcıyı fotoğraf çekmeye hazırlar.
- [ ] Başlangıç dizilişinde fotoğraf çekildiğinde taş dedektörü köşe modelinden önce çalışır.
- [ ] 29 tespit içinde üç eksik aynı dosya sütununda olsa bile grid çıkarma başarısız olmaz.

## 0.5.1 — Crash önleme ve CI eylemleri

- [ ] OpenCVLoader.initLocal() ilk taş dedektörü çağrısından önce başarıyla dönüyor.
- [ ] Analyzer kullanılmadan fotoğraf akışı OpenCV native çağrılarını çalıştırabiliyor.
- [ ] 12MP/48MP fotoğraflar 1400px üzerinde bitmap üretmiyor.
- [ ] Detector 1100px bitmap ile çalışıyor ve koordinatları kaynak bitmap'e geri ölçekliyor.
- [ ] OOM ve LinkageError mesajları kullanıcıya hangi aşamada olduğunu belirtiyor.
- [ ] CI Node 24 destekli actions majörleri ile başarılı.
- [ ] Gerçek Android cihazda fotoğraf çekiminden sonra uygulama kapanmıyor.
