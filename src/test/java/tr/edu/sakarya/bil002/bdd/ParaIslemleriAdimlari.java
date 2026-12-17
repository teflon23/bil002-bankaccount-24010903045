package tr.edu.sakarya.bil002.bdd;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/** para_yatirma.feature ve para_cekme.feature adımları (R-2.x, R-3.x, §3). */
public class ParaIslemleriAdimlari {

    /** R-2.1 / §2.1: ilk hanesi 0 olan numara hiçbir zaman üretilmez. */
    private static final String OLMAYAN_HESAP = "0000000000";

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private BankaDunyasi dunya;

    @When("{string} hesabına {tutar} TL yatırmak ister")
    public void yatirmakIster(String musteri, Double tutar) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> accountService.deposit(no, tutar));
    }

    @When("olmayan bir hesaba {tutar} TL yatırılmak istenir")
    public void olmayanHesabaYatirilmakIstenir(Double tutar) {
        dunya.dene(() -> accountService.deposit(OLMAYAN_HESAP, tutar));
    }

    @When("{string} hesabından {tutar} TL çekmek ister")
    public void cekmekIster(String musteri, Double tutar) {
        String no = dunya.hesapNo(musteri);
        dunya.dene(() -> accountService.withdraw(no, tutar));
    }

    @Given("{string} hesabından bugün {tutar} TL çekilmiş")
    public void bugunCekilmis(String musteri, Double tutar) {
        accountService.withdraw(dunya.hesapNo(musteri), tutar);
    }

    /**
     * G-6: zamanı ilerletmek mümkün olmadığından, dünkü çekim geçmiş tarihli bir işlem kaydı olarak
     * eklenir (beyaz kutu kurulum adımı).
     */
    @Given("{string} hesabından dün {tutar} TL çekilmiş")
    public void dunCekilmis(String musteri, Double tutar) {
        Transaction dunku = new Transaction(dunya.hesapNo(musteri), TransactionType.WITHDRAWAL, tutar,
                dunya.hesap(musteri).getBalance(), "Dünkü çekim", TransactionStatus.SUCCESS);
        dunku.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunku);
    }
}
