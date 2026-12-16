package com.khalil.kilimosmart.features.omnichannel;

import com.khalil.kilimosmart.features.agronomy.AgronomyAiService;
import com.khalil.kilimosmart.features.agronomy.CaseVerifiedEvent;
import com.khalil.kilimosmart.features.auth.PhoneNumberNormalizer;
import com.khalil.kilimosmart.features.market.LumbesaProfitCalculatorService;
import com.khalil.kilimosmart.features.weather.WeatherGuardService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class OmnichannelMessagingService {

    private final SmsGatewayProvider smsGateway;
    private final PhoneNumberNormalizer phoneNormalizer;
    private final AgronomyAiService agronomyAiService;
    private final WeatherGuardService weatherGuardService;
    private final LumbesaProfitCalculatorService marketService;
    private final List<Map<String, Object>> dispatchLog = new CopyOnWriteArrayList<>();

    public OmnichannelMessagingService(SmsGatewayProvider smsGateway,
                                       PhoneNumberNormalizer phoneNormalizer,
                                       AgronomyAiService agronomyAiService,
                                       WeatherGuardService weatherGuardService,
                                       LumbesaProfitCalculatorService marketService) {
        this.smsGateway = smsGateway;
        this.phoneNormalizer = phoneNormalizer;
        this.agronomyAiService = agronomyAiService;
        this.weatherGuardService = weatherGuardService;
        this.marketService = marketService;
    }

    @EventListener
    public void onCaseVerified(CaseVerifiedEvent event) {
        if (event.farmerPhone() == null || event.farmerPhone().isBlank()) {
            return;
        }
        String reply = event.expertReply() != null ? event.expertReply() : "";
        String header = "KilimoSmart: Afisa Ugani " + event.expertName()
                + " amethibitisha " + event.cropName()
                + " (" + event.diagnosisSw() + "): ";
        int remaining = Math.max(0, 160 - header.length());
        String shortReply = reply.length() > remaining && remaining > 3
                ? reply.substring(0, remaining - 3) + "..."
                : (reply.length() > remaining ? reply.substring(0, remaining) : reply);
        String sms = header + shortReply;
        sendSms(event.farmerPhone(), sms);
    }

    public Map<String, Object> sendSms(String rawPhone, String message) {
        String normalized = phoneNormalizer.normalizeTanzaniaPhone(rawPhone);
        if (normalized == null) normalized = "+255700000000";
        String status = smsGateway.dispatchSms(normalized, message);

        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("channel", smsGateway.getChannelName());
        entry.put("to", normalized);
        entry.put("message", message);
        entry.put("charCount", message.length());
        entry.put("status", status);
        entry.put("timestamp", LocalDateTime.now().toString());
        recordLog(entry);
        return entry;
    }

    public Map<String, Object> triggerWeatherAndOutbreakSmsAlert(String phone, String region, String lang) {
        Map<String, Object> guard = weatherGuardService.evaluateWeatherGuard(region, null, null);
        var kibaigwa = marketService.getMarketBoard("Mahindi").get(0);
        String sms;
        if ("en".equalsIgnoreCase(lang)) {
            sms = String.format("KilimoSmart [%s]: Spray=%s. 7d Rain=%smm. Kibaigwa Maize=TZS %,d/100kg (Refuse Lumbesa!).",
                    guard.get("region"), guard.get("sprayStatus"), guard.get("next7dRainMm"), kibaigwa.wholesalePriceTzs());
        } else {
            sms = String.format("KilimoSmart [%s]: Dawa=%s (%s). Mvua siku7=%smm. Mahindi Kibaigwa=TZS %,d/100kg (Kataa Lumbesa!).",
                    guard.get("region"), guard.get("sprayStatus"),
                    "RED".equals(guard.get("sprayStatus")) ? "Usipulize leo" : "Salama asubuhi",
                    guard.get("next7dRainMm"), kibaigwa.wholesalePriceTzs());
        }
        return sendSms(phone, sms);
    }

    public Map<String, Object> handleIncomingFarmerWebhook(String fromPhone, String channel, String textBody) {
        String clean = textBody != null ? textBody.trim() : "";
        String upper = clean.toUpperCase(Locale.ROOT);
        String reply;

        if (upper.startsWith("BEI") || upper.startsWith("PRICE") || upper.startsWith("SOKO")) {
            var maize = marketService.getMarketBoard("Mahindi").get(0);
            var beans = marketService.getMarketBoard("Maharage").get(0);
            var tomato = marketService.getMarketBoard("Nyanya").get(0);
            reply = String.format("SOKO LEO (Kipimo Halali):\n- Mahindi (Kibaigwa): TZS %,d / 100kg\n- Maharage (Kariakoo): TZS %,d / 100kg\n- Nyanya (Mabibo): TZS %,d / Kreti 40kg\nKataa Lumbesa!",
                    maize.wholesalePriceTzs(), beans.wholesalePriceTzs(), tomato.wholesalePriceTzs());
        } else if (upper.startsWith("MVUA") || upper.startsWith("HALI") || upper.startsWith("WEATHER")) {
            String region = clean.split("\\s+").length > 1 ? clean.split("\\s+", 2)[1] : "Morogoro";
            Map<String, Object> g = weatherGuardService.evaluateWeatherGuard(region, null, null);
            reply = String.format("HALI YA HEWA [%s]:\n- Kupuliza Dawa: %s (%s)\n- Kupanda: %s\n- Tahadhari: %s",
                    g.get("region"), g.get("sprayStatus"), g.get("sprayTitleSw"), g.get("plantingAdviceSw"), g.get("pestAlertSw"));
        } else {
            Map<String, Object> aiResp = agronomyAiService.askVoiceOrChatAgronomist(null, clean, "sw");
            reply = String.valueOf(aiResp.get("answer"));
        }

        String normalizedFrom = phoneNormalizer.normalizeTanzaniaPhone(fromPhone);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("channel", channel != null ? channel : "WhatsApp / SMS Bot");
        entry.put("from", normalizedFrom != null ? normalizedFrom : fromPhone);
        entry.put("incomingQuery", clean);
        entry.put("botReply", reply);
        entry.put("status", "REPLIED_INSTANTLY");
        entry.put("timestamp", LocalDateTime.now().toString());
        recordLog(entry);
        return entry;
    }

    public List<Map<String, Object>> getDispatchLog() {
        return dispatchLog;
    }

    private void recordLog(Map<String, Object> item) {
        dispatchLog.add(0, item);
        while (dispatchLog.size() > 50) {
            dispatchLog.remove(dispatchLog.size() - 1);
        }
    }
}
