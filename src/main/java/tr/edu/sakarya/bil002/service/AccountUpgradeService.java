package tr.edu.sakarya.bil002.service;

import org.springframework.stereotype.Service;

import tr.edu.sakarya.bil002.model.Account;

@Service
public class AccountUpgradeService {

    public Account upgradeToPremium(String accountNumber) {
        throw new UnsupportedOperationException("Hesap yükseltme henüz uygulanmadı");
    }
}
