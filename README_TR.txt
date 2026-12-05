BÜRT PC CONTROL — BİLGİSAYARIMI AÇ (Android)
================================================

NE YAPAR?
- Android uygulama adı: Bilgisayarımı Aç
- İlk açılışta Ethernet MAC adresini bir kez sorar.
- MAC adresini telefonda yerel uygulama ayarlarında saklar.
- Her sonraki açılışta, ekranı açar açmaz Wake-on-LAN magic packet gönderir.
- UDP 9 portuna hem genel yayın hem telefonun bağlı olduğu ağın IPv4 yayın adresine paket gönderir.
- Başarılı gönderimden sonra kısa süreli durum mesajı gösterip kapanır.

GEMINI KOMUTU
Önce uygulamayı telefona yükleyin. Ardından:
“Hey Google, Bilgisayarımı Aç uygulamasını aç.”
Gemini uygulamayı başlatırsa uygulama otomatik olarak WoL paketi gönderir.
Not: Gemini'nin tam olarak hangi ifadeyi kabul ettiği cihaz, dil ve sürüme göre değişebilir.

MAC ADRESİ
Windows PC'de CMD açıp `ipconfig /all` yazın.
Ethernet bağdaştırıcısındaki Physical Address / Fiziksel Adres satırını girin.
Wi-Fi MAC adresini değil, anakartın Ethernet adaptörünün MAC adresini girin.

ÖNEMLİ SINIRLAR
- Bu uygulama yalnızca WoL sinyali yollar; PC kapatma/yeniden başlatma yapmaz.
- Telefon ve PC aynı yerel ağda olmalıdır (aynı ev Wi-Fi ağı ve Ethernet LAN).
- Bilgisayarın BIOS ve Windows Ethernet kartı WoL desteği açık olmalıdır.
- Paket gönderildi mesajı PC'nin kesin açıldığı anlamına gelmez; PC açılışını modem/PC ayarları etkiler.
- MAC adresi yalnızca uygulamanın özel SharedPreferences alanında saklanır.

APK OLUŞTURMA (ANDROID STUDIO GEREKTİRMEDEN)
1. Bu ZIP'i yeni bir GitHub deposuna yükleyin.
2. GitHub deposunda Actions sekmesine girin.
3. “Build Bilgisayarımı Aç APK” iş akışını seçin.
4. Run workflow düğmesine basın.
5. İşlem bitince çıkan run kaydını açın.
6. Artifacts bölümünden Bilgisayarimi-Ac-debug-apk dosyasını indirin.
7. ZIP içindeki app-debug.apk dosyasını telefona kurun.

Bu proje kaynak koddur; bu ZIP'in içinde önceden derlenmiş APK bulunmaz.
