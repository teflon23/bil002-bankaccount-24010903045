package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;

/**
 * Durum geçiş testleri (GEREKSINIMLER §4.2). Tablonun 11 satırının tamamı test edilir:
 * ST-01, ST-03, ST-06, ST-07 ve ST-10 {@link AccountServiceBlackBoxTest} içinde, kalanlar burada.
 * Reddedilen geçişlerde hesap durumu ve bakiye değişmemelidir (G-4).
 */
class StateTransitionTest extends BlackBoxTestSupport {

    /** ST-02 | §4.2 satır 2, R-6.1: ACTIVE --unfreeze--&gt; reddedilir, ACTIVE kalır. */
    @Test
    void aktifHesap_dondurmaKaldirma_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 100.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, durum(hesap));
    }

    /** ST-04 | §4.2 satır 4, R-7.2: ACTIVE --close [bakiye ≠ 0]--&gt; reddedilir, ACTIVE kalır. Rapor: H-11. */
    @Tag("hata")
    @Test
    void aktifHesap_bakiyeliKapatma_reddedilmeli() {
        Account hesap = yeniHesap(STANDARD, 500.0);

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertAll(
                () -> assertEquals(AccountStatus.ACTIVE, durum(hesap)),
                () -> assertEquals(500.0, bakiye(hesap), DELTA));
    }

    /** ST-05 | §4.2 satır 5, R-5.1: FROZEN --freeze--&gt; reddedilir (zaten dondurulmuş). Rapor: H-10. */
    @Tag("hata")
    @Test
    void dondurulmusHesap_tekrarDondurma_reddedilmeli() {
        Account hesap = dondurulmusHesap(STANDARD, 100.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, durum(hesap));
    }

    /** ST-08 | §4.2 satır 8, R-7.2: FROZEN --close [bakiye ≠ 0]--&gt; reddedilir, FROZEN kalır. Rapor: H-11. */
    @Tag("hata")
    @Test
    void dondurulmusHesap_bakiyeliKapatma_reddedilmeli() {
        Account hesap = dondurulmusHesap(PREMIUM, 2_500.0);

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertAll(
                () -> assertEquals(AccountStatus.FROZEN, durum(hesap)),
                () -> assertEquals(2_500.0, bakiye(hesap), DELTA));
    }

    /** ST-09 | §4.2 satır 9, R-5.1: CLOSED --freeze--&gt; reddedilir. */
    @Test
    void kapaliHesap_dondurma_reddedilmeli() {
        Account hesap = kapaliHesap(STANDARD);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    /** ST-11 | §4.2 satır 11, R-7.1: CLOSED --close--&gt; reddedilir (zaten kapalı). */
    @Test
    void kapaliHesap_tekrarKapatma_reddedilmeli() {
        Account hesap = kapaliHesap(PREMIUM);

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    /** ST-12 | §4.3, R-5.2, R-6.2: ACTIVE → FROZEN → ACTIVE döngüsünde bakiye korunur ve işlemler yeniden açılır. */
    @Test
    void dondurCoz_dongusu_bakiyeKorunurIslemlerYenidenAcilir() {
        Account hesap = yeniHesap(STANDARD, 1_000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.unfreezeAccount(hesap.getAccountNumber());

        accountService.deposit(hesap.getAccountNumber(), 1.0);

        assertAll(
                () -> assertEquals(AccountStatus.ACTIVE, durum(hesap)),
                () -> assertEquals(1_001.0, bakiye(hesap), DELTA));
    }
}
