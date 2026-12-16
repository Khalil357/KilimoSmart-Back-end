package com.khalil.kilimosmart.features.weather;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class WeatherController {

    private final WeatherService weatherService;
    private final WeatherGuardService weatherGuardService;

    public WeatherController(WeatherService weatherService, WeatherGuardService weatherGuardService) {
        this.weatherService = weatherService;
        this.weatherGuardService = weatherGuardService;
    }

    @GetMapping("/api/weather")
    public Weather getWeather(@RequestParam String city) {
        return weatherService.getWeatherByCity(city);
    }

    @GetMapping("/api/weather-guard/public/regions")
    public ResponseEntity<List<TanzaniaRegionCatalog.RegionProfile>> getRegions() {
        return ResponseEntity.ok(weatherGuardService.getSupportedRegions());
    }

    @GetMapping("/api/weather-guard/public/evaluate")
    public ResponseEntity<Map<String, Object>> evaluateWeather(
            @RequestParam(defaultValue = "Morogoro") String region,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon) {
        return ResponseEntity.ok(weatherGuardService.evaluateWeatherGuard(region, lat, lon));
    }
}
