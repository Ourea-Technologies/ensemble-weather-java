// A forecast at coordinates with an elevation: the summit of Mt. Hood, with a
// free API key. Make one at https://oureawx.com/account and set OUREA_API_KEY;
// without one this says so and exits 0.
import com.oureawx.ensembleweather.Coordinates;
import com.oureawx.ensembleweather.EnsembleWeatherClient;
import com.oureawx.ensembleweather.ForecastOptions;
import com.oureawx.ensembleweather.model.ForecastResponse;
import com.oureawx.ensembleweather.model.TimeSeriesPoint;

public class PointForecast {
  public static void main(String[] args) {
    // free API key, 1,000 coordinate forecasts a month
    String apiKey = System.getenv("OUREA_API_KEY");
    if (apiKey == null || apiKey.isEmpty()) {
      System.out.println(
          "PointForecast: set OUREA_API_KEY to your free API key to run this example.");
      return;
    }
    EnsembleWeatherClient client = EnsembleWeatherClient.builder().apiKey(apiKey).build();
    ForecastResponse forecast =
        client.getPointForecast(
            Coordinates.of(45.3736, -121.6960, 3429), // metres above sea level
            ForecastOptions.builder().maxHours(48).build());

    forecast
        .point()
        .ifPresent(
            p ->
                System.out.println(
                    "Computed at "
                        + p.lat()
                        + ", "
                        + p.lon()
                        + " ("
                        + p.elevation()
                        + " elevation, from "
                        + p.elevationSourceAsString()
                        + ")"));
    for (TimeSeriesPoint hour : forecast.forecast().timeseries()) {
      System.out.println(
          "  "
              + hour.validTime()
              + "  median "
              + hour.ensemble().temperature().median().orElse(Double.NaN)
              + " "
              + hour.conditionText());
    }
  }
}
