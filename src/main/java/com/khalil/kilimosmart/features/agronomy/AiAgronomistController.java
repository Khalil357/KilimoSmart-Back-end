package com.khalil.kilimosmart.features.agronomy;

import com.khalil.kilimosmart.features.auth.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AiAgronomistController {

    private final AgronomyAiService aiService;

    public AiAgronomistController(AgronomyAiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/provider-status")
    public ResponseEntity<Map<String, Object>> getProviderStatus() {
        return ResponseEntity.ok(aiService.getProviderStatus());
    }

    @PostMapping("/provider-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateProviderConfig(@RequestBody Map<String, String> body) {
        aiService.updateRuntimeKeys(body.get("geminiApiKey"), body.get("groqApiKey"));
        return ResponseEntity.ok(aiService.getProviderStatus());
    }

    @PostMapping("/diagnose")
    public ResponseEntity<DiagnosisCase> diagnose(@AuthenticationPrincipal User user,
                                                  @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiService.diagnoseCropOrPembejeo(
                user,
                body.getOrDefault("caseType", "CROP_DIAGNOSIS"),
                body.get("cropName"),
                body.get("region"),
                body.get("farmerNotes"),
                body.get("imageDataUrl")
        ));
    }

    @GetMapping("/my-cases")
    public ResponseEntity<List<DiagnosisCase>> getMyCases(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(aiService.getFarmerCases(user));
    }

    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@AuthenticationPrincipal User user,
                                                    @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiService.askVoiceOrChatAgronomist(
                user, body.getOrDefault("question", ""), body.get("lang")));
    }

    @PostMapping("/voice/transcribe")
    public ResponseEntity<Map<String, Object>> transcribeVoice(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiService.transcribeFarmerVoice(
                body.getOrDefault("audioDataUrl", ""),
                body.getOrDefault("mimeType", "audio/webm"),
                body.getOrDefault("lang", "sw")
        ));
    }

    @GetMapping("/outbreak-radar")
    public ResponseEntity<List<Map<String, Object>>> getOutbreakRadar() {
        return ResponseEntity.ok(aiService.getRegionalOutbreakRadar());
    }

    @GetMapping("/expert/escalated")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public ResponseEntity<List<DiagnosisCase>> getEscalatedCases() {
        return ResponseEntity.ok(aiService.getEscalatedCases());
    }

    @PostMapping("/expert/cases/{caseId}/verify")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public ResponseEntity<DiagnosisCase> verifyCase(@AuthenticationPrincipal User expert,
                                                    @PathVariable Long caseId,
                                                    @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(aiService.verifyCase(
                expert, caseId, body.get("overrideDiagnosisSw"), body.get("expertReply")));
    }

    @GetMapping("/expert/training-export")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> exportTrainingDataset() {
        return ResponseEntity.ok(aiService.exportVerifiedTrainingDataset());
    }
}
