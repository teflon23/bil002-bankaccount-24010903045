package tr.edu.sakarya.bil002.blackbox;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu test sınıflarının ortak yardımcıları.
 *
 * <p>Yardımcılar yalnızca {@code AccountService}'in herkese açık işlemlerini kullanır; kaynak koda ya da
 * veritabanına doğrudan erişmez. Tüm testler aynı bellek içi veritabanını paylaştığı için her test kendi
 * hesabını açar ve doğrulamalarını yalnızca o hesap üzerinden yapar.</p>
 */
@SpringBootTest
abstract class BlackBoxTestSupport {

    /** G-2: ondalık karşılaştırma toleransı. */
    protected static final double DELTA = 0.001;
    protected static final String STANDARD = "STANDARD";
    protected static final String PREMIUM = "PREMIUM";

    /**
     * R-2.1 / §2.1: hesap numaraları ilk hanesi 0 olmayan 10 haneli sayılardır. Bu yüzden bu numaraya
     * sahip bir hesap hiçbir koşulda var olamaz.
     */
    protected static final String OLMAYAN_HESAP_NO = "0000000000";

    @Autowired
    protected AccountService accountService;

    protected Account yeniHesap(String tur, double bakiye) {
        return accountService.createAccount("Kara Kutu Müşterisi", tur, bakiye);
    }

    protected Account dondurulmusHesap(String tur, double bakiye) {
        Account hesap = yeniHesap(tur, bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
        return hesap;
    }

    /** Gereksinime uygun yoldan (bakiye 0 iken) kapatılmış hesap. */
    protected Account kapaliHesap(String tur) {
        Account hesap = yeniHesap(tur, 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        return hesap;
    }

    protected double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    protected AccountStatus durum(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getStatus();
    }

    protected List<Transaction> gecmis(Account hesap) {
        return accountService.getTransactionHistory(hesap.getAccountNumber());
    }

    protected long kayitSayisi(Account hesap, TransactionType tip, TransactionStatus sonuc) {
        return gecmis(hesap).stream()
                .filter(t -> t.getType() == tip && t.getStatus() == sonuc)
                .count();
    }

    /** Aynı gün içinde ardışık çekimlerle hesabın günlük çekim toplamını istenen düzeye getirir. */
    protected void bugunCek(Account hesap, double... tutarlar) {
        for (double tutar : tutarlar) {
            accountService.withdraw(hesap.getAccountNumber(), tutar);
        }
    }
}
