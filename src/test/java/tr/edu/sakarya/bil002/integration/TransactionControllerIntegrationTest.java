package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

/** Entegrasyon testleri: {@code /api/transactions/**} (transfer ve alternatif geçmiş yolu). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest extends ApiTestSupport {

    private static final String TRANSFER = "/api/transactions/transfer";

    /** API-40 | R-4.6: 200; gövde message, fromAccount, toAccount, amount alanlarını içerir. */
    @Test
    void transfer_gecerli_200VeMesaj() throws Exception {
        String a = hesapAc("STANDARD", 1_000.0);
        String b = hesapAc("PREMIUM", 0.0);

        postJson(TRANSFER, transfer(a, b, 250.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        mockMvc.perform(get("/api/accounts/{no}", a)).andExpect(jsonPath("$.balance").value(750.0));
        mockMvc.perform(get("/api/accounts/{no}", b)).andExpect(jsonPath("$.balance").value(250.0));
    }

    /** API-41 | §7: eksik alan (toAccount) → 400, mesajda alan adı. */
    @Test
    void transfer_eksikAlan_400() throws Exception {
        String a = hesapAc("STANDARD", 100.0);

        postJson(TRANSFER, "{\"fromAccount\":\"" + a + "\",\"amount\":10}")
                .andExpect(hataGovdesi(400, TRANSFER))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("toAccount")));
    }

    /** API-42 | R-4.1: tutar 0 → 400. */
    @Test
    void transfer_sifirTutar_400() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);

        postJson(TRANSFER, transfer(a, b, 0.0)).andExpect(hataGovdesi(400, TRANSFER));
    }

    /** API-43 | R-4.4, §7: aynı hesaba transfer → 400. Rapor: H-09. */
    @Tag("hata")
    @Test
    void transfer_ayniHesap_400() throws Exception {
        String a = hesapAc("STANDARD", 1_000.0);

        postJson(TRANSFER, transfer(a, a, 100.0)).andExpect(hataGovdesi(400, TRANSFER));
    }

    /** API-44 | R-4.2: hedef yok → 404. */
    @Test
    void transfer_olmayanHedef_404() throws Exception {
        String a = hesapAc("STANDARD", 100.0);

        postJson(TRANSFER, transfer(a, OLMAYAN, 10.0)).andExpect(hataGovdesi(404, TRANSFER));
    }

    /** API-45 | R-4.3: kaynak FROZEN → 409. */
    @Test
    void transfer_kaynakDondurulmus_409() throws Exception {
        String a = dondurulmusHesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);

        postJson(TRANSFER, transfer(a, b, 10.0)).andExpect(hataGovdesi(409, TRANSFER));
    }

    /** API-46 | R-4.3: hedef FROZEN → 409. Rapor: H-08. */
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_409() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = dondurulmusHesapAc("STANDARD", 0.0);

        postJson(TRANSFER, transfer(a, b, 10.0)).andExpect(hataGovdesi(409, TRANSFER));
    }

    /** API-47 | R-4.5: yetersiz bakiye → 422. */
    @Test
    void transfer_yetersizBakiye_422() throws Exception {
        String a = hesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);

        postJson(TRANSFER, transfer(a, b, 100.01)).andExpect(hataGovdesi(422, TRANSFER));
    }

    /** API-48 | §7: bozuk JSON → 400. */
    @Test
    void transfer_bozukJson_400() throws Exception {
        postJson(TRANSFER, "{\"fromAccount\":").andExpect(hataGovdesi(400, TRANSFER));
    }

    /** API-49 | GET /api/transactions/{no}: 200 (iki tarafta TRANSFER kaydı), olmayan hesap 404. */
    @Test
    void getHistory_alternatifYol_200ve404() throws Exception {
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson(TRANSFER, transfer(a, b, 50.0)).andExpect(status().isOk());

        mockMvc.perform(get("/api/transactions/{no}", b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(50.0));
        mockMvc.perform(get("/api/transactions/{no}", OLMAYAN))
                .andExpect(hataGovdesi(404, "/api/transactions/" + OLMAYAN));
    }

    private static String transfer(String from, String to, double amount) {
        return "{\"fromAccount\":\"" + from + "\",\"toAccount\":\"" + to + "\",\"amount\":" + amount + "}";
    }
}
