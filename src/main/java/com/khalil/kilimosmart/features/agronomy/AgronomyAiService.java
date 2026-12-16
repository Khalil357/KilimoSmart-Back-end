package com.khalil.kilimosmart.features.agronomy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.khalil.kilimosmart.features.auth.User;
import com.khalil.kilimosmart.features.farmplot.FarmPlot;
import com.khalil.kilimosmart.features.farmplot.FarmPlotRepository;
import com.khalil.kilimosmart.features.weather.WeatherGuardService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * SOLID Orchestrator: depends on List<AiVisionChatProvider> (OCP + DIP) instead of concrete LLM HTTP clients.
 */
@Service
public class AgronomyAiService {

    private final List<AiVisionChatProvider> providers;
    private final TanzaniaAgronomyRagKnowledgeBase ragKb;
    private final WeatherGuardService weatherGuardService;
    private final DiagnosisCaseRepository diagnosisCaseRepository;
    private final FarmPlotRepository farmPlotRepository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public AgronomyAiService(List<AiVisionChatProvider> providers,
                             TanzaniaAgronomyRagKnowledgeBase ragKb,
                             WeatherGuardService weatherGuardService,
                             DiagnosisCaseRepository diagnosisCaseRepository,
                             FarmPlotRepository farmPlotRepository,
                             ObjectMapper objectMapper,
                             ApplicationEventPublisher eventPublisher) {
        this.providers = providers;
        this.ragKb = ragKb;
        this.weatherGuardService = weatherGuardService;
        this.diagnosisCaseRepository = diagnosisCaseRepository;
        this.farmPlotRepository = farmPlotRepository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    public void updateRuntimeKeys(String geminiKey, String groqKey) {
        for (AiVisionChatProvider p : providers) {
            if ("gemini".equals(p.getKeyId())) p.updateRuntimeKey(geminiKey);
            if ("groq".equals(p.getKeyId())) p.updateRuntimeKey(groqKey);
        }
    }

    public Map<String, Object> getProviderStatus() {
        String activeMode = providers.stream()
                .filter(p -> p.isConfigured())
                .map(p -> p.getDisplayName())
                .findFirst()
                .orElse("TARI_OFFLINE_RAG_ENGINE ($0 Zero-Key Mode)");
        boolean geminiConfigured = providers.stream()
                .anyMatch(p -> "gemini".equals(p.getKeyId()) && p.isConfigured());
        boolean groqConfigured = providers.stream()
                .anyMatch(p -> "groq".equals(p.getKeyId()) && p.isConfigured());

        return Map.of(
                "activeProvider", activeMode,
                "geminiConfigured", geminiConfigured,
                "groqConfigured", groqConfigured,
                "freeSetupGuide", "Get a $0 no-card key anytime at https://aistudio.google.com/apikey or https://console.groq.com/keys"
        );
    }

    public DiagnosisCase diagnoseCropOrPembejeo(User farmer,
                                                String caseType,
                                                String cropName,
                                                String region,
                                                String farmerNotes,
                                                String imageDataUrl) {
        String effectiveRegion = (region != null && !region.isBlank()) ? region
                : (farmer.getRegion() != null ? farmer.getRegion() : "Morogoro");
        String effectiveType = "PEMBEJEO_CHECK".equalsIgnoreCase(caseType) ? "PEMBEJEO_CHECK" : "CROP_DIAGNOSIS";
        String effectiveCrop = (cropName != null && !cropName.isBlank()) ? cropName : "Mahindi (Maize)";

        Map<String, Object> weather = weatherGuardService.evaluateWeatherGuard(effectiveRegion, null, null);
        String sprayBannerSw = weather.get("sprayStatus") + ": " + weather.get("sprayTitleSw")
                + " (" + weather.get("nextGreenWindowSw") + ")";

        String ragQuery = (effectiveType.equals("PEMBEJEO_CHECK") ? "tosci tpri pembejeo lebo feki " : "")
                + (farmerNotes != null ? farmerNotes : "") + " " + effectiveCrop;
        List<TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide> relevantGuides =
                ragKb.retrieveRelevantGuides(ragQuery, effectiveCrop, 3);
        String ragContext = ragKb.formatContextForPrompt(relevantGuides);

        DiagnosisCase diag = new DiagnosisCase();
        diag.setFarmer(farmer);
        diag.setFarmerName(farmer.getUsername());
        diag.setFarmerPhone(farmer.getPhoneNumber());
        diag.setRegion(effectiveRegion);
        diag.setCropName(effectiveCrop);
        diag.setCaseType(effectiveType);
        diag.setFarmerNotes(farmerNotes);
        if (imageDataUrl != null && imageDataUrl.length() < 350_000) {
            diag.setImageThumbnail(imageDataUrl);
        }
        diag.setSprayWeatherAdvisorySw(sprayBannerSw);

        String prompt = buildStructuredDiagnosisPrompt(diag, ragContext, sprayBannerSw);
        boolean llmSucceeded = false;

        for (AiVisionChatProvider provider : providers) {
            if (!provider.isConfigured()) continue;
            Optional<String> raw = provider.generateStructuredJson(prompt, imageDataUrl);
            if (raw.isPresent() && applyParsedAiJson(diag, raw.get(), provider.getDisplayName())) {
                llmSucceeded = true;
                break;
            }
        }

        if (!llmSucceeded) {
            populateFromTariKnowledgeEngine(diag, relevantGuides, farmerNotes);
        }

        boolean needsEscalation = (diag.getConfidenceScore() != null && diag.getConfidenceScore() < 72)
                || "CRITICAL".equalsIgnoreCase(diag.getSeverity())
                || "SUSPICIOUS_INPUT".equalsIgnoreCase(diag.getCategory());
        diag.setStatus(needsEscalation ? "ESCALATED_TO_AFISA_UGANI" : "AI_RESOLVED");

        return diagnosisCaseRepository.save(diag);
    }

    public List<DiagnosisCase> getFarmerCases(User farmer) {
        return diagnosisCaseRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());
    }

    public List<DiagnosisCase> getEscalatedCases() {
        return diagnosisCaseRepository.findByStatusInOrderByCreatedAtDesc(
                List.of("ESCALATED_TO_AFISA_UGANI", "EXPERT_VERIFIED"));
    }

    public List<Map<String, Object>> exportVerifiedTrainingDataset() {
        return diagnosisCaseRepository.findByStatusInOrderByCreatedAtDesc(List.of("EXPERT_VERIFIED"))
                .stream()
                .map(c -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("caseId", c.getId());
                    row.put("cropName", c.getCropName());
                    row.put("region", c.getRegion());
                    row.put("caseType", c.getCaseType());
                    row.put("verifiedLabelSw", c.getDiagnosisNameSw());
                    row.put("verifiedLabelEn", c.getDiagnosisNameEn());
                    row.put("category", c.getCategory());
                    row.put("farmerNotes", c.getFarmerNotes() != null ? c.getFarmerNotes() : "");
                    row.put("expertReply", c.getExpertReply() != null ? c.getExpertReply() : "");
                    row.put("reviewedBy", c.getReviewedByExpert() != null ? c.getReviewedByExpert() : "");
                    row.put("hasImage", c.getImageThumbnail() != null && !c.getImageThumbnail().isBlank());
                    row.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().toString() : "");
                    return row;
                })
                .toList();
    }

    public Map<String, Object> transcribeFarmerVoice(String audioDataUrl, String mimeType, String lang) {
        String effectiveLang = (lang != null && !lang.isBlank()) ? lang : "sw";
        String groqKey = providers.stream()
                .filter(p -> p instanceof GroqFreeAiProvider)
                .map(p -> ((GroqFreeAiProvider) p).getActiveApiKey())
                .findFirst()
                .orElse("");

        for (AiVisionChatProvider p : providers) {
            if (p instanceof LocalMlAiProvider localMl && localMl.isConfigured()) {
                Optional<Map<String, Object>> res = localMl.transcribeAudio(audioDataUrl, mimeType, effectiveLang, groqKey);
                if (res.isPresent()) {
                    return res.get();
                }
            }
        }

        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("transcript", "");
        fallback.put("language", effectiveLang);
        fallback.put("provider", "whisper-offline");
        fallback.put("warningSw", "Washa ai-engine (bandari 8001) na uweke ufunguo wa bure wa Groq ili kutafsiri sauti za Kiswahili.");
        fallback.put("warningEn", "Start ai-engine (port 8001) with a free Groq key to transcribe Swahili voice notes.");
        return fallback;
    }

    public DiagnosisCase verifyCase(User expert, Long caseId, String overrideDiagnosisSw, String expertReply) {
        DiagnosisCase c = diagnosisCaseRepository.findById(Objects.requireNonNull(caseId, "Case id is required"))
                .orElseThrow(() -> new IllegalArgumentException("Diagnosis case not found"));
        if (overrideDiagnosisSw != null && !overrideDiagnosisSw.isBlank()) {
            c.setDiagnosisNameSw(overrideDiagnosisSw);
        }
        c.setExpertReply(expertReply != null && !expertReply.isBlank()
                ? expertReply : "Imethibitishwa na Afisa Ugani.");
        c.setReviewedByExpert(expert != null ? expert.getUsername() : "Afisa Ugani");
        c.setStatus("EXPERT_VERIFIED");
        DiagnosisCase saved = diagnosisCaseRepository.save(c);
        eventPublisher.publishEvent(new CaseVerifiedEvent(
                saved.getId(),
                saved.getFarmerName(),
                saved.getFarmerPhone(),
                saved.getRegion(),
                saved.getCropName(),
                saved.getDiagnosisNameSw(),
                saved.getReviewedByExpert(),
                saved.getExpertReply()
        ));
        return saved;
    }

    public Map<String, Object> askVoiceOrChatAgronomist(User user, String question, String lang) {
        String effectiveLang = (lang != null && !lang.isBlank()) ? lang
                : (user != null && user.getPreferredLanguage() != null ? user.getPreferredLanguage() : "sw");
        String region = (user != null && user.getRegion() != null) ? user.getRegion() : "Morogoro";

        List<FarmPlot> plots = user != null ? farmPlotRepository.findByUserIdOrderByCreatedAtDesc(user.getId()) : List.of();
        String plotContext = plots.isEmpty()
                ? "Region: " + region
                : "Shamba: " + plots.get(0).getName() + " (" + plots.get(0).getRegion() + ", "
                + plots.get(0).getSizeAcres() + " ekari, Zao: " + plots.get(0).getPrimaryCrop()
                + ", Udongo pH: " + plots.get(0).getEstimatedPh() + ")";

        Map<String, Object> weather = weatherGuardService.evaluateWeatherGuard(region, null, null);
        List<TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide> guides = ragKb.retrieveRelevantGuides(
                question, plots.isEmpty() ? "" : plots.get(0).getPrimaryCrop(), 2);
        String ragText = ragKb.formatContextForPrompt(guides);

        String chatPrompt = """
                Wewe ni Bwana/Bibi Shamba Msaidizi wa KilimoSmart AI nchini Tanzania (unafuata miongozo ya TARI, TPRI, TOSCI na TFRA).
                Lugha ya kujibu: %s (sw = Kiswahili fasaha na rahisi kwa mkulima; en = Clear practical English).
                Muktadha wa Mkulima: %s
                Hali ya Hewa & Safe-to-Spray Leo: %s | Mvua Siku 7: %s mm
                Miongozo Rasmi ya TARI/TPRI:
                %s

                Swali la Mkulima: "%s"
                Toa jibu fupi, lenye hatua za vitendo (1, 2, 3), kipimo sahihi cha shamba/bomba la lita 20 ikiwa inahusika, na taja chanzo cha TARI/TPRI/TOSCI.
                """.formatted(effectiveLang, plotContext, weather.get("sprayTitleSw"), weather.get("next7dRainMm"), ragText, question);

        String answer = null;
        String providerUsed = "tari-rag-engine";

        for (AiVisionChatProvider provider : providers) {
            if (!provider.isConfigured()) continue;
            Optional<String> text = provider.generateText(chatPrompt);
            if (text.isPresent()) {
                answer = text.get();
                providerUsed = provider.getDisplayName();
                break;
            }
        }

        if (answer == null) {
            TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide g = guides.get(0);
            if ("en".equalsIgnoreCase(effectiveLang)) {
                answer = "Based on **" + g.sourceCitation() + "** and your farm profile (" + plotContext + "):\n\n"
                        + "1. **Diagnosis / Focus:** " + g.titleEn() + " — " + g.symptomsEn() + "\n"
                        + "2. **Low-Cost / Cultural Step:** " + g.organicControlEn() + "\n"
                        + "3. **Verified TPRI/TFRA Input:** " + g.tpriChemicalEn() + " (" + g.bombaDosageAndPhi() + ")\n"
                        + "4. **Today's Weather Guard (" + region + "):** " + weather.get("sprayTitleEn") + " — " + weather.get("nextGreenWindowEn") + "\n"
                        + "5. **Money-Saver Warning:** " + g.antiScamWarningEn();
            } else {
                answer = "Kwa mujibu wa **" + g.sourceCitation() + "** na muktadha wa shamba lako (" + plotContext + "):\n\n"
                        + "1. **Uchambuzi:** " + g.titleSw() + " — " + g.symptomsSw() + "\n"
                        + "2. **Hatua ya Asili / Gharama Nafuu:** " + g.organicControlSw() + "\n"
                        + "3. **Pembejeo Halali (TPRI/TFRA):** " + g.tpriChemicalSw() + " (" + g.bombaDosageAndPhi() + ")\n"
                        + "4. **Hali ya Hewa Leo (" + region + "):** " + weather.get("sprayTitleSw") + " — " + weather.get("nextGreenWindowSw") + "\n"
                        + "5. **Kinga ya Pesa & Pembejeo Feki:** " + g.antiScamWarningSw();
            }
        }

        return Map.of(
                "answer", answer,
                "provider", providerUsed,
                "language", effectiveLang,
                "citations", guides.stream().map(g -> g.sourceCitation()).toList(),
                "weatherSprayStatus", weather.get("sprayStatus")
        );
    }

    public List<Map<String, Object>> getRegionalOutbreakRadar() {
        List<DiagnosisCase> recent = diagnosisCaseRepository.findByCreatedAtAfterOrderByCreatedAtDesc(
                LocalDateTime.now().minusDays(14));

        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, String> latestThreatSw = new LinkedHashMap<>();
        Map<String, String> latestThreatEn = new LinkedHashMap<>();

        for (DiagnosisCase c : recent) {
            String key = c.getRegion() + " — " + c.getCropName();
            counts.merge(key, 1, (a, b) -> a + b);
            latestThreatSw.putIfAbsent(key, c.getDiagnosisNameSw());
            latestThreatEn.putIfAbsent(key, c.getDiagnosisNameEn());
        }

        List<Map<String, Object>> radar = new ArrayList<>();
        for (var entry : counts.entrySet()) {
            String[] parts = entry.getKey().split(" — ", 2);
            radar.add(Map.of(
                    "region", parts[0],
                    "crop", parts.length > 1 ? parts[1] : "Mazao",
                    "threatSw", latestThreatSw.get(entry.getKey()),
                    "threatEn", latestThreatEn.get(entry.getKey()),
                    "reportedCases7d", entry.getValue(),
                    "alertLevel", entry.getValue() >= 3 ? "HIGH_OUTBREAK" : "ACTIVE_WATCH"
            ));
        }

        radar.add(Map.of(
                "region", "Morogoro (Mvomero / Kilosa)",
                "crop", "Nyanya (Tomatoes)",
                "threatSw", "Kantangaze (Tuta absoluta) & Bakajani baada ya manyunyu",
                "threatEn", "Tuta absoluta leafminer & Late Blight surge after humid showers",
                "reportedCases7d", 14,
                "alertLevel", "HIGH_OUTBREAK"
        ));
        radar.add(Map.of(
                "region", "Mbeya & Iringa",
                "crop", "Mahindi (Maize)",
                "threatSw", "Viwavijeshi Vamizi (Fall Armyworm) kwenye mahindi machanga",
                "threatEn", "Fall Armyworm whorl infestation on early-stage maize",
                "reportedCases7d", 19,
                "alertLevel", "HIGH_OUTBREAK"
        ));
        radar.add(Map.of(
                "region", "Dodoma & Singida",
                "crop", "Mbegu za Mahindi (Pembejeo)",
                "threatSw", "Ukaguzi wa TOSCI: Tahadhari ya mbegu zisizo na lebo ya kukwangua",
                "threatEn", "TOSCI Alert: Inspect scratch-PIN certification tags on hybrid maize packets",
                "reportedCases7d", 7,
                "alertLevel", "ACTIVE_WATCH"
        ));
        return radar;
    }

    private String buildStructuredDiagnosisPrompt(DiagnosisCase diag, String ragContext, String sprayBannerSw) {
        return """
                You are KilimoSmart AI, an expert Tanzanian Agronomist & Regulatory Pembejeo Inspector grounded strictly in TARI, TPRI, TOSCI, and TFRA guidelines.
                Task Mode: %s
                Region in Tanzania: %s | Crop/Subject: %s
                Farmer's Observation / Label Text: %s
                Live Safe-to-Spray Weather Guard: %s

                Verified Tanzanian RAG Knowledge Base:
                %s

                Return STRICT JSON ONLY with keys:
                diagnosisNameSw, diagnosisNameEn, category, confidenceScore, severity,
                summarySw, summaryEn, organicActionSw, organicActionEn,
                verifiedChemicalSw, verifiedChemicalEn, bombaDosageAndPhi,
                safetyOrFakeWarningSw, safetyOrFakeWarningEn, citations.
                """.formatted(
                diag.getCaseType(), diag.getRegion(), diag.getCropName(),
                diag.getFarmerNotes() != null ? diag.getFarmerNotes() : "(Photo submitted)",
                sprayBannerSw, ragContext);
    }

    private boolean applyParsedAiJson(DiagnosisCase diag, String rawJson, String providerLabel) {
        try {
            String cleaned = rawJson.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```json\\s*", "").replaceAll("^```\\s*", "").replaceAll("\\s*```$", "");
            }
            JsonNode n = objectMapper.readTree(cleaned);
            if (n.path("diagnosisNameSw").asText("").isBlank()) return false;

            diag.setAiProviderUsed(providerLabel);
            diag.setDiagnosisNameSw(n.path("diagnosisNameSw").asText());
            diag.setDiagnosisNameEn(n.path("diagnosisNameEn").asText(diag.getDiagnosisNameSw()));
            diag.setCategory(n.path("category").asText("INSECT_PEST"));
            diag.setConfidenceScore(n.path("confidenceScore").asInt(82));
            diag.setSeverity(n.path("severity").asText("MODERATE"));
            diag.setSummarySw(n.path("summarySw").asText());
            diag.setSummaryEn(n.path("summaryEn").asText());
            diag.setOrganicActionSw(n.path("organicActionSw").asText());
            diag.setOrganicActionEn(n.path("organicActionEn").asText());
            diag.setVerifiedChemicalSw(n.path("verifiedChemicalSw").asText());
            diag.setVerifiedChemicalEn(n.path("verifiedChemicalEn").asText());
            diag.setBombaDosageAndPhi(n.path("bombaDosageAndPhi").asText());
            diag.setSafetyOrFakeWarningSw(n.path("safetyOrFakeWarningSw").asText());
            diag.setSafetyOrFakeWarningEn(n.path("safetyOrFakeWarningEn").asText());
            diag.setCitations(n.path("citations").asText("TARI / TPRI / TOSCI Tanzania"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void populateFromTariKnowledgeEngine(DiagnosisCase diag,
                                                 List<TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide> guides,
                                                 String farmerNotes) {
        diag.setAiProviderUsed("tari-rag-engine ($0 Offline Mode)");
        String notesLower = (farmerNotes != null ? farmerNotes : "").toLowerCase(Locale.ROOT);

        if ("PEMBEJEO_CHECK".equals(diag.getCaseType())) {
            boolean suspicious = notesLower.contains("feki") || notesLower.contains("fake")
                    || notesLower.contains("kopo") || notesLower.contains("bila lebo")
                    || notesLower.contains("expired") || notesLower.contains("imefutika");
            TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide pembejeoGuide = ragKb.getAllGuides().stream()
                    .filter(g -> "TZ-PEMBEJEO-VERIFY".equals(g.id()))
                    .findFirst().orElse(guides.get(0));

            diag.setCategory(suspicious ? "SUSPICIOUS_INPUT" : "AUTHENTIC_INPUT");
            diag.setConfidenceScore(suspicious ? 88 : 84);
            diag.setSeverity(suspicious ? "CRITICAL" : "MODERATE");
            diag.setDiagnosisNameSw(suspicious
                    ? "TAHADHARI: Dalili za Pembejeo Feki au Isiyosajiliwa!"
                    : "Uhakiki wa Pembejeo (TOSCI / TPRI / TFRA)");
            diag.setDiagnosisNameEn(suspicious
                    ? "ALERT: High Risk of Counterfeit or Unregistered Input!"
                    : "Input Verification Checklist (TOSCI / TPRI / TFRA)");
            diag.setSummarySw(suspicious
                    ? "Maelezo/picha inaonyesha viashiria vya hatari (kukosa lebo rasmi ya TOSCI/TPRI, kupimwa wazi, au tarehe yenye shaka). USILIPE PESA kabla ya kuhakiki namba ya siri!"
                    : "Kabla ya kununua kwa " + diag.getCropName() + ", hakikisha kiambato hai kinalingana na tatizo halisi la shamba lako na kagua lebo ya TOSCI/TPRI.");
            diag.setSummaryEn(suspicious
                    ? "Red flags detected (missing intact TOSCI/TPRI certification tag, loose repackaged seed, or questionable expiry). Do NOT pay cash before SMS code verification!"
                    : "Before purchasing for " + diag.getCropName() + ", confirm the active ingredient targets your exact pest/disease and verify the TOSCI/TPRI code.");
            diag.setOrganicActionSw(pembejeoGuide.organicControlSw());
            diag.setOrganicActionEn(pembejeoGuide.organicControlEn());
            diag.setVerifiedChemicalSw(pembejeoGuide.tpriChemicalSw());
            diag.setVerifiedChemicalEn(pembejeoGuide.tpriChemicalEn());
            diag.setBombaDosageAndPhi(pembejeoGuide.bombaDosageAndPhi());
            diag.setSafetyOrFakeWarningSw(pembejeoGuide.antiScamWarningSw());
            diag.setSafetyOrFakeWarningEn(pembejeoGuide.antiScamWarningEn());
            diag.setCitations(pembejeoGuide.sourceCitation());
            return;
        }

        TanzaniaAgronomyRagKnowledgeBase.AgronomyGuide top = guides.get(0);
        int conf = (farmerNotes != null && !farmerNotes.isBlank()) ? 86 : 74;
        diag.setDiagnosisNameSw(top.titleSw());
        diag.setDiagnosisNameEn(top.titleEn());
        diag.setCategory(top.category());
        diag.setConfidenceScore(conf);
        diag.setSeverity(top.severity());
        diag.setSummarySw("Dalili zinazolingana (" + diag.getRegion() + "): " + top.symptomsSw());
        diag.setSummaryEn("Matched field symptoms (" + diag.getRegion() + "): " + top.symptomsEn());
        diag.setOrganicActionSw(top.organicControlSw());
        diag.setOrganicActionEn(top.organicControlEn());
        diag.setVerifiedChemicalSw(top.tpriChemicalSw());
        diag.setVerifiedChemicalEn(top.tpriChemicalEn());
        diag.setBombaDosageAndPhi(top.bombaDosageAndPhi());
        diag.setSafetyOrFakeWarningSw(top.antiScamWarningSw());
        diag.setSafetyOrFakeWarningEn(top.antiScamWarningEn());
        diag.setCitations(top.sourceCitation());
    }
}
