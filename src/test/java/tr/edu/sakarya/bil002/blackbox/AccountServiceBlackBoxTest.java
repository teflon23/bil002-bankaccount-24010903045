package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 *
 * <p>Her metodun Javadoc'unda Test ID'si (EP-xx, BVA-xx, ST-xx, DT-xx) ve dayandığı gereksinim kodu
 * bulunur. {@code @Tag("hata")} taşıyan testler gereksinime aykırı bir davranışı yakalar (kırmızıdır);
 * karşılık gelen hata numarası (H-xx) docs/RAPOR.md Bölüm 9'dadır. Karar tablosu ve durum geçişinin
 * kalan satırları {@link TransferDecisionTableTest} ve {@link StateTransitionTest} sınıflarındadır.</p>
 */
class AccountServiceBlackBoxTest extends BlackBoxTestSupport {

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    /** EP-07 | R-2.5, R-2.6: geçerli sınıf (0 &lt; tutar ≤ limit, ACTIVE hesap) → bakiye artar, SUCCESS kaydı. */
    @Test
    void deposit_gecerliMiktar_basarili() {
        Account hesap = yeniHesap(STANDARD, 1000.0);

        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 500.0);

        assertAll(
                () -> assertEquals(1500.0, sonuc.getBalance(), DELTA),
                () -> assertEquals(1500.0, bakiye(hesap), DELTA),
                () -> assertEquals(1, kayitSayisi(hesap, TransactionType.DEPOSIT, TransactionStatus.SUCCESS)),
                () -> assertEquals(1500.0, gecmis(hesap).get(0).getBalanceAfter(), DELTA));
    }

    /** EP-08 | R-2.2: geçersiz sınıf "tutar = 0" reddedilmeli, bakiye değişmemeli (G-4). Rapor: H-03. */
    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 100.0);

        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        assertEquals(100.0, bakiye(hesap), DELTA);
    }

    /** EP-09 | R-2.2: geçersiz sınıf "tutar &lt; 0" reddedilmeli, bakiye değişmemeli. */
    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -50.0));
        assertEquals(100.0, bakiye(hesap), DELTA);
    }

    /** EP-10 | R-2.3, §4.3: geçersiz sınıf "hesap FROZEN" → 409; bakiye korunur. */
    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        Account hesap = dondurulmusHesap(STANDARD, 250.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertAll(
                () -> assertEquals(250.0, bakiye(hesap), DELTA),
                () -> assertEquals(AccountStatus.FROZEN, durum(hesap)));
    }

    /** EP-11 | R-2.3, §4.3: geçersiz sınıf "hesap CLOSED" → 409. */
    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        Account hesap = kapaliHesap(STANDARD);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    /** EP-12 | R-2.1: geçersiz sınıf "hesap mevcut değil" → hesap bulunamadı. */
    @Test
    void deposit_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit(OLMAYAN_HESAP_NO, 100.0));
    }

    /** EP-13 | R-2.7, §6: reddedilen yatırma denemesi DEPOSIT/FAILED kaydı bırakmalı. Rapor: H-13. */
    @Tag("hata")
    @Test
    void deposit_reddedilenDeneme_failedKaydiOlusmali() {
        Account hesap = yeniHesap(STANDARD, 100.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 20_000.0));

        List<Transaction> kayitlar = gecmis(hesap);
        assertEquals(1, kayitlar.size(), "Reddedilen deneme için tam bir FAILED kayıt bekleniyordu");
        assertAll(
                () -> assertEquals(TransactionType.DEPOSIT, kayitlar.get(0).getType()),
                () -> assertEquals(TransactionStatus.FAILED, kayitlar.get(0).getStatus()),
                () -> assertEquals(100.0, kayitlar.get(0).getBalanceAfter(), DELTA));
    }

    /** EP-01 | R-1.5, R-1.6: geçerli sınıf → ACTIVE, 10 haneli, ilk hanesi 0 olmayan numara. */
    @Test
    void createAccount_gecerliBilgiler_aktifHesapOlusur() {
        Account hesap = accountService.createAccount("Ayşe Yılmaz", STANDARD, 1000.0);

        assertAll(
                () -> assertEquals(AccountStatus.ACTIVE, hesap.getStatus()),
                () -> assertEquals(1000.0, hesap.getBalance(), DELTA),
                () -> assertEquals(STANDARD, hesap.getAccountType()),
                () -> assertTrue(hesap.getAccountNumber().matches("[1-9]\\d{9}"),
                        "Geçersiz hesap numarası: " + hesap.getAccountNumber()));
    }

    /** EP-02 | R-1.1: geçersiz sınıflar null / "" / yalnızca boşluk → reddedilmeli. */
    @ParameterizedTest(name = "ownerName=[{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void createAccount_gecersizSahipAdi_reddedilmeli(String sahip) {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(sahip, STANDARD, 0.0));
    }

    /** EP-03 | R-1.2: yalnızca birebir "STANDARD"/"PREMIUM"; küçük harf, bilinmeyen tür, boş, null reddedilir. */
    @ParameterizedTest(name = "accountType=[{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"standard", "Premium", "GOLD", " STANDARD"})
    void createAccount_gecersizHesapTuru_reddedilmeli(String tur) {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", tur, 0.0));
    }

    /** EP-04 | R-1.3: initialBalance = null → bakiye 0.0. */
    @Test
    void createAccount_baslangicBakiyesiNull_sifirKabulEdilmeli() {
        Account hesap = accountService.createAccount("Ali", PREMIUM, null);
        assertEquals(0.0, hesap.getBalance(), DELTA);
    }

    /** EP-05 | R-1.4: geçersiz sınıf "negatif başlangıç bakiyesi" reddedilmeli. Rapor: H-01. */
    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -500.0));
    }

    /** EP-06 | R-1.7: hesap açılışı işlem kaydı oluşturmaz (başlangıç bakiyesi olsa bile). */
    @Test
    void createAccount_islemKaydiOlusturulmamali() {
        Account hesap = yeniHesap(STANDARD, 5000.0);
        assertTrue(gecmis(hesap).isEmpty());
    }

    /** EP-27 | R-1.5: ardışık açılan hesapların numaraları benzersizdir. */
    @Test
    void createAccount_hesapNumaralariBenzersiz() {
        int adet = 200;
        Set<String> numaralar = new HashSet<>();
        for (int i = 0; i < adet; i++) {
            numaralar.add(yeniHesap(STANDARD, 0.0).getAccountNumber());
        }
        assertEquals(adet, numaralar.size());
    }

    /** EP-14 | R-3.6, R-3.7: geçerli çekim → bakiye azalır, WITHDRAWAL/SUCCESS kaydı. */
    @Test
    void withdraw_gecerliMiktar_basarili() {
        Account hesap = yeniHesap(STANDARD, 1000.0);

        accountService.withdraw(hesap.getAccountNumber(), 300.0);

        assertAll(
                () -> assertEquals(700.0, bakiye(hesap), DELTA),
                () -> assertEquals(1, kayitSayisi(hesap, TransactionType.WITHDRAWAL, TransactionStatus.SUCCESS)),
                () -> assertEquals(700.0, gecmis(hesap).get(0).getBalanceAfter(), DELTA));
    }

    /** EP-15 | R-3.3, §4.3: FROZEN hesaptan çekim reddedilmeli, bakiye korunmalı. Rapor: H-04. */
    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        Account hesap = dondurulmusHesap(STANDARD, 500.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
        assertEquals(500.0, bakiye(hesap), DELTA);
    }

    /** EP-16 | R-3.3, §7: CLOSED hesaptan çekim "hesap durumu" hatasıyla (409) reddedilmeli. Rapor: H-04. */
    @Tag("hata")
    @Test
    void withdraw_kapaliHesap_durumHatasiyleReddedilmeli() {
        Account hesap = kapaliHesap(STANDARD);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 10.0));
    }

    /** EP-17 | R-3.2: geçersiz sınıf "tutar ≤ 0" reddedilmeli. */
    @ParameterizedTest(name = "amount={0}")
    @ValueSource(doubles = {0.0, -0.01, -100.0})
    void withdraw_pozitifOlmayanMiktar_reddedilmeli(double tutar) {
        Account hesap = yeniHesap(STANDARD, 1000.0);

        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(hesap.getAccountNumber(), tutar));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    /** EP-18 | R-3.1: olmayan hesaptan çekim → hesap bulunamadı. */
    @Test
    void withdraw_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw(OLMAYAN_HESAP_NO, 10.0));
    }

    /** EP-19 | R-3.8, §6: reddedilen çekim denemesi WITHDRAWAL/FAILED kaydı bırakmalı. Rapor: H-13. */
    @Tag("hata")
    @Test
    void withdraw_reddedilenDeneme_failedKaydiOlusmali() {
        Account hesap = yeniHesap(STANDARD, 100.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 500.0));

        assertEquals(1, kayitSayisi(hesap, TransactionType.WITHDRAWAL, TransactionStatus.FAILED));
    }

    /** EP-20 | R-8.1: FROZEN hesaba faiz uygulanmaz. */
    @Test
    void calculateInterest_dondurulmusHesap_reddedilmeli() {
        Account hesap = dondurulmusHesap(PREMIUM, 1000.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    /** EP-21 | R-8.1: CLOSED hesaba faiz uygulanmaz. */
    @Test
    void calculateInterest_kapaliHesap_reddedilmeli() {
        Account hesap = kapaliHesap(STANDARD);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    /**
     * EP-25 | R-8.2, R-8.3, R-8.5: gereksinimdeki örnek tablonun uygulamanın doğru hesapladığı satırları.
     * (Tam sayı sonuç veren bakiyeler.)
     */
    @ParameterizedTest(name = "{0} bakiye={1} → faiz={2}")
    @CsvSource({
        "STANDARD, 12000.00, 30.00, 12030.00",
        "STANDARD,     0.00,  0.00,     0.00"
    })
    void calculateInterest_ornekTablo_tamSayiSonuclar(String tur, double bakiye, double faiz, double yeni) {
        assertFaiz(tur, bakiye, faiz, yeni);
    }

    /** EP-28 | R-8.4: faiz bakiyeye eklenir; yeni bakiye = eski bakiye + INTEREST kaydının tutarı. */
    @Test
    void calculateInterest_faizBakiyeyeEklenir() {
        Account hesap = yeniHesap(PREMIUM, 24000.0);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        Transaction faizKaydi = gecmis(hesap).get(0);
        assertAll(
                () -> assertEquals(TransactionType.INTEREST, faizKaydi.getType()),
                () -> assertEquals(24000.0 + faizKaydi.getAmount(), sonuc.getBalance(), DELTA),
                () -> assertEquals(sonuc.getBalance(), bakiye(hesap), DELTA),
                () -> assertEquals(sonuc.getBalance(), faizKaydi.getBalanceAfter(), DELTA));
    }

    /** EP-26 | R-8.3: kuruşlu sonuç veren örnek satırlar, yarım yukarı yuvarlanmalı. Rapor: H-12. */
    @Tag("hata")
    @ParameterizedTest(name = "{0} bakiye={1} → faiz={2}")
    @CsvSource({
        "STANDARD, 1000.00,  2.50, 1002.50",
        "PREMIUM,  1000.00,  4.17, 1004.17",
        "PREMIUM,  2500.50, 10.42, 2510.92"
    })
    void calculateInterest_ornekTablo_kurusluSonuclar(String tur, double bakiye, double faiz, double yeni) {
        assertFaiz(tur, bakiye, faiz, yeni);
    }

    /** EP-22 | R-9.1: olmayan hesabın işlem geçmişi → hesap bulunamadı. */
    @Test
    void getTransactionHistory_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory(OLMAYAN_HESAP_NO));
    }

    /** EP-23 | R-9.2, R-9.3: tüm işlemler en yeniden en eskiye sıralı döner. */
    @Test
    void getTransactionHistory_enYenidenEskiyeSirali() {
        Account hesap = yeniHesap(STANDARD, 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 100.0);
        accountService.withdraw(hesap.getAccountNumber(), 50.0);
        accountService.deposit(hesap.getAccountNumber(), 25.0);

        List<Transaction> kayitlar = gecmis(hesap);

        assertEquals(List.of(25.0, 50.0, 100.0), kayitlar.stream().map(Transaction::getAmount).toList());
        assertEquals(List.of(TransactionType.DEPOSIT, TransactionType.WITHDRAWAL, TransactionType.DEPOSIT),
                kayitlar.stream().map(Transaction::getType).toList());
    }

    /** EP-24 | R-9.4: işlemi olmayan hesap boş liste döner; CLOSED hesap sorgulanabilir. */
    @Test
    void getTransactionHistory_kapaliVeIslemsizHesap_bosListe() {
        Account hesap = kapaliHesap(PREMIUM);
        assertTrue(gecmis(hesap).isEmpty());
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    /** BVA-01 | R-2.2: alt sınır, tam 0,00 TL reddedilmeli; hiçbir SUCCESS kaydı oluşmamalı. Rapor: H-03. */
    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        Account hesap = yeniHesap(PREMIUM, 0.0);

        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(hesap.getAccountNumber(), 0.00));
        assertEquals(0, kayitSayisi(hesap, TransactionType.DEPOSIT, TransactionStatus.SUCCESS));
    }

    /** BVA-02 | R-2.2, G-1: alt sınırın hemen üstü, 0,01 TL (1 kuruş) kabul edilmeli. */
    @Test
    void deposit_birKurus_minimumGecerli() {
        Account hesap = yeniHesap(STANDARD, 0.0);
        accountService.deposit(hesap.getAccountNumber(), 0.01);
        assertEquals(0.01, bakiye(hesap), DELTA);
    }

    /** BVA-03 | §3, R-2.4: STANDARD üst sınır, tam 10.000,00 TL kabul edilmeli (limit kapsayıcı). */
    @Test
    void deposit_standartMaksimum_10000TL() {
        Account hesap = yeniHesap(STANDARD, 0.0);
        accountService.deposit(hesap.getAccountNumber(), 10_000.00);
        assertEquals(10_000.00, bakiye(hesap), DELTA);
    }

    /** BVA-04 | §3, R-2.4: STANDARD üst sınırın hemen üstü 10.000,01 ve 10.001 TL reddedilmeli (422). */
    @ParameterizedTest(name = "amount={0}")
    @ValueSource(doubles = {10_000.01, 10_001.00})
    void deposit_standartMaksimumuAsan_10001TL(double tutar) {
        Account hesap = yeniHesap(STANDARD, 0.0);

        assertThrows(LimitExceededException.class, () -> accountService.deposit(hesap.getAccountNumber(), tutar));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    /** BVA-05 | §3: PREMIUM üst sınır, tam 50.000,00 TL kabul edilmeli. */
    @Test
    void deposit_premiumMaksimum_50000TL() {
        Account hesap = yeniHesap(PREMIUM, 0.0);
        accountService.deposit(hesap.getAccountNumber(), 50_000.00);
        assertEquals(50_000.00, bakiye(hesap), DELTA);
    }

    /** BVA-06 | §3: PREMIUM üst sınırın hemen üstü 50.000,01 TL reddedilmeli. */
    @Test
    void deposit_premiumMaksimumuAsan_50000TL01() {
        Account hesap = yeniHesap(PREMIUM, 0.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50_000.01));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    /** BVA-07 | R-3.4: bakiye sınırı, bakiyenin tamamı çekilebilmeli (sonuç 0). Rapor: H-05. */
    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        Account hesap = yeniHesap(STANDARD, 750.0);

        accountService.withdraw(hesap.getAccountNumber(), 750.0);

        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    /** BVA-08 | R-3.4: bakiye + 0,01 TL çekim reddedilmeli (422), bakiye korunmalı. */
    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 750.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 750.01));
        assertEquals(750.0, bakiye(hesap), DELTA);
    }

    /** BVA-15 | R-3.2: çekimde alt sınırın hemen üstü, 0,01 TL kabul edilmeli. */
    @Test
    void withdraw_birKurus_minimumGecerli() {
        Account hesap = yeniHesap(STANDARD, 1.0);
        accountService.withdraw(hesap.getAccountNumber(), 0.01);
        assertEquals(0.99, bakiye(hesap), DELTA);
    }

    /** BVA-09 | §3, R-3.5: STANDARD günlük toplam tam 5.000,00 TL (3.000 + 2.000) kabul edilmeli. */
    @Test
    void withdraw_standartGunlukLimit_tam5000TL() {
        Account hesap = yeniHesap(STANDARD, 9_000.0);

        bugunCek(hesap, 3_000.0, 2_000.0);

        assertEquals(4_000.0, bakiye(hesap), DELTA);
    }

    /** BVA-10 | §3, R-3.5: STANDARD günlük toplam 5.000,01 TL reddedilmeli. */
    @Test
    void withdraw_standartGunlukLimitiAsan_5000TL01() {
        Account hesap = yeniHesap(STANDARD, 9_000.0);
        bugunCek(hesap, 5_000.0);

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 0.01));
        assertEquals(4_000.0, bakiye(hesap), DELTA);
    }

    /** BVA-11 | §3, R-3.5: PREMIUM günlük toplam tam 20.000,00 TL kabul edilmeli (kapsayıcı). Rapor: H-06. */
    @Tag("hata")
    @Test
    void withdraw_premiumGunlukLimit_tam20000TL() {
        Account hesap = yeniHesap(PREMIUM, 30_000.0);

        accountService.withdraw(hesap.getAccountNumber(), 20_000.0);

        assertEquals(10_000.0, bakiye(hesap), DELTA);
    }

    /** BVA-12 | §3, R-3.5: PREMIUM günlük toplam 20.000,01 TL reddedilmeli. */
    @Test
    void withdraw_premiumGunlukLimitiAsan_20000TL01() {
        Account hesap = yeniHesap(PREMIUM, 30_000.0);
        bugunCek(hesap, 15_000.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 5_000.01));
        assertEquals(15_000.0, bakiye(hesap), DELTA);
    }

    /** BVA-13 | R-1.4: başlangıç bakiyesi alt sınırı, tam 0 kabul edilmeli. */
    @Test
    void createAccount_sifirBaslangicBakiyesi_kabulEdilmeli() {
        assertEquals(0.0, yeniHesap(STANDARD, 0.0).getBalance(), DELTA);
    }

    /** BVA-14 | R-1.4: başlangıç bakiyesi alt sınırın hemen altı, -0,01 reddedilmeli. Rapor: H-01. */
    @Tag("hata")
    @Test
    void createAccount_eksiBirKurusBaslangicBakiyesi_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -0.01));
    }

    /** BVA-20 | R-7.2: kapatma için bakiye "tam 0"; 0,01 TL bakiyeli hesap kapatılamaz. Rapor: H-11. */
    @Tag("hata")
    @Test
    void closeAccount_birKurusBakiye_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 0.01);

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertNotEquals(AccountStatus.CLOSED, durum(hesap));
    }

    // ===================== DURUM GEÇİŞ TESTLERİ (§4.2) =====================

    /** ST-01 | §4.2 satır 1, R-5.2: ACTIVE --freeze--&gt; FROZEN, bakiye değişmez. */
    @Test
    void hesap_aktiftenDonduruldu() {
        Account hesap = yeniHesap(STANDARD, 300.0);

        Account sonuc = accountService.freezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.FROZEN, sonuc.getStatus());
        assertEquals(300.0, bakiye(hesap), DELTA);
    }

    /** ST-06 | §4.2 satır 6, R-6.2: FROZEN --unfreeze--&gt; ACTIVE, bakiye değişmez. */
    @Test
    void hesap_donduruldutanAktife() {
        Account hesap = dondurulmusHesap(STANDARD, 300.0);

        Account sonuc = accountService.unfreezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.ACTIVE, sonuc.getStatus());
        assertEquals(300.0, bakiye(hesap), DELTA);
    }

    /** ST-03 | §4.2 satır 3: ACTIVE --close [bakiye = 0]--&gt; CLOSED. */
    @Test
    void hesap_aktiftenKapali() {
        Account hesap = yeniHesap(PREMIUM, 0.0);

        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
    }

    /** ST-10 | §4.2 satır 10, R-7.4: CLOSED --unfreeze--&gt; reddedilir, hesap tekrar açılamaz. */
    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        Account hesap = kapaliHesap(STANDARD);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    /** ST-07 | §4.2 satır 7: FROZEN --close [bakiye = 0]--&gt; CLOSED. */
    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        Account hesap = dondurulmusHesap(STANDARD, 0.0);

        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    /** DT-01 | R-4.6, R-4.7: K=ACTIVE, H=ACTIVE, farklı hesap, bakiye yeterli → başarılı, 2 TRANSFER kaydı. */
    @Test
    void transfer_ikisiDeAktif_basarili() {
        Account kaynak = yeniHesap(STANDARD, 1000.0);
        Account hedef = yeniHesap(PREMIUM, 200.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 400.0);

        assertAll(
                () -> assertEquals(600.0, bakiye(kaynak), DELTA),
                () -> assertEquals(600.0, bakiye(hedef), DELTA),
                () -> assertEquals(1, kayitSayisi(kaynak, TransactionType.TRANSFER, TransactionStatus.SUCCESS)),
                () -> assertEquals(1, kayitSayisi(hedef, TransactionType.TRANSFER, TransactionStatus.SUCCESS)),
                () -> assertEquals(600.0, gecmis(kaynak).get(0).getBalanceAfter(), DELTA),
                () -> assertEquals(600.0, gecmis(hedef).get(0).getBalanceAfter(), DELTA));
    }

    /** DT-03 | R-4.3: K=FROZEN → 409; iki bakiye de değişmez (G-4, G-5). */
    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        Account kaynak = dondurulmusHesap(STANDARD, 1000.0);
        Account hedef = yeniHesap(STANDARD, 0.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    /** DT-05 | R-4.3: H=FROZEN → 409; para hedefe geçmemeli. Rapor: H-08. */
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        Account kaynak = yeniHesap(STANDARD, 1000.0);
        Account hedef = dondurulmusHesap(STANDARD, 0.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    /** DT-07 | R-4.4: kaynak = hedef → 400; sahte TRANSFER kaydı oluşmamalı. Rapor: H-09. */
    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 1000.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 100.0));
        assertTrue(gecmis(hesap).isEmpty(), "Reddedilen transfer kayıt bırakmamalı");
    }

    private void assertFaiz(String tur, double bakiye, double beklenenFaiz, double beklenenBakiye) {
        Account hesap = yeniHesap(tur, bakiye);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        Transaction faizKaydi = gecmis(hesap).get(0);
        assertAll(
                () -> assertEquals(beklenenBakiye, sonuc.getBalance(), DELTA),
                () -> assertEquals(TransactionType.INTEREST, faizKaydi.getType()),
                () -> assertEquals(TransactionStatus.SUCCESS, faizKaydi.getStatus()),
                () -> assertEquals(beklenenFaiz, faizKaydi.getAmount(), DELTA));
    }
}
