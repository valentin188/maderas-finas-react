package cl.maderasfinas.returns.client;

import cl.maderasfinas.returns.dto.ReturnRequestDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto;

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

    private static final String RUTA =
        "/api/v1/internal/returns";

    private final RestClient restClient;

    public BackendClient(

        @Value("${app.backend.url}")
        String backendUrl

    ) {

        HttpClient httpClient =
            HttpClient.newBuilder()

                .connectTimeout(
                    Duration.ofSeconds(5)
                )

                .build();

        JdkClientHttpRequestFactory factory =
            new JdkClientHttpRequestFactory(
                httpClient
            );

        factory.setReadTimeout(
            Duration.ofSeconds(15)
        );

        this.restClient = RestClient.builder()

            .baseUrl(backendUrl)

            .requestFactory(factory)

            .build();

    }

    // CONSULTAR DEVOLUCIONES

    public List<ReturnResponseDto> obtenerDevoluciones(

        String pedidoId,

        String token

    ) {

        validarToken(token);

        try {

            List<ReturnResponseDto> resultado =
                restClient.get()

                    .uri(builder -> {

                        builder.path(RUTA);

                        if (
                            pedidoId != null &&
                            !pedidoId.isBlank()
                        ) {

                            builder.queryParam(
                                "pedidoId",
                                pedidoId
                            );

                        }

                        return builder.build();

                    })

                    .headers(headers ->

                        headers.setBearerAuth(token)

                    )

                    .accept(MediaType.APPLICATION_JSON)

                    .retrieve()

                    .body(

                        new ParameterizedTypeReference<
                            List<ReturnResponseDto>
                        >() {}

                    );

            return validarRespuesta(resultado);

        } catch (RestClientResponseException error) {

            throw convertirError(error);

        } catch (ResourceAccessException error) {

            throw backendNoDisponible();

        } catch (RestClientException error) {

            throw respuestaInvalida();

        }

    }

    // CONSULTAR DEVOLUCION POR ID

    public ReturnResponseDto obtenerDevolucion(

        String id,

        String token

    ) {

        validarToken(token);

        if (
            id == null ||
            !id.matches("DEV-[1-9][0-9]*")
        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Identificador de devolucion invalido"

            );

        }

        try {

            ReturnResponseDto resultado =
                restClient.get()

                    .uri(RUTA + "/{id}", id)

                    .headers(headers ->

                        headers.setBearerAuth(token)

                    )

                    .accept(MediaType.APPLICATION_JSON)

                    .retrieve()

                    .body(ReturnResponseDto.class);

            return validarRespuesta(resultado);

        } catch (RestClientResponseException error) {

            throw convertirError(error);

        } catch (ResourceAccessException error) {

            throw backendNoDisponible();

        } catch (RestClientException error) {

            throw respuestaInvalida();

        }

    }

    // REGISTRAR DEVOLUCION

    public ReturnResponseDto registrarDevolucion(

        ReturnRequestDto solicitud,

        String claveIdempotencia,

        String token

    ) {

        validarToken(token);

        if (
            claveIdempotencia == null ||
            !claveIdempotencia.matches(
                "[A-Za-z0-9._:-]{1,64}"
            )
        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Clave de idempotencia invalida"

            );

        }

        if (solicitud == null) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "La solicitud es obligatoria"

            );

        }

        try {

            ReturnResponseDto resultado =
                restClient.post()

                    .uri(RUTA)

                    .headers(headers -> {

                        headers.setBearerAuth(token);

                        headers.set(

                            "Idempotency-Key",

                            claveIdempotencia

                        );

                    })

                    .contentType(
                        MediaType.APPLICATION_JSON
                    )

                    .accept(
                        MediaType.APPLICATION_JSON
                    )

                    .body(solicitud)

                    .retrieve()

                    .body(ReturnResponseDto.class);

            return validarRespuesta(resultado);

        } catch (RestClientResponseException error) {

            throw convertirError(error);

        } catch (ResourceAccessException error) {

            throw new ResponseStatusException(

                HttpStatus.SERVICE_UNAVAILABLE,

                "No se pudo confirmar la devolucion. " +
                "Reintente utilizando la misma clave de idempotencia"

            );

        } catch (RestClientException error) {

            throw respuestaInvalida();
        }
    }

    private void validarToken(String token) {

        if (
            token == null ||
            token.isBlank()
        ) {

            throw new ResponseStatusException(

                HttpStatus.UNAUTHORIZED,

                "Token de autenticacion requerido"
            );
        }
    }

    private <T> T validarRespuesta(T respuesta) {

        if (respuesta == null) {

            throw respuestaInvalida();
        }

        return respuesta;
    }

    private ResponseStatusException convertirError(

        RestClientResponseException error

    ) {

        return switch (
            error.getStatusCode().value()
        ) {

            case 400 -> new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Datos de devolucion invalidos"
            );

            case 401 -> new ResponseStatusException(

                HttpStatus.UNAUTHORIZED,

                "Sesion no autorizada"
            );

            case 403 -> new ResponseStatusException(

                HttpStatus.FORBIDDEN,

                "No tienes permisos para gestionar devoluciones"
            );

            case 404 -> new ResponseStatusException(

                HttpStatus.NOT_FOUND,

                "Pedido o devolucion no encontrados"
            );

            case 409 -> new ResponseStatusException(

                HttpStatus.CONFLICT,

                "La devolucion no puede procesarse por un conflicto de datos"
            );

            case 503 -> backendNoDisponible();

            default -> respuestaInvalida();
        };
    }

    private ResponseStatusException backendNoDisponible() {

        return new ResponseStatusException(

            HttpStatus.SERVICE_UNAVAILABLE,

            "El backend no se encuentra disponible"
        );
    }

    private ResponseStatusException respuestaInvalida() {

        return new ResponseStatusException(

            HttpStatus.BAD_GATEWAY,

            "No fue posible obtener una respuesta valida del backend"
        );
    }
}
