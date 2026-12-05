BÜRT PC CONTROL — BİLGİSAYARI KAPAT (Android) v1.0

Uygulama adı: Bilgisayarı Kapat

ÇALIŞMA
- İlk açılışta bilgisayarın özel yerel IPv4 adresini ve BÜRT PC Control erişim anahtarını ister.
- Bilgiler Android uygulama alanında saklanır (yedekleme kapalı).
- Sonraki açılışlarda PC ajanına HTTP POST /api/shutdown isteği gönderir.
- İstek X-Burt-Token başlığı ile doğrulanır.
- PC ajanı doğru yanıt verirse Windows 10 saniyelik gecikmeyle kapanmayı başlatır.
- Uygulama içerisinde yeniden deneme ve bağlantı ayarlarını değiştirme seçenekleri vardır.

GEREKSİNİMLER
- Windows PC'de BÜRT PC Control tepsi uygulaması çalışıyor olmalı.
- PC ajanı TCP 8765 portunda dinliyor olmalı.
- Telefon ve PC aynı yerel ağda olmalı.
- Güvenlik anahtarı Windows PC'deki %LOCALAPPDATA%\BurtPCControl\access.key dosyasının içeriği olmalıdır.
- PC IP adresi BÜRT PC Control tepsi simgesinin Bağlantı Bilgileri bölümünden bulunabilir.

GEMINI
Uygulamayı yükledikten sonra Gemini'ye:
“Bilgisayarı Kapat uygulamasını aç.”
diyebilirsin. Gemini uygulamayı başlatırsa kapatma komutu otomatik gönderilir.

ÖNEMLİ
- Kapatma komutu PC'ye ulaştığında Windows 10 saniye sonra kapanır.
- Bu uygulama PC'yi açmaz; açma için ayrı “Bilgisayarımı Aç” WoL APK'sı kullanılır.
- Uygulamayı açmak, kayıtlı PC'ye kapatma komutu göndermek anlamına gelir. Yanlışlıkla açmamak için Gemini komutunu dikkatli kullan.
- Yalnızca kendi bilgisayarını ve güvendiğin ev ağını yönetmek için kullan.
- Modemde port yönlendirmesi açma.


APK build workflow: .github/workflows/build-kapat-apk.yml
