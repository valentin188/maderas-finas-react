package cl.maderasfinas.returns.servicio;

import cl.maderasfinas.returns.client.BackendClient;

import cl.maderasfinas.returns.dto.ReturnRequestDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ReturnsService {

    private final BackendClient backendClient;

    public ReturnsService(
        BackendClient backendClient
    ) {

        this.backendClient = backendClient;

    }

    // CONSULTAR DEVOLUCIONES

    public List<ReturnResponseDto> obtenerDevoluciones(

        String pedidoId,
        String token

    ) {

        validarToken(token);

        if (pedidoId != null) {

            validarIdentificador(
                pedidoId,
                "PED-"
            );

        }

        return backendClient.obtenerDevoluciones(
            pedidoId,
            token
        );

    }

    // CONSULTAR DEVOLUCION POR ID

    public ReturnResponseDto obtenerDevolucion(

        String id,
        String token

    ) {

        validarToken(token);

        validarIdentificador(
            id,
            "DEV-"
        );

        return backendClient.obtenerDevolucion(
            id,
            token
        );

    }

    // REGISTRAR DEVOLUCION

    public ReturnResponseDto registrarDevolucion(

        ReturnRequestDto solicitud,
        String claveIdempotencia,
        String token

    ) {

        validarToken(token);

        validarClaveIdempotencia(
            claveIdempotencia
        );

        ReturnRequestDto solicitudValidada =
            normalizarSolicitud(solicitud);

        return backendClient.registrarDevolucion(

            solicitudValidada,
            claveIdempotencia,
            token

        );

    }

    // VALIDAR Y NORMALIZAR SOLICITUD

    private ReturnRequestDto normalizarSolicitud(
        ReturnRequestDto solicitud
    ) {

        if (solicitud == null) {

            throw solicitudInvalida(
                "La solicitud es obligatoria"
            );

        }

        validarIdentificador(
            solicitud.pedidoId(),
            "PED-"
        );

        if (solicitud.motivo() == null) {

            throw solicitudInvalida(
                "El motivo es obligatorio"
            );

        }

        String motivo =
            solicitud.motivo().trim();

        if (
            motivo.length() < 5 ||
            motivo.length() > 500
        ) {

            throw solicitudInvalida(
                "El motivo debe contener entre 5 y 500 caracteres"
            );

        }

        if (
            solicitud.articulos() == null ||
            solicitud.articulos().isEmpty() ||
            solicitud.articulos().size() > 100
        ) {

            throw solicitudInvalida(
                "La devolucion debe contener entre 1 y 100 productos"
            );

        }

        Set<String> codigos =
            new HashSet<>();

        List<ReturnRequestDto.ReturnItemDto> articulos =
            new ArrayList<>();

        for (
            ReturnRequestDto.ReturnItemDto articulo
            : solicitud.articulos()
        ) {

            if (
                articulo == null ||
                articulo.codigo() == null ||
                articulo.codigo().isBlank() ||
                articulo.codigo().length() > 20 ||
                articulo.cantidad() == null ||
                articulo.cantidad() < 1 ||
                articulo.reponerStock() == null
            ) {

                throw solicitudInvalida(
                    "Producto o cantidad invalida"
                );

            }

            String codigo = articulo.codigo()

                .trim()

                .toUpperCase(Locale.ROOT);

            if (codigo.length() > 20) {

                throw solicitudInvalida(
                    "Codigo de producto invalido"
                );

            }

            if (!codigos.add(codigo)) {

                throw solicitudInvalida(
                    "Producto duplicado: " + codigo
                );

            }

            articulos.add(

                new ReturnRequestDto.ReturnItemDto(

                    codigo,

                    articulo.cantidad(),

                    articulo.reponerStock()

                )

            );

        }

        return new ReturnRequestDto(

            solicitud.pedidoId(),

            motivo,

            List.copyOf(articulos)

        );

    }

    // VALIDAR IDENTIFICADOR

    private void validarIdentificador(

        String valor,
        String prefijo

    ) {

        if (
            valor == null ||
            !valor.matches(
                prefijo + "[1-9][0-9]*"
            )
        ) {

            throw solicitudInvalida(
                "Identificador invalido"
            );

        }

        try {

            Long.parseLong(
                valor.substring(
                    prefijo.length()
                )
            );

        } catch (NumberFormatException error) {

            throw solicitudInvalida(
                "Identificador fuera de rango"
            );

        }

    }

    // VALIDAR CLAVE DE IDEMPOTENCIA

    private void validarClaveIdempotencia(
        String clave
    ) {

        if (
            clave == null ||
            !clave.matches(
                "[A-Za-z0-9._:-]{1,64}"
            )
        ) {

            throw solicitudInvalida(
                "Clave de idempotencia invalida"
            );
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
  
    private ResponseStatusException solicitudInvalida(
        String mensaje
    ) {

        return new ResponseStatusException(

            HttpStatus.BAD_REQUEST,

            mensaje
        );
    }
}
