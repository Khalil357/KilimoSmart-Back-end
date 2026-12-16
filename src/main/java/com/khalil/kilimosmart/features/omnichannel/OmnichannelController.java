package com.khalil.kilimosmart.features.omnichannel;

import com.khalil.kilimosmart.features.auth.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class OmnichannelController {

    private final OmnichannelMessagingService messagingService;

    public OmnichannelController(OmnichannelMessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @PostMapping("/api/omnichannel/send-alert")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> sendWeatherAndPriceSms(@AuthenticationPrincipal User user,
                                                                      @RequestBody Map<String, String> body) {
        String phone = body.get("phone") != null && !body.get("phone").isBlank()
                ? body.get("phone")
                : (user != null && user.getPhoneNumber() != null ? user.getPhoneNumber() : "+255712345678");
        String region = body.get("region") != null && !body.get("region").isBlank()
                ? body.get("region")
                : (user != null && user.getRegion() != null ? user.getRegion() : "Morogoro");
        String lang = body.getOrDefault("lang", user != null ? user.getPreferredLanguage() : "sw");
        return ResponseEntity.ok(messagingService.triggerWeatherAndOutbreakSmsAlert(phone, region, lang));
    }

    @GetMapping("/api/omnichannel/logs")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getLogs() {
        return ResponseEntity.ok(messagingService.getDispatchLog());
    }

    @PostMapping("/api/webhooks/farmer-message")
    public ResponseEntity<Map<String, Object>> incomingWebhook(@RequestBody Map<String, String> payload) {
        String from = payload.getOrDefault("from", "+255754000111");
        String channel = payload.getOrDefault("channel", "WhatsApp Bot");
        String text = payload.getOrDefault("text", "BEI");
        return ResponseEntity.ok(messagingService.handleIncomingFarmerWebhook(from, channel, text));
    }
}
