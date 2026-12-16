package com.khalil.kilimosmart.features.weather;

import java.util.List;
import java.util.Map;

/**
 * Dependency Inversion & Interface Segregation: decouples weather-guard rules from any external meteorological HTTP API.
 */
public interface WeatherForecastProvider {

    record ForecastSnapshot(
            boolean liveApi,
            double currentTempC,
            double currentHumidityPct,
            double currentWindKmh,
            double next6hMaxRainProb,
            double next6hRainMm,
            double next7dTotalRainMm,
            int wetDays7d,
            String nextGreenWindowSw,
            String nextGreenWindowEn,
            List<Map<String, Object>> dailyOutlook
    ) {}

    ForecastSnapshot fetchForecast(double latitude, double longitude);
}
