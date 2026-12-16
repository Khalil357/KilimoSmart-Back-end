package com.khalil.kilimosmart.features.weather;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class WeatherService {

    @Value("${weather.api.key}")
    private String apiKey;

    @Value("${weather.api.url}")
    private String apiUrl;

    private final RestClient restClient;

    public WeatherService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public Weather getWeatherByCity(String city) {
        String url = apiUrl + "?q=" + city + "&units=metric&appid=" + apiKey;
        return restClient.get()
                .uri(url)
                .retrieve()
                .body(Weather.class);
    }
}
