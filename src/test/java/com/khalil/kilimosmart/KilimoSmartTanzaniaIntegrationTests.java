package com.khalil.kilimosmart;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KilimoSmartTanzaniaIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @NonNull
    private MockHttpServletRequestBuilder postJson(@NonNull String url, Map<String, Object> body) throws Exception {
        String json = Objects.requireNonNull(objectMapper.writeValueAsString(body));
        MediaType jsonType = Objects.requireNonNull(MediaType.APPLICATION_JSON);
        return Objects.requireNonNull(post(url).contentType(jsonType).content(json));
    }

    @Test
    void fullTanzaniaSmallholderWorkflowWorksEndToEnd() throws Exception {
        // 1. Register farmer with Tanzanian phone number (0715...) & Mbeya region
        MvcResult regRes = mockMvc.perform(postJson("/api/auth/register", Map.of(
                        "username", "Juma Mwakasege",
                        "phoneNumber", "0715987654",
                        "region", "Mbeya",
                        "preferredLanguage", "sw",
                        "password", "Kilimo2026!"
                )))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode authJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = authJson.path("token").asText();
        assertThat(token).isNotBlank();
        assertThat(authJson.path("phoneNumber").asText()).isEqualTo("+255715987654");

        // 2. Verify Login using raw Tanzanian phone number (0715987654)
        mockMvc.perform(postJson("/api/auth/login", Map.of(
                        "email", "0715987654",
                        "password", "Kilimo2026!"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Juma Mwakasege"));

        // 3. Create Mbeya Farm Plot (2.5 acres Maize + Beans intercrop) -> checks acidic soil pH ~5.3 & 5-stage calendar
        MvcResult plotRes = mockMvc.perform(postJson("/api/plots", Map.of(
                        "name", "Shamba la Uyole",
                        "region", "Mbeya",
                        "sizeAcres", 2.5,
                        "primaryCrop", "Mahindi (Maize)",
                        "intercrop", "Maharage"
                )).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode plotJson = objectMapper.readTree(plotRes.getResponse().getContentAsString());
        assertThat(plotJson.path("plot").path("estimatedPh").asDouble()).isEqualTo(5.3);
        assertThat(plotJson.path("tasks").size()).isEqualTo(5);

        // 4. Run AI Crop Doctor on Fall Armyworm (Viwavijeshi) -> auto-escalates to Afisa Ugani with TPRI bomba dosage
        MvcResult diagRes = mockMvc.perform(postJson("/api/ai/diagnose", Map.of(
                        "caseType", "CROP_DIAGNOSIS",
                        "cropName", "Mahindi (Maize)",
                        "region", "Mbeya",
                        "farmerNotes", "Majani ya katikati yana matundu na kinyesi kama unga wa mbao (viwavijeshi)"
                )).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode diagJson = objectMapper.readTree(diagRes.getResponse().getContentAsString());
        assertThat(diagJson.path("diagnosisNameSw").asText()).containsIgnoringCase("Kiwavijeshi");
        assertThat(diagJson.path("status").asText()).isEqualTo("ESCALATED_TO_AFISA_UGANI");

        // 5. Run Pembejeo Counterfeit Seed Label Check -> flags SUSPICIOUS_INPUT
        mockMvc.perform(postJson("/api/ai/diagnose", Map.of(
                        "caseType", "PEMBEJEO_CHECK",
                        "cropName", "Mahindi (Maize)",
                        "region", "Dodoma",
                        "farmerNotes", "Mbegu za kupima kwenye kopo bila lebo ya TOSCI"
                )).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("SUSPICIOUS_INPUT"));

        // 6. Anti-Lumbesa Market Calculator: 20 bags @ 135kg Lumbesa = 700kg stolen!
        mockMvc.perform(postJson("/api/market/public/lumbesa-calculator", Map.of(
                        "crop", "Mahindi",
                        "bagCount", 20,
                        "dalaliOfferPerBagTzs", 60000,
                        "lumbesaWeightKg", 135,
                        "transportPerBagTzs", 8000
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStolenKgByLumbesa").value(700))
                .andExpect(jsonPath("$.extraProfitLegalSaleTzs").isNumber());

        // 7. Incoming WhatsApp/SMS Farmer Webhook ('BEI')
        mockMvc.perform(postJson("/api/webhooks/farmer-message", Map.of(
                        "from", "0715987654",
                        "channel", "2-Way SMS",
                        "text", "BEI"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.botReply").exists());

        // 8. S1 RBAC: FARMER must receive 403 Forbidden on admin & expert endpoints
        mockMvc.perform(postJson("/api/ai/provider-config", Map.of("geminiApiKey", "test-key"))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/ai/expert/escalated")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // 9. Register EXPERT (Afisa Ugani), verify escalated case, and confirm F1 SMS notification dispatched
        MvcResult expertRegRes = mockMvc.perform(postJson("/api/auth/register", Map.of(
                        "username", "Afisa Neema",
                        "phoneNumber", "0755112233",
                        "region", "Mbeya",
                        "role", "EXPERT",
                        "preferredLanguage", "sw",
                        "password", "Expert2026!"
                )))
                .andExpect(status().isOk())
                .andReturn();

        String expertToken = objectMapper.readTree(expertRegRes.getResponse().getContentAsString())
                .path("token").asText();
        long escalatedCaseId = diagJson.path("id").asLong();

        mockMvc.perform(get("/api/ai/expert/escalated")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + escalatedCaseId + ")]").exists());

        mockMvc.perform(postJson("/api/ai/expert/cases/" + escalatedCaseId + "/verify", Map.of(
                        "expertReply", "Puliza Emamectin mapema asubuhi."
                )).header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXPERT_VERIFIED"));

        MvcResult logsRes = mockMvc.perform(get("/api/omnichannel/logs")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode logsJson = objectMapper.readTree(logsRes.getResponse().getContentAsString());
        boolean foundVerificationSms = false;
        for (JsonNode entry : logsJson) {
            if ("+255715987654".equals(entry.path("to").asText())
                    && entry.path("message").asText().contains("Afisa Ugani")) {
                foundVerificationSms = true;
                break;
            }
        }
        assertThat(foundVerificationSms).isTrue();

        // 10. Expert training dataset export includes verified case
        mockMvc.perform(get("/api/ai/expert/training-export")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.caseId == " + escalatedCaseId + ")]").exists());

        // 11. Voice transcription endpoint responds cleanly even when local ai-engine is disabled in unit test
        mockMvc.perform(postJson("/api/ai/voice/transcribe", Map.of(
                        "audioDataUrl", "data:audio/webm;base64,AAAA",
                        "mimeType", "audio/webm",
                        "lang", "sw"
                )).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("sw"));
    }
}
