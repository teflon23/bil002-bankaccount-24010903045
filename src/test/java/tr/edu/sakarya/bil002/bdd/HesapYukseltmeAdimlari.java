package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.service.AccountUpgradeService;

/** hesap_yukseltme.feature adımları (TDD ile eklenen özellik, U-1 – U-7). */
public class HesapYukseltmeAdimlari {

    @Autowired
    private AccountUpgradeService upgradeService;

    @Autowired
    private BankaDunyasi dunya;

    @When("{string} hesabı PREMIUM türüne yükseltilmek istenir")
    public void yukseltilmekIstenir(String musteri) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> upgradeService.upgradeToPremium(no));
    }

    @Then("{string} müşterisinin hesap türü {word} olmalı")
    public void hesapTuruOlmali(String musteri, String tur) {
        assertEquals(tur, dunya.hesap(musteri).getAccountType());
    }
}
