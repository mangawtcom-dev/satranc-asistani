# Satranç Asistanı

Gerçek fiziksel satranç tahtasını telefon kamerasıyla takip etmeyi amaçlayan Android uygulaması. Uygulama içinde sanal satranç oyunu bulunmayacaktır.

## Sürüm 0.1.0
- Android kamera önizlemesi (CameraX)
- Fiziksel tahta için 8×8 hizalama kılavuzu
- Kamera izni akışı
- GitHub Actions ile bulutta APK derleme

**Henüz mevcut değil:** Tahta köşelerini otomatik bulma, taş tanıma, hamle takibi, Stockfish analizi ve AR hamle işaretleri.

## Derleme
GitHub Actions, her main dalı güncellemesinde veya elle başlatıldığında debug APK üretir. Artifact adı: `satranc-asistani-debug-apk`.

## Geliştirme ilkeleri
- Her aşama test edilmeden sonraki aşamaya geçilmez.
- Çalışan özellikler onaysız değiştirilmez.
- Hatalar `docs/BUG_LOG.md` dosyasında numaralandırılır.
- İlerleme `docs/SESSION_LOG.md` dosyasına kaydedilir.
