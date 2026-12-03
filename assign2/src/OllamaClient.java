import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

public class OllamaClient {
    public static String sendPrompt(String model, List<String> messages) throws IOException {

        String requestBody = """
            {
            "model": "%s",
            "messages": %s,
            "stream": false
            }
        """.formatted(
            model,
            messages.toString()
        );

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:11434/api/chat"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        } catch (InterruptedException e) {
            e.printStackTrace();
            return null;
        }

        // Extract context and result (simplified — ideally use JSON parser)
        String body = response.body();
        if (body.contains("\"content\":")) {
            String AIresponse = body.split("\"content\":\"")[1].split("\"}")[0].trim();
            System.out.println("Response: " + AIresponse);
            return AIresponse;
        }
        else {
            return null;
        }
    }
}

