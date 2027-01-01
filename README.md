# Satranç Asistanı

Gerçek fiziksel satranç tahtasını telefon kamerasıyla takip etmeyi amaçlayan Android uygulaması. Uygulama içinde sanal satranç oyunu bulunmayacaktır.

## Sürüm 0.3.2

- Android kamera önizlemesi (CameraX).
- Deneysel tahta dış sınırı algılama ve takip.
- Algılanan köşelerden 512×512 perspektif düzeltilmiş tahta görüntüsü üretme.
- Düzeltilmiş görüntüyü gelecekteki cihaz içi taş tanıma modeli için PNG olarak sunma.
- İç sanal tahta koordinat eşlemesinde Beyaz/Siyah bakış yönü düzeltmesi.
- Satranç konum eşlemesi ve FEN öneki için JUnit testleri.
- GitHub Actions üzerinde birim testleri ve debug APK derlemesi.

**Henüz mevcut değil:** Eğitilmiş taş tanıma modeli, otomatik ve güvenilir oyun durumu çıkarımı, fiziksel hamle takibi, Stockfish analizi ve AR hamle önerileri. Dış sınır algılaması deneysel olup farklı gerçek tahtalarda ayrıca test edilmelidir.

## Derleme

GitHub Actions, `main` dalına push, `main` hedefli pull request veya elle başlatma durumunda önce `testDebugUnitTest`, ardından `assembleDebug` çalıştırır. Artifact adı: `satranc-asistani-debug-apk`.

## Geliştirme ilkeleri

- Her aşama test edilmeden sonraki aşamaya geçilmez.
- Çalışan özellikler onaysız değiştirilmez.
- Hatalar `docs/BUG_LOG.md` dosyasında numaralandırılır.
- İlerleme `docs/SESSION_LOG.md` dosyasına kaydedilir.
- Model güveni yetersizse uygulama tahmin yürütmek yerine belirsizlik göstermelidir.
