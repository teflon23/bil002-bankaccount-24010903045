package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/** hesap_acma.feature adımları (R-1.1 – R-1.7). */
public class HesapAcmaAdimlari {

    /** Feature dosyasında "değer verilmedi" (null) anlamına gelen işaret. */
    private static final String YOK = "YOK";
    private static final String YENI = "yeni müşteri";

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankaDunyasi dunya;

    private Account yeniHesap;
    private final Set<String> acilanNumaralar = new HashSet<>();

    @When("{string} adına {string} türünde ve {string} başlangıç bakiyesiyle hesap açılmak istenir")
    public void hesapAcilmakIstenir(String sahip, String tur, String baslangic) {
        Double bakiye = YOK.equals(baslangic) ? null : dunya.tutar(baslangic);
        String tip = YOK.equals(tur) ? null : tur;
        dunya.dene(() -> {
            yeniHesap = accountService.createAccount(sahip, tip, bakiye);
            dunya.hesapKaydet(YENI, yeniHesap);
        });
    }

    @When("art arda {int} hesap açılır")
    public void artArdaHesapAcilir(int adet) {
        for (int i = 0; i < adet; i++) {
            acilanNumaralar.add(accountService.createAccount("Toplu " + i, "STANDARD", 0.0).getAccountNumber());
        }
    }

    @Then("yeni hesap ACTIVE durumunda ve 10 haneli bir numarayla oluşturulmalı")
    public void yeniHesapAktifVeNumarali() {
        dunya.islemBasarili();
        assertEquals(AccountStatus.ACTIVE, yeniHesap.getStatus());
        assertTrue(yeniHesap.getAccountNumber().matches("[1-9]\\d{9}"), yeniHesap.getAccountNumber());
    }

    @Then("yeni hesabın bakiyesi {tutar} TL olmalı")
    public void yeniHesabinBakiyesi(Double beklenen) {
        dunya.bakiyeOlmali(YENI, beklenen);
    }

    @Then("yeni hesap için hiçbir işlem kaydı oluşturulmamalı")
    public void islemKaydiOlusmamali() {
        assertTrue(accountService.getTransactionHistory(yeniHesap.getAccountNumber()).isEmpty());
    }

    @Then("{int} hesabın numaralarının tamamı birbirinden farklı olmalı")
    public void numaralarFarkli(int adet) {
        assertEquals(adet, acilanNumaralar.size());
    }
}
