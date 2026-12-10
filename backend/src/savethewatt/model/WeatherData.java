package savethewatt.model;

/** Carries a live, cached or unavailable weather observation; missing readings remain null. */
public class WeatherData {
    private final String status, condition, observedAt;
    private final Double temperatureC, humidity;

    /** Initializes the WeatherData object from its supplied values. */
    public WeatherData(String status, String condition, String observedAt,
                       Double temperatureC, Double humidity) {
        this.status = status; this.condition = condition; this.observedAt = observedAt;
        this.temperatureC = temperatureC; this.humidity = humidity;
    }
    /** Returns the stored status value. */
    public String getStatus() { return status; }
    /** Returns the stored condition value. */
    public String getCondition() { return condition; }
    /** Returns the stored observed at value. */
    public String getObservedAt() { return observedAt; }
    /** Returns the stored temperature c value. */
    public Double getTemperatureC() { return temperatureC; }
    /** Returns the stored humidity value. */
    public Double getHumidity() { return humidity; }
}
