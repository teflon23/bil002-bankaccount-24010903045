package tr.edu.sakarya.bil002.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.repository.AccountRepository;

/**
 * Hesap türü yükseltme (STANDARD → PREMIUM). TDD ile eklenen özellik (docs/RAPOR.md Bölüm 4).
 *
 * <ul>
 *   <li>U-1: Hesap yoksa {@code AccountNotFoundException} (404).</li>
 *   <li>U-2: Yalnızca ACTIVE hesap yükseltilebilir (409).</li>
 *   <li>U-3: Yalnızca STANDARD hesap yükseltilebilir (409).</li>
 *   <li>U-4: Bakiye en az {@value #MIN_UPGRADE_BALANCE} TL olmalıdır, sınır dahil (422).</li>
 *   <li>U-5/U-6: Yalnızca tür değişir; bakiye, durum ve işlem geçmişi etkilenmez.</li>
 * </ul>
 */
@Service
public class AccountUpgradeService {

    public static final double MIN_UPGRADE_BALANCE = 1_000.0;

    private static final Logger LOG = LoggerFactory.getLogger(AccountUpgradeService.class);

    private final AccountService accountService;
    private final AccountRepository accountRepository;

    public AccountUpgradeService(AccountService accountService, AccountRepository accountRepository) {
        this.accountService = accountService;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account upgradeToPremium(String accountNumber) {
        Account account = accountService.getAccount(accountNumber);
        requireActive(account);
        requireStandard(account);
        requireMinimumBalance(account);

        account.setAccountType(AccountService.PREMIUM);
        Account upgraded = accountRepository.save(account);
        LOG.info("Hesap PREMIUM'a yükseltildi: {}", accountNumber);
        return upgraded;
    }

    private static void requireActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStateException("Yalnızca aktif hesap yükseltilebilir: "
                    + account.getAccountNumber() + " (" + account.getStatus() + ")");
        }
    }

    private static void requireStandard(Account account) {
        if (!AccountService.STANDARD.equals(account.getAccountType())) {
            throw new InvalidAccountStateException("Hesap zaten " + account.getAccountType() + ": "
                    + account.getAccountNumber());
        }
    }

    private static void requireMinimumBalance(Account account) {
        if (account.getBalance() < MIN_UPGRADE_BALANCE) {
            throw new InsufficientBalanceException("Yükseltme için en az " + (long) MIN_UPGRADE_BALANCE
                    + " TL bakiye gerekir. Mevcut bakiye: " + account.getBalance() + " TL");
        }
    }
}
