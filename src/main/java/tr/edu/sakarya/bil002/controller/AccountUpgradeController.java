package tr.edu.sakarya.bil002.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountUpgradeService;

/**
 * TDD ile eklenen hesap türü yükseltme uç noktası. Mevcut {@code AccountController}'a dokunmamak için ayrı
 * sınıftır; aynı {@code /api/accounts} kök yolunu ve hata biçimini (GlobalExceptionHandler) kullanır.
 */
@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountUpgradeController {

    private final AccountUpgradeService upgradeService;

    public AccountUpgradeController(AccountUpgradeService upgradeService) {
        this.upgradeService = upgradeService;
    }

    @PostMapping("/{accountNumber}/upgrade")
    public ResponseEntity<Account> upgrade(@PathVariable String accountNumber) {
        return ResponseEntity.ok(upgradeService.upgradeToPremium(accountNumber));
    }
}
