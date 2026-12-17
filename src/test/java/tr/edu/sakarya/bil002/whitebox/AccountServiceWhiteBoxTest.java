package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.AopTestUtils;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: {@code AccountService} kaynak kodundaki her karar ve koşul için yazılmıştır.
 *
 * <p>Test ID'si WB-xx; Javadoc'ta hedeflenen satır/dal belirtilir. Zamana bağlı kurallar (G-6) için
 * testin başlangıç durumu, {@link TransactionRepository} üzerinden geçmiş tarihli işlem kaydı eklenerek
 * kurulur; gerçekte bir gün beklemek gerekmez.</p>
 */
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double DELTA = 0.001;
    private static final String STANDARD = AccountService.STANDARD;
    private static final String PREMIUM = AccountService.PREMIUM;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    // ---------------------------------------------------------------- calculateInterest (satır 166-178)

    /** WB-01 | satır 170 ternary → STANDARD dalı (%3). Tam sayı sonuç verdiği için doğru hesaplanır. */
    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        Account hesap = hesapAc(STANDARD, 12_000.0);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(12_030.0, sonuc.getBalance(), DELTA);
        assertEquals(30.0, sonGecmisKaydi(hesap).getAmount(), DELTA);
    }

    /** WB-02 | satır 170 ternary → PREMIUM dalı (%5): 2.400 × 0,05 / 12 = 10,00. */
    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        Account hesap = hesapAc(PREMIUM, 2_400.0);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(2_410.0, sonuc.getBalance(), DELTA);
        assertEquals(TransactionType.INTEREST, sonGecmisKaydi(hesap).getType());
    }

    /**
     * WB-03 | R-8.3, satır 171: {@code getBalance().longValue()} kuruşları atar ve tamsayı bölmesi yapılır.
     * 1.000,99 × 0,03 / 12 = 2,5025 → 2,50 olmalı; kod 2,00 hesaplar. Rapor: H-12.
     */
    @Tag("hata")
    @Test
    void calculateInterest_kesirliSonuc_tamsayiBolmesiyleKaybolmamali() {
        Account hesap = hesapAc(STANDARD, 1_000.99);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(1_003.49, sonuc.getBalance(), DELTA);
    }

    /**
     * WB-04 | R-8.3, satır 171: küçük bakiyede ara sonuç 12'den küçük kalınca faiz tamamen sıfırlanır.
     * 399 × 0,03 / 12 = 0,9975 → yarım yukarı 1,00 olmalı. Rapor: H-12.
     */
    @Tag("hata")
    @Test
    void calculateInterest_kucukBakiye_faizSifirlanmamali() {
        Account hesap = hesapAc(STANDARD, 399.0);

        accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(1.00, sonGecmisKaydi(hesap).getAmount(), DELTA);
    }

    /** WB-05 | requireActive (satır 186-190) true dalı calculateInterest üzerinden. */
    @Test
    void calculateInterest_aktifOlmayanHesap_requireActiveDali() {
        Account hesap = hesapAc(PREMIUM, 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    // ---------------------------------------------------------------- checkDailyWithdrawalLimit (212-224)

    /** WB-06 | satır 220 else-if (STANDARD): toplam = 5.000 → false dalı, toplam = 5.000,01 → true dalı. */
    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        Account hesap = hesapAc(STANDARD, 10_000.0);

        accountService.withdraw(hesap.getAccountNumber(), 5_000.0);

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 0.01));
        assertEquals(5_000.0, bakiye(hesap), DELTA);
    }

    /** WB-07 | satır 215-216 (PREMIUM dalı): toplam 19.999,99 → false dalı, 20.000,01 → true dalı. */
    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        Account hesap = hesapAc(PREMIUM, 30_000.0);

        accountService.withdraw(hesap.getAccountNumber(), 19_999.99);

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 0.02));
        assertEquals(10_000.01, bakiye(hesap), DELTA);
    }

    /**
     * WB-08 | R-3.5, §3, satır 216: PREMIUM dalı {@code total >= limit} kullanıyor, STANDARD dalı ({@code >}) ile
     * tutarsız. Toplamı tam 20.000 yapan ikinci çekim kabul edilmeli. Rapor: H-06.
     */
    @Tag("hata")
    @Test
    void withdraw_premiumLimitTamEsitlik_kabulEdilmeli() {
        Account hesap = hesapAc(PREMIUM, 30_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15_000.0);

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 5_000.0));
    }

    /**
     * WB-09 | G-6, TransactionService.getDailyWithdrawalTotal: dünkü başarılı çekim bugünkü limite
     * sayılmamalı. Dün 5.000 TL çekilmiş STANDARD hesaptan bugün 100 TL çekilebilmeli. Rapor: H-07.
     */
    @Tag("hata")
    @Test
    void withdraw_dunkuCekimBugunkuLimiteSayilmamali() {
        Account hesap = hesapAc(STANDARD, 9_000.0);
        gecmisCekimEkle(hesap, 5_000.0, TransactionStatus.SUCCESS, dun(LocalTime.NOON));

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
    }

    /** WB-10 | G-6 gün sınırı: dün 23:59:59'daki çekim bugüne sayılmamalı. Rapor: H-07. */
    @Tag("hata")
    @Test
    void withdraw_gunSiniri_dun235959_bugunSayilmamali() {
        Account hesap = hesapAc(PREMIUM, 50_000.0);
        gecmisCekimEkle(hesap, 20_000.0, TransactionStatus.SUCCESS, dun(LocalTime.of(23, 59, 59)));

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 1_000.0));
    }

    /** WB-11 | G-6 gün sınırı: bugün 00:00:00'daki çekim bugüne sayılmalı (toplam limiti doldurur). */
    @Test
    void withdraw_gunSiniri_bugun000000_bugunSayilmali() {
        Account hesap = hesapAc(STANDARD, 9_000.0);
        gecmisCekimEkle(hesap, 5_000.0, TransactionStatus.SUCCESS, LocalDate.now().atStartOfDay());

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 0.01));
    }

    /** WB-12 | §3 / §6: FAILED çekim denemeleri günlük toplama dahil edilmez (status filtresi). */
    @Test
    void withdraw_failedKayitlarLimiteDahilEdilmemeli() {
        Account hesap = hesapAc(STANDARD, 9_000.0);
        gecmisCekimEkle(hesap, 4_000.0, TransactionStatus.FAILED, LocalDateTime.now());

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 5_000.0));
    }

    // ---------------------------------------------------------------- withdraw / ensureSufficientBalance

    /** WB-13 | satır 95: {@code amount == null} kısa devre dalı. */
    @Test
    void withdraw_nullTutar_reddedilmeli() {
        Account hesap = hesapAc(STANDARD, 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(hesap.getAccountNumber(), null));
    }

    /** WB-14 | satır 200 true dalı: amount &gt; bakiye → InsufficientBalanceException. */
    @Test
    void withdraw_yetersizBakiye_ensureSufficientBalanceDali() {
        Account hesap = hesapAc(STANDARD, 100.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.5));
    }

    /**
     * WB-15 | satır 93-106: {@code deposit} ve {@code calculateInterest} {@code requireActive} çağırırken
     * {@code withdraw} çağırmıyor; FROZEN hesaptan para çekilebiliyor. R-3.3. Rapor: H-04.
     */
    @Tag("hata")
    @Test
    void withdraw_requireActiveCagrisiEksik_dondurulmusHesaptanCekim() {
        Account hesap = hesapAc(STANDARD, 500.0);
        hesap = accountService.freezeAccount(hesap.getAccountNumber());
        String no = hesap.getAccountNumber();

        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 500.0 / 2));
    }

    // ---------------------------------------------------------------- deposit

    /** WB-16 | satır 79: {@code amount == null} dalı. */
    @Test
    void deposit_nullTutar_reddedilmeli() {
        Account hesap = hesapAc(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(hesap.getAccountNumber(), null));
    }

    /** WB-17 | satır 206 ternary: PREMIUM limiti 50.000 / STANDARD limiti 10.000; satır 207 iki dal. */
    @ParameterizedTest(name = "{0} {1} TL → limit aşımı={2}")
    @CsvSource({
        "STANDARD, 10000.00, false",
        "STANDARD, 10000.01, true",
        "PREMIUM,  50000.00, false",
        "PREMIUM,  50000.01, true"
    })
    void deposit_checkDepositLimitDallari(String tur, double tutar, boolean asimBekleniyor) {
        Account hesap = hesapAc(tur, 0.0);
        if (asimBekleniyor) {
            assertThrows(LimitExceededException.class, () -> accountService.deposit(hesap.getAccountNumber(), tutar));
            assertEquals(0.0, bakiye(hesap), DELTA);
        } else {
            accountService.deposit(hesap.getAccountNumber(), tutar);
            assertEquals(tutar, bakiye(hesap), DELTA);
        }
    }

    /**
     * WB-18 | satır 79: koşul yalnızca {@code amount < 0} kontrol ediyor; {@code NaN} hiçbir karşılaştırmayı
     * tetiklemediği için reddedilmiyor ve bakiye kalıcı olarak NaN oluyor. R-2.2, G-2. Rapor: H-16.
     */
    @Tag("hata")
    @Test
    void deposit_nanTutar_reddedilmeli() {
        Account hesap = hesapAc(STANDARD, 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), Double.NaN));
        assertEquals(100.0, bakiye(hesap), DELTA);
    }

    // ---------------------------------------------------------------- transfer / validateTransferParties

    /** WB-19 | satır 110: {@code amount == null} dalı. */
    @Test
    void transfer_nullTutar_reddedilmeli() {
        Account a = hesapAc(STANDARD, 100.0);
        Account b = hesapAc(STANDARD, 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), null));
    }

    /** WB-20 | satır 117 true dalı: kaynak bakiye &lt; tutar. */
    @Test
    void transfer_yetersizBakiyeDali() {
        Account a = hesapAc(STANDARD, 100.0);
        Account b = hesapAc(STANDARD, 0.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 100.01));
    }

    /** WB-21 | satır 194 true dalı: kaynak ACTIVE değil. */
    @Test
    void transfer_kaynakAktifDegilDali() {
        Account a = hesapAc(STANDARD, 100.0);
        Account b = hesapAc(STANDARD, 0.0);
        accountService.freezeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
    }

    /**
     * WB-22 | satır 193-197: {@code validateTransferParties(source, target)} {@code target} parametresini hiç
     * kullanmıyor (ölü parametre). Hedef CLOSED olsa da para aktarılıyor. R-4.3. Rapor: H-08.
     */
    @Tag("hata")
    @Test
    void transfer_hedefParametresiKullanilmiyor_kapaliHedef() {
        Account a = hesapAc(STANDARD, 100.0);
        Account b = hesapAc(STANDARD, 0.0);
        accountService.closeAccount(b.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
    }

    // ---------------------------------------------------------------- createAccount / generateAccountNumber

    /** WB-23 | satır 46, 49, 52: tüm kısa devre kombinasyonları ve initialBalance ternary'sinin iki dalı. */
    @Test
    void createAccount_tumKosulDallari() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> accountService.createAccount(null, STANDARD, 0.0)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> accountService.createAccount(" ", STANDARD, 0.0)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> accountService.createAccount("Ali", "X", 0.0)),
                () -> assertEquals(0.0, accountService.createAccount("Ali", PREMIUM, null).getBalance(), DELTA),
                () -> assertEquals(5.0, accountService.createAccount("Ali", STANDARD, 5.0).getBalance(), DELTA),
                () -> assertEquals("Ali", accountService.createAccount("  Ali  ", STANDARD, 0.0).getOwnerName()));
    }

    /**
     * WB-24 | satır 226-228 + Account.accountNumber ({@code unique} kısıtı yok): numara rastgele üretiliyor,
     * çakışma kontrolü yapılmıyor. Rastgele üreteci aynı tohumla iki kez başlatarak çakışma
     * deterministik biçimde üretilir; R-1.5'e göre ikinci hesap farklı numara almalıydı. Rapor: H-02.
     */
    @Tag("hata")
    @Test
    void generateAccountNumber_cakismaKontroluYok() throws ReflectiveOperationException {
        AccountService hedef = AopTestUtils.getTargetObject(accountService);
        Field randomAlani = AccountService.class.getDeclaredField("random");
        randomAlani.setAccessible(true);
        Object orijinal = randomAlani.get(hedef);
        try {
            randomAlani.set(hedef, new Random(2026L));
            String birinci = hesapAc(STANDARD, 0.0).getAccountNumber();
            randomAlani.set(hedef, new Random(2026L));
            String ikinci = hesapAc(STANDARD, 0.0).getAccountNumber();

            assertNotEquals(birinci, ikinci, "Aynı hesap numarası iki hesaba verildi");
        } finally {
            randomAlani.set(hedef, orijinal);
        }
    }

    /** WB-25 | generateAccountNumber aralığı: [1.000.000.000, 9.999.999.999] → her zaman 10 hane, ilk hane ≠ 0. */
    @Test
    void generateAccountNumber_aralikKontrolu() {
        for (int i = 0; i < 100; i++) {
            String no = hesapAc(STANDARD, 0.0).getAccountNumber();
            assertTrue(no.matches("[1-9]\\d{9}"), no);
        }
    }

    // ---------------------------------------------------------------- freeze / unfreeze / close

    /** WB-26 | freeze satır 135, unfreeze satır 146, close satır 157: her iki dal da. */
    @Test
    void durumMetotlari_tumDallar() {
        Account hesap = hesapAc(STANDARD, 0.0);
        String no = hesap.getAccountNumber();

        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        accountService.freezeAccount(no);
        accountService.unfreezeAccount(no);
        accountService.closeAccount(no);
        assertAll(
                () -> assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no)),
                () -> assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no)),
                () -> assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no)));
    }

    /** WB-27 | findAccount: Optional boş / dolu; getAllAccounts yeni hesabı içerir. */
    @Test
    void findAccount_veGetAllAccounts() {
        Account hesap = hesapAc(PREMIUM, 1.0);

        assertTrue(accountService.findAccount(hesap.getAccountNumber()).isPresent());
        assertTrue(accountService.findAccount("0000000000").isEmpty());
        assertTrue(accountService.getAllAccounts().stream()
                .anyMatch(a -> a.getAccountNumber().equals(hesap.getAccountNumber())));
    }

    // ---------------------------------------------------------------- yardımcılar

    private Account hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Beyaz Kutu", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    private Transaction sonGecmisKaydi(Account hesap) {
        return accountService.getTransactionHistory(hesap.getAccountNumber()).get(0);
    }

    private static LocalDateTime dun(LocalTime saat) {
        return LocalDate.now().minusDays(1).atTime(saat);
    }

    /** Geçmiş/belirli zamanlı işlem kaydını doğrudan repository'ye yazar (zamanı kontrol etmenin yolu). */
    private void gecmisCekimEkle(Account hesap, double tutar, TransactionStatus durum, LocalDateTime zaman) {
        Transaction kayit = new Transaction(hesap.getAccountNumber(), TransactionType.WITHDRAWAL, tutar,
                hesap.getBalance(), "Test verisi", durum);
        kayit.setTimestamp(zaman);
        transactionRepository.save(kayit);
    }
}
