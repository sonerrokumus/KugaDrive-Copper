# KugaDrive Copper Edition — Mola/Fermata değerlendirmesi

## Karar (31 Aralık 2026)

Mola APK'sını yeniden imzalayıp yeniden dağıtmak veya decompile edilmiş Mola'ya özel sınıfları doğrudan kopyalamak bu projenin geliştirme tabanı olmayacak.

- İncelenen Mola APK: package `me.app.fermataX.auto.mola`, version `4.8.5`, versionCode `485`.
- APK'da `dashboard_fragment.xml`, `dashboard_car_hero_tile.xml`, `dashboard_car_tile.xml` ve 9 DEX dosyası bulundu.
- Decompile çıktısı yaklaşık kaynak görünümüdür; orijinal kaynak kod değildir. JADX bazı sınıfları çözememiştir.
- Fermata'nın resmî GitHub deposu GPL-3.0 lisanslıdır: https://github.com/AndreyPavlenko/Fermata
- Mola'ya özel değişikliklerin tam kaynak kodunun kamuya açık olduğu doğrulanamadı. Mola'ya özel kod, görsel ve marka varlıkları lisans/izin doğrulanmadan kopyalanmayacak.
- GPL kapsamındaki kaynak kullanılırsa lisans, telif ve değişiklik bildirimleri korunacak; dağıtılan türev sürümün kaynak kodu GPL şartlarına uygun sunulacak.

## Mevcut KugaDrive-Copper durumu

Mevcut repo zaten:
- `com.kugadrive.copper` uygulama kimliğini,
- `MainCarActivity` araç ekranı prototipini,
- `KugaMediaService` medya servisini,
- `aauto.aar` için Mola/Fermata türevi SDK indirme görevini
içeriyor.

Bu, Mola'nın tam uygulama kaynak kodunun projeye entegre edildiği anlamına gelmez. Mevcut AAR, tek başına Mola'nın ana ekranını, Shizuku masaüstünü veya tüm oynatıcı özelliklerini sağlamaz.

## Uygulama sırası

1. Mevcut KugaDrive projesinin temiz derlemesini ve araç ekranı girişini doğrula.
2. Araç ekranında ilk açılış görünümünü Kuga Copper ana sayfası yap; yalnızca Medya menüsü etkin olsun.
3. Medya ekranında yerel müzik ve radyo akışını test et; mevcut Android Auto medya servisini koru.
4. Fermata GPL kaynak kodunu ayrı bir kaynak tabanı/alt proje olarak değerlendir; bağımlılık ve modül sınırlarını belirlemeden mevcut uygulama kimliğini veya çalışan medya servisini değiştirme.
5. Kullanıcının sağladığı/onayladığı Ford Kuga fotoğrafını ana ekran varlığı olarak ekle.
6. Her aşamada GitHub Actions APK derlemesi ve gerçek SYNC 3 testi yap.

## Kapsam dışı

- TV / IPTV
- Mola'nın kapalı veya kaynağı doğrulanmamış özel kodunu kopyalamak
- Kullanıcı onayı olmadan araç görseli üretmek veya genel araç görseli kullanmak
- Çalışan medya ve SYNC bağlantısını tek seferde değiştirmek

## İlk kabul ölçütü

SYNC 3'te KugaDrive açıldığında Kuga Copper ana ekranı görünür; Medya seçildiğinde radyo ve yerel müzik listesi açılır. Diğer menüler ilk sürümde pasif/gizli kalır.
