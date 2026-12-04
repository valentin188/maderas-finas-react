
package cl.maderasfinas.reports.controlador;

import cl.maderasfinas.reports.dto.SalesReportDto;
import cl.maderasfinas.reports.dto.SalesReportDto.*;
import cl.maderasfinas.reports.servicio.SalesReportService;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.http.HttpStatus;

import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
    properties = {
        "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
    }
)
class SalesReportControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SecretKey jwtKey;

    @MockitoBean
    private SalesReportService service;

    private MockMvc mockMvc;

    private String tokenAdmin;
    private String tokenVendedor;
    private String tokenCliente;

    private SalesReportDto reporte;

    private static final String URL =
        "/api/v1/reports/sales";

    private static final LocalDate DESDE =
        LocalDate.of(2026, 12, 1);

    private static final LocalDate HASTA =
        LocalDate.of(2026, 12, 5);

    @BeforeEach
    void prepararPruebas() {

        mockMvc = MockMvcBuilders
            .webAppContextSetup(context)
            .apply(springSecurity())
            .build();

        tokenAdmin = crearToken("ROLE_ADMIN");

        tokenVendedor = crearToken("ROLE_VENDEDOR");

        tokenCliente = crearToken("ROLE_CLIENTE");

        reporte = new SalesReportDto(

            DESDE,
            HASTA,
            Instant.now(),
            "CLP",

            4,
            1,
            0,
            1,
            1,
            1,

            6,

            BigDecimal.valueOf(450000),

            BigDecimal.valueOf(200000),

            BigDecimal.valueOf(80000),

            BigDecimal.valueOf(150000),

            List.of(

                new VentaDiaria(

                    DESDE,
                    1,
                    2,
                    BigDecimal.valueOf(200000)

                )

            ),

            List.of(

                new ProductoVendido(

                    "PR001",
                    "Mesa de comedor",
                    3,
                    BigDecimal.valueOf(300000)

                )

            ),

            List.of(

                new EstadoPedido(

                    "Entregado",
                    1,
                    BigDecimal.valueOf(200000)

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

                .subject("pruebas@gmail.com")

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

    private void simularReporte() {

        when(

            service.generarReporte(

                isNull(),

                isNull(),

                eq(tokenAdmin)

            )

        ).thenReturn(reporte);

    }

    // PRUEBA 1: Reporte completo

    @Test
    void administradorPuedeConsultarReporte()
        throws Exception {

        simularReporte();

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$.totalPedidos")
                .value(4)
        )

        .andExpect(
            jsonPath("$.montoTotalPedidos")
                .value(450000)
        )

        .andExpect(
            jsonPath("$.moneda")
                .value("CLP")
        );

    }

    // PRUEBA 2: Ventas diarias

    @Test
    void administradorPuedeConsultarVentasDiarias()
        throws Exception {

        simularReporte();

        mockMvc.perform(

            get(URL + "/daily")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$[0].cantidadPedidos")
                .value(1)
        )

        .andExpect(
            jsonPath("$[0].montoTotal")
                .value(200000)
        );

    }

    // PRUEBA 3: Ranking de productos

    @Test
    void administradorPuedeConsultarProductos()
        throws Exception {

        simularReporte();

        mockMvc.perform(

            get(URL + "/products")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$[0].codigo")
                .value("PR001")
        )

        .andExpect(
            jsonPath("$[0].cantidadVendida")
                .value(3)
        );

    }

    // PRUEBA 4: Pedidos por estado

    @Test
    void administradorPuedeConsultarEstados()
        throws Exception {

        simularReporte();

        mockMvc.perform(

            get(URL + "/status")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        )

        .andExpect(status().isOk())

        .andExpect(
            jsonPath("$[0].estado")
                .value("Entregado")
        );

    }

    // PRUEBA 5: Filtros por fecha

    @Test
    void debeAceptarFiltrosPorFecha()
        throws Exception {

        when(

            service.generarReporte(

                DESDE,
                HASTA,
                tokenAdmin

            )

        ).thenReturn(reporte);

        mockMvc.perform(

            get(URL)

                .param("desde", "2026-12-01")

                .param("hasta", "2026-12-05")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isOk());

        verify(service).generarReporte(

            DESDE,
            HASTA,
            tokenAdmin

        );

    }

    // PRUEBA 6: Acceso sin autenticacion

    @Test
    void debeRechazarUsuariosSinSesion()
        throws Exception {

        mockMvc.perform(

            get(URL)

        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);

    }

    // PRUEBA 7: Bloquear vendedores

    @Test
    void debeRechazarVendedores()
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

    // PRUEBA 8: Bloquear clientes

    @Test
    void debeRechazarClientes()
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

    // PRUEBA 9: Autenticacion mediante cookie

    @Test
    void debeAceptarCookieDeAdministrador()
        throws Exception {

        simularReporte();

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

    // PRUEBA 10: Token invalido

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

    // PRUEBA 11: Token expirado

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

    // PRUEBA 12: Emisor incorrecto

    @Test
    void debeRechazarEmisorIncorrecto()
        throws Exception {

        String token = generarToken(

            "ROLE_ADMIN",

            "emisor-no-autorizado",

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

    // PRUEBA 13: Firma incorrecta

    @Test
    void debeRechazarFirmaIncorrecta()
        throws Exception {

        byte[] bytes = new byte[32];

        java.util.Arrays.fill(
            bytes,
            (byte) 99
        );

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

    // PRUEBA 14: Formato de fecha incorrecto

    @Test
    void debeRechazarFechaInvalida()
        throws Exception {

        mockMvc.perform(

            get(URL)

                .param("desde", "fecha-invalida")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isBadRequest());

        verifyNoInteractions(service);

    }

    // PRUEBA 15: Rango incorrecto

    @Test
    void debeRechazarRangoIncorrecto()
        throws Exception {

        when(

            service.generarReporte(

                HASTA,
                DESDE,
                tokenAdmin

            )

        ).thenThrow(

            new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Rango de fechas invalido"

            )

        );

        mockMvc.perform(

            get(URL)

                .param("desde", "2026-12-05")

                .param("hasta", "2026-12-01")

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isBadRequest());

    }

    // PRUEBA 16: Bloquear modificaciones

    @Test
    void debeBloquearSolicitudesPost()
        throws Exception {

        mockMvc.perform(

            post(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

                .with(

                    org.springframework.security.test.web.servlet
                        .request.SecurityMockMvcRequestPostProcessors
                        .csrf()

                )

        ).andExpect(status().isForbidden());

        verifyNoInteractions(service);

    }

    // PRUEBA 17: Backend no disponible

    @Test
    void debeInformarBackendNoDisponible()
        throws Exception {

        when(

            service.generarReporte(

                isNull(),
                isNull(),
                eq(tokenAdmin)

            )

        ).thenThrow(

            new ResponseStatusException(

                HttpStatus.SERVICE_UNAVAILABLE

            )

        );

        mockMvc.perform(

            get(URL)

                .header(
                    "Authorization",
                    "Bearer " + tokenAdmin
                )

        ).andExpect(status().isServiceUnavailable());

    }

}
