package cl.colliclothes.boleta_microservicio.client;

import cl.colliclothes.boleta_microservicio.dto.ItemPrecio;
import cl.colliclothes.boleta_microservicio.dto.ItemStock;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.function.Supplier;

@Component
public class ProductoClient {

    private final RestClient http;
    private final ObjectMapper mapper;

    public ProductoClient(@Value("${producto-service.url}") String url,
                          @Value("${internal.key}") String claveInterna,
                          ObjectMapper mapper) {
        this.http = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("X-Internal-Key", claveInterna)
                .build();
        this.mapper = mapper;
    }

    public List<ItemPrecio> consultar(List<ItemStock> items) {
        return llamar(() -> post("/internal/stock/consultar", items));
    }

    public List<ItemPrecio> descontarStock(List<ItemStock> items) {
        return llamar(() -> post("/internal/stock/descontar", items));
    }

    public void reponerStock(List<ItemStock> items) {
        llamar(() -> {
            http.post().uri("/internal/stock/reponer")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(items)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::traducirError)
                    .toBodilessEntity();
            return null;
        });
    }

    private List<ItemPrecio> post(String ruta, List<ItemStock> items) {
        return http.post().uri(ruta)
                .contentType(MediaType.APPLICATION_JSON)
                .body(items)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .body(new ParameterizedTypeReference<List<ItemPrecio>>() {});
    }

    private <T> T llamar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de productos no está disponible.");
        }
    }

    private void traducirError(HttpRequest request, ClientHttpResponse response) throws IOException {
        String mensaje = "Error en el servicio de productos.";
        try {
            JsonNode json = mapper.readTree(response.getBody());
            if (json.hasNonNull("message")) {
                mensaje = json.get("message").asText();
            }
        } catch (IOException ignorado) {
            
        }
        throw new ResponseStatusException(response.getStatusCode(), mensaje);
    }
}
