package com.khalil.kilimosmart.features.weather;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

@Component
public class OpenMeteoForecastClient implements WeatherForecastProvider {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenMeteoForecastClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4))
                .build();
    }

    @Override
    public ForecastSnapshot fetchForecast(double lat, double lon) {
        double currentTemp = 26.5;
        double currentHumidity = 72.0;
        double currentWind = 11.0;
        double next6hMaxRainProb = 35.0;
        double next6hRainMm = 0.8;
        double next7dTotalRainMm = 28.0;
        int wetDays7d = 3;
        String nextGreenWindowSw = "Kesho saa 1:00 - 4:00 Asubuhi (Upepo mdogo, hakuna mvua)";
        String nextGreenWindowEn = "Tomorrow 07:00 - 10:00 AM (Low wind, low rain wash-off risk)";
        List<Map<String, Object>> dailyOutlook = new ArrayList<>();
        boolean liveApi = false;

        try {
            String url = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                            + "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m"
                            + "&hourly=precipitation_probability,precipitation,wind_speed_10m,temperature_2m"
                            + "&daily=precipitation_sum,precipitation_probability_max,temperature_2m_max,temperature_2m_min"
                            + "&timezone=Africa%%2FDar_es_Salaam&forecast_days=7",
                    lat, lon);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                JsonNode current = root.path("current");
                if (!current.isMissingNode()) {
                    currentTemp = current.path("temperature_2m").asDouble(26.5);
                    currentHumidity = current.path("relative_humidity_2m").asDouble(72.0);
                    currentWind = current.path("wind_speed_10m").asDouble(11.0);
                    liveApi = true;
                }

                JsonNode hourly = root.path("hourly");
                JsonNode probs = hourly.path("precipitation_probability");
                JsonNode precips = hourly.path("precipitation");
                JsonNode winds = hourly.path("wind_speed_10m");
                JsonNode temps = hourly.path("temperature_2m");
                JsonNode times = hourly.path("time");

                if (probs.isArray() && probs.size() >= 6) {
                    next6hMaxRainProb = 0;
                    next6hRainMm = 0;
                    for (int i = 0; i < Math.min(6, probs.size()); i++) {
                        next6hMaxRainProb = Math.max(next6hMaxRainProb, probs.get(i).asDouble(0));
                        next6hRainMm += precips.path(i).asDouble(0);
                    }
                    for (int i = 0; i < Math.min(36, probs.size()); i++) {
                        double p = probs.get(i).asDouble(0);
                        double w = winds.path(i).asDouble(10);
                        double t = temps.path(i).asDouble(25);
                        String ts = times.path(i).asText("");
                        if (p < 35 && w < 14 && t <= 29
                                && (ts.contains("T06:") || ts.contains("T07:") || ts.contains("T08:")
                                || ts.contains("T16:") || ts.contains("T17:"))) {
                            String label = ts.replace("T", " ");
                            nextGreenWindowSw = "Dirisha Salama: " + label + " (Mvua " + (int) p + "%, Upepo " + (int) w + " km/h)";
                            nextGreenWindowEn = "Safe Window: " + label + " (Rain " + (int) p + "%, Wind " + (int) w + " km/h)";
                            break;
                        }
                    }
                }

                JsonNode daily = root.path("daily");
                JsonNode dDates = daily.path("time");
                JsonNode dRain = daily.path("precipitation_sum");
                JsonNode dProb = daily.path("precipitation_probability_max");
                JsonNode dMax = daily.path("temperature_2m_max");
                JsonNode dMin = daily.path("temperature_2m_min");
                if (dDates.isArray()) {
                    next7dTotalRainMm = 0;
                    wetDays7d = 0;
                    for (int i = 0; i < dDates.size(); i++) {
                        double mm = dRain.path(i).asDouble(0);
                        next7dTotalRainMm += mm;
                        if (mm >= 4.0) wetDays7d++;
                        Map<String, Object> day = new LinkedHashMap<>();
                        day.put("date", dDates.get(i).asText());
                        day.put("rainMm", Math.round(mm * 10.0) / 10.0);
                        day.put("rainProb", dProb.path(i).asInt(0));
                        day.put("tempMax", Math.round(dMax.path(i).asDouble(28) * 10.0) / 10.0);
                        day.put("tempMin", Math.round(dMin.path(i).asDouble(18) * 10.0) / 10.0);
                        dailyOutlook.add(day);
                    }
                }
            }
        } catch (Exception ignored) {
            // Resilient offline fallback preserved
        }

        if (dailyOutlook.isEmpty()) {
            LocalDate today = LocalDate.now();
            double[] sampleMm = {3.5, 8.0, 0.0, 6.2, 11.0, 1.5, 0.0};
            for (int i = 0; i < 7; i++) {
                Map<String, Object> day = new LinkedHashMap<>();
                day.put("date", today.plusDays(i).toString());
                day.put("rainMm", sampleMm[i]);
                day.put("rainProb", sampleMm[i] > 2 ? 65 : 20);
                day.put("tempMax", 28.0);
                day.put("tempMin", 18.5);
                dailyOutlook.add(day);
            }
        }

        return new ForecastSnapshot(
                liveApi, currentTemp, currentHumidity, currentWind,
                next6hMaxRainProb, next6hRainMm, next7dTotalRainMm, wetDays7d,
                nextGreenWindowSw, nextGreenWindowEn, dailyOutlook
        );
    }
}
