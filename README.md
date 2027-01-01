# Satranç Asistanı

Gerçek fiziksel satranç tahtasını telefon kamerasıyla takip etmeyi amaçlayan Android uygulaması. Uygulama içinde sanal satranç oyunu bulunmayacaktır.

## Sürüm 0.3.4

- Android kamera önizlemesi ve deneysel canlı tahta sınırı arama.
- Yüksek kaliteli tek fotoğraf çekip tahta sınırını fotoğraf üzerinden tekrar arama.
- Otomatik algılama başarısızsa fotoğraf üzerinde dört köşeyi elle seçme.
- Seçilen köşelerden 512×512 perspektif düzeltilmiş tahta görüntüsü oluşturma.
- Canlı kamera karelerinden de gelecekteki model için normalize PNG görüntü üretme.
- Beyaz/Siyah oyuncu bakış yönü için sanal tahta koordinat eşlemesi düzeltmesi.
- Satranç konumu için JUnit testleri ve PR üzerinde derleme/test kontrolü.

**Henüz mevcut değil:** Eğitilmiş taş tanıma modeli, otomatik ve güvenilir oyun durumu çıkarımı, fiziksel hamle takibi, Stockfish analizi ve AR hamle önerileri. Tahta sınırı araması deneysel olup farklı gerçek tahtalarda test edilmelidir.

## Fotoğrafla deneme

Canlı arama tahtayı bulamazsa **FOTOĞRAF ÇEK VE ANALİZ ET** seçeneğini kullan. Otomatik tespit başarısızsa **KÖŞELERİ ELLE SEÇ** düğmesiyle tahtanın dört köşesine sırayla dokun ve **TAHTAYI DÜZELT** seçeneğini kullan. Bu adım yalnızca tahta geometrisini düzeltir; taşları henüz tanımaz.

## Derleme

GitHub Actions, `main` dalına push, `main` hedefli pull request veya elle başlatma durumunda önce `testDebugUnitTest`, ardından `assembleDebug` çalıştırır. Artifact adı: `satranc-asistani-debug-apk`.

## Geliştirme ilkeleri

- Her aşama test edilmeden sonraki aşamaya geçilmez.
- Çalışan özellikler onaysız değiştirilmez.
- Hatalar `docs/BUG_LOG.md` dosyasında numaralandırılır.
- İlerleme `docs/SESSION_LOG.md` dosyasına kaydedilir.
- Model güveni yetersizse uygulama tahmin yürütmek yerine belirsizlik göstermelidir.
