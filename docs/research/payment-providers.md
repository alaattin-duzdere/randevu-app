# Ödeme Sağlayıcıları Araştırma Raporu (Randevu-App)

> **Tarih:** Aralık 2026  
> **Kapsam:** Faz 1 (B2B SaaS Üyelik/Abonelik Tahsilatları) ve Gelecek Faz 2 (B2C Randevu Ödemeleri / Pazaryeri) için Türkiye ve global ödeme sağlayıcılarının teknik, ticari, yasal ve mimari değerlendirmesi.  
> **Hedef Yığın:** Java 25, Spring Boot 4.0.1, PostgreSQL, Redis, Maven (`RestClient` + Port/Adapter mimarisi, `BigDecimal(10,2)`, ISO 4217 varsayılan `TRY`, UTC `Instant`).

---

## 1. Yönetici Özeti (Executive Summary)

Randevu-App'in iki farklı ödeme akışı **hukuki, teknik ve ürün kısıtları bakımından birbirinden keskin biçimde ayrılır**:

1. **Faz 1 — B2B SaaS Abonelikleri (İşletme Sahibi → Randevu-App):** Aylık/yıllık tekrarlayan planlar, deneme süreleri (trial), plan yükseltme/düşürme (upgrade/downgrade), kıstelyevm (proration), başarısız ödeme kurtarma (dunning) ve faturalandırma/vergi.
2. **Faz 2 — B2C Randevu Ödemeleri (Müşteri → İşletme):** Ön ödeme, kapora, iptal/no-show ücreti, iade ve çok satıcılı pazaryeri (sub-merchant) hakediş/komisyon dağıtımı.

### Temel Bulgular

* **Tek bir sağlayıcı bugün hem Türkiye merkezli şirketi, hem küresel vergi uyumunu, hem de Türkiye B2C randevu pazaryerini tek başına mükemmel çözemiyor:**
  * **Türkiye + Global SaaS (en düşük vergi yükü):** [**Paddle (Paddle Billing)**](https://developer.paddle.com/), Türkiye merkezli şirketleri satıcı olarak destekleyen, `TRY` ve Türkçe (`tr`) ödeme deneyimi sunan, 200+ ülkede KDV/VAT/Sales Tax yükünü **Merchant of Record (MoR)** olarak üstlenen en olgun küresel çözümdür. Ancak [Acceptable Use Policy](https://www.paddle.com/legal/acceptable-use-policy) gereği **yalnızca yazılım/SaaS içindir**; Faz 2 fiziksel randevu pazaryeri ödemelerinde **kesinlikle kullanılamaz**.
  * **Türkiye Odaklı B2B SaaS + Yerel e-Fatura + Gelecek Pazaryeri:** [**iyzico**](https://docs.iyzico.com/) (Abonelik API + ayrı Pazaryeri API) ve [**PayTR**](https://dev.paytr.com/) (Kart Saklama/Tekrarlayan Ödeme + Platform Transfer/Pazaryeri), TCMB lisanslı yerli PSP'ler olarak Türkiye'de TROY, yerel banka taksitleri ve e-Fatura/e-Arşiv uyumunu doğrudan sağlar. Ancak iyzico Abonelik API'de otomatik proration ve farklı periyotlar arası (ör. aylık → yıllık) doğrudan yükseltme kısıtları vardır; PayTR'de ise yönetilen bir abonelik motoru ve resmi Java SDK yoktur.
  * **Lemon Squeezy — ELENDİ (Kapanıyor):** Temmuz 2024'te Stripe tarafından satın alınan Lemon Squeezy, **16 Kasım 2026'da yeni kayıtları kapatmış** ve **31 Mart 2027'de kalıcı olarak kapanacağını** duyurmuştur ([Lemon Squeezy Migration](https://www.lemonsqueezy.com/)). Halefi olan [**Stripe Managed Payments**](https://docs.stripe.com/payments/managed-payments) ise Türkiye merkezli şirketleri desteklememektedir.
  * **Stripe & PayPal — Doğrudan Türkiye Şirketi İçin Kapalı:** [**Stripe**](https://stripe.com/global) Türkiye'de kurulu şirketlere doğrudan hesap açmamaktadır (kullanım için ABD/AB/UK gibi desteklenen bir ülkede şirket — ör. [Stripe Atlas](https://stripe.com/atlas) — gerekir). [**PayPal**](https://www.paypal.com/tr/webapps/mpp/home) ise 6 Haziran 2016'dan bu yana Türkiye faaliyetlerini askıda tutmaktadır.
  * **Craftgate — Ölçeklenme / Çoklu POS Katmanı:** [**Craftgate**](https://craftgate.io/) bir PSP değil, **Ödeme Orkestrasyonu** platformudur (Türk banka POS'ları, iyzico, PayTR, Stripe vb. tek API'de). Aktif resmi Java SDK'sına (`io.craftgate:craftgate:1.0.87`) sahiptir; ancak aylık sabit platform bedeli + orkestrasyon ücreti modeli nedeniyle erken aşama MVP yerine hacim büyüdüğünde veya çoklu POS/hibrit (TR + Stripe) aşamasında devreye alınmalıdır.

---

## 2. Sağlayıcı Bazlı Detaylı İnceleme

### 2.1 Türkiye Merkezli PSP'ler (Payment Service Providers)

#### A. iyzico

* **Şirket & Lisans Uygunluğu:** Türkiye'de yerleşik şahıs, LTD ve AŞ şirketleri doğrudan başvurabilir; TCMB lisanslı ödeme kuruluşudur ([iyzico](https://www.iyzico.com/)).
* **Abonelik API (Faz 1):** Ürün (`products`) ve fiyatlandırma planı (`pricing-plans`) hiyerarşisi ile çalışır ([iyzico Docs](https://docs.iyzico.com/)).
  * *Deneme Süresi (`trialPeriodDays`):* Desteklenir; deneme başlangıcında kart doğrulaması için 1 TL çekim/provizyon yapılıp iade edilir ([iyzico Docs](https://docs.iyzico.com/)).
  * *Plan Değişikliği (`Upgrade Subscription`):* `POST /v2/subscription/subscriptions/{subscriptionReferenceCode}/upgrade` endpoint'i ile `NOW` (hemen) veya `NEXT_PERIOD` (sonraki dönem), `useTrial` ve `resetRecurrenceCount` parametreleri desteklenir ([iyzico Docs](https://docs.iyzico.com/)).
  * *Önemli Kısıtlar:* (1) Yeni plan **aynı ürüne** ve **aynı ödeme aralığına** (`paymentInterval` ve `paymentIntervalCount`) sahip olmalıdır; yani aylıktan yıllığa doğrudan upgrade kısıtlıdır. (2) Stripe Billing / Paddle düzeyinde dakika/saniye bazlı otomatik **proration** (kıstelyevm) hesabı resmi dokümantasyonda yer almaz. (3) Abonelik tahsilatları Non-3DS yürütülür. (4) **Pazaryeri iş modelinde doğrudan Abonelik ürünü kullanılamaz** ([iyzico Docs](https://docs.iyzico.com/)).
  * *Dunning / Retry:* Başarısız periyodik çekimde abonelik `UNPAID` statüsüne düşer; webhook ile gelen `orderReferenceCode` kullanılarak `Retry Subscription Payment` servisi tetiklenebilir ([iyzico Docs](https://docs.iyzico.com/)).
* **Pazaryeri API (Faz 2):** Alt üye işyeri (`subMerchantKey`) kayıt (`onboarding`) API'si, sepet kalemi bazlı satıcı tutarı (`subMerchantPrice`) ve komisyon ayrıştırması, escrow/onay ve hızlı hakediş aktarımı sunar ([iyzico Pazaryeri](https://www.iyzico.com/isim-icin/pazaryeri-cozumu), [iyzico Docs](https://docs.iyzico.com/)).
* **Uluslararası Kartlar, Para Birimleri & TROY:** Visa, Mastercard ve **TROY** tam desteklidir; 7 büyük banka kart ailesinde (Bonus, World, Maximum, CardFinans, Paraf, Axess, Advantage) taksit sunar ([iyzico Fiyatlandırma](https://www.iyzico.com/isim-icin/fiyatlandirma)). Genel altyapıda `TRY`, `USD`, `EUR`, `GBP`, `NOK`, `CHF`; abonelik planlarında `TRY`, `USD`, `EUR` desteklenir. **Kritik kural:** Yabancı para birimindeki ödeme/abonelik işlemlerinde yalnızca yabancı banka kartları kullanılabilir ([iyzico Docs](https://docs.iyzico.com/)).
* **Webhook & Güvenlik:** HTTP POST JSON bildirimi; `2xx` yanıt alınamazsa 15 dakikada bir toplam **3 deneme** yapılır. Abonelik event tipleri: `subscription.order.success` ve `subscription.order.failure`. Panelden aktif edilen `X-IYZ-SIGNATURE-V3` header'ı ile imza doğrulaması desteklenir ([iyzico Docs](https://docs.iyzico.com/)).
* **Resmi Java SDK & Java 25 / Spring Boot 4 Uyumu:** `com.iyzipay:iyzipay-java:2.0.142` (`Java 1.8+`, `gson` ve `commons-lang3` bağımlılığı; dahili HTTP wrapper kullanır) ([GitHub: iyzipay-java](https://github.com/iyzico/iyzipay-java)). Java 25 üzerinde doğrudan kullanılabilir ancak SDK'nın `gson` bağımlılığının Spring Boot 4 / Jackson ekosisteminden izole biçimde yalnızca `infrastructure/adapter/iyzico/` altında kapsüllenmesi ve entegrasyon testiyle doğrulanması gerekir.
* **Fiyatlandırma:** Başlangıç/yıllık sabit ücret yok; standart kurumsal Sanal POS komisyonu **%4,29 + 0,25 TL / işlem** seviyesindedir (hacim/kampanya ile değişir) ([iyzico Fiyatlandırma](https://www.iyzico.com/isim-icin/fiyatlandirma)). Abonelik yönteminde ilk 3 ay sonrası aylık paket ücreti (ör. 199 TL) uygulanabilmektedir ([iyzico Abonelik](https://www.iyzico.com/isim-icin/abonelik-yontemi)). *Not: Pazaryeri ve döviz/yurt dışı kart özel komisyon oranları kamuya açık sabit tabloda yer almamakta, işletme hacmine göre satış teklifiyle belirlenmektedir.*

---

#### B. PayTR

* **Şirket & Lisans Uygunluğu:** Türkiye'de yerleşik şirketlerle doğrudan çalışır; TCMB lisanslı ödeme kuruluşudur ([PayTR](https://www.paytr.com/sanal-pos)).
* **Ödeme Entegrasyon Modelleri:** PCI-DSS kapsamını azaltan **iFrame API** (`/odeme/api/get-token` + `iframeResizer`) ve **Direkt API** sunar ([PayTR Docs](https://dev.paytr.com/)). İstek güvenliği `merchant_salt` ve `merchant_key` ile `HmacSHA256` + Base64 `paytr_token` üretimine dayanır ([PayTR Docs](https://dev.paytr.com/)).
* **Tekrarlayan Ödeme & Kart Saklama (Faz 1):** PayTR'de Stripe/Paddle/iyzico benzeri hazır bir "plan/abonelik yönetim motoru" (plan kataloğu, trial, upgrade, proration, otomatik dunning) **yoktur**. Bunun yerine **Kart Saklama / CAPI** servisiyle `utoken` (kullanıcı) ve `ctoken` (kart) üretilir; periyodik çekimler (`Non-3D`) işletmenin kendi zamanlayıcısı (ör. Spring Scheduler / job kuyruğu) üzerinden `https://www.paytr.com/odeme` adresine POST atılarak gerçekleştirilir ([PayTR Docs](https://dev.paytr.com/)). Bu model maksimum esneklik (kendi proration/retry mantığınız) verir ancak ciddi geliştirme ve bakım maliyeti doğurur.
* **Pazaryeri API (Faz 2):** **Platform Transfer** (`Transfer Talimatı Ver`) API'si, çoklu sepet, güvenli havuz (escrow), parçalı/tam iade ve Fraudar yapay zekâ tabanlı sahtecilik önleme sistemi sunar ([PayTR Pazaryeri](https://www.paytr.com/pazaryeri-cozumu), [GitHub: paytr](https://github.com/paytr)).
* **Uluslararası Kartlar, Para Birimleri & TROY:** `TRY`, `USD`, `EUR`, `GBP` destekli; Visa, Mastercard, (onay ile) Amex ve **TROY** kartları destekler; geniş yerli banka taksit ağı (Bonus, Axess, Maximum, World, CardFinans, Paraf, Bankkart, Advantage, Sağlam Kart) sunar ([PayTR Sanal POS](https://www.paytr.com/sanal-pos)).
* **Webhook / Bildirim URL:** Ödeme sonucu Bildirim URL'ine HTTP POST (`merchant_oid`, `status`, `total_amount`, `hash`) ile gönderilir. Hash doğrulaması sonrası sunucunun mutlaka düz metin **`OK`** yanıtı dönmesi gerekir; aksi halde PayTR bildirimi tekrarlar ([PayTR Docs](https://dev.paytr.com/)).
* **Resmi Java SDK Durumu:** **Resmi bir Java SDK yoktur.** PayTR'ın [resmi GitHub organizasyonu](https://github.com/paytr) PHP modülleri ve `paytr-postman` koleksiyonu sağlar. Ancak API yüzeyi sade form-POST + HMAC-SHA256 olduğu için Randevu-App'in mevcut `RestClientConfig` altyapısıyla dış bağımlılıksız, Java 25 uyumlu ince bir adapter yazmak pratiktir.
* **Fiyatlandırma:** Başvuru, entegrasyon, aylık/yıllık sabit aidat ve işlem başı sabit ücret yoktur; uzun valörle **%2,19'dan başlayan** oranlar duyurulmaktadır ([PayTR Sanal POS](https://www.paytr.com/sanal-pos)). *Not: Sektör, valör, yurt dışı kart ve pazaryeri net komisyon oranları kamuya açık sabit listede paylaşılmamakta, ön başvuru sonrası teklif ile verilmektedir.*

---

#### C. Craftgate (Ödeme Orkestrasyonu)

* **Konumlandırma:** Craftgate kendi başına bir sanal POS veya ödeme kuruluşu **değildir**; bankaların sanal POS'larını, **iyzico**, **PayTR**, **Stripe** ve alternatif ödeme yöntemlerini tek API ve tek panel arkasında birleştiren bir **Ödeme Orkestrasyonu Platformudur** ([Craftgate](https://craftgate.io/), [Craftgate Docs](https://developer.craftgate.io/)).
* **Temel Özellikler:**
  * *Akıllı Yönlendirme (Smart Routing) & Autopilot:* İşlemi en düşük komisyonlu POS'a yönlendirme, banka/PSP kesintisinde otomatik başka POS'a aktarma ([Craftgate](https://craftgate.io/)).
  * *Sağlayıcıdan Bağımsız Kart Saklama & Tekrarlayan Ödeme:* PCI-DSS Seviye 1 kapalı devre kart saklama (`cardToken`) ile abonelik/tekrarlayan ödemeleri tek bir PSP'ye kilitlenmeden (vendor lock-in olmadan) yürütme olanağı ([Craftgate Docs](https://developer.craftgate.io/)). *Not: SaaS faturalama/vergi (MoR) veya hazır Customer Portal sunmaz; abonelik yaşam döngüsü orkestrasyonu Randevu-App'te kalır.*
  * *Pazaryeri (Marketplace):* Alt üye işyeri (sub-merchant), komisyon, hakediş ve escrow akışlarını destekler ([Craftgate Docs](https://developer.craftgate.io/)).
  * *Çoklu Para Birimi:* Bağlanan POS/gateway yetenekleri ölçüsünde çoklu para birimi desteği ([Craftgate Docs](https://developer.craftgate.io/)).
* **Resmi Java SDK, Idempotency & Webhook:**
  * Aktif sürdürülen resmi Java SDK: `io.craftgate:craftgate:1.0.87` (Aralık 2026 sürümü, `Java 1.8+`) ([GitHub: craftgate-java-client](https://github.com/craftgate/craftgate-java-client)).
  * *Idempotency:* `POST`, `PATCH`, `DELETE` isteklerinde `x-idempotency-key` header'ı (SDK `headerOptions.idempotencyKey`) yerleşik desteklenir ([GitHub: craftgate-java-client](https://github.com/craftgate/craftgate-java-client)).
  * *Webhook Doğrulama:* SDK içinde `craftgate.hook().isWebhookVerified(merchantHookKey, incomingSignature, webhookData)` (`x-craftgate-signature`) yerleşik olarak gelir ([GitHub: craftgate-java-client](https://github.com/craftgate/craftgate-java-client)).
* **Fiyatlandırma:** POS komisyonu banka/PSP sözleşmenize göre ödenir; Craftgate ayrıca **aylık sabit platform ücreti ve/veya işlem başına orkestrasyon hizmet bedeli** alır. *Not: Net paket fiyatları kamuya açık değildir; demo/teklif modeli uygulanır ([Craftgate](https://craftgate.io/)).*

---

### 2.2 Global Merchant of Record (MoR) — SaaS Abonelikleri

#### D. Paddle (Paddle Billing)

* **Türkiye Desteği & Hakediş (Payout):** **Türkiye tamamen desteklenir.** Türkiye merkezli yazılım/SaaS şirketleri satıcı olarak onaylanabilir ve 200+ ülke/bölgeye (yaptırımlı bölgeler hariç) satış yapabilir ([Paddle Developer Docs](https://developer.paddle.com/), [Paddle](https://www.paddle.com/)).
  * *Payout Yöntemleri:* Türkiye'ye **Banka Havalesi (SWIFT/Wire)** veya **Payoneer** üzerinden ödeme yapılır. Minimum çekim eşiği **100 USD**'dir (aylık döngü: ayın 1'inde kesinleşir, 2–15'i arasında gönderilir). Uluslararası SWIFT transferlerinde **15 USD** sabit ücret (ve yerel/aracı banka kesintileri) oluşabilir ([Paddle Developer Docs](https://developer.paddle.com/)).
* **Abonelik Motoru (Paddle Billing — Faz 1):**
  * *Proration:* Plan yükseltme/düşürme/kalem ekleme işlemlerinde **dakika bazlı** otomatik kıstelyevm (`proration_billing_mode`: `prorated_immediately` vb.) ([Paddle Developer Docs](https://developer.paddle.com/)).
  * *Trials, Customer Portal & Dunning:* Ücretsiz/ücretli denemeler, fatura indirme ve kart güncelleme için hazır **Customer Portal** ve başarısız tahsilatlarda (genellikle 30 günlük pencerede) makine öğrenimi destekli **Dunning / Retain** kurtarma akışları sunar ([Paddle Developer Docs](https://developer.paddle.com/)).
* **TRY & Çoklu Para Birimi:** `TRY` dahil 30+ para birimi (`TRY` 2 ondalık basamak; API'de en küçük birim string olarak gönderilir, ör. `10.00 TRY` = `"1000"`). Ülkeye özel `TRY` fiyat geçersiz kılma (price override) ve checkout/e-postalar için **`locale: "tr"`** Türkçe arayüz desteği bulunur ([Paddle Developer Docs](https://developer.paddle.com/)). *Sınırlılık: Yerel Türk banka taksitleri ve TROY desteği yerli PSP'ler kadar kapsamlı değildir.*
* **MoR Vergi Yönetimi:** Yasal satıcı (Merchant of Record) Paddle'dır; 200+ ülke/bölgede KDV, AB VAT, ABD Sales Tax, GST hesaplama, tahsilat, beyan ve ödemesini; ayrıca fraud/chargeback yönetimini üstlenir ([Paddle](https://www.paddle.com/pricing)).
* **API, Webhook & Java SDK Durumu:**
  * Modern REST/JSON API + OpenAPI spesifikasyonu ([Paddle OpenAPI](https://developer.paddle.com/sdks/specs/openapi)).
  * **Resmi Java SDK yoktur**; resmi backend SDK'ları yalnızca **Node.js, Python, Go ve PHP** içindir ([Paddle SDKs](https://developer.paddle.com/sdks/libraries), [GitHub: PaddleHQ](https://github.com/PaddleHQ)). Frontend için `Paddle.js` kullanılır. Spring Boot 4'te `RestClient` (+ isteğe bağlı OpenAPI kod üretimi) ile temiz entegrasyon kurulabilir.
  * *Webhooks:* `Paddle-Signature` header'ı (`ts=<timestamp>;h1=<hmac_sha256>`) ve replay saldırılarına karşı varsayılan 5 saniye zaman damgası doğrulaması ([Paddle Developer Docs](https://developer.paddle.com/)).
* **Fiyatlandırma:** Sabit aylık ücret yok; şeffaf **%5 + 0,50 USD / işlem** (vergi uyumu, fraud, chargeback, dunning dahil; yüksek hacimde özel kurumsal fiyatlama) ([Paddle Pricing](https://www.paddle.com/pricing)).
* **Kritik Ürün / İş Modeli Kısıtı (AUP):** Paddle yalnızca **yazılım, B2B/B2C SaaS, dijital indirme ve oyunlar** için kullanılabilir. Fiziksel ürünler, **insan/fiziksel hizmetler** (kuaför, klinik, spor salonu randevusu vb.) ve standart çok satıcılı fiziksel hizmet pazaryerleri [Acceptable Use Policy](https://www.paddle.com/legal/acceptable-use-policy) kapsamında **desteklenmez**. Yani **Faz 1 (SaaS)** için çok güçlü, **Faz 2 (B2C Randevu Ödemeleri)** için **kullanılamaz**.

---

#### E. Lemon Squeezy (KRİTİK: Kapanış / Sunset Durumu)

* **Güncel Durum (Aralık 2026):** Temmuz 2024'te Stripe tarafından satın alınan Lemon Squeezy, bağımsız platformunu **sonlandırma (sunset)** kararı almıştır ([Lemon Squeezy](https://www.lemonsqueezy.com/)).
  * **16 Kasım 2026:** Yeni mağaza ve kullanıcı kayıtları **kalıcı olarak kapatıldı**.
  * **2 Aralık 2026:** Mevcut uygun mağazalar için Stripe Managed Payments geçiş aracı (`app.lemonsqueezy.com/migration`) açıldı.
  * **31 Mart 2027:** **Kalıcı Kapanış (Hard Sunset)** — tüm tahsilat ve abonelik yenilemeleri uzatma olmaksızın durdurulacak ([Lemon Squeezy](https://www.lemonsqueezy.com/)).
* **Tarihsel Referans & Neden Elenmeli:** Geçmişte Türkiye'yi desteklese de (`%5 + 0,50 USD` taban + `%1,5` ABD dışı kart + `%0,5` abonelik = uluslararası abonelikte efektif **`%7 + 0,50 USD`**) ([Lemon Squeezy Pricing](https://www.lemonsqueezy.com/pricing)), artık yeni proje kabul etmemektedir. Yerine önerilen [**Stripe Managed Payments**](https://docs.stripe.com/payments/managed-payments) ise Türkiye merkezli şirketleri desteklemediği için **Randevu-App yol haritasından tamamen çıkarılmalıdır**.

---

### 2.3 Global PSP'ler

#### F. Stripe

* **Türkiye Şirketi Desteği:** **HAYIR.** Türkiye, Stripe'ın resmi desteklenen ülkeler listesinde (`stripe.com/global`) **yer almamaktadır** ([Stripe Global](https://stripe.com/global)). Türkiye'de kurulu bir şirket doğrudan Stripe hesabı açamaz, yerel TRY banka ödemesi (payout) alamaz ve Stripe'ın yeni MoR ürünü [**Stripe Managed Payments**](https://docs.stripe.com/payments/managed-payments) (standart `%3,5` + standart işlem ücreti) kapsamına da giremez.
* **Türk Kurucular İçin Yasal Şirket Yolu:** Stripe kullanabilmek için desteklenen bir ülkede (ör. ABD, İngiltere, AB) tüzel kişilik kurulması gerekir. [**Stripe Atlas**](https://stripe.com/atlas) tek seferlik **500 USD** karşılığında ABD Delaware C-Corp veya LLC kurulumu, EIN ve kayıtlı temsilci sağlar; ancak ABD muhasebe/vergi beyan yükümlülüğü ve Türkiye'ye kâr/gelir transferi vergilendirmesi doğurur.
* **Stripe Billing (Faz 1 — SaaS):** Saniye hassasiyetinde otomatik **proration**, ücretsiz/ücretli denemeler, ML tabanlı **Smart Retries** (dunning), hazır **Customer Portal** ile sektörün teknik referansıdır ([Stripe Billing Docs](https://docs.stripe.com/billing)).
* **Stripe Connect (Faz 2 — Pazaryeri):** Standard / Express / Custom alt satıcı modelleriyle mükemmel pazaryeri altyapısı sunar ([Stripe Connect Docs](https://docs.stripe.com/connect)); **ancak** hem platformun hem de alt satıcıların (connected accounts) Stripe tarafından desteklenen ülkelerde bulunması gerekir. Dolayısıyla **Türkiye'deki berber/salon/kliniklere doğrudan yerel TRY Connect hakedişi dağıtılamaz**.
* **Stripe Tax:** 80+ ülkede (Türkiye dahil — B2C dijital hizmetlerde ilk satıştan itibaren %20 KDV eşiği takibi) otomatik vergi hesaplar ([Stripe Tax Docs](https://docs.stripe.com/tax)). *Önemli ayrım:* Klasik Stripe + Stripe Tax bir **MoR değildir**; vergi kaydı ve beyan yükümlülüğü yine satıcı şirkete aittir.
* **TRY & Çoklu Para Birimi:** `try` (en küçük birim: kuruş, `10.00 TRY = 1000`) dahil 135+ para biriminde tahsilat destekler ([Stripe Currencies](https://docs.stripe.com/currencies)).
* **Resmi Java SDK, Idempotency & Webhooks:**
  * `com.stripe:stripe-java:35.0.0` — **Java 8, 11, 17, 21 ve Java 25 LTS** sürümleri resmen desteklenir ([GitHub: stripe-java](https://github.com/stripe/stripe-java)).
  * `Idempotency-Key` header'ı ile 24 saatlik güvenli yeniden deneme önbelleği ([Stripe Idempotent Requests](https://docs.stripe.com/api/idempotent_requests)).
  * `Webhook.constructEvent(payload, sigHeader, secret)` (`Stripe-Signature` HMAC doğrulaması); teslim edilemeyen webhook'lar **3 güne kadar** exponential backoff ile tekrar denenir ([Stripe Webhooks](https://docs.stripe.com/webhooks)).
* **Fiyatlandırma (ABD hesabı referansı):** Standart kart `%2,9 + 0,30 USD` (uluslararası kart/döviz dönüşümü ek ücretli) + **Stripe Billing `%0,7`** + (opsiyonel) **Stripe Tax `%0,5`** (veya aylık 90 USD'den başlayan Tax Complete katmanları) + **Stripe Connect** (Standard ücretsiz; özel fiyatlandırmada aktif hesap başı `2 USD/ay` + `%0,25` payout ücreti) ([Stripe Pricing](https://stripe.com/pricing)).

#### G. PayPal (Kapsam Dışı Teyidi)

* **Türkiye Durumu:** BDDK lisans reddi ve veri yerelleştirme şartları nedeniyle PayPal **6 Haziran 2016** tarihinden beri Türkiye'deki faaliyetlerini durdurmuştur ([PayPal Türkiye](https://www.paypal.com/tr/webapps/mpp/home)). Türkiye'de yerleşik kişi ve şirketler PayPal hesabı açamaz ve ödeme alamaz.
* **Kapsam Kararı:** Randevu-App için doğrudan entegrasyon adayı **değildir**. Yalnızca yurt dışındaki SaaS alıcılarının PayPal ile ödeme yapmak istemesi halinde, **Paddle** gibi bir MoR üzerinden dolaylı alıcı ödeme yöntemi olarak sunulabilir.

---

## 3. Regülasyon, Vergi ve Güvenlik Kontrol Listesi

### 3.1 Türkiye Düzenlemeleri (TCMB / 6493 Sayılı Kanun)

* **Yetkili Kurum:** 6493 sayılı Ödeme ve Menkul Kıymet Mutabakat Sistemleri, Ödeme Hizmetleri ve Elektronik Para Kuruluşları Hakkında Kanun kapsamındaki lisanslama ve denetim yetkisi BDDK'dan **TCMB**'ye devredilmiştir ([TCMB Mevzuat](https://www.tcmb.gov.tr/), [Mevzuat Bilgi Sistemi](https://www.mevzuat.gov.tr/)).
* **Faz 1 (SaaS Abonelikleri):** Kendi yazılım aboneliğinizi sattığınız için ödeme kuruluşu lisansı gerekmez; TCMB lisanslı bir PSP (iyzico/PayTR) veya yurt dışı MoR (Paddle) ile çalışılır.
* **Faz 2 (B2C Randevu Ödemeleri / Pazaryeri):** Müşteriden randevu bedeli tahsil edip işletmeye aktarmak 6493 sayılı Kanun kapsamında **ödeme hizmetidir**.
  * Lisanssız şekilde kendi banka hesabınızda havuz tutup alt işletmelere para dağıtmak Kanun m. 28 uyarınca **hapis ve adli para cezası** riski taşır.
  * Kanun m. 12/2-b'deki *"ticari temsilci istisnası"* yalnızca gerçek pazarlık/alım-satım temsil yetkisi bulunan yapılar için dar yorumlanır ve son 12 ayda aracılık edilen **toplam satış tutarı 50 Milyon TL'yi** aşanlarda her yıl Ocak ayında TCMB'ye bildirim yükümlülüğü vardır ([TCMB İş Modelleri Rehberi](https://www.tcmb.gov.tr/)).
  * **Doğru Mimari:** Faz 2'de fon akışını mutlaka TCMB lisanslı bir kuruluşun **Pazaryeri / Alt Üye İşyeri (Sub-merchant + Escrow)** altyapısı (iyzico Pazaryeri, PayTR Platform Transfer veya Craftgate üzerinden lisanslı PSP) ile kurun; alt işletme parası Randevu-App'in kendi işletme hesabına hiç girmemelidir.

### 3.2 3D Secure & PCI-DSS v4.0.1 (SAQ-A)

* **3D Secure (CIT vs MIT):** İlk kart kaydı/tahsilatında (Customer Initiated Transaction — CIT) 3DS / Dinamik 3DS kullanılması Türkiye'de kullanıcı güveni ve chargeback koruması açısından kritik önemdedir. Periyodik abonelik yenilemeleri (Merchant Initiated Transaction — MIT) ise kart saklama/tokenization üzerinden Non-3DS yürütülür.
* **PCI-DSS v4.0.1 & SAQ-A:** Kredi kartı verileri (PAN/CVV) **asla** Randevu-App backend'ine (Spring Boot) ulaşmamalıdır. Sağlayıcının **Hosted Checkout / iFrame / Paddle.js / Stripe Elements** çözümleri kullanıldığında en hafif uyumluluk seviyesi olan **SAQ-A** kapsamına girilir ([PCI Security Standards Council](https://www.pcisecuritystandards.org/)).
* **v4.0.1 İstemci Tarafı Dikkat Noktası:** PCI DSS v4.0/4.0.1 ile iFrame gömen üst ödeme sayfalarında **Madde 6.4.3** (sayfada çalışan tüm script'lerin envanteri/yetkilendirmesi/bütünlüğü) ve **Madde 11.6.1** (HTTP başlıkları ve ödeme sayfası içeriği için değişiklik/kurcalama tespiti — Magecart koruması) yükümlülükleri önem kazanmıştır ([PCI SSC](https://www.pcisecuritystandards.org/)). Tam yönlendirmeli Hosted Checkout (ayrı sağlayıcı sayfası) kullanmak bu yüzey alanını daha da daraltır.

### 3.3 Vergi & Faturalandırma (Türkiye e-Belge vs MoR vs Uluslararası)

| Model | Yasal Satıcı | Türkiye İçi Faturalama & KDV | Yurt Dışı B2C/B2B Vergi Yükü (AB VAT / ABD Sales Tax) |
| :--- | :--- | :--- | :--- |
| **TR Şirketi + Yerli PSP (iyzico / PayTR)** | Randevu-App (TR) | Her abonelik için GİB **e-Fatura / e-Arşiv** kesilir ([GİB e-Belge](https://ebelge.gib.gov.tr/)); yerli satışta %20 KDV. | **Tamamen Randevu-App sorumluluğunda.** AB B2C satışları için **Non-Union OSS** kaydı ([EU Taxation & Customs](https://taxation-customs.ec.europa.eu/)), AB B2B'de VAT ID doğrulamalı **Reverse Charge**; ABD'de eyalet *economic nexus* eşikleri takibi gerekir. |
| **TR Şirketi + Global MoR (Paddle)** | Paddle (MoR) | Son kullanıcıya faturayı Paddle keser. Randevu-App, Paddle'dan aldığı toplu hakediş için Paddle'a tek hizmet ihracatı faturası keser. *(Uyarı: TR'deki B2B işletmeler yerli e-Fatura isteyebilir ve yabancı faturada KDV2/stopaj sorusu yaşayabilir — mali müşavir teyidi şarttır.)* | **Tamamen Paddle sorumluluğunda.** 200+ ülke/bölgede KDV/VAT/GST/Sales Tax hesaplama, tahsilat ve beyanını Paddle yapar. |
| **Yabancı Şirket (ABD/AB) + Stripe** | Yabancı Şirket | TR'deki bireylere (B2C) satışta ilk satıştan itibaren GİB **3 No.lu KDV Beyannamesi (%20)** doğar ([GİB Digital Service](https://www.digitalservice.gib.gov.tr/)). TR'deki şirketlere (B2B) satışta Türk alıcı **2 No.lu KDV** (sorumlu sıfatıyla) beyan eder. | Stripe Tax yalnızca hesaplar/raporlar; AB OSS ve ABD Sales Tax kayıt/beyanları şirketin sorumluluğundadır (Stripe Managed Payments alınırsa ABD/AB şirketi üzerinden MoR çözülebilir). |

---

## 4. Kapsamlı Karşılaştırma Matrisi

| Kriter | iyzico | PayTR | Craftgate *(Orkestrasyon)* | Paddle *(MoR)* | Lemon Squeezy *(MoR)* | Stripe | PayPal |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **TR Şirketi Desteği** | **Evet** (TCMB lisanslı) | **Evet** (TCMB lisanslı) | **Evet** (bağlı POS/PSP gerekir) | **Evet** (SWIFT / Payoneer payout) | **Kapanıyor** (yeni kayıt kapalı) | **Hayır** (ABD/AB/UK şirketi gerekir) | **Hayır** (2016'dan beri askıda) |
| **Global / Çoklu Para Birimi** | `TRY, USD, EUR, GBP, NOK, CHF` *(dövizde sadece yabancı kart)* | `TRY, USD, EUR, GBP` + yabancı kart | Bağlı POS/PSP'lere göre çoklu döviz | **30+ para birimi (`TRY` dahil)**, 200+ ülke, `tr` locale | `TRY` gösterim, USD bazlı *(31.03.2027 sunset)* | **135+ para birimi (`try` dahil)** | TR kapalı |
| **TROY & Yerli Taksit** | **Tam** (TROY + 7 kart ailesi) | **Tam** (TROY + 9 kart ailesi) | **Tam** (bağlı TR POS/PSP ile) | Yok / sınırlı (global kartlar) | Yok | Yok (yerel TR taksiti yok) | Yok |
| **Abonelik Motoru (Faz 1)** | **Orta** (Plan, trial, retry var; proration & periyot değişimi kısıtlı) | **Temel** (Yalnızca Kart Saklama CAPI; scheduler sizde) | **Orta** (Sağlayıcı bağımsız kart saklama; faturalama/portal yok) | **Çok Güçlü** (Dakika bazlı proration, trial, dunning, portal) | Güçlüydü *(kapanıyor)* | **Çok Güçlü** (Saniye bazlı proration, Smart Retries, portal) | Kapsam dışı |
| **Pazaryeri / Faz 2 Randevu** | **Evet** (Pazaryeri API — *Abonelik ile birlikte kullanılamaz*) | **Evet** (Platform Transfer + Escrow) | **Evet** (Alt satıcı/escrow orkestrasyonu) | **Hayır** (AUP gereği fiziksel hizmet/pazaryeri yasak) | **Hayır** (dijital ürün only + kapanıyor) | **Evet** (Stripe Connect — *TR alt satıcı desteklemez*) | Kapsam dışı |
| **Vergi / Uyum** | PSP (e-Fatura & global vergi sizde) | PSP (e-Fatura & global vergi sizde) | Orkestrasyon (vergi sizde) | **Tam MoR** (200+ ülke KDV/VAT/Sales Tax) | MoR *(kapanıyor)* | PSP + Stripe Tax (hesaplama) / Managed Payments *(TR yok)* | Kapsam dışı |
| **Java SDK & Java 25 / SB 4** | Resmi SDK `2.0.142` (`Java 8+`, `gson`) | **Resmi SDK yok** (`RestClient` ile kolay) | Resmi SDK `1.0.87` (`Java 8+`, aktif) | **Resmi SDK yok** (`RestClient` + OpenAPI) | Resmi SDK yok *(kapanıyor)* | Resmi SDK `35.0.0` (**Java 25 LTS** destekli) | Kapsam dışı |
| **Webhook & Idempotency** | `X-IYZ-SIGNATURE-V3`, 3 deneme (15 dk) | HMAC hash + `"OK"` yanıtı | `x-craftgate-signature` + `x-idempotency-key` | `Paddle-Signature` (HMAC + 5 sn tolerans) | HMAC *(kapanıyor)* | `Stripe-Signature`, 3 gün retry + `Idempotency-Key` | Kapsam dışı |
| **Fiyatlandırma (Kamuya Açık)** | ~%4,29 + 0,25 TL (+ abonelik paket bedeli); pazaryeri/döviz teklif | %2,19'dan başlayan *(valör/hacim teklifi)* | Aylık sabit + işlem başı orkestrasyon *(teklif)* | **%5 + 0,50 USD** (+ 15 USD SWIFT) | %5+0,50 (intl sub: %7+0,50) *(kapanıyor)* | %2,9+0,30 + Billing %0,7 + Tax %0,5 *(ABD ref.)* | Kapsam dışı |

---

## 5. Randevu-App İçin Karar Senaryoları ve Öneri

### Senaryo A: Türkiye Öncelikli B2B SaaS (TR Şirketi, Yerli e-Fatura & Taksit/TROY)
* **Hedef:** İlk 12–18 ayda müşterilerin büyük çoğunluğu Türkiye'deki berber, kuaför, güzellik merkezi, klinik ve spor salonları olacak; işletmeler gider göstermek için Türk e-Fatura/e-Arşiv isteyecek.
* **Öneri:** **iyzico (Abonelik API)** ile başlayın.
  * *Neden:* En hızlı entegrasyon, TROY ve yerel banka kartları uyumu, TCMB lisansı ve hazır abonelik planı/trial/retry akışı.
  * *Dikkat Edilecek Mimari Önlem:* iyzico'nun otomatik proration ve farklı periyotlar arası (aylık ↔ yıllık) upgrade kısıtını baştan kabul edin; ilk aşamada plan değişikliğini `NEXT_PERIOD` veya eski aboneliği dönem sonunda iptal + yeni plan başlatma akışıyla sadeleştirin.
  * *Alternatif:* Komisyon optimizasyonu çok kritikse ve abonelik/dunning motorunu kendi domain'inizde tam kontrolle yazmayı göze alıyorsanız **PayTR Kart Saklama (CAPI)** seçilebilir.

### Senaryo B: Türkiye + Global B2B SaaS (TR Şirketi, Sıfır Uluslararası Vergi Operasyonu)
* **Hedef:** İlk günden AB, İngiltere, ABD ve diğer ülkelerdeki işletmelere de SaaS satılacak; ekip küçük ve her ülkede KDV/VAT/Sales Tax kaydı yönetmek istemiyor.
* **Öneri:** **Paddle (Paddle Billing)** ile başlayın.
  * *Neden:* Lemon Squeezy kapandığı ve Stripe Managed Payments TR'yi desteklemediği için Aralık 2026 itibarıyla Türkiye merkezli bir şirketin küresel MoR olarak kullanabileceği en olgun ve risksiz seçenektir. `TRY` + Türkçe checkout + dakika bazlı proration + Customer Portal + Dunning tek pakette gelir.
  * *Ticari Not:* Türkiye'deki kurumsal/LTD müşterilerin yurt dışı Paddle faturası (KDV2/giderleştirme) konusundaki hassasiyetini mali müşavir ve pilot müşterilerle erken doğrulayın.

### Senaryo C: Uzun Vadeli Hibrit Yol Haritası (TR + Global SaaS + Faz 2 B2C Randevu Pazaryeri) — *Önerilen Strateji*
Randevu-App'in ürün vizyonu (hem Türkiye hem global, ileride randevu ödemeleri) için en sağlıklı strateji **iki akışı ve iki coğrafyayı port seviyesinde ayırmaktır**:

1. **Faz 1a (İlk Lansman — TR Ağırlıklıysa):** `ISubscriptionBillingPort` arkasında **iyzico** (TR işletmeleri için yerli fatura + TROY) **veya** global hızlı açılış öncelikliyse **Paddle**.
2. **Faz 1b (TR + Global Ölçeklenme):** Ülke/para birimine göre yönlendirme — Türkiye'deki işletmeler için **iyzico** (veya PayTR), yurt dışı işletmeler için **Paddle** (TR şirketi kalacaksa) veya **Stripe Billing** (ABD/AB şirketi açıldıysa).
3. **Faz 2 (B2C Randevu Ödemeleri / Kapora / No-Show):**
   * **Türkiye'deki işletmeler için:** TCMB 6493 uyumu nedeniyle **iyzico Pazaryeri** veya **PayTR Platform Transfer** (Paddle burada AUP gereği kullanılamaz).
   * **Ölçek / Çoklu POS + Global Pazaryeri Aşaması:** Birden fazla Türk banka POS'u + yurt dışı işletmeler için Stripe Connect devreye girdiğinde üst orkestrasyon katmanı olarak **Craftgate** değerlendirilebilir.

---

## 6. Randevu-App İçin Hexagonal / Port-Adapter Mimari Tasarım Önerisi

Mevcut kod tabanındaki `integration/location/port/IGeocodingPort` → `infrastructure/adapter/locationiq/LocationIqAdapter` ve `config/RestClientConfig` desenleriyle tam uyumlu mimari ayrım aşağıdaki gibi kurgulanmalıdır:

### 6.1 İki Ayrı Outbound Port

SaaS abonelik yaşam döngüsü ile B2C randevu tahsilatı/pazaryeri dağıtımı asla tek bir "God Interface" altında birleştirilmemelidir:

```text
apps/backend/src/main/java/RandevuApp/
├── domain/
│   └── subscription/                  # Saf domain: Subscription, SubscriptionPlan, BillingInvoice, WebhookEvent
│       ├── controller/                # SubscriptionController, PaymentWebhookController
│       ├── service/                   # ISubscriptionService, ISubscriptionDomainService (immutable Params)
│       └── repository/
├── integration/
│   ├── billing/port/                  # Faz 1: B2B SaaS Abonelik Portu
│   │   └── ISubscriptionBillingPort.java
│   └── payment/port/                  # Faz 2: B2C Randevu & Pazaryeri Portu
│       └── IMarketplacePaymentPort.java
└── infrastructure/
    └── adapter/
        ├── iyzico/                    # IyzicoBillingAdapter (+ ileride IyzicoMarketplaceAdapter)
        ├── paddle/                    # PaddleBillingAdapter (Spring RestClient tabanlı)
        ├── paytr/                     # PayTrAdapter (Spring RestClient + HMAC-SHA256)
        └── stripe/                    # StripeBillingAdapter (stripe-java izole katmanı)
```

* **`ISubscriptionBillingPort` sorumlulukları:** Checkout oturumu başlatma (`createCheckoutSession`), plan değiştirme (`changePlan`), abonelik iptali (`cancelSubscription`), self-servis portal linki üretme (`createCustomerPortalUrl`) ve gelen webhook'u doğrulayıp sağlayıcıdan bağımsız domain olayına (`NormalizedBillingEvent`) dönüştürme.
* **`IMarketplacePaymentPort` (Faz 2) sorumlulukları:** Alt üye işyeri kaydı (`onboardSubMerchant`), randevu ön ödeme/kapora oturumu (`createAppointmentPayment`), hizmet tamamlanınca hakediş/escrow onayı (`approvePayout`), iptal/no-show kesintili veya tam iade (`refundPayment`).

### 6.2 Sağlayıcıdan Bağımsız Domain Modeli & Snapshot Bütünlüğü

* `domain/subscription` içindeki entity'ler `BaseEntity` (`@SQLRestriction("is_deleted = false")`) miras almalı; sağlayıcıya özgü SDK sınıflarını (`com.stripe.*`, `com.iyzipay.*`) **asla** import etmemelidir.
* Önemli alanlar:
  * `provider` (`BillingProvider` enum: `IYZICO`, `PADDLE`, `PAYTR`, `STRIPE`),
  * `externalCustomerId`, `externalSubscriptionId`, `externalPlanId`,
  * **Snapshot alanları:** `amount` (`BigDecimal(10,2)`), `currency` (ISO 4217 — `CurrencyCodeUtil`), `billingInterval`, `currentPeriodStart` / `currentPeriodEnd` (UTC `Instant`),
  * Kendi iç durum makineniz (`TRIALING`, `ACTIVE`, `PAST_DUE`, `CANCELED`, `EXPIRED`).

### 6.3 Webhook Güvenliği, Idempotency ve Hata Yönetimi

1. **Ham Gövde (Raw Body) Üzerinden İmza Doğrulama:** Webhook controller'ı JSON deserialize etmeden önce ham `byte[]` / `String` gövdeyi okuyarak sağlayıcı imzasını sabit zamanlı (`MessageDigest.isEqual`) doğrulamalıdır (`X-IYZ-SIGNATURE-V3`, `Paddle-Signature`, `Stripe-Signature`, `x-craftgate-signature`, PayTR HMAC hash). Geçersiz imzada `BaseApiException` (HTTP `401`/`400`) dönülmelidir.
2. **Webhook Inbox / Idempotency Tablosu:** Tüm sağlayıcılar *at-least-once* teslimat yapar. PostgreSQL'de `billing_webhook_events` tablosu üzerinde `(provider, external_event_id)` **UNIQUE** kısıtı tanımlanmalı; gelen olay önce tekil olarak kaydedilmeli, zaten işlendiyse yan etki oluşturmadan hızlıca `200 OK` (PayTR için düz metin `"OK"`) dönülmelidir.
3. **Outbound Idempotency:** Her mantıksal ödeme/abonelik isteği için deterministik UUID üretilmelidir (Stripe `Idempotency-Key`, Craftgate `x-idempotency-key`, iyzico `conversationId`, PayTR benzersiz `merchant_oid`).
4. **Java 25 & Spring Boot 4.0.1 Uyumu:**
   * **Paddle** ve **PayTR** için üçüncü parti/topluluk SDK'larına bağımlı olmak yerine mevcut `RestClientConfig` (`RestClient.Builder`) üzerinden sade HTTP adapter'ları yazmak bakım riskini sıfırlar.
   * **Stripe** (`stripe-java:35.0.0`) Java 25 LTS'i resmen destekler; **iyzico** (`2.0.142`) ve **Craftgate** (`1.0.87`) `Java 8+` uyumludur ve `infrastructure/adapter/` katmanında izole edilmelidir.

---

## 7. Doğrulanamayan / Teklif Gerektiren Hususlar

Birincil resmi kaynaklarda kamuya açık olarak yayımlanmayan ve entegrasyon öncesi ilgili sağlayıcılardan yazılı teklif/teyit alınması gereken kalemler:

1. **iyzico Pazaryeri & Yurt Dışı Kart/Döviz Komisyon Oranları:** Standart kurumsal oranlar kamuya açık olmakla birlikte, pazaryeri alt üye işyeri kesintileri, yabancı kart/döviz işlem komisyonları ve güncel abonelik modülü aylık paket ücreti işletme hacmine göre satış ekibinden teklif gerektirir.
2. **PayTR Net Komisyon Tablosu:** Yalnızca taban oran (%2,19'dan başlayan) paylaşılmakta; valör süresi, taksit, yurt dışı kart ve pazaryeri (Platform Transfer) net oranları ön başvuru sonrası verilmektedir.
3. **Craftgate Paket Fiyatları:** Aylık sabit platform ücreti ve işlem başına orkestrasyon bedeli kamuya açık değildir; hacim ve POS sayısına göre teklif (demo) gerektirir.
4. **Paddle + TR B2B Müşteri Vergi Pratiği:** Paddle'ın Türkiye merkezli satıcılara SWIFT/Payoneer payout'u ve 200+ ülkede MoR işleyişi doğrulanmıştır; ancak Türkiye içindeki KDV mükellefi B2B işletmelerin (salon/klinik) Paddle faturasını giderleştirirken karşılaşacağı KDV2/stopaj pratiği mutlaka yetkili bir Mali Müşavir ile teyit edilmelidir.

---

## 8. Kaynaklar (Primary Sources)

### Türkiye Merkezli PSP & Orkestrasyon
* iyzico Geliştirici Dokümantasyonu (Abonelik, Pazaryeri, Webhook, Para Birimleri): https://docs.iyzico.com/
* iyzico Fiyatlandırma: https://www.iyzico.com/isim-icin/fiyatlandirma
* iyzico Abonelik Yöntemi: https://www.iyzico.com/isim-icin/abonelik-yontemi
* iyzico Pazaryeri Çözümü: https://www.iyzico.com/isim-icin/pazaryeri-cozumu
* iyzico Resmi Java SDK (`com.iyzipay:iyzipay-java`): https://github.com/iyzico/iyzipay-java
* PayTR Geliştirici Dokümantasyonu (iFrame API, Direkt API, Kart Saklama/Tekrarlayan Ödeme, Bildirim URL): https://dev.paytr.com/
* PayTR Sanal POS & Fiyatlandırma Bilgileri: https://www.paytr.com/sanal-pos
* PayTR Pazaryeri Çözümü: https://www.paytr.com/pazaryeri-cozumu
* PayTR Resmi GitHub (`paytr-postman` & modüller): https://github.com/paytr
* Craftgate Ürün & Orkestrasyon Platformu: https://craftgate.io/
* Craftgate Geliştirici Portalı: https://developer.craftgate.io/
* Craftgate Resmi Java SDK (`io.craftgate:craftgate`): https://github.com/craftgate/craftgate-java-client

### Global MoR & PSP
* Paddle Developer Portal (Paddle Billing, Supported Countries, Currencies, Proration, Webhooks, Payouts): https://developer.paddle.com/
* Paddle Official SDKs & OpenAPI Specs: https://developer.paddle.com/sdks/libraries & https://developer.paddle.com/sdks/specs/openapi
* Paddle Pricing: https://www.paddle.com/pricing
* Paddle Acceptable Use Policy: https://www.paddle.com/legal/acceptable-use-policy
* Paddle GitHub Organization: https://github.com/PaddleHQ
* Lemon Squeezy Platform & Sunset / Migration Duyurusu: https://www.lemonsqueezy.com/ & https://docs.lemonsqueezy.com/
* Lemon Squeezy Pricing: https://www.lemonsqueezy.com/pricing
* Stripe Global Supported Countries: https://stripe.com/global
* Stripe Pricing (Payments, Billing, Connect, Tax): https://stripe.com/pricing
* Stripe Atlas: https://stripe.com/atlas
* Stripe Docs — Currencies, Billing, Connect, Tax, Webhooks, Idempotent Requests, Managed Payments:
  * https://docs.stripe.com/currencies
  * https://docs.stripe.com/billing
  * https://docs.stripe.com/connect
  * https://docs.stripe.com/tax
  * https://docs.stripe.com/webhooks
  * https://docs.stripe.com/api/idempotent_requests
  * https://docs.stripe.com/payments/managed-payments
* Stripe Resmi Java SDK (`com.stripe:stripe-java`): https://github.com/stripe/stripe-java
* PayPal Türkiye Duyuru / Durum: https://www.paypal.com/tr/webapps/mpp/home

### Regülasyon, Güvenlik ve Vergi
* TCMB — Ödeme Hizmetleri Mevzuatı (6493 sayılı Kanun, Yönetmelikler ve İş Modelleri Rehberi): https://www.tcmb.gov.tr/
* Mevzuat Bilgi Sistemi (6493 sayılı Kanun): https://www.mevzuat.gov.tr/
* PCI Security Standards Council (PCI DSS v4.0.1 & SAQ A): https://www.pcisecuritystandards.org/
* GİB — Elektronik Hizmet Sunucularına Özel KDV Mükellefiyeti (3 No.lu KDV): https://www.digitalservice.gib.gov.tr/
* GİB — e-Belge (e-Fatura / e-Arşiv): https://ebelge.gib.gov.tr/
* European Commission — Directorate-General for Taxation and Customs Union (EU VAT / One Stop Shop - OSS): https://taxation-customs.ec.europa.eu/
