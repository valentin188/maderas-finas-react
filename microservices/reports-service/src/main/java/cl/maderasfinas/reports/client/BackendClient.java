package cl.maderasfinas.reports.client;

import cl.maderasfinas.reports.dto.OrderDto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Component
public class BackendClient {

    private final RestClient restClient;

    public BackendClient(
        @Value("${app.backend.url}")
        String backendUrl
    ) {

        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

        JdkClientHttpRequestFactory factory =
            new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(15));

        this.restClient = RestClient.builder()
            .baseUrl(backendUrl)
            .requestFactory(factory)
            .build();

    }

    public List<OrderDto> obtenerPedidos(
        String token
    ) {

        if (token == null || token.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Token de autenticacion requerido"
            );

        }

        try {

            List<OrderDto> pedidos = restClient.get()
                .uri("/api/v1/orders")
                .headers(headers ->
                    headers.setBearerAuth(token)
                )
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(
                    new ParameterizedTypeReference<
                        List<OrderDto>
                    >() {}
                );

            if (pedidos == null) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta del backend sin contenido"
                );

            }

            return pedidos;

        } catch (RestClientResponseException e) {

            if (e.getStatusCode().value() == 401) {

                throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesion no autorizada"
                );

            }

            if (e.getStatusCode().value() == 403) {

                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar pedidos"
                );

            }

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Error al consultar los pedidos"
            );

        } catch (ResourceAccessException e) {

            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "El backend no se encuentra disponible"
            );

        } catch (RestClientException e) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "No fue posible obtener los pedidos"
            );

        }

    }

}