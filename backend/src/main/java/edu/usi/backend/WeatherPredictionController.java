package edu.usi.backend;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
public class WeatherPredictionController {

    private final WeatherPredictionService weatherPredictionService;

    public WeatherPredictionController(
            WeatherPredictionService weatherPredictionService) {

        this.weatherPredictionService = weatherPredictionService;
    }

    @GetMapping("/predictions")
    public List<Map<String, Object>> getPredictions() throws Exception {

        return weatherPredictionService.getPredictions();
    }
}