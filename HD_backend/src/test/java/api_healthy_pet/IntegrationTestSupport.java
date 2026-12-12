package api_healthy_pet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTestSupport {

    @LocalServerPort
    protected int port;

    @Autowired
    protected JsonMapper jsonMapper;

    protected final HttpClient httpClient = HttpClient.newHttpClient();

    protected HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        String payload = body == null ? "" : (body instanceof String s ? s : jsonMapper.writeValueAsString(body));
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json");

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null || "POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
            builder.header("Content-Type", "application/json");
        }

        HttpRequest.BodyPublisher bodyPublisher = body == null
                ? ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.noBody())
                : HttpRequest.BodyPublishers.ofString(payload);

        builder.method(method, bodyPublisher);
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected JsonNode parseJson(HttpResponse<String> response) throws Exception {
        assertThat(response.body()).isNotBlank();
        return jsonMapper.readTree(response.body());
    }

    protected JsonNode login(String correo, String contrasenia) throws Exception {
        HttpResponse<String> res = request("POST", "/api/v1/auth/login", null, Map.of(
                "correo", correo,
                "contrasenia", contrasenia
        ));
        assertThat(res.statusCode()).isEqualTo(200);
        return parseJson(res);
    }

    protected String loginToken(String correo, String contrasenia) throws Exception {
        return login(correo, contrasenia).get("accessToken").asString();
    }
}
