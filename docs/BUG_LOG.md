# Hata Günlüğü

| ID | Durum | Belirti | Neden | Çözüm | Tekrar testi |
|---|---|---|---|---|---|
| BUG-001 | Test bekliyor | Kamera/cihaz uyumluluğu doğrulanmadı | Gerçek cihaz testi henüz yapılmadı | Aşama 1 testlerini çalıştır | APK telefona kurulduğunda |

| BUG-002 | Düzeltildi / yeni derleme bekliyor | İlk GitHub Actions çalışması Android SDK kurulumunda durdu | setup-android eylemi yeni runner imajında `tools` paketini bulamadı | Önceden kurulu SDK komut satırı araçları doğrudan PATH'e eklendi | Sonraki Actions çalışması |

| BUG-003 | Düzeltildi / yeni derleme bekliyor | SDK kurulum komutunda `sdkmanager` bulunamadı | Runner adımında ANDROID_HOME değişkeni boştu | SDK yolu `/usr/local/lib/android/sdk` olarak açıkça tanımlandı | Sonraki Actions çalışması |

| BUG-004 | Düzeltildi / CI bekliyor | Siyah taraf altta görüntülendiğinde kare eşlemesi dosya eksenini çevirmiyordu | `whiteAtBottom=false` yalnızca rank yönünü tersine çeviriyordu | Dosya ve rank eksenleri birlikte 180° döndürüldü; JUnit testi eklendi | GitHub Actions birim testleri |
| BUG-005 | Düzeltildi / CI bekliyor | Perspektif düzeltme sınıfı canlı kamera analizinde kullanılmıyordu | `BoardRectifier` yalnızca bağımsız bir yardımcı sınıftı | Algılanan köşelerden sınırlı hızda 512×512 PNG kare üretimi Analyzer'a bağlandı | GitHub Actions derlemesi ve gerçek cihaz kamerası testi |

| BUG-006 | Fotoğraf yedeği eklendi / gerçek cihaz testi bekliyor | Canlı kamera araması bazı tahta ve açılarda sınırı bulamıyor | Tek bir hareketli karede kontur/dörtgen sezgiseli kararlı sonuç vermeyebiliyor | Yüksek kaliteli fotoğraf üzerinde yeniden algılama ve otomatik algılama başarısızsa dört köşeyi elle işaretleme akışı eklendi | CI derlemesi ve farklı ışık/açı koşullarında gerçek cihaz testi |

| BUG-007 | Düzeltildi / CI #37 başarılı | Ortak algılayıcı derlenirken Array türü List bekleyen fonksiyona verildi | Kotlin tür uyuşmazlığı | Noktalar `toList()` ile dönüştürüldü | CI #37 birim testleri ve APK derlemesi geçti |

| BUG-008 | İyileştirme eklendi / CI bekliyor | Universal APK 148 MB boyutundaydı | x86 ve x86_64 OpenCV kütüphaneleri fiziksel telefon paketi içinde taşınıyordu | APK arm64-v8a ve armeabi-v7a ile sınırlandırıldı | Yeni APK boyutu ve gerçek ARM telefona kurulum |

| BUG-009 | 0.4.0 fotoğraf tanıma akışı eklendi / CI #44 başarılı / gerçek cihaz testi bekliyor | Fotoğraf çekip perspektif düzelttikten sonra taşlar tanınmıyor ve başka sonuç çıkmıyordu | Önceki sürümlerde ONNX modeli ve sınıflandırma pipeline'ı uygulamaya hiç bağlanmamıştı | Fiziksel corner detector + piece detector + 12 sınıflı classifier + 64 kare/FEN sonucu fotoğraf akışına bağlandı | CI model indirme/derleme ve gerçek Android cihaz testleri |

| BUG-010 | İyileştirme eklendi / CI ve cihaz testi bekliyor | Fiziksel taşların bir kısmı tanınmıyor | Tek karede 0.25 güven eşiği, NMS 0.45 ve yalnızca tam fotoğrafta tek dedektör geçişi; ayrıca tespit edilmeyen kareler güven=1.0 ile boş gösteriliyordu | Güven eşiği 0.12/NMS 0.60; tahta fotoğrafın küçük bölümünü kaplıyorsa ikinci tahta-ROI algılama geçişi; çift geçiş kutuları birleştirme; dedektör/kare eşleme/sınıflandırma sayaçları ve boş varsayılanlara 0 güven | CI # ve gerçek telefonla aynı tahta fotoğrafında önce/sonra sayıları |

| BUG-011 | 0.4.2 iyileştirmesi / CI ve saha testi bekliyor | Dedektör 29 kutu buluyor ancak yalnızca 26'sı kareye yerleşiyor | BoardMapper tam kutu merkezini eşliyordu; uzun taşlarda bu nokta tahtaya bastıkları kareden farklı olabiliyor; dışarı taşma/çakışmalar sessizce atılıyordu | Taş kutusunun alt-orta temas noktası kullanıldı; dışarı çıkarsa merkez yedeği; dışarıda kalan ve aynı kareye çakışan kutular ayrı sayılıyor | Aynı fiziksel fotoğrafta 29 -> en az 27/28 eşleme hedefi; dışarı/çakışma sayaçları ile nedenin doğrulanması |

| BUG-012 | 0.5.0 prototipi / ilk CI #50 başarılı / son UI değişikliği CI ve saha testi bekliyor | Başlangıç konumunda tahtanın köşe modeli ana geometri kaynağıydı; kullanıcı taşlardan konum çıkarılmasını istedi | Dört dolu taş sırası ve sekiz sütun düzeni mevcut olmasına rağmen geometri hesabında kullanılmıyordu | 29+ taş kutusunun alt-orta temas noktalarından 4×8 kafes ve RANSAC homografisiyle 8×8 tahta geometrisi çıkar; kutular sınıflandırmaya yeniden kullanılır; kenar modeli yedek | Başlangıç dizilişinde aynı fotoğrafla geometri kaynağı "pieces-4x8" ve 29 tespitin en az 22'siyle uyum doğrulaması |

| BUG-014 | 0.5.1 düzeltmesi / CI ve saha testi bekliyor | Taşlardan ızgara çıkarma sırasında fotoğrafla birlikte native OpenCV kullanımı uygulamayı kapatabilir | Önceki ImageAnalysis bileşeninin constructor'ında OpenCVLoader.initLocal() çağrılıyordu; 0.5.0'da analyzer kaldırılınca taş-first path OpenCV'yi başlatmadan Mat/Calib3d kullanıyordu. UnsatisfiedLinkError normal Exception yakalayıcısından kaçabilir. Ayrıca büyük fotoğraf geçici Mat bellek tüketimini büyütüyordu. | OpenCV başlatması PhysicalBoardRecognizer'e açıkça taşındı; decode 1400px, detector 1100px; LinkageError/OOM ayrı hata mesajları | Fotoğraf akışı gerçek telefonda crash olmadan çalışmalı; hata varsa aşama mesajı ve Logcat ile kesinleştir |
