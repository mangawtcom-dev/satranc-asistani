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
