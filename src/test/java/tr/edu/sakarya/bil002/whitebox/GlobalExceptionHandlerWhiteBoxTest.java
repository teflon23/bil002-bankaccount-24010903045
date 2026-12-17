package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.dto.ApiError;
import tr.edu.sakarya.bil002.exception.GlobalExceptionHandler;

/**
 * Beyaz kutu testleri: {@code GlobalExceptionHandler.handleOther}. Metottaki
 * {@code ex instanceof ErrorResponse} koşulunun iki dalı (çerçeve kaynaklı hata / beklenmeyen hata)
 * ayrı ayrı tetiklenir; her iki dalda da yanıt §7'deki standart JSON hata gövdesidir (G-3).
 */
@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerWhiteBoxTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GlobalExceptionHandler handler;

    /**
     * WB-43 | G-3, §7: handleOther, {@code instanceof ErrorResponse} = true dalı. Tanımsız bir yol
     * Spring'in NoResourceFoundException'ını (ErrorResponse) üretir; kod korunur, gövde JSON hata formatındadır.
     */
    @Test
    void handleOther_errorResponseDali_tanimsizYol404Json() throws Exception {
        String yol = "/api/tanimsiz-yol";
        mockMvc.perform(get(yol))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value(yol))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    /**
     * WB-44 | §7 "Beklenmeyen sunucu hatası → 500": handleOther, {@code instanceof ErrorResponse} = false dalı.
     * İş kuralı dışı bir istisna 500 ve iç ayrıntı sızdırmayan genel bir mesajla döner.
     */
    @Test
    void handleOther_beklenmeyenHataDali_500GenelMesaj() {
        MockHttpServletRequest istek = new MockHttpServletRequest("POST", "/api/accounts");
        istek.setRequestURI("/api/accounts");

        ResponseEntity<ApiError> yanit = handler.handleOther(new IllegalStateException("iç ayrıntı"), istek);

        ApiError govde = yanit.getBody();
        assertNotNull(govde);
        assertAll(
                () -> assertEquals(500, yanit.getStatusCode().value()),
                () -> assertEquals(500, govde.status()),
                () -> assertEquals("Internal Server Error", govde.error()),
                () -> assertEquals("Beklenmeyen bir hata oluştu", govde.message()),
                () -> assertEquals("/api/accounts", govde.path()),
                () -> assertNotNull(govde.timestamp()));
    }
}
