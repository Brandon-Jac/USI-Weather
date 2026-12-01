package edu.usi.backend;

import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import weka.classifiers.Classifier;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SerializationHelper;
import weka.core.converters.ConverterUtils.DataSource;

@Service
public class WeatherPredictionService {

    private static final String MODEL_PATH = "models/weather.model";
    private static final String DATA_PATH = "data/weather_training.arff";

    private static final String API_URL =
            "https://api.open-meteo.com/v1/forecast"
            + "?latitude=38.00"
            + "&longitude=-87.70"
            + "&daily=weather_code"
            + ",temperature_2m_mean"
            + ",cloud_cover_mean"
            + ",dew_point_2m_mean"
            + ",relative_humidity_2m_mean"
            + ",pressure_msl_mean"
            + ",wind_speed_10m_mean"
            + ",precipitation_sum"
            + "&forecast_days=16"
            + "&timezone=America%2FChicago";

    private Classifier model;
    private Instances trainingData;

    // Load the model and dataset when Spring initializes this service
    @PostConstruct
    public void initialize() {

        try {

            model = (Classifier) SerializationHelper.read(MODEL_PATH);

            trainingData = DataSource.read(DATA_PATH);

            if (trainingData == null) {
                throw new Exception("Could not load training dataset.");
            }

            trainingData.setClassIndex(trainingData.numAttributes() - 1);

            System.out.println("Weather prediction model loaded.");

        } catch (Exception e) {

            throw new RuntimeException(
                    "Failed to initialize weather prediction service.",
                    e
            );
        }
    }

    // Retrieves forecast weather data from Open-Meteo
    private List<WeatherData> fetchWeatherData() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "API request failed with status: "
                    + response.statusCode()
            );
        }

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(response.body());
        JsonNode daily = root.get("daily");

        JsonNode dates = daily.get("time");
        JsonNode weatherCodes = daily.get("weather_code");
        JsonNode temperatures = daily.get("temperature_2m_mean");
        JsonNode clouds = daily.get("cloud_cover_mean");
        JsonNode dewPoints = daily.get("dew_point_2m_mean");
        JsonNode humidity = daily.get("relative_humidity_2m_mean");
        JsonNode pressures = daily.get("pressure_msl_mean");
        JsonNode winds = daily.get("wind_speed_10m_mean");
        JsonNode precipitation = daily.get("precipitation_sum");

        List<WeatherData> weatherRecords = new ArrayList<>();

        for (int i = 0; i < dates.size(); i++) {

            WeatherData day = new WeatherData(
                    LocalDate.parse(dates.get(i).asText()),
                    weatherCodes.get(i).asInt(),
                    temperatures.get(i).asDouble(),
                    clouds.get(i).asDouble(),
                    dewPoints.get(i).asDouble(),
                    humidity.get(i).asDouble(),
                    pressures.get(i).asDouble(),
                    winds.get(i).asDouble(),
                    precipitation.get(i).asDouble()
            );

            weatherRecords.add(day);
        }

        return weatherRecords;
    }

    // Creates a Weka instance from one day's weather data
    private Instance createInstance(
            WeatherData day, Instances trainingData) {

        Instance instance = new DenseInstance(trainingData.numAttributes());

        instance.setDataset(trainingData);

        instance.setValue(0, day.month);
        instance.setValue(1, day.day);
        instance.setValue(2, day.temperatureMean);
        instance.setValue(3, day.cloudCoverMean);
        instance.setValue(4, day.dewPointMean);
        instance.setValue(5, day.humidityMean);
        instance.setValue(6, day.pressureMean);
        instance.setValue(7, day.windSpeedMean);
        instance.setValue(8, day.precipitationSum);

        int dayConditionIndex = trainingData.attribute(9)
                .indexOfValue(day.dayCondition);

        if (dayConditionIndex < 0) {
            throw new IllegalArgumentException(
                    "Unknown day condition: " + day.dayCondition);
        }

        instance.setValue(9, dayConditionIndex);

        // The class being predicted is unknown
        instance.setMissing(10);

        return instance;
    }

    // Predicts the next day's weather category
    private String predictWeather(
            Classifier model,
            Instance instance) throws Exception {

        double prediction = model.classifyInstance(instance);

        return instance.classAttribute().value((int) prediction);
    }

    // Generates the forecast predictions for the API
    public List<Map<String, Object>> getPredictions() throws Exception {

        List<WeatherData> weatherData = fetchWeatherData();
        List<Map<String, Object>> predictions = new ArrayList<>();

        for (int i = 0; i < weatherData.size() - 1; i++) {

            WeatherData currentDay = weatherData.get(i);
            WeatherData nextDay = weatherData.get(i + 1);
            Instance instance = createInstance(currentDay, trainingData);
            String prediction = predictWeather(model, instance);
            Map<String, Object> result = new LinkedHashMap<>();

            result.put("inputDate", currentDay.date.toString());
            result.put("predictedDate", nextDay.date.toString());
            result.put("predictedCondition", prediction);
            result.put("forecastComparison", nextDay.dayCondition);

            predictions.add(result);
        }

        return predictions;
    }

    // Converts Open-Meteo weather codes into Weka categories
    private static String convertWeatherCode(int code) {

        if (code == 0) {
            return "Clear Sky";
        }

        if (code >= 1 && code <= 3 || code == 45 || code == 48) {
            return "Cloudy";
        }

        if (code >= 51 && code <= 57) {
            return "Drizzle";
        }

        if (code >= 61 && code <= 67 || code >= 80 && code <= 82
                || code >= 95 && code <= 99) {
            return "Rain";
        }

        if (code >= 71 && code <= 77 || code >= 85 && code <= 86) {
            return "Snow";
        }

        return "Cloudy";
    }

    // Represents an individual day's weather
    static class WeatherData {

        LocalDate date;
        int month;
        int day;
        int weatherCode;
        String dayCondition;
        double temperatureMean;
        double cloudCoverMean;
        double dewPointMean;
        double humidityMean;
        double pressureMean;
        double windSpeedMean;
        double precipitationSum;

        WeatherData(
                LocalDate date,
                int weatherCode,
                double temperatureMean,
                double cloudCoverMean,
                double dewPointMean,
                double humidityMean,
                double pressureMean,
                double windSpeedMean,
                double precipitationSum
        ) {

            this.date = date;
            this.month = date.getMonthValue();
            this.day = date.getDayOfMonth();

            this.weatherCode = weatherCode;
            this.dayCondition = convertWeatherCode(weatherCode);

            this.temperatureMean = temperatureMean;
            this.cloudCoverMean = cloudCoverMean;
            this.dewPointMean = dewPointMean;
            this.humidityMean = humidityMean;
            this.pressureMean = pressureMean;
            this.windSpeedMean = windSpeedMean;
            this.precipitationSum = precipitationSum;
        }
    }
}