package tr.edu.sakarya.bil002.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.repository.AccountRepository;

@Service
public class AccountUpgradeService {

    private final AccountRepository accountRepository;

    public AccountUpgradeService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account upgradeToPremium(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStateException("Hesap aktif değil");
        }
        if ("PREMIUM".equals(account.getAccountType())) {
            throw new InvalidAccountStateException("Hesap zaten PREMIUM");
        }
        if (account.getBalance() < 1000) {
            throw new InsufficientBalanceException("Yükseltme için en az 1000 TL bakiye gerekir");
        }
        account.setAccountType("PREMIUM");
        return accountRepository.save(account);
    }
}
