package route;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import models.route.Coordinate;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class CoordinateService {

    private static final String COORDINATE_SERVICE_URL = "https://nominatim.openstreetmap.org/search";

    public Coordinate getCoordinates(String address) throws IOException, InterruptedException, CoordinateRetrievalException {
        //Create a new client using Java's built-in libraries
        HttpClient client = HttpClient.newHttpClient();

        String convertedAddress = URLEncoder.encode(address, StandardCharsets.UTF_8);
        String url = COORDINATE_SERVICE_URL + "?format=jsonv2&q=" + convertedAddress;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "FSM-Client")
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new CoordinateRetrievalException("Failed to retrieve coordinates for address: " + address);
        }

        JsonObject coordinateJsonObject = JsonParser.parseString(response.body()).getAsJsonObject();

        if (coordinateJsonObject.size() == 0) {
            throw new CoordinateRetrievalException("No coordinates found for address: " + address);
        }

        double latitude = coordinateJsonObject.get("lat").getAsDouble();
        double longitude = coordinateJsonObject.get("lon").getAsDouble();

        return new Coordinate(latitude, longitude);
    }

}
