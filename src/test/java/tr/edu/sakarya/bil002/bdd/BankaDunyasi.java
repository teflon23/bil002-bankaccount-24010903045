package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Senaryo boyunca paylaşılan durum ("dünya") ve tüm feature dosyalarında ortak kullanılan adımlar.
 *
 * <p>Cucumber-Spring her senaryo için yeni bir örnek oluşturur; diğer adım sınıfları bu sınıfı
 * {@code @Autowired} ile alır. Hesaplar müşteri adıyla (ör. "Ayşe") anılır; hesap numaraları her
 * senaryoda dinamik olarak üretilir, sabit numaraya güvenilmez.</p>
 */
public class BankaDunyasi {

    private static final double DELTA = 0.001;
    private static final Map<String, Class<? extends RuntimeException>> GEREKCELER = Map.of(
            "geçersiz girdi", IllegalArgumentException.class,
            "hesap bulunamadı", AccountNotFoundException.class,
            "uygun olmayan hesap durumu", InvalidAccountStateException.class,
            "yetersiz bakiye", InsufficientBalanceException.class,
            "limit aşımı", LimitExceededException.class);

    @Autowired
    private AccountService accountService;

    private final Map<String, String> hesaplar = new LinkedHashMap<>();
    private final Map<String, Double> oncekiBakiyeler = new HashMap<>();
    private RuntimeException sonHata;

    /** "1000", "10000.01", "2.500,50" ve "-0.01" biçimlerindeki TL tutarları. */
    @ParameterType("-?\\d{1,3}(?:\\.\\d{3})*,\\d{1,2}|-?\\d+(?:\\.\\d{1,2})?")
    public Double tutar(String metin) {
        String normal = metin.contains(",") ? metin.replace(".", "").replace(',', '.') : metin;
        return Double.valueOf(normal);
    }

    // ------------------------------------------------------------------ ortak "Given" adımları

    @Given("{string} adına {word} türünde {tutar} TL bakiyeli bir hesap açılmış")
    public void hesapAcilmis(String musteri, String tur, Double bakiye) {
        hesapKaydet(musteri, accountService.createAccount(musteri, tur, bakiye));
    }

    @Given("{string} adına {word} türünde {tutar} TL bakiyeli ve dondurulmuş bir hesap bulunuyor")
    public void dondurulmusHesapBulunuyor(String musteri, String tur, Double bakiye) {
        hesapAcilmis(musteri, tur, bakiye);
        accountService.freezeAccount(hesapNo(musteri));
    }

    @Given("{string} adına {word} türünde kapatılmış bir hesap bulunuyor")
    public void kapatilmisHesapBulunuyor(String musteri, String tur) {
        hesapAcilmis(musteri, tur, 0.0);
        accountService.closeAccount(hesapNo(musteri));
    }

    /** Durum geçişi ve karar tablosu Outline'ları için: CLOSED hesap gereksinime uygun yoldan, bakiye 0 iken kapatılır. */
    @Given("{string} adına {tutar} TL bakiyeli ve {word} durumunda bir hesap bulunuyor")
    public void durumundaHesapBulunuyor(String musteri, Double bakiye, String durum) {
        switch (AccountStatus.valueOf(durum)) {
            case ACTIVE -> hesapAcilmis(musteri, AccountService.STANDARD, bakiye);
            case FROZEN -> dondurulmusHesapBulunuyor(musteri, AccountService.STANDARD, bakiye);
            case CLOSED -> kapatilmisHesapBulunuyor(musteri, AccountService.STANDARD);
            default -> throw new IllegalArgumentException("Bilinmeyen durum: " + durum);
        }
    }

    // ------------------------------------------------------------------ ortak "Then" adımları

    @Then("işlem başarıyla tamamlanmalı")
    public void islemBasarili() {
        assertNull(sonHata, () -> "İşlemin başarılı olması bekleniyordu, ama reddedildi: " + sonHata);
    }

    @Then("işlem {string} gerekçesiyle reddedilmeli")
    public void islemReddedilmeli(String gerekce) {
        Class<? extends RuntimeException> beklenen = GEREKCELER.get(gerekce);
        assertTrue(beklenen != null, "Bilinmeyen gerekçe: " + gerekce);
        if (sonHata == null) {
            fail("İşlemin '" + gerekce + "' gerekçesiyle reddedilmesi bekleniyordu ama başarılı oldu");
        }
        assertEquals(beklenen, sonHata.getClass(), "Ret gerekçesi: " + sonHata.getMessage());
    }

    /** Outline'larda tek sütunla hem başarı hem ret beklentisi ifade etmek için. */
    @Then("işlemin sonucu {string} olmalı")
    public void islemSonucuOlmali(String sonuc) {
        if ("başarılı".equals(sonuc)) {
            islemBasarili();
        } else {
            islemReddedilmeli(sonuc);
        }
    }

    @Then("{string} müşterisinin bakiyesi {tutar} TL olmalı")
    public void bakiyeOlmali(String musteri, Double beklenen) {
        assertEquals(beklenen, hesap(musteri).getBalance(), DELTA);
    }

    @Then("{string} müşterisinin bakiyesi değişmemiş olmalı")
    public void bakiyeDegismemis(String musteri) {
        assertEquals(oncekiBakiyeler.get(musteri), hesap(musteri).getBalance(), DELTA);
    }

    @Then("{string} müşterisinin hesap durumu {word} olmalı")
    public void hesapDurumuOlmali(String musteri, String durum) {
        assertEquals(AccountStatus.valueOf(durum), hesap(musteri).getStatus());
    }

    @Then("{string} müşterisinin işlem geçmişinde {int} adet {word} türünde {word} kaydı bulunmalı")
    public void islemKaydiBulunmali(String musteri, int adet, String tur, String durum) {
        long gercek = accountService.getTransactionHistory(hesapNo(musteri)).stream()
                .filter(t -> t.getType() == TransactionType.valueOf(tur))
                .filter(t -> t.getStatus() == TransactionStatus.valueOf(durum))
                .count();
        assertEquals(adet, gercek, tur + "/" + durum + " kayıt sayısı");
    }

    @Then("bankadaki toplam para miktarı korunmalı")
    public void toplamParaKorunmali() {
        double once = oncekiBakiyeler.values().stream().mapToDouble(Double::doubleValue).sum();
        double sonra = hesaplar.keySet().stream().mapToDouble(m -> hesap(m).getBalance()).sum();
        assertEquals(once, sonra, DELTA);
    }

    // ------------------------------------------------------------------ diğer adım sınıflarına yardımcılar

    /** İşlemi dener; öncesinde tüm hesapların bakiyesini saklar, reddedilirse hatayı yakalar. */
    void dene(Runnable islem) {
        hesaplar.keySet().forEach(m -> oncekiBakiyeler.put(m, hesap(m).getBalance()));
        sonHata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            sonHata = e;
        }
    }

    void hesapKaydet(String musteri, Account hesap) {
        hesaplar.put(musteri, hesap.getAccountNumber());
    }

    String hesapNo(String musteri) {
        String no = hesaplar.get(musteri);
        assertTrue(no != null, "Senaryoda '" + musteri + "' adına hesap açılmadı");
        return no;
    }

    Account hesap(String musteri) {
        return accountService.getAccount(hesapNo(musteri));
    }
}
