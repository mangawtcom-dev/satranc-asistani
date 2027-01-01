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
