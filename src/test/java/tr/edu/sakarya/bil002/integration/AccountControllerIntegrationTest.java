package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış ({@code /api/accounts/**}).
 * Test ID'leri API-xx; beklenen kodlar docs/API.md ve GEREKSINIMLER §7'den alınmıştır.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest extends ApiTestSupport {

    // ------------------------------------------------------------------ GET /api/accounts/{no}

    /** API-01 | R-10.2: olmayan hesap → 404 + JSON hata gövdesi. Rapor: H-14. */
    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}", OLMAYAN))
                .andExpect(hataGovdesi(404, "/api/accounts/" + OLMAYAN));
    }

    /** API-02 | R-10.1: mevcut hesap → 200 + hesap nesnesi. */
    @Test
    void getAccount_mevcut_200Donmeli() throws Exception {
        String no = hesapAc("PREMIUM", 250.0);

        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"))
                .andExpect(jsonPath("$.balance").value(250.0));
    }

    // ------------------------------------------------------------------ POST /api/accounts

    /** API-03 | R-1.5, R-1.6: 201 Created; API.md'deki tüm alanlar dönmeli. */
    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.accountNumber", matchesPattern("[1-9]\\d{9}")))
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());
    }

    /** API-04 | R-1.3: initialBalance gönderilmezse bakiye 0.0. */
    @Test
    void createAccount_baslangicBakiyesiYok_201VeSifirBakiye() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"PREMIUM\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    /** API-05 | R-1.1, §7: boş ad → 400. */
    @Test
    void createAccount_bosAd_400Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"  \",\"accountType\":\"STANDARD\"}")
                .andExpect(hataGovdesi(400, "/api/accounts"));
    }

    /** API-06 | R-1.2: geçersiz hesap türü → 400. */
    @Test
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"premium\"}")
                .andExpect(hataGovdesi(400, "/api/accounts"));
    }

    /** API-07 | §7: bozuk JSON → 400. */
    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",")
                .andExpect(hataGovdesi(400, "/api/accounts"));
    }

    /** API-08 | R-1.4, §7: negatif başlangıç bakiyesi → 400. Rapor: H-01. */
    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_400Donmeli() throws Exception {
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-100}")
                .andExpect(hataGovdesi(400, "/api/accounts"));
    }

    /** API-09 | GET /api/accounts → 200, yeni açılan hesabı içeren dizi. */
    @Test
    void getAllAccounts_200VeDizi() throws Exception {
        String no = hesapAc("STANDARD", 0.0);

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].accountNumber", hasItem(no)));
    }

    // ------------------------------------------------------------------ POST /deposit

    /** API-10 | R-2.5: 200 + güncellenmiş hesap. */
    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);

        postJson("/api/accounts/" + no + "/deposit", tutar(500.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    /** API-11 | §7: amount alanı eksik → 400, mesajda alan adı. */
    @Test
    void deposit_tutarEksik_400Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);

        postJson("/api/accounts/" + no + "/deposit", "{}")
                .andExpect(hataGovdesi(400, "/api/accounts/" + no + "/deposit"))
                .andExpect(jsonPath("$.message", containsString("amount")));
    }

    /** API-12 | R-2.2: amount = 0 → 400. Rapor: H-03. */
    @Tag("hata")
    @Test
    void deposit_sifirTutar_400Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);

        postJson("/api/accounts/" + no + "/deposit", tutar(0.0))
                .andExpect(hataGovdesi(400, "/api/accounts/" + no + "/deposit"));
    }

    /**
     * API-13 | R-2.2, G-2: {@code "NaN"} metni sayıya çevrilip kabul ediliyor, bakiye kalıcı olarak
     * {@code "NaN"} oluyor. Yalnızca HTTP/keşif testiyle bulunan bulgu. Rapor: H-16.
     */
    @Tag("hata")
    @Test
    void deposit_nanTutar_400Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);

        postJson("/api/accounts/" + no + "/deposit", "{\"amount\":\"NaN\"}")
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/accounts/{no}", no)).andExpect(jsonPath("$.balance").value(100.0));
    }

    /** API-14 | R-2.1: olmayan hesap → 404. */
    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        postJson("/api/accounts/" + OLMAYAN + "/deposit", tutar(10.0))
                .andExpect(hataGovdesi(404, "/api/accounts/" + OLMAYAN + "/deposit"))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    /** API-15 | R-2.3: FROZEN hesap → 409 Conflict. */
    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        String no = dondurulmusHesapAc("STANDARD", 10.0);

        postJson("/api/accounts/" + no + "/deposit", tutar(10.0))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/deposit"))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    /** API-16 | R-2.4: limit aşımı → 422. */
    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);

        postJson("/api/accounts/" + no + "/deposit", tutar(10_000.01))
                .andExpect(hataGovdesi(422, "/api/accounts/" + no + "/deposit"))
                .andExpect(jsonPath("$.error").value("Unprocessable Entity"));
    }

    // ------------------------------------------------------------------ POST /withdraw

    /** API-17 | R-3.6: 200 + güncellenmiş bakiye. */
    @Test
    void withdraw_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);

        postJson("/api/accounts/" + no + "/withdraw", tutar(200.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    /** API-18 | R-3.4: bakiyeden fazla → 422. */
    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);

        postJson("/api/accounts/" + no + "/withdraw", tutar(100.01))
                .andExpect(hataGovdesi(422, "/api/accounts/" + no + "/withdraw"));
    }

    /** API-19 | R-3.3: FROZEN hesaptan çekim → 409. Rapor: H-04. */
    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        String no = dondurulmusHesapAc("STANDARD", 500.0);

        postJson("/api/accounts/" + no + "/withdraw", tutar(100.0))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/withdraw"));
    }

    /** API-20 | R-3.4: tam bakiye çekimi → 200, bakiye 0. Rapor: H-05. */
    @Tag("hata")
    @Test
    void withdraw_tamBakiye_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 300.0);

        postJson("/api/accounts/" + no + "/withdraw", tutar(300.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    /** API-21 | R-3.2: negatif tutar → 400; R-3.1: olmayan hesap → 404. */
    @Test
    void withdraw_gecersizTutarVeOlmayanHesap() throws Exception {
        String no = hesapAc("STANDARD", 100.0);

        postJson("/api/accounts/" + no + "/withdraw", tutar(-5.0))
                .andExpect(hataGovdesi(400, "/api/accounts/" + no + "/withdraw"));
        postJson("/api/accounts/" + OLMAYAN + "/withdraw", tutar(5.0))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ freeze / unfreeze / close

    /** API-22 | R-5.2: dondurma → 200, status FROZEN. */
    @Test
    void freeze_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 50.0);

        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(50.0));
    }

    /** API-23 | R-5.1: zaten FROZEN → 409. Rapor: H-10. */
    @Tag("hata")
    @Test
    void freeze_dondurulmusHesap_409Donmeli() throws Exception {
        String no = dondurulmusHesapAc("STANDARD", 50.0);

        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/freeze"));
    }

    /** API-24 | R-6.2: FROZEN → unfreeze → 200 ACTIVE; R-6.1: ACTIVE → unfreeze → 409. */
    @Test
    void unfreeze_200ve409() throws Exception {
        String no = dondurulmusHesapAc("PREMIUM", 50.0);

        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/unfreeze"));
    }

    /** API-25 | R-7.3: bakiye 0 → kapatma 200 CLOSED; R-7.1: tekrar kapatma 409. */
    @Test
    void close_sifirBakiye_200veTekrarKapatma409() throws Exception {
        String no = hesapAc("STANDARD", 0.0);

        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/close"));
    }

    /** API-26 | R-7.2: bakiyesi olan hesap kapatılamaz → 409. Rapor: H-11. */
    @Tag("hata")
    @Test
    void close_bakiyeliHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 500.0);

        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/close"));
    }

    /** API-27 | freeze/unfreeze/close olmayan hesap → 404. */
    @Test
    void durumIslemleri_olmayanHesap_404() throws Exception {
        for (String islem : new String[] {"freeze", "unfreeze", "close", "interest"}) {
            mockMvc.perform(post("/api/accounts/{no}/" + islem, OLMAYAN))
                    .andExpect(hataGovdesi(404, "/api/accounts/" + OLMAYAN + "/" + islem));
        }
    }

    // ------------------------------------------------------------------ POST /interest

    /** API-28 | R-8.x: STANDARD 12.000 → 200, bakiye 12.030. */
    @Test
    void interest_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 12_000.0);

        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12_030.0));
    }

    /** API-29 | R-8.3: PREMIUM 1.000 → bakiye 1.004,17 olmalı. Rapor: H-12. */
    @Tag("hata")
    @Test
    void interest_premiumKurusluSonuc_200Donmeli() throws Exception {
        String no = hesapAc("PREMIUM", 1_000.0);

        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1_004.17));
    }

    /** API-30 | R-8.1: FROZEN hesaba faiz → 409. */
    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        String no = dondurulmusHesapAc("STANDARD", 1_000.0);

        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(hataGovdesi(409, "/api/accounts/" + no + "/interest"));
    }

    // ------------------------------------------------------------------ GET /transactions

    /** API-31 | R-9.2, R-9.3: 200, en yeniden eskiye, API.md'deki alanlarla. */
    @Test
    void getTransactions_200VeSiraliDizi() throws Exception {
        String no = hesapAc("STANDARD", 1_000.0);
        postJson("/api/accounts/" + no + "/deposit", tutar(500.0)).andExpect(status().isOk());
        postJson("/api/accounts/" + no + "/withdraw", tutar(200.0)).andExpect(status().isOk());

        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].amount").value(200.0))
                .andExpect(jsonPath("$[0].balanceAfter").value(1_300.0))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[0].accountNumber").value(no))
                .andExpect(jsonPath("$[0].description").isNotEmpty())
                .andExpect(jsonPath("$[0].timestamp").exists())
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[1].balanceAfter").value(1_500.0));
    }

    /** API-32 | R-9.1: olmayan hesabın geçmişi → 404. */
    @Test
    void getTransactions_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/transactions", OLMAYAN))
                .andExpect(hataGovdesi(404, "/api/accounts/" + OLMAYAN + "/transactions"));
    }

    /** API-33 | G-3: başarılı ve hatalı yanıtların gövdesi JSON'dur (Content-Type application/json). */
    @Test
    void yanitlar_jsonFormatinda() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        postJson("/api/accounts/" + no + "/deposit", tutar(-5.0))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
        mockMvc.perform(get("/api/accounts/{no}/transactions", OLMAYAN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
