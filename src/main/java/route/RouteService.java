package route;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import models.route.Route;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class RouteService {

    private static final String ROUTE_SERVICE_URL = "https://router.project-osrm.org/route/v1/driving/";

    public Route getRoute(double startLongitude, double startLatitude, double endLongitude, double endLatitude) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        String url = ROUTE_SERVICE_URL + startLongitude + "," + startLatitude + ";" + endLongitude + "," + endLatitude + "?overview=false";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new RouteRetrievalException("Failed to retrieve route.");
        }

        JsonObject resultJsonObject = JsonParser.parseString(response.body()).getAsJsonObject();

        //The result has two portions, the code and the route, so this gets the route which contains the distance and duration
        JsonObject routeJsonObject = resultJsonObject.getAsJsonArray("routes").get(0).getAsJsonObject();

        double distance = routeJsonObject.get("distance").getAsDouble();
        double duration = routeJsonObject.get("duration").getAsDouble();

        return new Route(distance, duration);
    }

}
