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
