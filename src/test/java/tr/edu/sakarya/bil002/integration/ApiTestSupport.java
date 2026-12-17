package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

import com.jayway.jsonpath.JsonPath;

/**
 * Entegrasyon testlerinin ortak yardımcıları. Hesaplar da HTTP üzerinden açılır; böylece testler
 * yalnızca API sözleşmesine (docs/API.md) dayanır.
 */
abstract class ApiTestSupport {

    protected static final String OLMAYAN = "0000000000";

    @Autowired
    protected MockMvc mockMvc;

    /** POST /api/accounts ile hesap açar ve üretilen hesap numarasını döndürür. */
    protected String hesapAc(String tur, double bakiye) throws Exception {
        String govde = "{\"ownerName\":\"Api Test\",\"accountType\":\"" + tur + "\",\"initialBalance\":" + bakiye + "}";
        String yanit = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(govde))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    protected String dondurulmusHesapAc(String tur, double bakiye) throws Exception {
        String no = hesapAc(tur, bakiye);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        return no;
    }

    protected ResultActions postJson(String yol, String govde) throws Exception {
        return mockMvc.perform(post(yol).contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    protected static String tutar(double miktar) {
        return "{\"amount\":" + miktar + "}";
    }

    /** GEREKSINIMLER §7: hata gövdesi timestamp, status, error, message, path alanlarını içerir. */
    protected static ResultMatcher hataGovdesi(int kod, String yol) {
        return result -> {
            status().is(kod).match(result);
            jsonPath("$.timestamp").exists().match(result);
            jsonPath("$.status").value(kod).match(result);
            jsonPath("$.error").isNotEmpty().match(result);
            jsonPath("$.message").isNotEmpty().match(result);
            jsonPath("$.path").value(yol).match(result);
        };
    }
}
