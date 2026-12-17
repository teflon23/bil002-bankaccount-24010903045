# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Berat Emiroğlu
**Öğrenci No:** 24010903045
**Tarih:** 18.12.2026
**Kısım 1 Repo URL (BankAccount):** <https://github.com/teflon23/bil002-bankaccount-24010903045>
**Kısım 2 Repo URL (Selenium + Cucumber):** <https://github.com/teflon23/bil002-selenium-cucumber-24010903045>

## Yönetici Özeti

| Ölçüt | Değer |
|-------|-------|
| Bulunan hata | **16** (H-01 … H-16); 4 Kritik, 5 Yüksek, 6 Orta, 1 Düşük |
| Testler | 163 Test ID'li JUnit metodu + 38 BDD senaryosu → **265 test koşusu** (parametreli satırlar dahil) |
| `mvn test -DexcludedGroups=hata` | **203 test, 0 hata — BUILD SUCCESS** |
| `mvn test -Dgroups=hata` | **62 test, 62'si kırmızı** (her biri bir gereksinim ihlalini yakalıyor) |
| Checkstyle (main + test) | **0 ihlal** |
| JaCoCo — `service` paketi | Dal **%100** (54/54), satır **%100** (146/146) |
| JaCoCo — proje geneli | Komut %92,5 · Dal %100 (58/58) · Satır %86,4 |
| BDD | 8 feature, 78 senaryo koşusu (60 yeşil, 18 `@hata`) |
| Postman (yerel + canlı) | 50 istek, 172 doğrulama; iki ortamda da yalnızca 12 `[HATA]` isteği kırmızı |
| JMeter | 50 kullanıcı × 60 sn — canlı: 3.808 başarılı yatırmada **3.790 TL kayıp**, transferde toplam 20.000 → 19.998; yerel: 24.950 TL kayıp (H-15) |

**Etiketleme kuralı:** Bir hatayı yakalayan her JUnit metodu `@Tag("hata")`, her Cucumber senaryosu veya Examples
bloğu `@hata` taşır. Etiket hiçbir zaman sınıf ya da feature düzeyine konmadı. Hatalar kaynak kodda **düzeltilmedi**.
`src/main/java` altına yalnızca TDD özelliği için iki yeni sınıf eklendi (Bölüm 4).

**Test izolasyonu:** Her test kendi hesabını dinamik olarak açar ve sabit hesap numarasına dayanmaz. "Olmayan hesap"
senaryolarında kullanılan `0000000000`, R-1.5 gereği hiçbir zaman üretilemeyecek bir numaradır.

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

`mvn checkstyle:check` (Checkstyle 10.17.0, repodaki `checkstyle.xml`) **0 ihlal** verdi. Şablonda
`includeTestSourceDirectory=false` olduğu için test kodu CI'da denetlenmiyor. Yine de test kodu her commit öncesi
`-Dcheckstyle.includeTestSourceDirectory=true` ile denetlendi; sonuç yine **0 ihlal**.

Checkstyle yalnızca stil denetler (satır uzunluğu, import sırası, isimlendirme, süslü parantez). İş mantığı hatalarını
göremez. Bu yüzden statik testin ikinci ayağı olarak `docs/GEREKSINIMLER.md` ile kaynak kod satır satır karşılaştırıldı
(**manuel kod incelemesi / gözden geçirme**). Bu incelemede bulunan her şüphe sonradan dinamik bir testle doğrulandı.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle 10.17.0 | — (main) | 0 ihlal | — | Kod stil açısından temiz; mantık hatalarını kapsamaz |
| 2 | Checkstyle 10.17.0 | — (test, `-Dcheckstyle.includeTestSourceDirectory=true`) | 0 ihlal | — | Yazılan 30+ test sınıfının hepsi uyumlu |
| 3 | Kod incelemesi | `AccountService.java:171` | `getBalance().longValue() * rate / 100 / 12`: kuruş kesiliyor, **tamsayı bölmesi**, HALF_UP yok | Kritik | → H-12 |
| 4 | Kod incelemesi | `AccountService.java:79` | Sınır koşulu `amount < 0` (olması gereken `<= 0`), off-by-one | Orta | → H-03, H-16 |
| 5 | Kod incelemesi | `AccountService.java:200` | `amount >= balance` (olması gereken `>`) | Orta | → H-05 |
| 6 | Kod incelemesi | `AccountService.java:216` | PREMIUM dalında `>=`, STANDARD dalında `>`: aynı kuralın iki dalı tutarsız | Orta | → H-06 |
| 7 | Kod incelemesi | `AccountService.java:93-106` | `deposit` ve `calculateInterest` `requireActive` çağırırken `withdraw` çağırmıyor | Yüksek | → H-04 |
| 8 | Kod incelemesi | `AccountService.java:193-197` | `validateTransferParties(source, target)`: `target` parametresi hiç kullanılmıyor (ölü parametre kokusu) | Yüksek | → H-08 |
| 9 | Kod incelemesi | `AccountService.java:109-130` | `fromAccount.equals(toAccount)` kontrolü yok | Yüksek | → H-09 |
| 10 | Kod incelemesi | `AccountService.java:135` | `freezeAccount` yalnızca CLOSED'u reddediyor | Orta | → H-10 |
| 11 | Kod incelemesi | `AccountService.java:154-163` | `closeAccount` içinde `balance == 0` kontrolü yok | Kritik | → H-11 |
| 12 | Kod incelemesi | `TransactionService.java:42-49` | "Günlük" toplam sorgusunda tarih koşulu yok | Yüksek | → H-07 |
| 13 | Kod incelemesi | `TransactionService.java:28-34` | `record` her zaman `SUCCESS` yazıyor; FAILED yolu yok | Düşük | → H-13 |
| 14 | Kod incelemesi | `AccountService.java:226-228`, `Account.java:24` | Rastgele numara, tekillik sorgusu yok, kolonda `unique = true` yok | Orta | → H-02 |
| 15 | Kod incelemesi | `Account.java` (sınıf) | `@Version` / kilit yok; oku-değiştir-yaz yarışı | Kritik | → H-15 |
| 16 | Kod incelemesi | `AccountController.java:48-50` | `orElse(ResponseEntity.ok(null))` | Orta | → H-14 |
| 17 | Kod incelemesi | Tüm para alanları | Parasal değerde `BigDecimal` yerine `Double` | Düşük | G-2 toleransı nedeniyle tek başına hata sayılmadı; tasarım riski. `NaN` girdisine kapı açıyor (H-16) |

---

## 2. Kara Kutu Test Vakaları

Kara kutu testleri **yalnızca `docs/GEREKSINIMLER.md`'ye bakılarak** yazıldı. Dosyalar:
`blackbox/AccountServiceBlackBoxTest.java`, `blackbox/TransferDecisionTableTest.java` ve
`blackbox/StateTransitionTest.java`. Şablondaki 20 iskelet metodun adı korunarak dolduruldu.
Her metodun Javadoc'unda Test ID'si ve gereksinim kodu bulunur.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------|----------|-------------|-------|
| EP-01 | Ad="Ayşe", STANDARD, 1.000 TL | ACTIVE, 10 haneli no, ilk hane ≠ 0 | Beklendiği gibi | ✔ |
| EP-02 | Ad = null / "" / "   " / "\t" | IllegalArgumentException (400) | Beklendiği gibi | ✔ |
| EP-03 | Tür = null / "" / "standard" / "Premium" / "GOLD" / " STANDARD" | IllegalArgumentException (400) | Beklendiği gibi | ✔ |
| EP-04 | initialBalance = null | Bakiye 0.0 | Beklendiği gibi | ✔ |
| EP-05 | initialBalance = −50 | IllegalArgumentException (400) | Hesap −50 TL bakiyeyle açıldı | ✘ |
| EP-06 | Başlangıç bakiyeli hesap açılışı | İşlem kaydı yok (R-1.7) | Beklendiği gibi | ✔ |
| EP-27 | Art arda 200 hesap | Tüm numaralar benzersiz | Beklendiği gibi | ✔ |
| EP-07 | ACTIVE, deposit 500 | Bakiye +500, DEPOSIT/SUCCESS | Beklendiği gibi | ✔ |
| EP-08 | ACTIVE, deposit 0 | IllegalArgumentException, bakiye değişmez | İstisna yok, işlem kabul edildi | ✘ |
| EP-09 | ACTIVE, deposit −50 | IllegalArgumentException | Beklendiği gibi | ✔ |
| EP-10 | FROZEN, deposit 10 | InvalidAccountStateException (409) | Beklendiği gibi | ✔ |
| EP-11 | CLOSED, deposit 10 | InvalidAccountStateException (409) | Beklendiği gibi | ✔ |
| EP-12 | Olmayan hesap, deposit | AccountNotFoundException (404) | Beklendiği gibi | ✔ |
| EP-13 | Reddedilen yatırma denemesi | 1 adet DEPOSIT/FAILED kaydı | 0 kayıt | ✘ |
| EP-14 | ACTIVE, withdraw 200 | Bakiye −200, WITHDRAWAL/SUCCESS | Beklendiği gibi | ✔ |
| EP-15 | FROZEN, withdraw 100 | InvalidAccountStateException, bakiye korunur | Para çekildi | ✘ |
| EP-16 | CLOSED, withdraw | InvalidAccountStateException (409) | InsufficientBalanceException (yanlış sınıf/kod) | ✘ |
| EP-17 | withdraw 0 / −0,01 / −100 | IllegalArgumentException | Beklendiği gibi | ✔ |
| EP-18 | Olmayan hesap, withdraw | AccountNotFoundException | Beklendiği gibi | ✔ |
| EP-19 | Reddedilen çekim denemesi | 1 adet WITHDRAWAL/FAILED kaydı | 0 kayıt | ✘ |
| EP-20 | FROZEN, faiz | InvalidAccountStateException | Beklendiği gibi | ✔ |
| EP-21 | CLOSED, faiz | InvalidAccountStateException | Beklendiği gibi | ✔ |
| EP-25 | STANDARD 12.000 / STANDARD 0 | Faiz 30,00 / 0,00 | Beklendiği gibi | ✔ |
| EP-26 | STANDARD 1.000 / PREMIUM 1.000 / PREMIUM 2.500,50 | Yeni bakiye 1.002,50 / 1.004,17 / 2.510,92 | 1.002,00 / 1.004,00 / 2.510,50 | ✘ |
| EP-28 | PREMIUM 24.000, faiz | Yeni bakiye = eski bakiye + INTEREST tutarı (R-8.4) | Beklendiği gibi | ✔ |
| EP-22 | Olmayan hesabın geçmişi | AccountNotFoundException | Beklendiği gibi | ✔ |
| EP-23 | 3 işlemli hesap | En yeniden en eskiye sıralı liste | Beklendiği gibi | ✔ |
| EP-24 | İşlemsiz, CLOSED hesap | Boş liste (hata değil) | Beklendiği gibi | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|----------|-------|-------------|----------|-------------|-------|
| BVA-13 | initialBalance | Alt sınır 0 | 0,00 | Kabul | Kabul | ✔ |
| BVA-14 | initialBalance | Alt sınır 0 | −0,01 | Red (400) | Kabul edildi | ✘ |
| BVA-01 | deposit tutarı | > 0 | 0,00 | Red (400) | Kabul edildi | ✘ |
| BVA-02 | deposit tutarı | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-03 | deposit (STANDARD) | ≤ 10.000 | 10.000,00 | Kabul | Kabul | ✔ |
| BVA-04 | deposit (STANDARD) | ≤ 10.000 | 10.000,01 / 10.001 | Red (422) | Red (422) | ✔ |
| BVA-05 | deposit (PREMIUM) | ≤ 50.000 | 50.000,00 | Kabul | Kabul | ✔ |
| BVA-06 | deposit (PREMIUM) | ≤ 50.000 | 50.000,01 | Red (422) | Red (422) | ✔ |
| BVA-15 | withdraw tutarı | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-07 | withdraw | ≤ bakiye | = bakiye (100,00) | Kabul, bakiye 0 | Red: "Yetersiz bakiye" (422) | ✘ |
| BVA-08 | withdraw | ≤ bakiye | bakiye + 0,01 | Red (422) | Red (422) | ✔ |
| BVA-09 | Günlük çekim (STANDARD) | ≤ 5.000 | 3.000 + 2.000 = 5.000,00 | Kabul | Kabul | ✔ |
| BVA-10 | Günlük çekim (STANDARD) | ≤ 5.000 | 5.000,01 | Red (422) | Red (422) | ✔ |
| BVA-11 | Günlük çekim (PREMIUM) | ≤ 20.000 | 20.000,00 | Kabul | Red: "Günlük çekim limiti aşıldı" | ✘ |
| BVA-12 | Günlük çekim (PREMIUM) | ≤ 20.000 | 20.000,01 | Red (422) | Red (422) | ✔ |
| DT-12 | transfer | ≤ kaynak bakiye | = bakiye | Kabul | Kabul | ✔ |
| BVA-20 | Kapatma bakiyesi | = 0 | 0,01 | Red (409) | Hesap kapatıldı | ✘ |

### 2.3 Karar Tablosu

**a) Transfer karar tablosu (R-4.1 … R-4.6).** K = kaynak, H = hedef; A = ACTIVE, F = FROZEN, C = CLOSED, Y = yok.

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 | K10 | K11 |
|---------------|----|----|----|----|----|----|----|----|----|-----|-----|
| **Koşul:** Kaynak durumu | A | A | F | C | A | A | A | F | A | Y | A |
| **Koşul:** Hedef durumu | A | A | A | A | F | C | (=K) | F | Y | A | A |
| **Koşul:** Kaynak ≠ hedef | E | E | E | E | E | E | **H** | E | E | E | E |
| **Koşul:** Tutar > 0 ve ≤ bakiye | E | **H** (fazla) | E | E | E | E | E | E | E | E | **H** (≤ 0) |
| **Eylem:** Sonuç | Başarılı | 422 | 409 | 409 | 409 | 409 | 400 | 409 | 404 | 404 | 400 |
| **Eylem:** Bakiyeler | −/+ tutar | değişmez | değişmez | değişmez | değişmez | değişmez | değişmez | değişmez | değişmez | değişmez | değişmez |
| Test ID | DT-01 | DT-02 | DT-03 | DT-04 | DT-05 | DT-06 | DT-07 | DT-08 | DT-09 | DT-10 | DT-11 |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✘ H-08 | ✘ H-08 | ✘ H-09 | ✔ | ✔ | ✔ | ✔ |

Ek kurallar: **DT-12** (bakiyenin tamamı transfer edilebilir, R-4.5) ✔; **DT-13** (transfer günlük çekim
limitine dahil değildir, R-4.8) ✔.

**b) Limit karar tablosu (§3: hesap türü × işlem × tutar):** `TransferDecisionTableTest.limitKararTablosu`

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 |
|---------------|----|----|----|----|----|----|
| **Koşul:** Hesap türü | STANDARD | PREMIUM | PREMIUM | STANDARD | PREMIUM | PREMIUM |
| **Koşul:** İşlem | Yatırma | Yatırma | Yatırma | Çekim (günlük) | Çekim (günlük) | Çekim (günlük) |
| **Koşul:** Tutar | 10.000,01 | 10.000,01 | 50.000,01 | 5.000,01 | 5.000,01 | 19.999,99 |
| **Eylem:** | Red 422 | Kabul | Red 422 | Red 422 | Kabul | Kabul |
| Test ID | DT-L1 | DT-L2 | DT-L3 | DT-L4 | DT-L5 | DT-L6 |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |

Tam sınır değerleri (10.000 / 50.000 / 5.000 / 20.000) BVA-03, 05, 09 ve 11'de ayrıca denendi. PREMIUM günlük
limitin tam sınırı BVA-11'de **hata** verdi (H-06).

### 2.4 Durum Geçiş Tablosu

Kaynak: GEREKSINIMLER §4.2'deki 11 satırın tamamı ve §4.3. Testler `StateTransitionTest` ile
`AccountServiceBlackBoxTest` sınıflarında. Ayrıca `hesap_durum_yonetimi.feature` aynı 11 satırı tek bir
Scenario Outline ile test eder.

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|------------------|------|----------------|-------------------|-------|
| ST-01 | ACTIVE | freeze | FROZEN | FROZEN | ✔ |
| ST-02 | ACTIVE | unfreeze | Red (409), ACTIVE | Red, ACTIVE | ✔ |
| ST-03 | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | ACTIVE (bakiye 500) | close | Red (409), ACTIVE | CLOSED (500 TL kapalı hesapta kaldı) | ✘ |
| ST-05 | FROZEN | freeze | Red (409), FROZEN | İşlem kabul edildi | ✘ |
| ST-06 | FROZEN | unfreeze | ACTIVE | ACTIVE | ✔ |
| ST-07 | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | FROZEN (bakiye 500) | close | Red (409), FROZEN | CLOSED | ✘ |
| ST-09 | CLOSED | freeze | Red (409), CLOSED | Red, CLOSED | ✔ |
| ST-10 | CLOSED | unfreeze | Red (409), CLOSED | Red, CLOSED | ✔ |
| ST-11 | CLOSED | close | Red (409), CLOSED | Red, CLOSED | ✔ |
| ST-12 | ACTIVE | freeze → unfreeze → deposit | ACTIVE, bakiye korunur, işlem açılır | Beklendiği gibi | ✔ |

![Hesap durum geçiş diyagramı: gereksinime uygun geçişler ve uygulamanın hatalı olarak izin verdiği geçişler](img/durum-gecis.svg)

### 2.5 Gereksinim İzlenebilirlik Matrisi

Aşağıdaki matris `GEREKSINIMLER.md`'deki **55 kural kodunun tamamını**, onları doğrulayan test
kimliklerine (tüm teknikler: EP, BVA, DT, ST, WB, API) ve BDD feature dosyalarına bağlar. Matris elle
yazılmadı: test metotlarının Javadoc'undaki ve feature dosyalarının başlığındaki kural kodlarından üretildi.
Testi olmayan kural **yoktur**; 21 kuralda en az bir ihlal (Bölüm 9) tespit edildi.

| Kod | Kural (özet) | JUnit testleri | BDD | Sonuç |
|---|---|---|---|---|
| G-1 | Para birimi Türk Lirası'dır (TL). En küçük birim 1 kuruştur (0,01 TL). | BVA-02 | — | Karşılanıyor |
| G-2 | Tüm tutarlar (amount, initialBalance) ondalıklı sayıdır. Ondalık … | API-13, WB-18 | — | İhlal: H-16 |
| G-3 | Tüm API yanıtları JSON formatındadır. | API-33, WB-43 | — | Karşılanıyor |
| G-4 | Bir işlem reddedildiğinde hesabın bakiyesi ve durumu hiç değişmemelidir. | DT-03, EP-08 | — | Karşılanıyor |
| G-5 | İşlem birden fazla hesabı etkiliyorsa (transfer) ya tamamı gerçekleşir ya … | DT-02, DT-03, WB-41 | transfer_islemleri | İhlal: H-15 |
| G-6 | "Gün", sunucunun yerel saatine göre 00:00:00 – 23:59:59 aralığıdır. | WB-09, WB-10, WB-11, WB-33 | para_cekme | İhlal: H-07 |
| R-1.1 | ownerName null, boş ("") veya yalnızca boşluklardan oluşuyorsa reddedilir. | API-05, EP-02 | hesap_acma | Karşılanıyor |
| R-1.2 | accountType yalnızca "STANDARD" veya "PREMIUM" olabilir (büyük harf, … | API-06, EP-03 | hesap_acma | Karşılanıyor |
| R-1.3 | initialBalance null ise bakiye 0.0 kabul edilir. | API-04, EP-04 | hesap_acma | Karşılanıyor |
| R-1.4 | initialBalance negatif ise reddedilir. 0 ve pozitif değerler kabul edilir. | API-08, BVA-13, BVA-14, EP-05 | hesap_acma | İhlal: H-01 |
| R-1.5 | Sistem benzersiz, 10 haneli bir accountNumber üretir. Hiçbir koşulda … | API-03, EP-01, EP-27, WB-24 | hesap_acma | İhlal: H-02 |
| R-1.6 | Hesap ACTIVE durumda oluşturulur. | API-03, EP-01 | hesap_acma | Karşılanıyor |
| R-1.7 | Hesap açılışı için işlem (Transaction) kaydı oluşturulmaz. | EP-06 | hesap_acma | Karşılanıyor |
| R-2.1 | Hesap mevcut değilse "hesap bulunamadı" hatası döner. | API-14, EP-12 | para_yatirma | Karşılanıyor |
| R-2.2 | amount kesinlikle sıfırdan büyük olmalıdır. amount <= 0 (0 dahil) reddedilir. | API-12, API-13, BVA-01, BVA-02, EP-08, EP-09, WB-18 | para_yatirma | İhlal: H-03, H-16 |
| R-2.3 | Hesap ACTIVE olmalıdır. FROZEN veya CLOSED hesaba yatırma reddedilir. | API-15, EP-10, EP-11 | para_yatirma | Karşılanıyor |
| R-2.4 | amount, hesap türünün tek seferlik maksimum yatırma limitini (Bölüm 3) aşamaz. | API-16, BVA-03, BVA-04 | para_yatirma | Karşılanıyor |
| R-2.5 | Başarılı işlemde: yeni bakiye = eski bakiye + amount. | API-10, EP-07, WB-40 | para_yatirma | İhlal: H-15 |
| R-2.6 | Başarılı işlemde DEPOSIT tipinde, SUCCESS durumunda işlem kaydı oluşturulur. | EP-07 | para_yatirma | Karşılanıyor |
| R-2.7 | Reddedilen denemede DEPOSIT tipinde, FAILED durumunda işlem kaydı oluşturulur. | EP-13 | para_yatirma | İhlal: H-13 |
| R-3.1 | Hesap mevcut değilse "hesap bulunamadı" hatası döner. | API-21, EP-18 | para_cekme | Karşılanıyor |
| R-3.2 | amount kesinlikle sıfırdan büyük olmalıdır. amount <= 0 reddedilir. | API-21, BVA-15, EP-17 | para_cekme | İhlal: H-16 |
| R-3.3 | Hesap ACTIVE olmalıdır. FROZEN veya CLOSED hesaptan çekim reddedilir. | API-19, EP-15, EP-16, WB-15 | para_cekme | İhlal: H-04 |
| R-3.4 | amount <= bakiye olmalıdır. Bakiyenin tamamı çekilebilir (çekim sonrası … | API-18, API-20, BVA-07, BVA-08, WB-42 | para_cekme | İhlal: H-05 |
| R-3.5 | Günlük çekim limiti (Bölüm 3) aşılamaz. | BVA-09, BVA-10, BVA-11, BVA-12, WB-08 | para_cekme | İhlal: H-06 |
| R-3.6 | Başarılı işlemde: yeni bakiye = eski bakiye − amount. | API-17, EP-14, WB-42 | para_cekme | Karşılanıyor |
| R-3.7 | Başarılı işlemde WITHDRAWAL tipinde, SUCCESS durumunda işlem kaydı … | EP-14 | para_cekme | Karşılanıyor |
| R-3.8 | Reddedilen denemede WITHDRAWAL tipinde, FAILED durumunda işlem kaydı … | EP-19 | para_cekme | İhlal: H-13 |
| R-4.1 | amount kesinlikle sıfırdan büyük olmalıdır. | API-42, DT-11 | transfer_islemleri | Karşılanıyor |
| R-4.2 | Her iki hesap da mevcut olmalıdır; biri bile yoksa "hesap bulunamadı" … | API-44, DT-09, DT-10 | transfer_islemleri | Karşılanıyor |
| R-4.3 | Her iki hesap da ACTIVE olmalıdır. Kaynak veya hedef hesap FROZEN/CLOSED … | API-45, API-46, DT-03, DT-04, DT-05, DT-06, DT-08, WB-22 | transfer_islemleri | İhlal: H-08 |
| R-4.4 | Bir hesaptan aynı hesaba transfer reddedilir (fromAccount == toAccount). | API-43, DT-07 | transfer_islemleri | İhlal: H-09 |
| R-4.5 | Kaynak hesabın bakiyesi yeterli olmalıdır (amount <= kaynak bakiye). … | API-47, DT-02, DT-12 | transfer_islemleri | Karşılanıyor |
| R-4.6 | Başarılı işlemde kaynak bakiyeden amount düşülür, hedef bakiyeye amount … | API-40, DT-01, WB-41 | transfer_islemleri | İhlal: H-15 |
| R-4.7 | Başarılı işlemde her iki hesap için de TRANSFER tipinde SUCCESS işlem … | DT-01 | transfer_islemleri | Karşılanıyor |
| R-4.8 | Transfer, günlük para çekme limitine dahil edilmez; transfer için ayrı bir … | DT-13 | transfer_islemleri | Karşılanıyor |
| R-5.1 | Hesap ACTIVE olmalıdır. Zaten FROZEN veya CLOSED olan hesap için reddedilir. | API-23, ST-05, ST-09 | hesap_durum_yonetimi | İhlal: H-10 |
| R-5.2 | Durum FROZEN yapılır. Bakiye değişmez. | API-22, ST-01, ST-12 | hesap_durum_yonetimi | Karşılanıyor |
| R-6.1 | Hesap FROZEN olmalıdır. ACTIVE veya CLOSED hesap için reddedilir. | API-24, ST-02 | hesap_durum_yonetimi | Karşılanıyor |
| R-6.2 | Durum ACTIVE yapılır. Bakiye değişmez. | API-24, ST-06, ST-12 | hesap_durum_yonetimi | Karşılanıyor |
| R-7.1 | Hesap ACTIVE veya FROZEN olmalıdır. Zaten CLOSED ise reddedilir. | API-25, ST-11 | hesap_durum_yonetimi | Karşılanıyor |
| R-7.2 | Bakiye tam olarak 0 olmalıdır. Bakiyesi olan hesap kapatılamaz (müşterinin … | API-26, BVA-20, ST-04, ST-08 | hesap_durum_yonetimi | İhlal: H-11 |
| R-7.3 | Durum CLOSED yapılır. | API-25 | hesap_durum_yonetimi | Karşılanıyor |
| R-7.4 | CLOSED son durumdur; hesap hiçbir yolla tekrar açılamaz. | ST-10 | hesap_durum_yonetimi | Karşılanıyor |
| R-8.1 | Hesap ACTIVE olmalıdır. FROZEN ve CLOSED hesaplara faiz uygulanmaz … | API-30, EP-20, EP-21 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-8.2 | Yıllık faiz oranı: STANDARD %3, PREMIUM %5. | EP-25 | faiz_ve_islem_gecmisi | İhlal: H-12 |
| R-8.3 | Aylık faiz aşağıdaki formülle hesaplanır ve kuruşa yuvarlanır (2 ondalık, … | API-29, EP-25, EP-26, WB-03, WB-04 | faiz_ve_islem_gecmisi | İhlal: H-12 |
| R-8.4 | Faiz bakiyeye eklenir. | EP-28 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-8.5 | INTEREST tipinde, SUCCESS durumunda işlem kaydı oluşturulur (amount = faiz … | EP-25 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-9.1 | Hesap mevcut değilse "hesap bulunamadı" hatası döner. | API-32, EP-22 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-9.2 | Hesaba ait tüm işlemler (SUCCESS ve FAILED) döndürülür. | API-31, EP-23 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-9.3 | Sıralama: tarihe göre azalan (en yeni işlem ilk sırada). | API-31, EP-23 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-9.4 | Hiç işlem yoksa boş liste döner. Hesap durumu (ACTIVE/FROZEN/CLOSED) … | EP-24 | faiz_ve_islem_gecmisi | Karşılanıyor |
| R-10.1 | Hesap mevcutsa hesap bilgisi 200 OK ile döner. | API-02 | — | Karşılanıyor |
| R-10.2 | Hesap mevcut değilse 404 Not Found döner. | API-01 | — | İhlal: H-14 |

---

## 3. Beyaz Kutu Test Sonuçları

Beyaz kutu testleri kaynak kod okunarak, **her karar noktasının iki dalını da** çalıştıracak şekilde yazıldı:
`whitebox/AccountServiceWhiteBoxTest.java` (WB-01..27), `whitebox/TransactionServiceWhiteBoxTest.java` (WB-30..34),
`whitebox/AccountServiceConcurrencyTest.java` (WB-40..42) ve `whitebox/GlobalExceptionHandlerWhiteBoxTest.java` (WB-43..44).
Kapsama dosyası: [`docs/kapsama/jacoco.csv`](kapsama/jacoco.csv). Tüm testlerle (`-Dmaven.test.failure.ignore=true`)
üretildi, çünkü `@hata` testleri de kapsamaya katkı yapar.

- **Branch Coverage:** `service` paketi **%100** (54/54) · proje geneli **%100** (58/58)
- **Statement (Line) Coverage:** `service` paketi **%100** (146/146) · proje geneli **%86,4** (304/352) · komut %92,5

| Paket | Komut | Dal | Satır | Metot |
|-------|-------|-----|-------|-------|
| `service` (AccountService, TransactionService, AccountUpgradeService) | 705/705 (%100) | 54/54 (%100) | 146/146 (%100) | 32/32 |
| `controller` | 130/130 (%100) | — | 30/30 (%100) | 16/16 |
| `exception` (GlobalExceptionHandler dahil) | 148/148 (%100) | 2/2 (%100) | 28/28 (%100) | 15/15 |
| `model` | 203/251 (%80,9) | 2/2 | 66/90 | 30/42 |
| `dto` | 86/136 (%63,2) | — | 33/55 | 21/29 |

Projede **kapsanmayan dal kalmadı** (58/58). `GlobalExceptionHandler.handleOther` içindeki
`ex instanceof ErrorResponse` koşulunun iki dalı ilk kapsama ölçümünde 0/2 idi; WB-43 (tanımsız yol → çerçevenin
`NoResourceFoundException`'ı → 404 JSON) ve WB-44 (beklenmeyen istisna → §7'deki 500 ve genel mesaj) ile kapatıldı.
Bu dalın gerçekten erişilebilir olduğunu TDD'nin kırmızı çıktısı da göstermişti ("No static resource …", Bölüm 4).
Kalan kapsanmayan **satırlar** iş mantığı içermez: DTO/entity'lerde hiç çağrılmayan getter/setter'lar ve
`BankAccountApplication.main` (uygulama testlerde Spring test bağlamıyla başlatılır, `main` çağrılmaz).

![JaCoCo raporu — proje geneli](img/jacoco.png)
![JaCoCo raporu — service paketi](img/jacoco-service.png)

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| createAccount | satır 46/49/52: ad null-boş, tür geçerli mi, initialBalance null (ternary) | WB-23 `AccountServiceWhiteBoxTest.createAccount_tumKosulDallari` | Evet |
| createAccount | satır 52: initialBalance < 0 kontrolü **yok** | EP-05 `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli` | Evet, test **kırmızı** (hata) |
| deposit | satır 79: amount == null | WB-16 `AccountServiceWhiteBoxTest.deposit_nullTutar_reddedilmeli` | Evet |
| deposit | satır 79: amount < 0 (true/false); NaN hiçbir dalı tetiklemiyor | WB-18 `AccountServiceWhiteBoxTest.deposit_nanTutar_reddedilmeli` | Evet, test **kırmızı** (hata) |
| deposit → checkDepositLimit | satır 206 ternary (PREMIUM/STANDARD) × satır 207 (aşım var/yok) | WB-17 `AccountServiceWhiteBoxTest.deposit_checkDepositLimitDallari` | Evet |
| deposit → requireActive | satır 186-190: ACTIVE / değil | EP-10 `AccountServiceBlackBoxTest.deposit_dondurulmusHesap_reddedilmeli` | Evet |
| withdraw | satır 95: amount == null | WB-13 `AccountServiceWhiteBoxTest.withdraw_nullTutar_reddedilmeli` | Evet |
| withdraw | satır 95: amount <= 0 | EP-17 `AccountServiceBlackBoxTest.withdraw_pozitifOlmayanMiktar_reddedilmeli` | Evet |
| withdraw → ensureSufficientBalance | satır 200: amount >= bakiye (true) | WB-14 `AccountServiceWhiteBoxTest.withdraw_yetersizBakiye_ensureSufficientBalanceDali` | Evet |
| withdraw → ensureSufficientBalance | satır 200: false dalı | EP-14 `AccountServiceBlackBoxTest.withdraw_gecerliMiktar_basarili` | Evet |
| withdraw → checkDailyWithdrawalLimit | satır 215-216 PREMIUM dalı: total >= 20.000 (true/false) | WB-07 `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_premium` | Evet |
| withdraw → checkDailyWithdrawalLimit | satır 220 STANDARD dalı: total > 5.000 (true/false) | WB-06 `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_standart` | Evet |
| withdraw | `requireActive` çağrısı **yok** (eksik dal) | WB-15 `AccountServiceWhiteBoxTest.withdraw_requireActiveCagrisiEksik_dondurulmusHesaptanCekim` | Evet, test **kırmızı** (hata) |
| transfer | satır 110: amount == null / <= 0 | WB-19 `AccountServiceWhiteBoxTest.transfer_nullTutar_reddedilmeli` | Evet |
| transfer | satır 117: kaynak bakiye < tutar (true) | WB-20 `AccountServiceWhiteBoxTest.transfer_yetersizBakiyeDali` | Evet |
| transfer → validateTransferParties | satır 194: kaynak ACTIVE değil (true) | WB-21 `AccountServiceWhiteBoxTest.transfer_kaynakAktifDegilDali` | Evet |
| transfer → validateTransferParties | `target` parametresi kullanılmıyor (ölü parametre) | WB-22 `AccountServiceWhiteBoxTest.transfer_hedefParametresiKullanilmiyor_kapaliHedef` | Evet, test **kırmızı** (hata) |
| calculateInterest | satır 170 ternary: STANDARD dalı | WB-01 `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz` | Evet |
| calculateInterest | satır 170 ternary: PREMIUM dalı | WB-02 `AccountServiceWhiteBoxTest.calculateInterest_premiumHesap_dogruFaiz` | Evet |
| calculateInterest | satır 171: `longValue()` + tamsayı bölmesi | WB-03 `AccountServiceWhiteBoxTest.calculateInterest_kesirliSonuc_tamsayiBolmesiyleKaybolmamali` | Evet, test **kırmızı** (hata) |
| calculateInterest | satır 171: küçük bakiyede faiz sıfırlanıyor | WB-04 `AccountServiceWhiteBoxTest.calculateInterest_kucukBakiye_faizSifirlanmamali` | Evet, test **kırmızı** (hata) |
| calculateInterest → requireActive | FROZEN/CLOSED (true dalı) | WB-05 `AccountServiceWhiteBoxTest.calculateInterest_aktifOlmayanHesap_requireActiveDali` | Evet |
| freeze / unfreeze / closeAccount | satır 135, 146, 157: her iki dal | WB-26 `AccountServiceWhiteBoxTest.durumMetotlari_tumDallar` | Evet |
| generateAccountNumber | satır 226-228: aralık [10⁹, 10¹⁰) | WB-25 `AccountServiceWhiteBoxTest.generateAccountNumber_aralikKontrolu` | Evet |
| generateAccountNumber | çakışma kontrolü yok (aynı tohumla iki hesap) | WB-24 `AccountServiceWhiteBoxTest.generateAccountNumber_cakismaKontroluYok` | Evet, test **kırmızı** (hata) |
| findAccount / getAllAccounts | Optional boş / dolu | WB-27 `AccountServiceWhiteBoxTest.findAccount_veGetAllAccounts` | Evet |
| TransactionService.record | tüm alanların doldurulması | WB-30 `TransactionServiceWhiteBoxTest.record_tumAlanlariDoldurur` | Evet |
| TransactionService.getDailyWithdrawalTotal | tip + durum filtresi | WB-31 `TransactionServiceWhiteBoxTest.getDailyWithdrawalTotal_tipVeDurumFiltresi` | Evet |
| TransactionService.getDailyWithdrawalTotal | hesap izolasyonu, kayıt yok → 0 | WB-32 `TransactionServiceWhiteBoxTest.getDailyWithdrawalTotal_hesapIzolasyonu` | Evet |
| TransactionService.getDailyWithdrawalTotal | tarih filtresi **yok** (dünkü çekimler sayılıyor) | WB-33 `TransactionServiceWhiteBoxTest.getDailyWithdrawalTotal_yalnizcaBugunuToplamali` | Evet, test **kırmızı** (hata) |
| TransactionService.getHistory | timestamp DESC, eşitlikte id DESC | WB-34 `TransactionServiceWhiteBoxTest.getHistory_zamanVeIdIleAzalanSirali` | Evet |
| getDailyWithdrawalTotal (gün sınırı) | dün 23:59:59 / bugün 00:00:00 | WB-10 `AccountServiceWhiteBoxTest.withdraw_gunSiniri_dun235959_bugunSayilmamali` | Evet, test **kırmızı** (hata) |
| getDailyWithdrawalTotal (gün sınırı) | bugün 00:00:00 sayılmalı | WB-11 `AccountServiceWhiteBoxTest.withdraw_gunSiniri_bugun000000_bugunSayilmali` | Evet |
| getDailyWithdrawalTotal | FAILED kayıtlar toplama girmez | WB-12 `AccountServiceWhiteBoxTest.withdraw_failedKayitlarLimiteDahilEdilmemeli` | Evet |
| GlobalExceptionHandler.handleOther | `ex instanceof ErrorResponse` true: tanımsız yol → 404 JSON | WB-43 `GlobalExceptionHandlerWhiteBoxTest.handleOther_errorResponseDali_tanimsizYol404Json` | Evet |
| GlobalExceptionHandler.handleOther | `ex instanceof ErrorResponse` false: beklenmeyen istisna → 500 | WB-44 `GlobalExceptionHandlerWhiteBoxTest.handleOther_beklenmeyenHataDali_500GenelMesaj` | Evet |

**Kapsama ≠ doğruluk:** `service` paketinde %100 dal kapsamasına rağmen 15 hata bulundu. Hataların çoğu
**eksik dallardan** kaynaklanıyor: `withdraw`'da `requireActive` yok, transferde hedef kontrolü yok, kapatmada bakiye
kontrolü yok. Olmayan bir dal, kapsama aracında hiçbir zaman "kapsanmadı" olarak görünmez. Bu yüzden beyaz kutu
testleri dal kapsamasına ek olarak **gereksinimden türetilmiş beklenen değerlerle** yazıldı.

Öne çıkan beyaz kutu teknikleri:
- **WB-24:** `AccountService.random` alanı reflection ile (`AopTestUtils.getTargetObject` + `new Random(2026L)`)
  aynı tohumlu iki üreteçle değiştirildi. Böylece aynı hesap numarası **deterministik** olarak iki kez üretildi.
  Sonuç: "Aynı hesap numarası iki hesaba verildi" ve ardından `getAccount` çağrısı 500 döndü (H-02).
- **WB-09, WB-10, WB-33:** `TransactionRepository` ile geçmiş tarihli (dün 23:59:59, geçen hafta) çekim kayıtları
  eklendi. Böylece "günlük" toplamın tarih filtresi olmadığı, bir gün beklemeden kanıtlandı (H-07).
- **WB-40..42:** 32 iş parçacığı ve `CountDownLatch` ile aynı anda başlayan 200 / 400 / 40 işlem çalıştırıldı.
  Her koşuda kırmızı (H-15).

---

## 4. TDD Uygulaması

- **Özellik:** *Hesap türü yükseltme* (STANDARD → PREMIUM), `POST /api/accounts/{accountNumber}/upgrade`.
  Gereksinimlerde olmayan yeni bir özellik; kuralları test yazılmadan önce belirlendi:

  | Kural | Açıklama | HTTP |
  |-------|----------|------|
  | U-1 | Hesap mevcut olmalı | 404 |
  | U-2 | Yalnızca ACTIVE hesap yükseltilebilir (FROZEN/CLOSED reddedilir) | 409 |
  | U-3 | Yalnızca STANDARD hesap yükseltilebilir | 409 |
  | U-4 | Bakiye **≥ 1.000 TL** olmalı (alt sınır dahil) | 422 |
  | U-5 | Başarılı yükseltme güncellenmiş hesabı (accountType = PREMIUM) döndürür | 200 |
  | U-6 | Yükseltme işlem kaydı oluşturmaz, bakiyeyi değiştirmez | — |
  | U-7 | Yükseltmeden sonra PREMIUM limitleri geçerlidir (ör. 50.000 TL yatırma) | — |

- **Kırmızı (Red):** Önce `tdd/AccountUpgradeServiceTest.java` (TDD-01..08) ve
  `integration/AccountUpgradeIntegrationTest.java` (TDD-I1..I5) yazıldı. Derlemenin geçmesi için yalnızca
  `UnsupportedOperationException` fırlatan bir iskelet servis eklendi. **13/13 test kırmızı**: servis testleri
  `UnsupportedOperationException`, entegrasyon testleri ise uç nokta henüz olmadığı için 404 aldı.
  Kırmızı koşunun çıktısından alıntı (`mvn test -Dtest='AccountUpgrade*'`, tam metin
  [`docs/tdd/01_red_cikti.txt`](tdd/01_red_cikti.txt)):

  ```
  [ERROR] Tests run: 5, Failures: 5, Errors: 0 -- in ...integration.AccountUpgradeIntegrationTest
  java.lang.AssertionError: Status expected:<200> but was:<404>
  java.lang.AssertionError: Status expected:<422> but was:<404>
  java.lang.AssertionError: JSON path "$.message" expected:<Hesap bulunamadı: 0000000000>
      but was:<No static resource api/accounts/0000000000/upgrade.>
  [ERROR] Tests run: 8, Failures: 5, Errors: 3 -- in ...tdd.AccountUpgradeServiceTest
  AssertionFailedError: Unexpected exception type thrown,
      expected: <...AccountNotFoundException> but was: <java.lang.UnsupportedOperationException>
  ```
- **Yeşil (Green):** Testleri geçiren en küçük kod yazıldı. `AccountUpgradeService.upgradeToPremium` içine
  koşulların düz `if` blokları ve yeni `AccountUpgradeController` eklendi. **13/13 yeşil.**
  Çıktı: [`docs/tdd/02_green_cikti.txt`](tdd/02_green_cikti.txt)
- **Yeniden düzenleme (Refactor):** Koşullar okunabilir yardımcı metotlara ayrıldı: `requireActive`,
  `requireStandard`, `requireMinimumBalance`. Eşik değer `MIN_UPGRADE_BALANCE = 1_000.0` sabitine,
  tür adı `AccountService.PREMIUM` sabitine bağlandı. İstisnalar mevcut `GlobalExceptionHandler` eşlemesine
  (409/422) uyacak sınıflarla fırlatıldı, controller'a Javadoc eklendi. Refactor sonrası 13/13 TDD testi ve 113 testlik
  regresyon yeşil kaldı, Checkstyle 0 ihlal. Çıktı: [`docs/tdd/03_refactor_cikti.txt`](tdd/03_refactor_cikti.txt)
- **İlgili commit'ler:**

  | Adım | Commit | Mesaj |
  |------|--------|-------|
  | Red | `d5869d1` | `test(red): hesap türü yükseltme (STANDARD → PREMIUM) için başarısız birim ve entegrasyon testleri` |
  | Green | `404272b` | `feat(green): POST /api/accounts/{accountNumber}/upgrade uç noktası (STANDARD → PREMIUM)` |
  | Refactor | `c31c768` | `refactor(tdd): yükseltme kurallarını guard metotlarına ayır, AccountService.getAccount'ı yeniden kullan` |

  Mevcut `src/main/java` dosyalarının **hiçbiri değiştirilmedi**; yalnızca `AccountUpgradeService` ve
  `AccountUpgradeController` eklendi. Özellik BDD tarafında da `hesap_yukseltme.feature` ile kabul testine bağlandı.

---

## 5. BDD Senaryoları

Cucumber 7 + Spring (`cucumber-spring`). Adım tanımları `src/test/java/.../bdd/` altında. `BankaDunyasi`
senaryolar arası paylaşılan durumu ve ortak adımları tutar. Türkçe tutar biçimi için (`1.000,50`) özel bir
`{tutar}` parametre tipi tanımlandı. Ret gerekçeleri istisna sınıflarına eşlendi: "geçersiz girdi", "hesap bulunamadı",
"uygun olmayan hesap durumu", "yetersiz bakiye", "limit aşımı". Gereksinime aykırı satırlar ayrı bir
`@hata` **Examples** bloğunda veya `@hata` senaryoda tutuldu; etiket feature düzeyine konmadı.

| Feature Dosyası | Senaryo Sayısı (koşu) | Açıklama | Sonuç |
|-----------------|-----------------------|----------|-------|
| `ornek_senaryo.feature` (şablon) | 2 | Hocanın örnek senaryoları, değiştirilmedi | 2 ✔ |
| `hesap_acma.feature` | 4 senaryo / 11 koşu | Geçerli/geçersiz girdiler (Outline), boşluklu ad, numara tekilliği | 9 ✔ · 2 ✘ `@hata` (H-01) |
| `para_yatirma.feature` | 7 senaryo / 14 koşu | Geçerli yatırma, tür bazlı limit (Outline), pozitif olmayan tutar, FROZEN/CLOSED/olmayan hesap, FAILED kaydı | 12 ✔ · 2 ✘ (H-03, H-13) |
| `para_cekme.feature` | 8 senaryo / 12 koşu | Geçerli çekim, tam bakiye, yetersiz bakiye, günlük limit (Outline), ertesi gün sıfırlanma, FROZEN, FAILED kaydı | 7 ✔ · 5 ✘ (H-05, H-06, H-07, H-04, H-13) |
| `transfer_islemleri.feature` | 7 senaryo / 12 koşu | Başarılı ve tam bakiye transferi, yetersiz bakiye, durum karar tablosu (Outline), aynı hesap, olmayan hesap, limit dışı | 9 ✔ · 3 ✘ (H-08 ×2, H-09) |
| `hesap_durum_yonetimi.feature` | 2 senaryo / 12 koşu | §4.2'nin 11 satırı tek Outline'da + dondur/çöz döngüsü | 9 ✔ · 3 ✘ (H-10, H-11 ×2) |
| `faiz_ve_islem_gecmisi.feature` | 5 senaryo / 9 koşu | R-8.2 örnek tablosu (Outline), FROZEN faiz, geçmiş sırası, boş geçmiş, olmayan hesap | 6 ✔ · 3 ✘ (H-12) |
| `hesap_yukseltme.feature` (TDD) | 3 senaryo / 6 koşu | Yükseltme kuralları (Outline), tekrar yükseltme, PREMIUM limiti | 6 ✔ |
| **Toplam** | **38 senaryo / 78 koşu** | | **60 ✔ · 18 ✘ (`@hata`)** |

Örnek (`para_cekme.feature`):

```gherkin
@hata
Scenario: Günlük çekim limiti ertesi gün sıfırlanır (H-07, G-6)
  Given "Ayşe" adına STANDARD türünde 9000 TL bakiyeli bir hesap açılmış
  And "Ayşe" hesabından dün 5000 TL çekilmiş
  When "Ayşe" hesabından 100 TL çekmek ister
  Then işlem başarıyla tamamlanmalı
```

---

## 6. Entegrasyon ve API Testleri

**a) MockMvc entegrasyon testleri:** `integration/AccountControllerIntegrationTest.java` (şablon iskeleti
dolduruldu), `integration/TransactionControllerIntegrationTest.java` ve `integration/AccountUpgradeIntegrationTest.java`.
Testler `@SpringBootTest` + `@AutoConfigureMockMvc` ile tam uygulama bağlamında koşar (HTTP → controller → servis → H2).
Her uç nokta için en az bir başarılı ve bir hatalı istek var. Ortak `ApiTestSupport.hataGovdesi(kod, path)`
eşleyicisi, GEREKSINIMLER §7'deki hata gövdesinin beş alanını da doğrular:
`timestamp`, `status`, `error`, `message`, `path`.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | GET | `/api/accounts/0000000000` | 404 | 200 (boş gövde) | ✘ |
| API-02 | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-03 | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-04 | POST | `/api/accounts (initialBalance yok)` | 201 | 201 | ✔ |
| API-05 | POST | `/api/accounts (boş ad)` | 400 | 400 | ✔ |
| API-06 | POST | `/api/accounts (geçersiz tür)` | 400 | 400 | ✔ |
| API-07 | POST | `/api/accounts (bozuk JSON)` | 400 | 400 | ✔ |
| API-08 | POST | `/api/accounts (initialBalance −100)` | 400 | 201 | ✘ |
| API-09 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-10 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-11 | POST | `/deposit (amount yok)` | 400 | 400 | ✔ |
| API-12 | POST | `/deposit (amount 0)` | 400 | 200 | ✘ |
| API-13 | POST | `/deposit (amount "NaN")` | 400 | 200, bakiye "NaN" | ✘ |
| API-14 | POST | `/deposit (olmayan hesap)` | 404 | 404 | ✔ |
| API-15 | POST | `/deposit (FROZEN)` | 409 | 409 | ✔ |
| API-16 | POST | `/deposit (10.000,01)` | 422 | 422 | ✔ |
| API-17 | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| API-18 | POST | `/withdraw (yetersiz bakiye)` | 422 | 422 | ✔ |
| API-19 | POST | `/withdraw (FROZEN)` | 409 | 200 | ✘ |
| API-20 | POST | `/withdraw (tam bakiye)` | 200 | 422 | ✘ |
| API-21 | POST | `/withdraw (−5 / olmayan hesap)` | 400 / 404 | 400 / 404 | ✔ |
| API-22 | POST | `/api/accounts/{no}/freeze` | 200 | 200 | ✔ |
| API-23 | POST | `/freeze (zaten FROZEN)` | 409 | 200 | ✘ |
| API-24 | POST | `/unfreeze (FROZEN / ACTIVE)` | 200 / 409 | 200 / 409 | ✔ |
| API-25 | POST | `/close (bakiye 0 / tekrar)` | 200 / 409 | 200 / 409 | ✔ |
| API-26 | POST | `/close (bakiye 500)` | 409 | 200 | ✘ |
| API-27 | POST | `/freeze, /unfreeze, /close, /interest (olmayan)` | 404 | 404 | ✔ |
| API-28 | POST | `/interest (STANDARD 12.000)` | 200 | 200 | ✔ |
| API-29 | POST | `/interest (PREMIUM 1.000 → 1.004,17)` | 200 + doğru bakiye | 200, bakiye 1.004,00 | ✘ |
| API-30 | POST | `/interest (FROZEN)` | 409 | 409 | ✔ |
| API-31 | GET | `/api/accounts/{no}/transactions` | 200 | 200 | ✔ |
| API-32 | GET | `/api/accounts/0000000000/transactions` | 404 | 404 | ✔ |
| API-33 | GET/POST | `/api/accounts/{no} … (200, 400, 404)` | JSON gövde (G-3) | JSON gövde (G-3) | ✔ |
| API-40 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-41 | POST | `/transfer (toAccount yok)` | 400 | 400 | ✔ |
| API-42 | POST | `/transfer (amount 0)` | 400 | 400 | ✔ |
| API-43 | POST | `/transfer (kaynak = hedef)` | 400 | 200 | ✘ |
| API-44 | POST | `/transfer (olmayan hedef)` | 404 | 404 | ✔ |
| API-45 | POST | `/transfer (kaynak FROZEN)` | 409 | 409 | ✔ |
| API-46 | POST | `/transfer (hedef FROZEN)` | 409 | 200 | ✘ |
| API-47 | POST | `/transfer (yetersiz bakiye)` | 422 | 422 | ✔ |
| API-48 | POST | `/transfer (bozuk JSON)` | 400 | 400 | ✔ |
| API-49 | GET | `/api/transactions/{no} (var / yok)` | 200 / 404 | 200 / 404 | ✔ |
| TDD-I1 | POST | `/api/accounts/{no}/upgrade` | 200 | 200 | ✔ |
| TDD-I2 | POST | `/upgrade (bakiye < 1.000)` | 422 | 422 | ✔ |
| TDD-I3 | POST | `/upgrade (FROZEN)` | 409 | 409 | ✔ |
| TDD-I4 | POST | `/upgrade (zaten PREMIUM)` | 409 | 409 | ✔ |
| TDD-I5 | POST | `/upgrade (olmayan hesap)` | 404 | 404 | ✔ |

**b) Postman koleksiyonu:** [`docs/postman/bankaccount.postman_collection.json`](postman/bankaccount.postman_collection.json)

| Klasör | İstek | İçerik |
|--------|-------|--------|
| 01 Hesap Açma ve Sorgulama | 9 | 201/200/400, [HATA H-01], [HATA H-14] |
| 02 Para Yatırma | 5 | 200/400/404/422, [HATA H-03] |
| 03 Para Çekme | 5 | 200/400/422, [HATA H-05] |
| 04 Transfer | 7 | 200 + bakiye kontrolü, 400/404/422, [HATA H-09] |
| 05 Durum Yönetimi | 14 | freeze/unfreeze/close, 409, [HATA H-04, H-08, H-10, H-11] |
| 06 Faiz ve İşlem Geçmişi | 7 | 200, sıralama kontrolü, [HATA H-12] |
| 07 Keşif | 3 | [HATA H-16] `"NaN"` girdisi |

- Hesap numarası `pm.environment.set("hesapNo", r.accountNumber)` ile istekler arasında taşınır.
- Her istekte `pm.test(...)` ile durum kodu, §7 hata gövdesi ve bakiye doğrulanır; ayrıca yanıt süresi < 2 sn.
- Ortamlar: `BIL002-Yerel` (`http://localhost:8080`) ve `BIL002-Canli` (`https://lab.mykucukkara.com/s/<TOKEN>`).
  Koleksiyon düzeyindeki pre-request betiği, canlı servisin bot filtresi için `User-Agent: Mozilla/5.0` ekler.
- **Yerel Newman koşusu:** 50 istek, 172 doğrulama. Başarısız 24 doğrulamanın **tamamı** 12 `[HATA]` isteğinde;
  diğer isteklerde hata yok. Çıktılar: [`docs/postman/sonuclar/`](postman/sonuclar/) (HTML, JUnit XML, CLI metni).
- **Canlı servis koşusu (17.12.2026):** `newman run ... --env-var baseUrl=https://lab.mykucukkara.com/s/<TOKEN>`.
  Sonuç yerel koşuyla **birebir aynı**: 50 istek, 172 doğrulama, 24 başarısız doğrulama. Başarısızlar yine yalnızca
  aynı 12 `[HATA]` isteğinde (H-01, 03, 04, 05, 08, 09, 10, 11, 12, 14, 16). Ortalama yanıt süresi 549 ms
  (min 339, maks 994). Çıktılar: `docs/postman/sonuclar/newman-canli*` (token `<TOKEN>` olarak maskelendi).

![Newman yerel koşu](img/postman-yerel.png)
![Postman canlı koşu](img/postman-canli.png)

**c) Canlı servis kabul ve keşif testi (ODEV_REHBERI §5.9):** Canlı servis yerel kodla aynıdır. Bölüm 9'daki
API düzeyinde görülebilen her bulgu (H-01, 03, 04, 05, 08, 09, 10, 11, 12, 14, 16), Postman koleksiyonunun `[HATA]`
istekleriyle canlı ortamda da yeniden üretilecek şekilde hazırlandı. Yalnızca gerçek HTTP ve yük altında görülen
bulgular H-15 (eşzamanlılık) ve H-16'dır (`"NaN"` metninin JSON'dan sayıya çevrilmesi).

---

## 7. Performans Testi Sonuçları

Test planı: [`performans/bankaccount-yuk-testi.jmx`](../performans/bankaccount-yuk-testi.jmx) (Apache JMeter 5.6.3).
Ayrıntılar: [`performans/README.md`](../performans/README.md).

- **Hazırlık (setUp):** 1 yük hesabı (STANDARD, 0 TL) ve 2 transfer hesabı (PREMIUM, 10.000 TL) açılır.
- **Senaryo 1:** 50 eşzamanlı kullanıcı, 60 sn (10 sn rampa). Aynı hesaba 10 TL `deposit` + `GET` bakiye, 200 ms düşünme süresi.
- **Senaryo 2:** 20 kullanıcı × 25 döngü. Aynı iki hesap arasında A→B ve B→A yönlerinde 1 TL transfer.
- **Doğrulama (tearDown):** JSR223 Assertion iki şeyi kontrol eder. Birincisi, yük hesabı bakiyesi
  **başarılı (HTTP 200) yatırma sayısı × 10** olmalı. İkincisi, A + B = 20.000 olmalı ve A, başarılı transfer
  sayılarıyla uyuşmalı. Sayaçlar `AtomicLong` ile tutulur.
- Canlı servis için `-Jtoken=<TOKEN>` ile çalışır (HTTPS, 443, `/s/<TOKEN>` öneki, `User-Agent: Mozilla/5.0`).
  Token repoya yazılmadı.

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| Yerel — POST deposit | 50 | 2,87 | 5 | 113,7 | 0,00 |
| Yerel — GET bakiye | 50 | 2,10 | 4 | 113,7 | 0,00 |
| Yerel — POST transfer A→B / B→A | 20 | 1,65 / 1,66 | 2 / 2 | 103,4 / 103,9 | 0,00 |
| Yerel — **Toplam** (14.580 istek) | — | 2,43 | 5 | 224,1 | 0,01* |
| **Canlı** — POST deposit | 50 | 165,3 | 175 | 63,6 | 0,00 |
| **Canlı** — GET bakiye | 50 | 159,3 | 170 | 63,8 | 0,00 |
| **Canlı** — POST transfer A→B / B→A | 20 | 170,5 / 160,2 | 178 / 173 | 38,6 / 39,1 | 0,60 / 0,80 (HTTP 500) |
| **Canlı** — **Toplam** (8.595 istek) | — | 162,8 | 173 | 113,6 | 0,10 |

\* Yereldeki tek "hata", tutarlılık doğrulamasının bilinçli olarak başarısız olmasıdır. Canlıdaki 9 hata:
7 transfer isteği **HTTP 500** döndü, 2 tutarlılık doğrulaması başarısız oldu.

```
# Yerel (localhost, 17.12.2026)
TUTARLILIK-YATIRMA basarili=6800 beklenen=68000.00 gercek=43050.00 fark=24950.00
TUTARLILIK-TRANSFER A->B=500 B->A=500 A=10000.00 (beklenen 10000.00) B=10000.00 toplam=20000.00 (beklenen 20000.00)

# Canlı (lab.mykucukkara.com, 17.12.2026)
TUTARLILIK-YATIRMA basarili=3808 beklenen=38080.00 gercek=34290.00 fark=3790.00
TUTARLILIK-TRANSFER A->B=497 B->A=496 A=10003.00 (beklenen 9999.00) B=9995.00 toplam=19998.00 (beklenen 20000.00)
```

![JMeter HTML raporu (yerel)](img/jmeter.png)
![JMeter HTML raporu (canlı)](img/jmeter-canli.png)

**Yorum:**
- **Belirgin bir darboğaz yok:** Yerelde 50 eşzamanlı kullanıcıda ortalama yanıt 3 ms'nin altında (p90 5 ms).
  Canlıda ortalama 163 ms, p90 173 ms, p95 182 ms. Min 145 ms olduğu için sürenin neredeyse tamamı ağ gidiş-dönüşü;
  yük altında yanıt süresi dağılımı dar (yüksek kuyruk yok). Canlı throughput (113,6 istek/sn) yerelin (224 istek/sn)
  yarısı. Kullanıcı başına istekler sıralı olduğu için bu fark sunucu kapasitesinden değil gecikmeden kaynaklanıyor.
- **Eşzamanlılık hataya yol açtı (H-15, Kritik):** Yerelde 6.800 yatırma isteğinin hepsi `200 OK` döndü, yani
  müşteri her birinde "para yatırıldı" yanıtı aldı. Ancak hesaba bunların yalnızca 4.305'i yansıdı:
  **24.950 TL (%36,7) kayboldu.** Canlıda 3.808 başarılı yatırmanın 379'u kayboldu: **3.790 TL (%9,95)**.
  Canlıda kayıp oranı daha düşük, çünkü ağ gecikmesi isteklerin sunucuda çakışma olasılığını azaltıyor.
  Kök neden, `@Version` ya da kilit olmadan yapılan oku-değiştir-yaz döngüsüdür (lost update).
  Performans metrikleri kusursuz görünürken **doğruluk** bozulmuştur. Yalnızca süre ve hata yüzdesine bakan bir
  yük testi bu hatayı kaçırırdı.
- **Transfer tutarsızlığı yalnızca canlıda görüldü:** Yerelde 1.000 transfer tutarlı kaldı. Canlıda ise iki hesabın
  toplamı **20.000 → 19.998 TL**'ye düştü (para yok oldu, G-5). A hesabı başarılı transferlere göre 9.999 olması
  gerekirken 10.003 TL. Ayrıca 7 transfer **HTTP 500** döndü: eşzamanlı güncellemede veritabanı istisnası
  `GlobalExceptionHandler`'ın "beklenmeyen sunucu hatası" (§7, 500) dalına düştü. Biçim §7'ye uygundur, ancak
istemci transferin yapılıp yapılmadığını bilemez; kök neden kilitsiz eşzamanlı güncellemedir (G-5). Hata zamanlamaya bağlıdır. JUnit tarafında WB-41,
  400 eşzamanlı transferle tutarsızlığı **her koşuda** yeniden üretir.

---

## 8. CI/CD Pipeline

Pipeline: `.github/workflows/ci.yml` (şablondaki adımlar **değiştirilmeden** kullanıldı). Her push'ta `main`
dalında çalışır:

| Adım | Komut | Beklenen sonuç |
|------|-------|----------------|
| 1 | `mvn checkstyle:check` | 0 ihlal ✔ |
| 2 | `mvn compile` | ✔ |
| 3 | `mvn test -DexcludedGroups=hata` | **203 test, 0 hata** ✔ (pipeline bu adımda yeşil kalır) |
| 4 | `mvn test -Dgroups=hata` (continue-on-error) | 62 test, 62 kırmızı. Summary sayfasında `@hata` özeti listelenir |
| 5 | `mvn jacoco:report` | Kapsama raporu artifact olarak yüklenir |

Push öncesi yerelde `mvn checkstyle:check` ve `mvn test -DexcludedGroups=hata` çalıştırıldı. GitHub Actions'ta da `main`'e yapılan tüm push'larda
pipeline **yeşil** (`completed · success`); örnek: [çalışma 49992684841](https://github.com/teflon23/bil002-bankaccount-24010903045/actions/runs/49992684841),
Bu çalışmada 17 adımın tamamı `success`; `jacoco-report`, `surefire-reports` ve `checkstyle-report` artifact'leri yüklendi.

> `ci-pipeline.png` adım tablosu GitHub REST API'den (`/actions/runs/{id}/jobs`) alınan veriyle oluşturuldu; diğer
> görüntüler GitHub Actions sayfasının ekran görüntüleridir. Summary sayfasında CI'ın kendi ürettiği özet:
> **Toplam 62 · Hatayı yakalayan (kırmızı) 62 · Geçen 0**. Sayfadaki "1 error – Process completed with exit code 1"
> notu `@hata` adımından gelir: bu adım bilerek kırmızıdır ve `continue-on-error: true` olduğu için çalışma
> **Success** olarak tamamlanır.

![GitHub Actions — BIL002 CI Pipeline, 11 çalışmanın tamamı yeşil (ekran görüntüsü)](img/ci-tum-calismalar.png)
![GitHub Actions — yeşil pipeline](img/ci-pipeline.png)
![GitHub Actions — Summary sayfası ve @hata özeti (ekran görüntüsü)](img/ci-hata-ozeti.png)

**Commit geçmişi:** İş adım adım, Conventional Commits ile işlendi:
`test(blackbox)` → `test(whitebox)` → `test(red)` → `feat(green)` → `refactor(tdd)` → `test(bdd)` ×2 →
`test(integration)` ×2 → `perf` → `test(whitebox)` (WB-41 güçlendirme) → `docs` (kapsama, rapor).

---

## 9. Bulunan Hatalar

Etki seviyeleri ODEV_REHBERI §5.8'e göre verildi. **Kritik:** para kaybı / yanlış bakiye. **Yüksek:** yasaklı
işleme izin. **Orta:** sınırda yanlış davranış / yanlış kod. **Düşük:** kayıt eksikliği.

| Hata No | Açıklama | Gereksinim | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------|------------------------|---------------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | R-1.4 | EP, BVA, API, BDD | Yüksek |
| H-02 | Hesap numarası tekilliği garanti edilmiyor; çakışmada hesap okunamıyor (500) | R-1.5 | Beyaz kutu (reflection), statik analiz | Orta |
| H-03 | 0 TL yatırma kabul ediliyor | R-2.2 | BVA, EP, API, BDD, statik analiz | Orta |
| H-04 | FROZEN/CLOSED hesaptan para çekilebiliyor | R-3.3, §4.3 | EP, beyaz kutu, API, BDD, statik analiz | Yüksek |
| H-05 | Bakiyenin tamamı çekilemiyor | R-3.4 | BVA, API, BDD, statik analiz | Orta |
| H-06 | PREMIUM günlük çekimde tam 20.000 TL reddediliyor | §3, R-3.5 | BVA, beyaz kutu, BDD | Orta |
| H-07 | Günlük çekim limiti hiç sıfırlanmıyor (tüm zamanların toplamı) | G-6, §3 | Beyaz kutu, BDD | Yüksek |
| H-08 | Hedefi FROZEN/CLOSED olan hesaba transfer yapılabiliyor | R-4.3 | Karar tablosu, beyaz kutu, API, BDD | Yüksek |
| H-09 | Bir hesaptan aynı hesaba transfer yapılabiliyor | R-4.4 | Karar tablosu, API, BDD | Yüksek |
| H-10 | Dondurulmuş hesap tekrar dondurulabiliyor | R-5.1, §4.2/5 | Durum geçişi, API, BDD | Orta |
| H-11 | Bakiyesi sıfır olmayan hesap kapatılabiliyor | R-7.2, §4.2/4, §4.2/8 | Durum geçişi, BVA, API, BDD | Kritik |
| H-12 | Faiz kuruşları kesiyor ve tamsayı bölmesi yapıyor | R-8.3, R-8.2 | EP (örnek tablo), beyaz kutu, API, BDD | Kritik |
| H-13 | Reddedilen işlemler FAILED olarak kaydedilmiyor | R-2.7, R-3.8, §6 | EP, BDD | Düşük |
| H-14 | Olmayan hesap sorgusu 404 yerine 200 + boş gövde dönüyor | R-10.2, §7 | API (MockMvc, Postman) | Orta |
| H-15 | Eşzamanlı işlemlerde güncellemeler kayboluyor | G-5, R-2.5, R-4.6 | Performans (JMeter), eşzamanlılık (JUnit) | Kritik |
| H-16 | `{"amount":"NaN"}` kabul ediliyor, bakiye kalıcı olarak `NaN` oluyor | R-2.2, R-3.2, G-2 | Keşif testi (API), beyaz kutu | Kritik |

### Hata ayrıntıları

**H-01: Negatif başlangıç bakiyesi kabul ediliyor** · R-1.4 · Yüksek
- *Yeniden üretme:* `POST /api/accounts {"ownerName":"Ali","accountType":"STANDARD","initialBalance":-100}`
- *Beklenen:* 400 Bad Request. *Gerçekleşen:* 201 Created, bakiye −100,00.
- *Kök neden:* `AccountService.java:52`'de `initialBalance < 0` kontrolü yok.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli`, `AccountServiceBlackBoxTest.createAccount_eksiBirKurusBaslangicBakiyesi_reddedilmeli`, `AccountControllerIntegrationTest.createAccount_negatifBaslangicBakiyesi_400Donmeli`, `hesap_acma.feature` → "Geçersiz bilgilerle hesap açılamaz"
  (`@hata` Examples), Postman `[HATA H-01]`.

**H-02: Hesap numarası tekilliği yok** · R-1.5 · Orta
- *Yeniden üretme:* `AccountService.random` alanını aynı tohumlu (`new Random(2026L)`) bir üreteçle değiştirip
  iki hesap açın; ardından o numarayla `getAccount` çağırın.
- *Beklenen:* Her hesap benzersiz numara alır. *Gerçekleşen:* İki hesap `9889103202` numarasını aldı;
  sorgu `IncorrectResultSizeDataAccessException` → HTTP 500.
- *Kök neden:* `AccountService.java:226-228` numarayı `Random` ile üretiyor ve veritabanında var mı diye bakmıyor.
  `Account.java:24` kolonunda `unique = true` yok.
- *Yakalayan test:* `AccountServiceWhiteBoxTest.generateAccountNumber_cakismaKontroluYok`. Olasılığı düşük olduğu için kara kutu ile pratikte bulunamaz; EP-27'de 200 hesap
  çakışmadı.
- *Neden geçerli bir bulgu:* R-1.5 kuralı "**hiçbir koşulda** iki hesap aynı numarayı almamalıdır" der; yani gereksinim
  olasılığı değil **garantiyi** ister. Kodda bu garantiyi veren hiçbir mekanizma yok (benzersizlik kontrolü, tekrar deneme
  ya da `unique` kısıtı). Reflection yalnızca rastgele üreteci **tohumlayarak çakışmayı tekrarlanabilir** kılmak için
  kullanıldı; uygulama kodu değiştirilmedi. Gerçek bir banka ölçeğinde risk de ihmal edilemez: 9·10⁹ olası numara
  arasında doğum günü problemine göre P(çakışma) ≈ 1 − e^(−n²/2N) olduğundan **100.000 hesapta en az bir çakışma
  olasılığı ≈ %43**, yaklaşık 112.000 hesapta %50'dir.

**H-03: 0 TL yatırma kabul ediliyor** · R-2.2 · Orta
- *Yeniden üretme:* ACTIVE hesap → `POST /deposit {"amount":0}`
- *Beklenen:* 400. *Gerçekleşen:* 200, 0 TL'lik SUCCESS kaydı oluşuyor.
- *Kök neden:* `AccountService.java:79`'da `amount < 0` (olması gereken `amount <= 0`).
- *Yakalayan testler:* `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`, `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`, `AccountControllerIntegrationTest.deposit_sifirTutar_400Donmeli`, `para_yatirma.feature` → "Pozitif olmayan tutar
  yatırılamaz" (`@hata` Examples), Postman `[HATA H-03]`.

**H-04: FROZEN/CLOSED hesaptan para çekilebiliyor** · R-3.3, §4.3 · Yüksek
- *Yeniden üretme:* 500 TL'lik hesap aç → `/freeze` → `POST /withdraw {"amount":100}`
- *Beklenen:* 409, bakiye 500. *Gerçekleşen:* 200, bakiye 400. CLOSED hesapta ise 409 yerine 422 dönüyor,
  çünkü bakiye kontrolü durumdan önce çalışıyor.
- *Kök neden:* `withdraw` (`AccountService.java:93-106`) `requireActive` çağırmıyor.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`, `AccountServiceBlackBoxTest.withdraw_kapaliHesap_durumHatasiyleReddedilmeli`, `AccountServiceWhiteBoxTest.withdraw_requireActiveCagrisiEksik_dondurulmusHesaptanCekim`, `AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli`, `para_cekme.feature` →
  "Dondurulmuş hesaptan para çekilemez", Postman `[HATA H-04]`.

**H-05: Bakiyenin tamamı çekilemiyor** · R-3.4 · Orta
- *Yeniden üretme:* 300 TL'lik hesap → `POST /withdraw {"amount":300}`
- *Beklenen:* 200, bakiye 0. *Gerçekleşen:* 422 "Yetersiz bakiye".
- *Kök neden:* `AccountService.java:200`'de `amount >= balance` (olması gereken `>`). Transferde aynı kural doğru
  (`<`) uygulanıyor (DT-12 ✔).
- *Yakalayan testler:* `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`, `AccountControllerIntegrationTest.withdraw_tamBakiye_200Donmeli`, `para_cekme.feature` → "Bakiyenin tamamı çekilebilir",
  Postman `[HATA H-05]`.

**H-06: PREMIUM günlük limitin tam sınırı reddediliyor** · §3, R-3.5 · Orta
- *Yeniden üretme:* PREMIUM, 30.000 TL bakiyeli hesaptan bugün tek seferde 20.000 TL çek (günlük toplam tam 20.000)
- *Beklenen:* Kabul (limit kapsayıcı). *Gerçekleşen:* 422 "Günlük çekim limiti aşıldı: 20000.0 TL".
- *Kök neden:* `AccountService.java:216` PREMIUM dalında `>=`; STANDARD dalı (`>`) doğru (BVA-09 ✔).
- *Yakalayan testler:* `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimit_tam20000TL`, `AccountServiceWhiteBoxTest.withdraw_premiumLimitTamEsitlik_kabulEdilmeli`, `para_cekme.feature` → "Günlük çekim limiti…" (`@hata` Examples).

**H-07: Günlük çekim limiti hiç sıfırlanmıyor** · G-6, §3 · Yüksek
- *Yeniden üretme:* STANDARD hesapta dün 5.000 TL çekilmiş olsun (geçmiş tarihli WITHDRAWAL/SUCCESS kaydı) →
  bugün 100 TL çek.
- *Beklenen:* Kabul (limit her gün sıfırlanır). *Gerçekleşen:* 422 "Günlük çekim limiti aşıldı".
  Hesap ömrü boyunca STANDARD'da 5.000, PREMIUM'da 20.000 TL'den fazla para çekilemez.
- *Kök neden:* `TransactionService.java:42-49` tüm zamanların başarılı çekimlerini topluyor; tarih filtresi yok.
- *Yakalayan testler:* `AccountServiceWhiteBoxTest.withdraw_dunkuCekimBugunkuLimiteSayilmamali`, `AccountServiceWhiteBoxTest.withdraw_gunSiniri_dun235959_bugunSayilmamali`, `TransactionServiceWhiteBoxTest.getDailyWithdrawalTotal_yalnizcaBugunuToplamali` (beklenen 200, gerçekleşen 4.200),
  `para_cekme.feature` → "Günlük çekim limiti ertesi gün sıfırlanır".

**H-08: Hedef hesabın durumu kontrol edilmiyor** · R-4.3 · Yüksek
- *Yeniden üretme:* A (ACTIVE, 100 TL), B (FROZEN veya CLOSED) → `POST /api/transactions/transfer {A → B, 10}`
- *Beklenen:* 409, bakiyeler değişmez. *Gerçekleşen:* 200; para dondurulmuş/kapalı hesaba geçiyor.
- *Kök neden:* `validateTransferParties(source, target)` (`AccountService.java:193-197`) yalnızca `source`'u kontrol ediyor.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `TransferDecisionTableTest.transfer_hedefKapali_reddedilmeli`, `AccountServiceWhiteBoxTest.transfer_hedefParametresiKullanilmiyor_kapaliHedef`, `TransactionControllerIntegrationTest.transfer_hedefDondurulmus_409`, `transfer_islemleri.feature` → karar
  tablosu (`@hata` Examples), Postman `[HATA H-08]`.

**H-09: Aynı hesaba transfer** · R-4.4 · Yüksek
- *Yeniden üretme:* `POST /transfer {"fromAccount":X,"toAccount":X,"amount":100}`
- *Beklenen:* 400. *Gerçekleşen:* 200; bakiye aynı kalıyor ama iki sahte TRANSFER kaydı oluşuyor.
- *Kök neden:* `transfer` metodunda `from.equals(to)` kontrolü yok.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`, `TransactionControllerIntegrationTest.transfer_ayniHesap_400`, `transfer_islemleri.feature` → "Bir hesaptan aynı hesaba transfer
  yapılamaz", Postman `[HATA H-09]`.

**H-10: Dondurulmuş hesap tekrar dondurulabiliyor** · R-5.1, §4.2 satır 5 · Orta
- *Yeniden üretme:* `/freeze` → `/freeze`
- *Beklenen:* 2. istek 409. *Gerçekleşen:* 200.
- *Kök neden:* `freezeAccount` (`AccountService.java:135`) yalnızca CLOSED durumunu reddediyor.
- *Yakalayan testler:* `StateTransitionTest.dondurulmusHesap_tekrarDondurma_reddedilmeli`, `AccountControllerIntegrationTest.freeze_dondurulmusHesap_409Donmeli`, `hesap_durum_yonetimi.feature` satır 5, Postman `[HATA H-10]`.

**H-11: Bakiyeli hesap kapatılabiliyor** · R-7.2, §4.2 satır 4 ve 8 · Kritik
- *Yeniden üretme:* 500 TL'lik ACTIVE (veya FROZEN) hesap → `/close`
- *Beklenen:* 409. *Gerçekleşen:* 200, hesap CLOSED. 500 TL kapalı hesapta kalıyor; çekilemez ve transfer edilemez.
  Müşteri parasını kaybeder.
- *Kök neden:* `closeAccount` (`AccountService.java:154-163`) bakiyeyi kontrol etmiyor.
- *Yakalayan testler:* `StateTransitionTest.aktifHesap_bakiyeliKapatma_reddedilmeli`, `StateTransitionTest.dondurulmusHesap_bakiyeliKapatma_reddedilmeli`, `AccountServiceBlackBoxTest.closeAccount_birKurusBakiye_reddedilmeli` (0,01 TL bile), `AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli`,
  `hesap_durum_yonetimi.feature` satır 4 ve 8, Postman `[HATA H-11]`.

**H-12: Faiz hesabı kuruşları kesiyor** · R-8.3 (R-8.2 örnek tablosu) · Kritik
- *Yeniden üretme:* PREMIUM 1.000 TL → `/interest`
- *Beklenen:* 4,17 TL faiz, bakiye 1.004,17. *Gerçekleşen:* 1.004,00. Diğer örnekler: STANDARD 1.000 → 1.002,00
  (beklenen 1.002,50); PREMIUM 2.500,50 → 2.510,50 (beklenen 2.510,92); STANDARD 399 → **0** faiz (beklenen 1,00).
  12.000 TL'lik örnek tesadüfen doğru çıkıyor.
- *Kök neden:* `AccountService.java:171`: `getBalance().longValue() * rate / 100 / 12`. Ondalık kısım atılıyor,
  `long` aritmetiğinde tamsayı bölmesi yapılıyor, HALF_UP yuvarlama yok.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.calculateInterest_ornekTablo_kurusluSonuclar`, `AccountServiceWhiteBoxTest.calculateInterest_kesirliSonuc_tamsayiBolmesiyleKaybolmamali`, `AccountServiceWhiteBoxTest.calculateInterest_kucukBakiye_faizSifirlanmamali`, `AccountControllerIntegrationTest.interest_premiumKurusluSonuc_200Donmeli`,
  `faiz_ve_islem_gecmisi.feature` (`@hata` Examples), Postman `[HATA H-12]`.

**H-13: Reddedilen işlemler kayda geçmiyor** · R-2.7, R-3.8, §6 · Düşük
- *Yeniden üretme:* FROZEN hesaba yatırma veya yetersiz bakiyeyle çekim dene → `GET /transactions`
- *Beklenen:* İlgili tipte 1 adet `FAILED` kayıt. *Gerçekleşen:* Kayıt yok.
- *Kök neden:* `TransactionService.record` daima `SUCCESS` yazıyor ve reddedilen yolda hiç çağrılmıyor.
  `@Transactional` geri alma da bunu engeller.
- *Yakalayan testler:* `AccountServiceBlackBoxTest.deposit_reddedilenDeneme_failedKaydiOlusmali`, `AccountServiceBlackBoxTest.withdraw_reddedilenDeneme_failedKaydiOlusmali`, `para_yatirma.feature` ve `para_cekme.feature` → "Reddedilen …
  denemesi FAILED olarak kayda geçer".

**H-14: Olmayan hesap 200 dönüyor** · R-10.2, §7 · Orta
- *Yeniden üretme:* `GET /api/accounts/0000000000`
- *Beklenen:* 404 + §7 JSON gövdesi. *Gerçekleşen:* 200 OK, boş gövde.
- *Kök neden:* `AccountController.java:48-50` `orElse(ResponseEntity.ok(null))`. Servis katmanı doğru çalıştığı için
  (`getAccount` → AccountNotFoundException) bu hata **yalnızca HTTP katmanında** görülür.
- *Yakalayan testler:* `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`, Postman `[HATA H-14]`.

**H-15: Eşzamanlılıkta kayıp güncelleme** · G-5, R-2.5, R-3.6, R-4.6 · Kritik
- *Yeniden üretme:* Tek hesaba 50 eşzamanlı kullanıcı 60 sn boyunca 10 TL yatırsın (JMeter planı) veya
  32 iş parçacığı aynı anda 200 yatırma yapsın (WB-40).
- *Beklenen:* Bakiye = başarılı işlem sayısı × tutar; transferlerde toplam para sabit.
  *Gerçekleşen:* **Canlı serviste** 3.808 başarılı yatırmada **3.790 TL kayıp**. İki hesap arasındaki 993 başarılı
  transferden sonra toplam para 20.000 → **19.998 TL**; 7 transfer HTTP 500 döndü. Yerelde 6.800 başarılı
  yatırmada **24.950 TL kayıp**. WB-42'de 40 eşzamanlı 50 TL çekimin hepsi
  başarılı döndü (2.000 TL çekildi), bakiye ise yalnızca 300 TL azaldı. Banka 1.700 TL zarara uğradı.
- *Kök neden:* Entity'de `@Version` yok, servis kilitsiz oku-değiştir-yaz yapıyor.
- *Yakalayan testler:* `AccountServiceConcurrencyTest.eszamanliParaYatirma_kayipGuncellemeOlmamali`, `AccountServiceConcurrencyTest.eszamanliCiftYonluTransfer_toplamParaKorunmali`, `AccountServiceConcurrencyTest.eszamanliParaCekme_bakiyeTutarliOlmali`, `performans/bankaccount-yuk-testi.jmx` tutarlılık
  doğrulaması.

**H-16: "NaN" tutarı kabul ediliyor (keşif bulgusu)** · R-2.2, R-3.2, G-2 · Kritik
- *Yeniden üretme:* 100 TL'lik hesap → `POST /deposit` gövdesi `{"amount":"NaN"}`
- *Beklenen:* 400 (tutar sıfırdan büyük bir sayı olmalı). *Gerçekleşen:* 200, `"balance": "NaN"`.
  Hesap bundan sonra **kalıcı olarak bozuk**: her yatırma veya çekim sonucu yine NaN.
- *Kök neden:* Jackson `"NaN"` metnini `Double.NaN`'a çeviriyor. `NaN < 0`, `NaN > limit` gibi karşılaştırmaların hepsi
  `false` olduğu için "negatif mantıkla" yazılmış kontrollerin hiçbiri tetiklenmiyor.
- *Yakalayan testler:* `AccountControllerIntegrationTest.deposit_nanTutar_400Donmeli`, `AccountServiceWhiteBoxTest.deposit_nanTutar_reddedilmeli`, Postman `[HATA H-16]` (2 istek).
- *Neden geçerli bir bulgu:* R-2.2 ve R-3.2 tutarın "**kesinlikle sıfırdan büyük**" olmasını ister. IEEE 754'e göre
  `NaN > 0` ifadesi **yanlıştır**; dolayısıyla NaN bu kuralı sağlamaz ve reddedilmelidir. G-2'ye göre tutar bir
  ondalıklı **sayıdır**, NaN ise tanım gereği sayı değildir. Bulgunun kasıtlı yerleştirilmiş olup olmaması geçerliliğini
  değiştirmez: Ödev Rehberi §1 "uygulama bu belgeden farklı davranıyorsa hata vardır" der. Etki "Kritik" olarak
  sınıflandırıldı, çünkü bakiye geri dönülemez biçimde yanlış bir değere (NaN) dönüşüyor. Bulgu, kural listesindeki
  sınır değerlerin (0 / 0,01) ötesine geçen **keşif testiyle** (sayı olmayan geçerli JSON değerleri) bulundu.

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**

| Teknik | Bulduğu hatalar | Güçlü olduğu alan |
|--------|-----------------|-------------------|
| Statik analiz (Checkstyle) | — | Stil; iş mantığını göremez |
| Kod incelemesi | H-02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15 (şüphe olarak) | Eksik kontrol, off-by-one, ölü parametre |
| Denklik sınıfı (EP) | H-01, 03, 04, 12, 13 | Geçersiz girdi sınıfları, durum kısıtları |
| Sınır değer (BVA) | H-01, 03, 05, 06, 11 | `<` / `<=` karışıklıkları |
| Karar tablosu | H-08, 09 | Koşul kombinasyonları (kaynak × hedef × aynı hesap) |
| Durum geçişi | H-10, 11 | Yasaklı geçişler |
| Beyaz kutu | H-02, 04, 06, 07, 08, 12, 16 | Tekrar üretilmesi zor durumlar (rastgelelik, zaman) |
| BDD | H-01, 03–13 | İş kuralının müşteri dilinde kabul testi |
| API / entegrasyon | H-01, 03, 04, 05, 08–12, **14**, **16** | HTTP katmanı, JSON dönüşümü, durum kodları |
| Performans / eşzamanlılık | **H-15** | Yük altındaki doğruluk |

**Yalnızca belirli bir teknikle bulunabilen hatalar:**
- **H-14** yalnızca API katmanında görülür; servis birim testleri doğru istisnayı alır.
- **H-15** yalnızca eşzamanlılık / yük altında görülür. Tek iş parçacıklı hiçbir test onu yakalayamaz.
  Transferdeki para kaybı ve HTTP 500 yanıtları ilk kez **canlı serviste**, gerçek ağ gecikmesi altında görüldü.
- **H-02** pratikte yalnızca beyaz kutu ile bulunabilir. Rastgele üretecin kontrol altına alınması gerekir.
- **H-07** kara kutu ile bulunması için bir gün beklemek gerekir. Beyaz kutu (geçmiş tarihli kayıt ekleme) bunu
  saniyelere indirdi.
- **H-16** hiçbir gereksinim maddesinde açıkça yazmaz. **Keşif testi** ile, JSON'un sayıları nasıl çözdüğü
  sorgulanarak bulundu.

**Gözlemler:**
- `service` paketinde **%100 dal kapsamasına** ulaşıldı, yine de bu pakette 15 hata vardı. Kapsama "test edilen kod"u
  ölçer, "olması gereken ama yazılmamış kod"u ölçemez. Hataların yarısından fazlası **eksik kontrol** türündendi.
- Aynı hatayı farklı katmanlarda yakalamak (ör. H-04: EP + WB + API + BDD + Postman) hatanın kullanıcıya hangi
  yüzle yansıdığını gösterdi. Örneğin CLOSED hesaptan çekimde gelen yanlış kod (409 yerine 422) yalnızca kara kutu
  testinde görüldü.
- Performans metrikleri kusursuz görünürken (p90 5 ms, %0 hata) para kayboldu. Yük testine her zaman bir
  **tutarlılık doğrulaması** eklenmeli.
- Zamanlamaya bağlı testler kırılgan olabilir. WB-41'in ilk sürümü yalnızca toplam bakiyeye bakıyordu ve bir koşuda
  yeşil geçti, çünkü iki yöndeki kayıplar birbirini götürdü. Test, yön bazlı sayaçla güçlendirildi ve deterministik
  olarak kırmızıya döndü.

**Projeye yeniden başlasam:**
- Gereksinimlerden önce bir **izlenebilirlik matrisi** (R-x.y → Test ID) çıkarır, test yazarken onu doldururdum.
- Eşzamanlılık ve canlı servis testlerine projenin başında başlardım. En kritik hata (H-15) en son tekniklerle bulunuyor.
- Para alanları için `BigDecimal` kullanılmasını ve `@Version` eklenmesini düzeltme önerisi olarak raporlardım.
  Bu iki değişiklik H-12, H-15 ve H-16'yı kökten kapatır.
- Mutasyon testi (PIT) ekleyerek "%100 dal kapsamı"nın ne kadar güçlü olduğunu ölçerdim.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Repo: <https://github.com/teflon23/bil002-selenium-cucumber-24010903045> · Gereksinimler: `docs/ODEV_KISIM2_SELENIUM_CUCUMBER.md`

### K2.1 Seçilen Uygulama
- **Site / uygulama:** [SauceDemo](https://www.saucedemo.com). Swag Labs demo e-ticaret uygulaması; yalnızca sitenin
  kendi demo hesapları kullanıldı (`standard_user`, `locked_out_user`).
- **Neden seçildi:** Test otomasyonu için tasarlanmış, kararlı ve herkese açık bir sitedir. Tüm elemanlarda
  `data-test` öznitelikleri olduğu için kırılgan olmayan locator'lar yazılabilir. Giriş, katalog, sepet ve ödeme gibi
  gerçekçi uçtan uca akışlar içerir; kasıtlı hata mesajları sayesinde negatif senaryolar da yazılabilir.
- **Test edilen akışlar:** (1) Giriş ve oturum yönetimi; (2) ürün listeleme, sıralama ve sepet yönetimi;
  (3) uçtan uca satın alma (checkout).

### K2.2 Senaryo Tablosu

Teknoloji: Java 17, Selenium 4.55, Cucumber 7.34 (Türkçe Gherkin, `# language: tr`), JUnit 5 Platform Suite,
PicoContainer.

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|:--------------:|:---------------:|:-----------------:|---------------|
| `01_authentication.feature` | 4 (8 koşu) | 2 / 2 | Evet (5 satır: kilitli kullanıcı, hatalı şifre, bilinmeyen kullanıcı, boş ad, boş şifre) | Başarılı giriş, hatalı/eksik giriş, çıkış, oturumsuz erişim engeli |
| `02_inventory_and_cart.feature` | 5 (8 koşu) | 5 / 0 | Evet (4 sıralama ölçütü) | 6 ürünün listelenmesi, ad/fiyat sıralaması, çoklu ürün ekleme, sepetten çıkarma, sepetin boşalması |
| `03_checkout_e2e.feature` | 3 (5 koşu) | 2 / 1 | Evet (3 eksik alan) | Uçtan uca sipariş + ara toplam/vergi/toplam doğrulaması, form validasyonu, iptal edince sepetin korunması |
| **Toplam** | **12 (21 koşu)** | **9 / 3** | **3 Outline** | |

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `BasePage` | Ortak `WebDriverWait`, güvenli tıklama/yazma, görünürlük/URL beklemeleri. Tüm sayfaların atası |
| `LoginPage` | Giriş formu (`data-test="username"`, `password`, `login-button`), hata mesajı |
| `InventoryPage` | Ürün listesi, ad/fiyat okuma, sıralama menüsü, ürün bazlı "Add/Remove" butonları |
| `HeaderComponent` | Sepet rozeti sayısı, sepete gitme, menü ve çıkış (sayfadan bağımsız bileşen) |
| `CartPage` | Sepetteki ürünler ve adetleri, çıkarma, "Checkout" / "Continue Shopping" |
| `CheckoutPage` | Bilgi adımı (ad/soyad/posta kodu, hata, iptal), özet adımı (ara toplam, vergi, toplam), onay sayfası |

Destek katmanı:
- `driver/DriverFactory`: `ThreadLocal<WebDriver>`; headless, incognito, şifre sızıntısı uyarısı kapalı.
- `config/TestConfig`: `baseUrl`, `headless`, `timeout` sistem özellikleri.
- `stepdefs/Hooks`: her senaryoda yeni tarayıcı; hata anında ekran görüntüsü rapora gömülür.
- `stepdefs/TestContext`: PicoContainer ile adımlar arası paylaşılan durum.
- Adım sınıfları: `GirisAdimlari`, `UrunVeSepetAdimlari`, `OdemeAdimlari`.

### K2.4 Bekleme (Wait) Stratejisi

- Projede **hiç `Thread.sleep` ve implicit wait yok**. Tüm etkileşimler `BasePage` içindeki açık bekleme
  (`WebDriverWait` + `ExpectedConditions`) yardımcılarından geçer:
  - `visibilityOfElementLocated` / `visibilityOfAllElementsLocatedBy`: okuma öncesi (ürün listesi, hata mesajı, toplamlar)
  - `elementToBeClickable`: her tıklamadan önce
  - `invisibilityOfElementLocated`: sepet rozetinin kaybolması, ürün çıkarıldıktan sonra listeden düşmesi
  - `urlContains`: sayfa geçişlerinin (inventory → cart → checkout-step-one/two → complete) tamamlanması
- Sepet rozeti için özel koşul: `HeaderComponent.waitForCartBadgeCount(n)` rozet metni beklenen sayıya eşit olana
  kadar bekler. Böylece "ekle" tıklamasından sonra DOM güncellenmeden yapılan doğrulama hatası önlenir.
- Zaman aşımı `-Dtimeout` ile ayarlanabilir (varsayılan 10 sn).

### K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Belirti | Çözüm |
|-------|---------|-------|
| Chrome "şifre sızıntısı" açılır penceresi | Girişten sonra açılan pencere tıklamaları engelledi | ChromeOptions'ta `profile.password_manager_leak_detection=false` tercihi ve `--incognito` |
| Sürücü/tarayıcı sürüm uyumsuzluğu | `SessionNotCreatedException` (PATH'teki chromedriver 147, Chrome 158) | Sürücü yönetimi Selenium Manager'a bırakıldı; yerelde `-Dwebdriver.chrome.driver` ile eşleşen sürücü verildi |
| `@After` hook'unun asıl hatayı gizlemesi | Tarayıcı açılamayınca ekran görüntüsü denemesi `IllegalStateException` fırlattı | `DriverFactory.isStarted()` koruması; ekran görüntüsü yalnızca sürücü varsa alınır |
| Türkçe karakterli dosya adları | Senaryo adından üretilen ekran görüntüsü adlarında `ş, ğ, ı` kayboluyordu | Dosya adı temizleme `[^\p{L}\p{N}_-]` ile Unicode harfleri korur; `-Dfile.encoding=UTF-8` |
| Kırılgan locator riski | CSS sınıfları tema değişikliğinde değişebilir | Yalnızca `data-test` öznitelikleri ve ürün adına göre dinamik locator'lar |
| Sepet rozetinin geç güncellenmesi | Tıklama sonrası anlık okumada eski sayı | Rozet sayısına özel açık bekleme (K2.4) |
| Tutarların ondalık hesabı | `double` toplamlarında kayan nokta farkı | Beklenen vergi `BigDecimal` + HALF_UP ile %8 üzerinden hesaplanır; ara toplam/vergi/toplam 0,001 toleransla karşılaştırılır |

### K2.6 Çalıştırma Sonucu

```
mvn -B test -Pheadless
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 29.6 s
[INFO] BUILD SUCCESS
```

21 senaryo koşusunun 21'i canlı www.saucedemo.com'a karşı headless Chrome ile geçti. Raporlar
`target/cucumber-reports/` altına HTML, JSON ve JUnit XML olarak yazılır. GitHub Actions (`ui-tests.yml`) aynı komutu
çalıştırır ve raporları artifact olarak yükler. Kasıtlı olarak bozulan bir senaryoda ekran görüntüsünün HTML rapora
gömüldüğü ayrıca doğrulandı.

![Cucumber HTML raporu](img/k2-cucumber-rapor.png)
![Kısım 2 GitHub Actions — çalışmalar](img/k2-ci-calismalar.png)
![Kısım 2 GitHub Actions — Summary: 21 toplam, 21 geçen, 0 başarısız](img/k2-ci.png)
