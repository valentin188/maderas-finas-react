package cl.maderasfinas.returns.servicio;

import cl.maderasfinas.returns.client.BackendClient;

import cl.maderasfinas.returns.dto.ReturnRequestDto;
import cl.maderasfinas.returns.dto.ReturnRequestDto.ReturnItemDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto.ReturnItemResponseDto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class ReturnsServiceTest {

    @Mock
    private BackendClient backendClient;

    @InjectMocks
    private ReturnsService service;

    private static final String TOKEN =
        "token-administrador-pruebas";

    private static final String CLAVE =
        "devolucion-ped-1-001";

    private ReturnRequestDto solicitud;

    private ReturnResponseDto respuesta;

    @BeforeEach
    void prepararDatos() {

        solicitud = new ReturnRequestDto(
            "PED-1",
            "Producto defectuoso",
            List.of(
                new ReturnItemDto(
                    "PR001",
                    1,
                    true
                )
            )
        );

        respuesta = new ReturnResponseDto(

            "DEV-1",
            "PED-1",
            "Cliente de prueba",
            "Producto defectuoso",
            "Procesada",
            "Parcial",
            1L,
            1L,
            new BigDecimal("250000"),
            "CLP",
            "admin@integration.test",
            Instant.parse("2026-12-04T12:00:00Z"),

            List.of(

                new ReturnItemResponseDto(
                    "PR001",
                    "Mesa de comedor",
                    2,
                    1,
                    new BigDecimal("250000"),
                    new BigDecimal("250000"),
                    true
                )
            )
        );
    }

    // PRUEBA 01

    @Test
    void debeConsultarTodasLasDevoluciones() {

        when(
            backendClient.obtenerDevoluciones(
                null,
                TOKEN
            )
        ).thenReturn(List.of(respuesta));

        var resultado =
            service.obtenerDevoluciones(
                null,
                TOKEN
            );

        assertEquals(1, resultado.size());

        assertEquals(
            "DEV-1",
            resultado.getFirst().id()
        );

        verify(backendClient)
            .obtenerDevoluciones(null, TOKEN);
    }

    // PRUEBA 02

    @Test
    void debeConsultarDevolucionesPorPedido() {

        when(
            backendClient.obtenerDevoluciones(
                "PED-1",
                TOKEN
            )
        ).thenReturn(List.of(respuesta));

        var resultado =
            service.obtenerDevoluciones(
                "PED-1",
                TOKEN
            );

        assertEquals(1, resultado.size());

        assertEquals(
            "PED-1",
            resultado.getFirst().pedidoId()
        );

        verify(backendClient)
            .obtenerDevoluciones("PED-1", TOKEN);
    }

    // PRUEBA 03

    @Test
    void debeRetornarHistorialVacio() {

        when(
            backendClient.obtenerDevoluciones(
                null,
                TOKEN
            )
        ).thenReturn(List.of());

        assertTrue(
            service.obtenerDevoluciones(
                null,
                TOKEN
            ).isEmpty()
        );
    }

    // PRUEBA 04

    @Test
    void debeConsultarDevolucionPorId() {

        when(
            backendClient.obtenerDevolucion(
                "DEV-1",
                TOKEN
            )
        ).thenReturn(respuesta);

        var resultado =
            service.obtenerDevolucion(
                "DEV-1",
                TOKEN
            );

        assertEquals("DEV-1", resultado.id());

        assertEquals(
            "Procesada",
            resultado.estado()
        );

        verify(backendClient)
            .obtenerDevolucion("DEV-1", TOKEN);
    }

    // PRUEBA 05

    @Test
    void debeRegistrarDevolucionValida() {

        when(
            backendClient.registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            )
        ).thenReturn(respuesta);

        var resultado =
            service.registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            );

        assertEquals("DEV-1", resultado.id());

        assertEquals(
            new BigDecimal("250000"),
            resultado.montoDevolucion()
        );

        assertEquals(
            1L,
            resultado.unidadesRepuestas()
        );

        assertEquals("Parcial", resultado.tipoDevolucion());

        verify(backendClient)
            .registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            );
    }

    // PRUEBA 06

    @Test
    void debeNormalizarCodigoYMotivo() {

        ReturnRequestDto entrada =
            new ReturnRequestDto(
                "PED-1",
                " Producto defectuoso ",
                List.of(
                    new ReturnItemDto(
                        " pr001 ",
                        1,
                        true
                    )
                )
            );

        when(
            backendClient.registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            )
        ).thenReturn(respuesta);

        service.registrarDevolucion(
            entrada,
            CLAVE,
            TOKEN
        );

        verify(backendClient)
            .registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            );
    }

    // PRUEBA 07

    @Test
    void debeRechazarConsultaSinToken() {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.obtenerDevoluciones(
                null,
                null
            )

        );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBA 08

    @Test
    void debeRechazarTokenVacio() {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.obtenerDevolucion(
                "DEV-1",
                " "
            )

        );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBA 09

    @Test
    void debeRechazarRegistroSinToken() {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.registrarDevolucion(
                solicitud,
                CLAVE,
                null
            )

        );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBAS 10 A 14

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "1",
        "PED-0",
        "PED--1",
        "PED-999999999999999999999999"
    })
    void debeRechazarPedidoInvalido(
        String pedidoId
    ) {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.obtenerDevoluciones(
                pedidoId,
                TOKEN
            )

        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBA 15

    @Test
    void debeRechazarIdDevolucionInvalido() {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.obtenerDevolucion(
                "PED-1",
                TOKEN
            )

        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBA 16

    @Test
    void debeRechazarSolicitudNula() {

        comprobarSolicitudInvalida(null);
    }

    // PRUEBA 17

    @Test
    void debeRechazarMotivoDemasiadoCorto() {

        comprobarSolicitudInvalida(

            new ReturnRequestDto(
                "PED-1",
                "Mal",
                solicitud.articulos()
            )

        );
    }

    // PRUEBA 18

    @Test
    void debeRechazarSolicitudSinProductos() {

        comprobarSolicitudInvalida(

            new ReturnRequestDto(
                "PED-1",
                "Producto defectuoso",
                List.of()
            )

        );
    }

    // PRUEBA 19

    @Test
    void debeRechazarCantidadCero() {

        comprobarSolicitudInvalida(

            new ReturnRequestDto(
                "PED-1",
                "Producto defectuoso",
                List.of(
                    new ReturnItemDto(
                        "PR001",
                        0,
                        true
                    )
                )
            )

        );
    }

    // PRUEBA 20

    @Test
    void debeRechazarProductosDuplicados() {

        comprobarSolicitudInvalida(

            new ReturnRequestDto(
                "PED-1",
                "Producto defectuoso",
                List.of(
                    new ReturnItemDto(
                        "PR001",
                        1,
                        true
                    ),
                    new ReturnItemDto(
                        "pr001",
                        1,
                        true
                    )
                )
            )

        );
    }

    // PRUEBA 21

    @Test
    void debeRechazarReposicionNoInformada() {

        comprobarSolicitudInvalida(

            new ReturnRequestDto(
                "PED-1",
                "Producto defectuoso",
                List.of(
                    new ReturnItemDto(
                        "PR001",
                        1,
                        null
                    )
                )
            )

        );
    }

    // PRUEBA 22

    @Test
    void debeRechazarClaveIdempotenciaInvalida() {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.registrarDevolucion(
                solicitud,
                "clave con espacios",
                TOKEN
            )

        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }

    // PRUEBA 23

    @Test
    void debePropagarConflictoDelBackend() {

        when(
            backendClient.registrarDevolucion(
                any(ReturnRequestDto.class),
                eq(CLAVE),
                eq(TOKEN)
            )
        ).thenThrow(

            new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cantidad superior a la disponible"
            )
        );

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.registrarDevolucion(
                solicitud,
                CLAVE,
                TOKEN
            )
        );

        assertEquals(
            HttpStatus.CONFLICT,
            error.getStatusCode()
        );
    }

    // PRUEBA 24

    @Test
    void debePropagarBackendNoDisponible() {

        when(
            backendClient.obtenerDevoluciones(
                null,
                TOKEN
            )
        ).thenThrow(

            new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Backend no disponible"
            )
        );

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.obtenerDevoluciones(
                null,
                TOKEN
            )
        );

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            error.getStatusCode()
        );
    }

    private void comprobarSolicitudInvalida(
        ReturnRequestDto entrada
    ) {

        var error = assertThrows(

            ResponseStatusException.class,

            () -> service.registrarDevolucion(
                entrada,
                CLAVE,
                TOKEN
            )

        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            error.getStatusCode()
        );

        verifyNoInteractions(backendClient);
    }
}
