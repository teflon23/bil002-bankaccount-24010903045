package tr.edu.sakarya.bil002.bdd;

import java.util.Map;
import java.util.function.Consumer;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.service.AccountService;

/** hesap_durum_yonetimi.feature adımları (§4.2 durum geçiş tablosu, R-5 – R-7). */
public class HesapDurumAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankaDunyasi dunya;

    @When("{string} hesabı için {string} işlemi istenir")
    public void islemIstenir(String musteri, String islem) {
        Map<String, Consumer<String>> islemler = Map.of(
                "dondurma", accountService::freezeAccount,
                "dondurmayı kaldırma", accountService::unfreezeAccount,
                "kapatma", accountService::closeAccount);
        Consumer<String> secilen = islemler.get(islem);
        if (secilen == null) {
            throw new IllegalArgumentException("Bilinmeyen durum işlemi: " + islem);
        }
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> secilen.accept(no));
    }
}
