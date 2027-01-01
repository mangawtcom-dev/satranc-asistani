# Yol Haritası

- [x] Aşama 0: Android proje iskeleti ve bulut APK iş akışı
- [ ] Aşama 1: Kamera önizlemesi ve gerçek telefonda kamera/izin testleri
- [ ] Aşama 2: Tahta köşelerini ve perspektifi güvenilir biçimde otomatik algılama
  - [ ] 2.4: Başlangıç dizilişinde taş tabanlarından 4×8 kafesle tahta geometrisi çıkarma (prototip kodlandı, CI #50 geçti; saha testi bekliyor)
  - [x] 2.1: Algılanan köşelerden 512×512 perspektif düzeltilmiş iç görüntü üretme altyapısı
  - [ ] 2.2: Farklı gerçek tahtalarda sınır algılama ve yön doğrulaması
  - [x] 2.3: Tek fotoğraf üzerinden yeniden algılama ve manuel dört köşe yedeği
- [ ] Aşama 3: Taş tanıma modelini Android'e bağlama ve ölçme
  - [x] 3.1: Fotoğraftan fiziksel köşe/taş dedektörü + 12 sınıf classifier + FEN entegrasyon prototipi (CI #44 geçti; saha doğrulaması bekliyor)
  - [ ] 3.2: Modeli kullanıcının fiziksel tahtasında ölçme ve yanlış kareleri düzeltme
- [ ] Aşama 4: Canlı hamle durumunu izleme ve satranç kuralları
- [ ] Aşama 5: Stockfish analizi ve Türkçe açıklama
- [ ] Aşama 6: Kamera üzerinde renkli hamle/taktik katmanları
- [ ] Aşama 7: Çevrimdışı kullanım, performans ve sürüm testleri

## Geçiş kuralı

Bir aşamanın kabul testleri tamamlanmadan sonraki aşamaya başlanmaz. Perspektif düzeltme altyapısının eklenmiş olması, tahtanın her gerçek kamera görüntüsünde doğru bulunduğunu kanıtlamaz.
