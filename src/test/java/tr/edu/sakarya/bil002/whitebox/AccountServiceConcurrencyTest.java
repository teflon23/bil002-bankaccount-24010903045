package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık (race condition) testleri — beyaz kutu.
 *
 * <p>Kaynak kodda ne iyimser ({@code @Version}) ne kötümser kilit var; her işlem "oku → hesapla → yaz"
 * yapıyor. Aynı hesaba eşzamanlı istekler birbirinin yazdığı bakiyeyi ezer (lost update). Testler,
 * <b>başarılı dönen</b> işlemlerin toplamı ile son bakiyenin tutarlı olmasını (R-2.5, R-3.6, R-4.6) ve
 * transferde toplam paranın korunmasını (G-5) doğrular. Doğası gereği zamanlamaya bağlıdır; doğru bir
 * uygulamada her koşuda yeşil, mevcut uygulamada pratikte her koşuda kırmızıdır. Rapor: H-15.</p>
 */
@SpringBootTest
class AccountServiceConcurrencyTest {

    private static final double DELTA = 0.001;
    private static final int THREADS = 32;
    private static final long TIMEOUT_SECONDS = 60;

    @Autowired
    private AccountService accountService;

    /** WB-40 | R-2.5: 200 eşzamanlı 10 TL yatırma → bakiye = 10 × başarılı işlem sayısı. */
    @Tag("hata")
    @Test
    void eszamanliParaYatirma_kayipGuncellemeOlmamali() throws Exception {
        String no = accountService.createAccount("Eşzamanlı", "PREMIUM", 0.0).getAccountNumber();

        int basarili = hepsiniAyniAndaCalistir(200, i -> accountService.deposit(no, 10.0));

        Account son = accountService.getAccount(no);
        long kayit = kayitSayisi(no, TransactionType.DEPOSIT);
        assertAll(
                () -> assertEquals(basarili, kayit, "SUCCESS kayıt sayısı"),
                () -> assertEquals(basarili * 10.0, son.getBalance(), DELTA, "Kaybolan yatırma var"));
    }

    /** WB-41 | G-5, R-4.6: iki hesap arasında çift yönlü eşzamanlı transfer → toplam para sabit kalmalı. */
    @Tag("hata")
    @Test
    void eszamanliCiftYonluTransfer_toplamParaKorunmali() throws Exception {
        String a = accountService.createAccount("A", "PREMIUM", 10_000.0).getAccountNumber();
        String b = accountService.createAccount("B", "PREMIUM", 10_000.0).getAccountNumber();

        hepsiniAyniAndaCalistir(200, i -> {
            if (i % 2 == 0) {
                accountService.transfer(a, b, 10.0);
            } else {
                accountService.transfer(b, a, 10.0);
            }
        });

        double toplam = accountService.getAccount(a).getBalance() + accountService.getAccount(b).getBalance();
        assertEquals(20_000.0, toplam, DELTA, "Transferler sırasında para yok oldu veya yaratıldı");
    }

    /** WB-42 | R-3.4, R-3.6: eşzamanlı çekimlerde bakiye negatife düşmemeli ve çekilen para kaydedilmeli. */
    @Tag("hata")
    @Test
    void eszamanliParaCekme_bakiyeTutarliOlmali() throws Exception {
        String no = accountService.createAccount("Çekim", "STANDARD", 1_000.0).getAccountNumber();

        int basarili = hepsiniAyniAndaCalistir(40, i -> accountService.withdraw(no, 50.0));

        double bakiye = accountService.getAccount(no).getBalance();
        assertTrue(bakiye >= 0, "Negatif bakiye: " + bakiye);
        assertEquals(1_000.0 - basarili * 50.0, bakiye, DELTA,
                basarili + " çekim başarılı döndü ama bakiye buna uymuyor (banka zarara uğradı)");
    }

    /** Gönderilen işlemleri aynı anda başlatır, başarılı dönenlerin sayısını verir. */
    private int hepsiniAyniAndaCalistir(int adet, Islem islem) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(THREADS);
        CountDownLatch basla = new CountDownLatch(1);
        List<Future<Boolean>> sonuclar = new ArrayList<>();
        try {
            for (int i = 0; i < adet; i++) {
                final int sira = i;
                Callable<Boolean> gorev = () -> {
                    basla.await();
                    try {
                        islem.calistir(sira);
                        return true;
                    } catch (RuntimeException reddedildi) {
                        return false;
                    }
                };
                sonuclar.add(havuz.submit(gorev));
            }
            basla.countDown();
            int basarili = 0;
            for (Future<Boolean> sonuc : sonuclar) {
                if (sonuc.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    basarili++;
                }
            }
            return basarili;
        } finally {
            havuz.shutdownNow();
        }
    }

    private long kayitSayisi(String no, TransactionType tip) {
        return accountService.getTransactionHistory(no).stream()
                .filter(t -> t.getType() == tip && t.getStatus() == TransactionStatus.SUCCESS)
                .count();
    }

    @FunctionalInterface
    private interface Islem {
        void calistir(int sira);
    }
}
