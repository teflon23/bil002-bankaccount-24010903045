package tr.edu.sakarya.bil002.bdd;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.service.AccountService;

/** transfer_islemleri.feature adımları (R-4.x, G-5). */
public class TransferAdimlari {

    private static final String OLMAYAN_HESAP = "0000000000";

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankaDunyasi dunya;

    @When("{string} hesabından {string} hesabına {tutar} TL transfer edilmek istenir")
    public void transferEdilmekIstenir(String gonderen, String alici, Double tutar) {
        String kaynak = dunya.hesapNo(gonderen);
        String hedef = dunya.hesapNo(alici);
        dunya.dene(() -> accountService.transfer(kaynak, hedef, tutar));
    }

    @When("{string} kendi hesabına {tutar} TL transfer etmek ister")
    public void kendiHesabinaTransfer(String musteri, Double tutar) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> accountService.transfer(no, no, tutar));
    }

    @When("{string} hesabından olmayan bir hesaba {tutar} TL transfer edilmek istenir")
    public void olmayanHesabaTransfer(String musteri, Double tutar) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> accountService.transfer(no, OLMAYAN_HESAP, tutar));
    }
}
