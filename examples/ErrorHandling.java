// Catch errors by type and code, and read the rate-limit state the API
// reports. Runs with or without OUREA_API_KEY (a free API key, 1,000
// coordinate forecasts a month).
import com.oureawx.ensembleweather.Coordinates;
import com.oureawx.ensembleweather.EnsembleWeatherClient;
import com.oureawx.ensembleweather.EnsembleWeatherException;
import com.oureawx.ensembleweather.ForecastOptions;
import com.oureawx.ensembleweather.OutsideCoverageException;
import com.oureawx.ensembleweather.PermissionException;
import com.oureawx.ensembleweather.RateLimitException;
import com.oureawx.ensembleweather.model.ForecastResponse;
import com.oureawx.ensembleweather.model.NearestLocation;
import com.oureawx.ensembleweather.model.RateLimit;
import java.util.Optional;

public class ErrorHandling {
  public static void main(String[] args) {
    // Reads OUREA_API_KEY, if set.
    EnsembleWeatherClient client = EnsembleWeatherClient.builder().maxRetries(2).build();

    // A Pro-only option: per-model breakdowns. A free key or no key gets
    // 403 PRO_REQUIRED; a Pro key gets the forecast.
    try {
      client.getForecast("or/mt-hood-meadows", ForecastOptions.builder().models(true).build());
      System.out.println("Models: served (a Pro key).");
    } catch (PermissionException e) {
      System.out.println("Needs Pro (" + e.code().orElse("") + "): " + e.getMessage());
    }

    // A forecast by coordinates. A free key has 1,000 a month; past that the
    // API answers 429 MONTHLY_QUOTA_EXCEEDED until 00:00 UTC on the 1st, and
    // retryAfter() says how long that is (the SDK returns it at once rather
    // than wait days). With no key it is PRO_REQUIRED, which may name a nearby
    // location that needs no key.
    try {
      client.getPointForecast(Coordinates.of(45.33, -121.67));
      System.out.println("Coordinates: served.");
    } catch (RateLimitException e) {
      String wait = e.retryAfter().map(d -> d.toSeconds() + " s").orElse("an unknown time");
      if (e.code().filter("MONTHLY_QUOTA_EXCEEDED"::equals).isPresent()) {
        System.out.println("Monthly coordinate allowance used up; resets in " + wait + ".");
      } else {
        System.out.println("Rate limited; retry after " + wait + ".");
      }
    } catch (PermissionException e) {
      Optional<NearestLocation> near = e.nearestLocation();
      if (near.isPresent()) {
        NearestLocation n = near.get();
        System.out.println(
            "No key: try " + n.url() + " (" + n.slug() + ", " + n.distanceKm() + " km away).");
      } else {
        System.out.println("No key (" + e.code().orElse("") + "): " + e.getMessage());
      }
    }

    try {
      client.getPointForecast(Coordinates.of(51.5, -0.1)); // London: outside the CONUS domain
    } catch (OutsideCoverageException e) {
      System.out.println(
          "Outside coverage ("
              + e.code().orElse("")
              + ", HTTP "
              + e.status().orElse(0)
              + "): "
              + e.getMessage());
    } catch (PermissionException e) {
      System.out.println("No key: PRO_REQUIRED comes first (" + e.code().orElse("") + ").");
    } catch (EnsembleWeatherException e) {
      System.out.println("Other Ourea error, category " + e.category() + ": " + e.getMessage());
    }

    ForecastResponse forecast = client.getForecast("or/mt-hood-meadows");
    Optional<RateLimit> limit = forecast.metadata().rateLimit().or(client::lastRateLimit);
    System.out.println(
        limit
            .map(
                l ->
                    "Rate limit: "
                        + l.remaining()
                        + " of "
                        + l.limit()
                        + " left, resets in "
                        + l.reset().toSeconds()
                        + " s ("
                        + l.policy().orElse("no policy")
                        + ")")
            .orElse(
                "No rate-limit headers on this response (an edge-cacheable anonymous response"
                    + " carries none)."));
  }
}
