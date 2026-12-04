package cl.maderasfinas.reports.configuracion;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.Cookie;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

@Configuration
public class SecurityConfig {

    @Bean
    public SecretKey jwtKey(
        @Value("${app.jwt.secret-base64}")
        String secret
    ) {

        byte[] clave = Base64.getDecoder()
            .decode(secret);

        if (clave.length < 32) {

            throw new IllegalStateException(
                "La clave JWT debe tener al menos 32 bytes"
            );

        }

        return new SecretKeySpec(
            clave,
            "HmacSHA256"
        );

    }

    @Bean
    public JwtDecoder jwtDecoder(
        SecretKey jwtKey
    ) {

        NimbusJwtDecoder decoder =
            NimbusJwtDecoder
                .withSecretKey(jwtKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
            JwtValidators.createDefaultWithIssuer(
                "maderas-finas"
            )
        );

        return decoder;

    }

    @Bean
    public BearerTokenResolver tokenResolver() {

        DefaultBearerTokenResolver resolver =
            new DefaultBearerTokenResolver();

        return request -> {

            String token = resolver.resolve(request);

            if (token != null) {

                return token;

            }

            Cookie[] cookies = request.getCookies();

            if (cookies != null) {

                for (Cookie cookie : cookies) {

                    if ("ACCESS_TOKEN".equals(
                        cookie.getName()
                    )) {

                        return cookie.getValue();

                    }

                }
            }

            return null;

        };

    }

    @Bean
    public JwtAuthenticationConverter
        jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter roles =
            new JwtGrantedAuthoritiesConverter();

        roles.setAuthoritiesClaimName("roles");

        roles.setAuthorityPrefix("");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
            roles
        );

        return converter;

    }

    @Bean
    public SecurityFilterChain securityFilterChain(

        HttpSecurity http,

        BearerTokenResolver tokenResolver,

        JwtAuthenticationConverter converter

    ) throws Exception {

        http

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                // Permitir procesamiento interno de errores

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()

                // Documentacion y monitoreo

                .requestMatchers(
                    HttpMethod.GET,
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/actuator/health",
                    "/actuator/info"
                ).permitAll()

                // Reportes exclusivos para administradores

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/reports/**"
                ).hasRole("ADMIN")

                // Bloquear solicitudes no autorizadas

                .anyRequest().denyAll()

            )

            .oauth2ResourceServer(oauth -> oauth

                .bearerTokenResolver(tokenResolver)

                .jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        converter
                    )
                )

            );

        return http.build();

    }

}