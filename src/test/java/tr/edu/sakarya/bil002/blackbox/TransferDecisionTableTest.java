package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;

/**
 * Karar tablosu testleri (kara kutu).
 *
 * <p><b>Transfer karar tablosu</b>: koşullar K = kaynak durumu, H = hedef durumu, A = aynı hesap mı,
 * B = bakiye yeterli mi. DT-01, DT-03, DT-05 ve DT-07 {@link AccountServiceBlackBoxTest} içindedir.</p>
 *
 * <pre>
 * Kural   | DT-01 | DT-02 | DT-03 | DT-04 | DT-05 | DT-06 | DT-07 | DT-08
 * K       |   A   |   A   |   F   |   C   |   A   |   A   |   A   |   F
 * H       |   A   |   A   |   A   |   A   |   F   |   C   |  (=K) |   F
 * A       |   H   |   H   |   H   |   H   |   H   |   H   |   E   |   H
 * B       |   E   |   H   |   E   |   H   |   E   |   E   |   E   |   E
 * Sonuç   |  OK   |  422  |  409  |  409  |  409  |  409  |  400  |  409
 * </pre>
 *
 * <p><b>Limit karar tablosu</b>: hesap türü × işlem × tutar (DT-L1..DT-L6).</p>
 */
class TransferDecisionTableTest extends BlackBoxTestSupport {

    /** DT-02 | R-4.5: K=A, H=A, farklı, bakiye yetersiz → 422; iki bakiye de korunur (G-5). */
    @Test
    void transfer_bakiyeYetersiz_reddedilmeli() {
        Account kaynak = yeniHesap(STANDARD, 100.0);
        Account hedef = yeniHesap(STANDARD, 50.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.01));
        assertEquals(100.0, bakiye(kaynak), DELTA);
        assertEquals(50.0, bakiye(hedef), DELTA);
    }

    /** DT-04 | R-4.3: K=CLOSED → 409 (durum kuralı). */
    @Test
    void transfer_kaynakKapali_reddedilmeli() {
        Account kaynak = kapaliHesap(STANDARD);
        Account hedef = yeniHesap(STANDARD, 0.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 10.0));
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    /** DT-06 | R-4.3: H=CLOSED → 409; kapalı hesaba para girmemeli. Rapor: H-08. */
    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        Account kaynak = yeniHesap(STANDARD, 1000.0);
        Account hedef = kapaliHesap(STANDARD);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    /** DT-08 | R-4.3: K=FROZEN, H=FROZEN → 409. */
    @Test
    void transfer_ikisiDeDondurulmus_reddedilmeli() {
        Account kaynak = dondurulmusHesap(PREMIUM, 500.0);
        Account hedef = dondurulmusHesap(PREMIUM, 500.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(500.0, bakiye(kaynak), DELTA);
        assertEquals(500.0, bakiye(hedef), DELTA);
    }

    /** DT-09 | R-4.2: hedef hesap yok → hesap bulunamadı; kaynak bakiyesi korunur. */
    @Test
    void transfer_hedefYok_bulunamadi() {
        Account kaynak = yeniHesap(STANDARD, 1000.0);

        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), OLMAYAN_HESAP_NO, 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
    }

    /** DT-10 | R-4.2: kaynak hesap yok → hesap bulunamadı; hedef bakiyesi korunur. */
    @Test
    void transfer_kaynakYok_bulunamadi() {
        Account hedef = yeniHesap(STANDARD, 0.0);

        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(OLMAYAN_HESAP_NO, hedef.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    /** DT-11 | R-4.1: tutar ≤ 0 → 400. */
    @ParameterizedTest(name = "amount={0}")
    @ValueSource(doubles = {0.0, -0.01, -250.0})
    void transfer_pozitifOlmayanTutar_reddedilmeli(double tutar) {
        Account kaynak = yeniHesap(STANDARD, 1000.0);
        Account hedef = yeniHesap(STANDARD, 0.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), tutar));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
    }

    /** DT-12 (BVA-16) | R-4.5: bakiyenin tamamı transfer edilebilir. */
    @Test
    void transfer_tamBakiye_basarili() {
        Account kaynak = yeniHesap(STANDARD, 1234.56);
        Account hedef = yeniHesap(STANDARD, 0.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 1234.56);

        assertEquals(0.0, bakiye(kaynak), DELTA);
        assertEquals(1234.56, bakiye(hedef), DELTA);
    }

    /** DT-13 | R-4.8: transfer günlük çekim limitine dahil değildir ve transfer için ayrı limit yoktur. */
    @Test
    void transfer_gunlukCekimLimitineDahilEdilmemeli() {
        Account kaynak = yeniHesap(STANDARD, 20_000.0);
        Account hedef = yeniHesap(STANDARD, 0.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 12_000.0);

        assertDoesNotThrow(() -> accountService.withdraw(kaynak.getAccountNumber(), 5_000.0));
        assertAll(
                () -> assertEquals(3_000.0, bakiye(kaynak), DELTA),
                () -> assertEquals(12_000.0, bakiye(hedef), DELTA));
    }

    /**
     * DT-L1..DT-L6 | §3: limit karar tablosu (hesap türü × işlem × tutar).
     * Tutar tek seferlik yatırma ya da bugünkü toplam çekim tutarıdır.
     */
    @ParameterizedTest(name = "{0}: {1} {2} TL → {3}")
    @CsvSource({
        "DT-L1, STANDARD, YATIR, 10000.01, RED",
        "DT-L2, PREMIUM,  YATIR, 10000.01, KABUL",
        "DT-L3, PREMIUM,  YATIR, 50000.01, RED",
        "DT-L4, STANDARD, CEK,    5000.01, RED",
        "DT-L5, PREMIUM,  CEK,    5000.01, KABUL",
        "DT-L6, PREMIUM,  CEK,   19999.99, KABUL"
    })
    void limitKararTablosu(String kural, String tur, String islem, double tutar, String beklenen) {
        Account hesap = yeniHesap(tur, 25_000.0);
        Runnable islemi = "YATIR".equals(islem)
                ? () -> accountService.deposit(hesap.getAccountNumber(), tutar)
                : () -> accountService.withdraw(hesap.getAccountNumber(), tutar);

        if ("KABUL".equals(beklenen)) {
            islemi.run();
            double fark = "YATIR".equals(islem) ? tutar : -tutar;
            assertEquals(25_000.0 + fark, bakiye(hesap), DELTA, kural);
        } else {
            assertThrows(LimitExceededException.class, islemi::run, kural);
            assertEquals(25_000.0, bakiye(hesap), DELTA, kural);
        }
        assertTrue(bakiye(hesap) >= 0, kural);
    }
}
