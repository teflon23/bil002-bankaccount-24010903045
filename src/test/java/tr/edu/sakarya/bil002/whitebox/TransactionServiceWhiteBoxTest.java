package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu testleri: {@code TransactionService}. Sınıfta dallanma yoktur; testler her metodun
 * sorgu/filtre mantığını (tip, durum, tarih, sıralama) doğrudan doğrular.
 */
@SpringBootTest
class TransactionServiceWhiteBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountService accountService;

    /** WB-30 | record(): hesap numarası, tip, tutar, işlem sonrası bakiye, SUCCESS durumu ve zaman damgası. */
    @Test
    void record_tumAlanlariDoldurur() {
        Account hesap = accountService.createAccount("TS", "STANDARD", 750.0);

        Transaction kayit = transactionService.record(hesap, TransactionType.DEPOSIT, 250.0, "deneme");

        assertAll(
                () -> assertNotNull(kayit.getId()),
                () -> assertEquals(hesap.getAccountNumber(), kayit.getAccountNumber()),
                () -> assertEquals(TransactionType.DEPOSIT, kayit.getType()),
                () -> assertEquals(250.0, kayit.getAmount(), DELTA),
                () -> assertEquals(750.0, kayit.getBalanceAfter(), DELTA),
                () -> assertEquals(TransactionStatus.SUCCESS, kayit.getStatus()),
                () -> assertNotNull(kayit.getTimestamp()));
    }

    /** WB-31 | getDailyWithdrawalTotal(): yalnızca WITHDRAWAL + SUCCESS toplanır (tip ve durum filtresi). */
    @Test
    void getDailyWithdrawalTotal_tipVeDurumFiltresi() {
        String no = yeniHesapNo();
        kaydet(no, TransactionType.WITHDRAWAL, 100.0, TransactionStatus.SUCCESS, LocalDateTime.now());
        kaydet(no, TransactionType.WITHDRAWAL, 40.0, TransactionStatus.SUCCESS, LocalDateTime.now());
        kaydet(no, TransactionType.WITHDRAWAL, 900.0, TransactionStatus.FAILED, LocalDateTime.now());
        kaydet(no, TransactionType.TRANSFER, 700.0, TransactionStatus.SUCCESS, LocalDateTime.now());
        kaydet(no, TransactionType.DEPOSIT, 500.0, TransactionStatus.SUCCESS, LocalDateTime.now());

        assertEquals(140.0, transactionService.getDailyWithdrawalTotal(no), DELTA);
    }

    /** WB-32 | getDailyWithdrawalTotal(): başka hesabın çekimleri karışmaz; hiç kayıt yoksa 0. */
    @Test
    void getDailyWithdrawalTotal_hesapIzolasyonu() {
        String no = yeniHesapNo();
        kaydet(yeniHesapNo(), TransactionType.WITHDRAWAL, 300.0, TransactionStatus.SUCCESS, LocalDateTime.now());

        assertEquals(0.0, transactionService.getDailyWithdrawalTotal(no), DELTA);
    }

    /**
     * WB-33 | G-6: metot adı "günlük" toplam döndürdüğünü söylüyor ama sorguda zaman koşulu yok
     * ({@code findByAccountNumberAndTypeAndStatus}). Dünkü ve geçen haftaki çekimler de toplanıyor. Rapor: H-07.
     */
    @Tag("hata")
    @Test
    void getDailyWithdrawalTotal_yalnizcaBugunuToplamali() {
        String no = yeniHesapNo();
        kaydet(no, TransactionType.WITHDRAWAL, 200.0, TransactionStatus.SUCCESS, LocalDateTime.now());
        kaydet(no, TransactionType.WITHDRAWAL, 1_000.0, TransactionStatus.SUCCESS, LocalDateTime.now().minusDays(1));
        kaydet(no, TransactionType.WITHDRAWAL, 3_000.0, TransactionStatus.SUCCESS, LocalDateTime.now().minusDays(7));

        assertEquals(200.0, transactionService.getDailyWithdrawalTotal(no), DELTA);
    }

    /** WB-34 | getHistory(): zamana göre azalan; aynı zaman damgasında id'ye göre azalan (ikincil sıralama). */
    @Test
    void getHistory_zamanVeIdIleAzalanSirali() {
        String no = yeniHesapNo();
        LocalDateTime ayniAn = LocalDateTime.now().minusHours(1);
        Transaction eski = kaydet(no, TransactionType.DEPOSIT, 1.0, TransactionStatus.SUCCESS,
                LocalDateTime.now().minusDays(2));
        Transaction ilk = kaydet(no, TransactionType.DEPOSIT, 2.0, TransactionStatus.SUCCESS, ayniAn);
        Transaction ikinci = kaydet(no, TransactionType.WITHDRAWAL, 3.0, TransactionStatus.FAILED, ayniAn);

        List<Long> idler = transactionService.getHistory(no).stream().map(Transaction::getId).toList();

        assertEquals(List.of(ikinci.getId(), ilk.getId(), eski.getId()), idler);
        assertTrue(transactionService.getHistory(yeniHesapNo()).isEmpty());
    }

    private String yeniHesapNo() {
        return accountService.createAccount("TS", "PREMIUM", 0.0).getAccountNumber();
    }

    private Transaction kaydet(String no, TransactionType tip, double tutar, TransactionStatus durum,
                               LocalDateTime zaman) {
        Transaction t = new Transaction(no, tip, tutar, 0.0, "Test verisi", durum);
        t.setTimestamp(zaman);
        return transactionRepository.save(t);
    }
}
