package cl.maderasfinas.returns.controlador;

import cl.maderasfinas.returns.dto.ReturnRequestDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto;
import cl.maderasfinas.returns.dto.ReturnResponseDto.ReturnItemResponseDto;
import cl.maderasfinas.returns.servicio.ReturnsService;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Arrays;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
    properties = {
        "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
    }
)
class ReturnsControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SecretKey jwtKey;

    @MockitoBean
    private ReturnsService service;

    private MockMvc mockMvc;

    private String tokenAdmin;
    private String tokenVendedor;
    private String tokenCliente;

    private ReturnResponseDto respuesta;

    private static final String URL =
        "/api/v1/returns";

    private static final String CLAVE =
        "devolucion-ped-1-001";

    private static final String JSON_VALIDO = """
        {
            "pedidoId": "PED-1",
            "motivo": "Producto defectuoso",
            "articulos": [
                {
                    "codigo": "PR001",
                    "cantidad": 1,
                    "reponerStock": true
                }
            ]
        }
        """;

    @BeforeEach
    void prepararPruebas() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(context)
            .apply(springSecurity())
            .build();

        tokenAdmin = crearToken("ROLE_ADMIN");

        tokenVendedor = crearToken("ROLE_VENDEDOR");

        tokenCliente = crearToken("ROLE_CLIENTE");

        respuesta = new ReturnResponseDto(

            "DEV-1",
            "PED-1",
            "Cliente de prueba",
            "Producto defectuoso",
            "Procesada",
            "Parcial",
            1L,
            1L,
            BigDecimal.valueOf(250000),
            "CLP",
            "admin@integration.test",
            Instant.parse("2026-12-04T12:00:00Z"),

            List.of(

                new ReturnItemResponseDto(
                    "PR001",
                    "Mesa de comedor",
                    2,
                    1,
                    BigDecimal.valueOf(250000),
                    BigDecimal.valueOf(250000),
                    true
                )
            )
        );
    }

    private String crearToken(String rol) {

        return generarToken(
            rol,
            "maderas-finas",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            jwtKey
        );
    }

    private String generarToken(

        String rol,
        String emisor,
        Instant emitido,
        Instant expiracion,
        SecretKey clave

    ) {

        NimbusJwtEncoder encoder =
            new NimbusJwtEncoder(
                new ImmutableSecret<>(clave)
            );

        JwtClaimsSet claims =
            JwtClaimsSet.builder()

                .issuer(emisor)

                .subject("admin@integration.test")

                .issuedAt(emitido)

                .expiresAt(expiracion)

                .claim("roles", List.of(rol))

                .build();

        return encoder.encode(

            JwtEncoderParameters.from(

                JwsHeader.with(
                    MacAlgorithm.HS256
                ).build(),

                claims

            )

        ).getTokenValue();
    }

    private void simularConsulta() {

        when(
            service.obtenerDevoluciones(
                null,
                tokenAdmin
            )
        ).thenReturn(List.of(respuesta));
    }

    private void simularRegistro() {

        when(
            service.registrarDevolucion(
                any(ReturnRequestDto.class),
                eq(CLAVE),
                eq(tokenAdmin)
            )
        ).thenReturn(respuesta);
    }

    // PRUEBA 01

    @Test
    void administradorPuedeConsultarDevoluciones()
        throws Exception {

        simularConsulta();

        mockMvc.perform(

            get(URL)
                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$[0].id").value("DEV-1")
        )

        .andExpect(
            jsonPath("$[0].montoDevolucion")
                .value(250000)
        );
    }

    // PRUEBA 02

    @Test
    void administradorPuedeFiltrarPorPedido()
        throws Exception {

        when(
            service.obtenerDevoluciones(
                "PED-1",
                tokenAdmin
            )
        ).thenReturn(List.of(respuesta));

        mockMvc.perform(

            get(URL)
                .param("pedidoId", "PED-1")
                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$[0].pedidoId").value("PED-1")
        );

        verify(service).obtenerDevoluciones(
            "PED-1",
            tokenAdmin
        );
    }

    // PRUEBA 03

    @Test
    void administradorPuedeConsultarPorId()
        throws Exception {

        when(
            service.obtenerDevolucion(
                "DEV-1",
                tokenAdmin
            )
        ).thenReturn(respuesta);

        mockMvc.perform(

            get(URL + "/DEV-1")
                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$.id").value("DEV-1")
        )

        .andExpect(
            jsonPath("$.tipoDevolucion").value("Parcial")
        );
    }

    // PRUEBA 04

    @Test
    void administradorPuedeRegistrarDevolucion()
        throws Exception {

        simularRegistro();

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        )

        .andExpect(status().isCreated())

        .andExpect(
            jsonPath("$.id").value("DEV-1")
        )

        .andExpect(
            jsonPath("$.unidadesRepuestas").value(1)
        )

        .andExpect(
            jsonPath("$.montoDevolucion").value(250000)
        )

        .andExpect(
            jsonPath("$.moneda").value("CLP")
        );

        verify(service).registrarDevolucion(
            any(ReturnRequestDto.class),
            eq(CLAVE),
            eq(tokenAdmin)
        );
    }

    // PRUEBA 05

    @Test
    void debeAceptarCookieEnConsulta()
        throws Exception {

        simularConsulta();

        mockMvc.perform(

            get(URL)

                .cookie(
                    new Cookie(
                        "ACCESS_TOKEN",
                        tokenAdmin
                    )
                )

        ).andExpect(status().isOk());
    }

    // PRUEBA 06

    @Test
    void debeAceptarCookieConClaveIdempotencia()
        throws Exception {

        simularRegistro();

        mockMvc.perform(

            post(URL)

                .cookie(
                    new Cookie(
                        "ACCESS_TOKEN",
                        tokenAdmin
                    )
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isCreated());
    }

    // PRUEBA 07

    @Test
    void debeRechazarConsultaSinAutenticacion()
        throws Exception {

        mockMvc.perform(
            get(URL)
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 08

    @Test
    void debeRechazarRegistroSinAutenticacion()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 09

    @Test
    void vendedorNoPuedeConsultar()
        throws Exception {

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenVendedor
                )

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // PRUEBA 10

    @Test
    void vendedorNoPuedeRegistrar()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenVendedor
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // PRUEBA 11

    @Test
    void clienteNoPuedeConsultar()
        throws Exception {

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenCliente
                )

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // PRUEBA 12

    @Test
    void clienteNoPuedeRegistrar()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenCliente
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // PRUEBA 13

    @Test
    void debeRechazarTokenInvalido()
        throws Exception {

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer token-invalido"
                )

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 14

    @Test
    void debeRechazarTokenExpirado()
        throws Exception {

        String expirado = generarToken(

            "ROLE_ADMIN",
            "maderas-finas",
            Instant.now().minusSeconds(7200),
            Instant.now().minusSeconds(600),
            jwtKey

        );

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + expirado
                )

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 15

    @Test
    void debeRechazarEmisorIncorrecto()
        throws Exception {

        String token = generarToken(

            "ROLE_ADMIN",
            "emisor-invalido",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            jwtKey

        );

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + token
                )

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 16

    @Test
    void debeRechazarFirmaIncorrecta()
        throws Exception {

        byte[] bytes = new byte[32];

        Arrays.fill(bytes, (byte) 99);

        SecretKey otraClave =
            new SecretKeySpec(
                bytes,
                "HmacSHA256"
            );

        String token = generarToken(

            "ROLE_ADMIN",
            "maderas-finas",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            otraClave

        );

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + token
                )

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // PRUEBA 17

    @Test
    void debeRechazarCantidadInvalida()
        throws Exception {

        String jsonInvalido =
            JSON_VALIDO.replace(
                "\"cantidad\": 1",
                "\"cantidad\": 0"
            );

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(jsonInvalido)

        ).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // PRUEBA 18

    @Test
    void debeRechazarSolicitudCookieSinProteccion()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .cookie(
                    new Cookie(
                        "ACCESS_TOKEN",
                        tokenAdmin
                    )
                )

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // PRUEBA 19

    @Test
    void debeExigirClaveIdempotencia()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .with(csrf())

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // PRUEBA 20

    @Test
    void debeInformarConflictoDeDevolucion()
        throws Exception {

        when(
            service.registrarDevolucion(
                any(ReturnRequestDto.class),
                eq(CLAVE),
                eq(tokenAdmin)
            )
        ).thenThrow(

            new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cantidad superior a la disponible"
            )

        );

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

                .header("Idempotency-Key", CLAVE)

                .contentType(MediaType.APPLICATION_JSON)

                .content(JSON_VALIDO)

        ).andExpect(status().isConflict());
    }

    // PRUEBA 21

    @Test
    void debeInformarDevolucionNoEncontrada()
        throws Exception {

        when(
            service.obtenerDevolucion(
                "DEV-999",
                tokenAdmin
            )
        ).thenThrow(

            new ResponseStatusException(
                HttpStatus.NOT_FOUND
            )

        );

        mockMvc.perform(

            get(URL + "/DEV-999")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isNotFound());
    }
  
    @Test
    void debeBloquearEliminacionDeDevoluciones()
        throws Exception {

        mockMvc.perform(

            delete(URL + "/DEV-1")

                .with(csrf())

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
