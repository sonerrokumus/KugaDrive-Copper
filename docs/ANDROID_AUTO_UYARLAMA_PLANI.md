# Android Auto uyarlama planı

## 1. Ön denetim
- Mevcut KugaDrive deposundaki Gradle yapılandırmasını, manifesti, servisleri ve ekranları incele.
- İmzalama bilgileri, API anahtarları ve parolaların kaynak kodda bulunmadığını doğrula.
- Mola/Fermata kaynak kodundaki Android Auto giriş noktalarını ve lisans bildirimlerini incele.
- `aauto.aar` gibi ikili bağımlılıkları kökeni, SHA-256 değeri, lisansı ve uyumluluğu doğrulanmadan kullanma.

## 2. Minimal Android Auto prototipi
- Yalnızca araçta tek bir statik KUGA test ekranı açmayı hedefle.
- TV, IPTV, tarayıcı, video, ekran yansıtma ve medya katalog kodlarını taşıma.
- Prototipin resmi Android Auto desteği dışında kalabileceğini açıkça belgele.
- Derleme başarısı ile gerçek araç ekranında çalışmayı ayrı kabul et.

## 3. Gerçek cihaz doğrulaması
- Telefon: Xiaomi Mi 10T Pro, Android 12, root yok.
- Araç: Ford Kuga 2017, SYNC 3.
- Android Auto bağlantısı kablolu.
- Önce uygulamanın Android Auto'da görünüp görünmediğini, ardından özel ekranın açılıp açılmadığını test et.
- Görünmüyorsa uygulama özelliklerini taşımaya devam etmeden uyumluluk engelini araştır.

## 4. KUGA özelliklerinin entegrasyonu
Uyumluluk doğrulandıktan sonra mevcut KugaDrive işlevlerini tek tek entegre et:
- GPS hız göstergesi, mesafe, ortalama hız ve en yüksek hız.
- Yerel müzik listesi ve MediaSession medya kontrolleri.
- Mevcut ayarlar ve bakır tema.
- Mevcut video kilidi davranışını yalnızca telefon uygulaması bağlamında koru; sürüş güvenliğini tehlikeye atacak araç ekranı video oynatımı ekleme.

## 5. Derleme ve teslim
- GitHub Actions ile debug APK üret.
- Her değişiklikte derleme sonuçlarını kontrol et.
- İmzalama sırlarını GitHub Actions Secrets üzerinden yönet.
- Eski uygulamanın güncellenebilirliğini bozabilecek imza/uygulama kimliği değişikliklerini plansız yapma.

## Lisans
Mola/Fermata'dan GPL-3.0 kapsamındaki kod taşınırsa ilgili telif ve lisans bildirimlerini koru ve dağıtım koşullarını yerine getir. Kapalı ikili dosyaların lisansı ayrıca doğrulanmalıdır.
