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
