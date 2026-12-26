# KugaDrive Copper

Ford Kuga 2017 SYNC 3 için KUGA COPPER EDITION Android uygulaması.

## Proje hedefi

Mevcut KugaDrive uygulamasındaki araç odaklı özellikleri koruyarak, Android Auto üzerinde özel KUGA arayüzü açılabilmesini araştırmak ve doğrulamak.

## Kapsam

- GPS hız göstergesi ve sürüş istatistikleri
- Telefonda bulunan müzikleri listeleme ve medya kontrolü
- Mevcut KugaDrive ayarları ve bakır renk teması
- Android Auto için minimal özel ekran (önce uyumluluk testi)

## Kapsam dışı

- TV / IPTV
- Web tarayıcısı ve video katalogları
- Ekran yansıtma / MediaProjection
- Root, Xposed, Shizuku veya erişilebilirlik üzerinden dokunma enjeksiyonu

## Geliştirme yaklaşımı

1. Mevcut KugaDrive kaynak kodunu ve bağımlılıklarını denetle.
2. Android Auto özel ekranı için en küçük çalışan prototipi oluştur.
3. Ford SYNC 3 + Xiaomi Mi 10T Pro (Android 12) üzerinde gerçek uyumluluğu test et.
4. Uyumluluk kanıtlandıktan sonra mevcut KUGA özelliklerini kontrollü biçimde entegre et.
5. Her aşamada GitHub Actions ile APK derle ve doğrula.

## Güvenlik ve lisans

- İmzalama anahtarları ve parolalar kaynak koda eklenmez; GitHub Actions Secrets veya güvenli yerel depolama kullanılır.
- Mola/Fermata kaynaklarından alınacak GPL-3.0 kapsamındaki kodlarda lisans ve telif bildirimleri korunur.
- Kaynağı ve lisansı doğrulanmamış kapalı ikili bağımlılıklar projeye eklenmez.
- Android Auto'nun gayriresmî projection arayüzleri desteklenmeyebilir. Çalışacağı garanti edilmez; önce prototip ile test edilir.

## Görsel varlıklar

Yalnızca kullanıcının kendi Ford Kuga fotoğrafları ve onayladığı Kuga duvar kâğıtları kullanılacaktır. Başka araç görselleri eklenmez.
