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
            jsonPath("$.tipoDevolucion")
                .value("Parcial")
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

    // PRUEBA 18 CORREGIDA

    @Test
    void debeRechazarSolicitudCookieSinClave()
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
        ).andExpect(status().isBadRequest());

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

    // PRUEBA 22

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

El vie, 4 de dic de 2026, 23:01, Savka Nayareth Henríquez Vásquez <sav.henriquez@duocuc.cl> escribió:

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

    ).andExpect(status().isBadRequest());

    verifyNoInteractions(service);
}


El vie, 4 de dic de 2026, 22:55, Savka Nayareth Henríquez Vásquez <sav.henriquez@duocuc.cl> escribió:

spring:

  application:
    name: maderas-finas-gateway

  cloud:

    gateway:

      server:

        webflux:

          routes:

            # MICROSERVICIO DE REPORTES

            - id: maderas-finas-reports

              order: -10

              uri: ${REPORTS_URI:http://127.0.0.1:8082}

              predicates:

                - Path=/maderas-finas-api/api/v1/reports/**

              filters:

                - StripPrefix=1

            # DOCUMENTACION DE REPORTES

            - id: maderas-finas-reports-docs

              order: -10

              uri: ${REPORTS_URI:http://127.0.0.1:8082}

              predicates:

                - Path=/maderas-finas-api/docs/reports

              filters:

                - SetPath=/v3/api-docs

            # MICROSERVICIO DE DEVOLUCIONES

            - id: maderas-finas-returns

              order: -10

              uri: ${RETURNS_URI:http://127.0.0.1:8083}

              predicates:

                - Path=/maderas-finas-api/api/v1/returns,/maderas-finas-api/api/v1/returns/**

              filters:

                - StripPrefix=1

            # DOCUMENTACION DE DEVOLUCIONES

            - id: maderas-finas-returns-docs

              order: -10

              uri: ${RETURNS_URI:http://127.0.0.1:8083}

              predicates:

                - Path=/maderas-finas-api/docs/returns

              filters:

                - SetPath=/v3/api-docs

            # BACKEND PRINCIPAL
            # SOLO RUTAS PUBLICAS AUTORIZADAS

            - id: maderas-finas-api

              uri: ${BACKEND_URI:http://127.0.0.1:8081}

              predicates:

                - Path=/maderas-finas-api/api/v1/auth/**,/maderas-finas-api/api/v1/users/**,/maderas-finas-api/api/v1/products/**,/maderas-finas-api/api/v1/orders/**,/maderas-finas-api/v3/api-docs/**,/maderas-finas-api/swagger-ui.html,/maderas-finas-api/swagger-ui/**

              filters:

                - StripPrefix=1

            # SWAGGER DEL BACKEND PRINCIPAL

            - id: maderas-finas-swagger

              uri: ${BACKEND_URI:http://127.0.0.1:8081}

              predicates:

                - Path=/swagger-ui.html,/swagger-ui/**,/v3/api-docs/**

server:

  port: ${GATEWAY_PORT:8080}

management:

  endpoints:

    web:

      exposure:

        include: health,info

El vie, 4 de dic de 2026, 22:51, Savka Nayareth Henríquez Vásquez <sav.henriquez@duocuc.cl> escribió:

name: Maderas Finas - Returns Service CI

on:
  push:
    branches:
      - main
    paths:
      - 'microservices/returns-service/**'
      - '.github/workflows/returns-ci.yml'

  pull_request:
    branches:
      - main

  workflow_dispatch:

permissions:
  contents: read

jobs:

  returns-testing:

    name: Testing y compilacion Returns Service

    runs-on: ubuntu-latest

    timeout-minutes: 20

    defaults:
      run:
        working-directory: microservices/returns-service

    steps:

      # PASO 1: DESCARGAR REPOSITORIO

      - name: Descargar codigo fuente
        uses: actions/checkout@v6

      # PASO 2: CONFIGURAR JAVA

      - name: Configurar Java 21
        uses: actions/setup-java@v6
        with:
          distribution: 'temurin'
          java-version: '21'
          cache: 'maven'
          cache-dependency-path: microservices/returns-service/pom.xml

      # PASO 3: VERIFICAR ENTORNO

      - name: Verificar versiones
        run: |
          java -version
          mvn --version

      # PASO 4: EJECUTAR PRUEBAS

      - name: Ejecutar JUnit y Mockito
        run: |
          mvn -B -ntp clean \
            org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent \
            verify -DfailIfNoTests=true

      # PASO 5: GENERAR COBERTURA

      - name: Generar informe JaCoCo
        if: always() && hashFiles('microservices/returns-service/target/jacoco.exec') != ''
        run: |
          mvn -B -ntp \
            org.jacoco:jacoco-maven-plugin:0.8.14:report

      # PASO 6: PUBLICAR RESULTADOS

      - name: Publicar resultados de pruebas
        if: always()
        uses: actions/upload-artifact@v7
        with:
          name: pruebas-returns-service
          path: microservices/returns-service/target/surefire-reports/
          retention-days: 30
          if-no-files-found: warn

      # PASO 7: PUBLICAR COBERTURA

      - name: Publicar cobertura JaCoCo
        if: always()
        uses: actions/upload-artifact@v7
        with:
          name: cobertura-returns-service
          path: microservices/returns-service/target/site/jacoco/
          retention-days: 30
          if-no-files-found: warn

      # PASO 8: PUBLICAR MICROSERVICIO

      - name: Publicar microservicio JAR
        if: success()
        uses: actions/upload-artifact@v7
        with:
          name: returns-service-jar
          path: microservices/returns-service/target/*.jar
          retention-days: 30
          if-no-files-found: error

El vie, 4 de dic de 2026, 22:48, Savka Nayareth Henríquez Vásquez <sav.henriquez@duocuc.cl> escribió:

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

    // PRUEBA 22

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

El vie, 4 de dic de 2026, 22:41, Savka Nayareth Henríquez Vásquez <sav.henriquez@duocuc.cl> escribió:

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

    // METODO AUXILIAR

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
