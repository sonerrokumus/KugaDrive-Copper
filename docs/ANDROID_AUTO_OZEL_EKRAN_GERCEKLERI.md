# Android Auto özel KUGA ekranı: teknik gerçekler

## Resmî Android for Cars yolu

Google'ın Android for Cars App Library yaklaşımında araç ana makinesi uygulamanın ekranını serbestçe çizdirmiyor. Uygulama, ilan ettiği desteklenen kategoriye uygun şablonlar üzerinden içerik sağlar. Desteklenen kategoriler arasında MEDIA, NAVIGATION, POI, IOT, WEATHER, MESSAGING ve CALLING bulunur.

Bu nedenle mevcut MediaBrowserService ile Android Auto'da müzik kataloğu görünmesi beklenen davranıştır. Resmî medya kategorisi, telefondaki KUGA Compose/XML ekranını veya keyfî bir hız göstergesi dashboard'unu araç ekranına aynen yansıtmaz.

## Mola/Fermata yaklaşımı

Mola/Fermata'nın kullandığı özel projection yöntemi, resmî Car App Library şablonlarından farklı ve destek garantisi olmayan bir yoldur. Bu yaklaşımın Android Auto sürümü, Google Play hizmetleri, uygulama yükleme kaynağı ve SYNC 3 ana makinesiyle uyumu ayrı ayrı doğrulanmalıdır.

## Uygulanacak güvenli sıra

1. Bu depodaki normal telefon uygulamasını derlenebilir ve temiz bir temel hâline getir.
2. Mola kaynak kodunda yalnızca Android Auto projection giriş noktalarını ve gerekli lisansları incele.
3. Kökeni/lisansı doğrulanmamış `aauto.aar` veya başka kapalı ikili dosyayı ekleme.
4. Tek ekranlı, işlevsiz bir KUGA test ekranı ile gerçek araçta görünürlük/bağlantı testini yap.
5. Yalnızca test başarılı olursa hız ve müzik gibi işlevleri özel ekrana taşımayı değerlendir.

## Kapsam dışı

TV, IPTV, tarayıcı, video kataloğu, ekran yansıtma, root, Xposed, Shizuku ve erişilebilirlik tabanlı dokunma enjeksiyonu bu projeye alınmayacaktır.

## Sonuç

Özel KUGA dashboard hedefi teknik olarak araştırılabilir; ancak resmî Android Auto API'leriyle desteklenen, serbest tasarımlı tam ekran bir arayüz olarak sunulamaz. Mola'nın gayriresmî projection yolu bir deneysel prototip olarak ele alınmalıdır.
