package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD — {@code POST /api/accounts/{accountNumber}/upgrade} uç noktasının HTTP sözleşmesi.
 * Kurallar için bkz. {@code tr.edu.sakarya.bil002.tdd.AccountUpgradeServiceTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountUpgradeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    /** TDD-I1 | U-5: 200 OK, gövde güncellenmiş hesap (accountType = PREMIUM). */
    @Test
    void upgrade_uygunHesap_200VePremium() throws Exception {
        String no = accountService.createAccount("Api", "STANDARD", 1_200.0).getAccountNumber();

        mockMvc.perform(post("/api/accounts/{no}/upgrade", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"))
                .andExpect(jsonPath("$.balance").value(1_200.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    /** TDD-I2 | U-4: 422 Unprocessable Entity, standart hata gövdesi. */
    @Test
    void upgrade_yetersizBakiye_422() throws Exception {
        String no = accountService.createAccount("Api", "STANDARD", 999.99).getAccountNumber();

        mockMvc.perform(post("/api/accounts/{no}/upgrade", no))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Unprocessable Entity"))
                .andExpect(jsonPath("$.message", containsString("1000")))
                .andExpect(jsonPath("$.path").value("/api/accounts/" + no + "/upgrade"));
    }

    /** TDD-I3 | U-2: FROZEN hesap → 409 Conflict. */
    @Test
    void upgrade_dondurulmusHesap_409() throws Exception {
        String no = accountService.createAccount("Api", "STANDARD", 3_000.0).getAccountNumber();
        accountService.freezeAccount(no);

        mockMvc.perform(post("/api/accounts/{no}/upgrade", no))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    /** TDD-I4 | U-3: zaten PREMIUM → 409 Conflict. */
    @Test
    void upgrade_zatenPremium_409() throws Exception {
        String no = accountService.createAccount("Api", "PREMIUM", 3_000.0).getAccountNumber();

        mockMvc.perform(post("/api/accounts/{no}/upgrade", no))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("PREMIUM")));
    }

    /** TDD-I5 | U-1: olmayan hesap → 404, mesaj "Hesap bulunamadı". */
    @Test
    void upgrade_olmayanHesap_404() throws Exception {
        mockMvc.perform(post("/api/accounts/{no}/upgrade", "0000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Hesap bulunamadı: 0000000000"));
    }
}
