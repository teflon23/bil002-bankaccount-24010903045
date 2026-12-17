package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/** faiz_ve_islem_gecmisi.feature adımları (R-8.x, R-9.x). */
public class FaizVeGecmisAdimlari {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankaDunyasi dunya;

    private List<Transaction> gecmis;

    @When("{string} hesabına aylık faiz uygulanmak istenir")
    public void faizUygulanmakIstenir(String musteri) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> accountService.calculateInterest(no));
    }

    @Then("{string} hesabına uygulanan faiz tutarı {tutar} TL olmalı")
    public void faizTutariOlmali(String musteri, Double beklenen) {
        Transaction faiz = accountService.getTransactionHistory(dunya.hesapNo(musteri)).stream()
                .filter(t -> t.getType() == TransactionType.INTEREST)
                .findFirst()
                .orElseThrow(() -> new AssertionError("INTEREST kaydı bulunamadı"));
        assertEquals(beklenen, faiz.getAmount(), DELTA);
    }

    @When("{string} işlem geçmişini sorgular")
    public void islemGecmisiniSorgular(String musteri) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> gecmis = accountService.getTransactionHistory(no));
    }

    @When("olmayan bir hesabın işlem geçmişi sorgulanır")
    public void olmayanHesabinGecmisi() {
        dunya.dene(() -> gecmis = accountService.getTransactionHistory("0000000000"));
    }

    @Then("işlem geçmişi en yeniden eskiye şu sırayla listelenmeli:")
    public void gecmisSiraliOlmali(List<Map<String, String>> beklenen) {
        dunya.islemBasarili();
        assertEquals(beklenen.size(), gecmis.size(), "Kayıt sayısı");
        for (int i = 0; i < beklenen.size(); i++) {
            Map<String, String> satir = beklenen.get(i);
            Transaction kayit = gecmis.get(i);
            assertEquals(satir.get("tür"), kayit.getType().name(), "Sıra " + (i + 1) + " tür");
            assertEquals(dunya.tutar(satir.get("tutar")), kayit.getAmount(), DELTA, "Sıra " + (i + 1) + " tutar");
            assertEquals(satir.get("durum"), kayit.getStatus().name(), "Sıra " + (i + 1) + " durum");
        }
    }

    @Then("işlem geçmişi boş bir liste olarak dönmeli")
    public void gecmisBosOlmali() {
        dunya.islemBasarili();
        assertTrue(gecmis.isEmpty());
    }
}
