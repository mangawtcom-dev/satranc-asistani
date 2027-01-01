# Hata Günlüğü

| ID | Durum | Belirti | Neden | Çözüm | Tekrar testi |
|---|---|---|---|---|---|
| BUG-001 | Test bekliyor | Kamera/cihaz uyumluluğu doğrulanmadı | Gerçek cihaz testi henüz yapılmadı | Aşama 1 testlerini çalıştır | APK telefona kurulduğunda |

| BUG-002 | Düzeltildi / yeni derleme bekliyor | İlk GitHub Actions çalışması Android SDK kurulumunda durdu | setup-android eylemi yeni runner imajında `tools` paketini bulamadı | Önceden kurulu SDK komut satırı araçları doğrudan PATH'e eklendi | Sonraki Actions çalışması |

| BUG-003 | Düzeltildi / yeni derleme bekliyor | SDK kurulum komutunda `sdkmanager` bulunamadı | Runner adımında ANDROID_HOME değişkeni boştu | SDK yolu `/usr/local/lib/android/sdk` olarak açıkça tanımlandı | Sonraki Actions çalışması |
