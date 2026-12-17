package tr.edu.sakarya.bil002.tdd;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.AccountUpgradeService;

/**
 * TDD — Hesap türü yükseltme (STANDARD → PREMIUM) servis testleri.
 *
 * <p>Özellik kuralları (docs/RAPOR.md Bölüm 4):</p>
 * <ul>
 *   <li>U-1: Hesap yoksa "hesap bulunamadı" (404).</li>
 *   <li>U-2: Yalnızca ACTIVE hesap yükseltilebilir; FROZEN/CLOSED reddedilir (409).</li>
 *   <li>U-3: Yalnızca STANDARD hesap yükseltilebilir; zaten PREMIUM ise reddedilir (409).</li>
 *   <li>U-4: Bakiye en az 1.000,00 TL olmalıdır (sınır dahil); altındaysa reddedilir (422).</li>
 *   <li>U-5: Başarılı yükseltmede tür PREMIUM olur; bakiye ve durum değişmez.</li>
 *   <li>U-6: Yükseltme işlem (Transaction) kaydı oluşturmaz.</li>
 *   <li>U-7: Yükseltmeden sonra PREMIUM limitleri (ör. 50.000 TL yatırma) geçerlidir.</li>
 * </ul>
 */
@SpringBootTest
class AccountUpgradeServiceTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountUpgradeService upgradeService;

    @Autowired
    private AccountService accountService;

    /** TDD-01 | U-4 (alt sınır dahil), U-5: tam 1.000,00 TL bakiyeli ACTIVE STANDARD hesap yükseltilir. */
    @Test
    void upgrade_sinirBakiye1000_premiumOlmali() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 1_000.0);

        Account sonuc = upgradeService.upgradeToPremium(hesap.getAccountNumber());

        Account kayitli = accountService.getAccount(hesap.getAccountNumber());
        assertAll(
                () -> assertEquals("PREMIUM", sonuc.getAccountType()),
                () -> assertEquals("PREMIUM", kayitli.getAccountType()),
                () -> assertEquals(1_000.0, kayitli.getBalance(), DELTA),
                () -> assertEquals(AccountStatus.ACTIVE, kayitli.getStatus()));
    }

    /** TDD-02 | U-4: 999,99 TL (sınırın hemen altı) reddedilir, tür STANDARD kalır. */
    @Test
    void upgrade_yetersizBakiye_reddedilmeli() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 999.99);

        assertThrows(InsufficientBalanceException.class,
                () -> upgradeService.upgradeToPremium(hesap.getAccountNumber()));
        assertEquals("STANDARD", accountService.getAccount(hesap.getAccountNumber()).getAccountType());
    }

    /** TDD-03 | U-2: FROZEN hesap (bakiye yeterli olsa da) yükseltilemez. */
    @Test
    void upgrade_dondurulmusHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 5_000.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> upgradeService.upgradeToPremium(hesap.getAccountNumber()));
        assertEquals("STANDARD", accountService.getAccount(hesap.getAccountNumber()).getAccountType());
    }

    /** TDD-04 | U-2: CLOSED hesap yükseltilemez. */
    @Test
    void upgrade_kapaliHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> upgradeService.upgradeToPremium(hesap.getAccountNumber()));
    }

    /** TDD-05 | U-3: zaten PREMIUM olan hesap tekrar yükseltilemez. */
    @Test
    void upgrade_zatenPremium_reddedilmeli() {
        Account hesap = accountService.createAccount("Yükselt", "PREMIUM", 10_000.0);

        assertThrows(InvalidAccountStateException.class,
                () -> upgradeService.upgradeToPremium(hesap.getAccountNumber()));
    }

    /** TDD-06 | U-1: olmayan hesap → hesap bulunamadı. */
    @Test
    void upgrade_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> upgradeService.upgradeToPremium("0000000000"));
    }

    /** TDD-07 | U-6: yükseltme işlem kaydı oluşturmaz. */
    @Test
    void upgrade_islemKaydiOlusturmamali() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 2_000.0);

        upgradeService.upgradeToPremium(hesap.getAccountNumber());

        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty());
    }

    /** TDD-08 | U-7: yükseltmeden sonra PREMIUM yatırma limiti (50.000 TL) uygulanır. */
    @Test
    void upgrade_sonrasiPremiumLimitleriGecerli() {
        Account hesap = accountService.createAccount("Yükselt", "STANDARD", 1_500.0);

        upgradeService.upgradeToPremium(hesap.getAccountNumber());

        assertDoesNotThrow(() -> accountService.deposit(hesap.getAccountNumber(), 50_000.0));
        assertEquals(51_500.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), DELTA);
    }
}
