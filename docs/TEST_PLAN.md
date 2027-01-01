# Test Planı

## Otomatik birim testleri

- [ ] Beyaz taraf altta iken görüntü koordinatlarının standart satranç karelerine eşlenmesi.
- [ ] Siyah taraf altta iken her iki eksenin 180° döndürülmesi.
- [ ] Başlangıç dizilişinin FEN önekinin doğrulanması.
- [ ] Boş kare sorgusunun null döndürmesi.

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
