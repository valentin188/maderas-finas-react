package cl.maderasfinas.backend.configuracion;
import com.nimbusds.jose.jwk.source.ImmutableSecret;import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Value;import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;import org.springframework.security.config.Customizer;import org.springframework.security.config.annotation.web.builders.HttpSecurity;import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;import org.springframework.security.core.authority.SimpleGrantedAuthority;import org.springframework.security.oauth2.jwt.*;import org.springframework.security.oauth2.jose.jws.MacAlgorithm;import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;import javax.crypto.SecretKey;import javax.crypto.spec.SecretKeySpec;import java.util.*;
@Configuration public class SecurityConfig {
 @Bean SecretKey jwtKey(@Value("${app.jwt.secret-base64}") String s){byte[] b=Base64.getDecoder().decode(s);if(b.length<32)throw new IllegalStateException("JWT secret must be at least 32 bytes");return new SecretKeySpec(b,"HmacSHA256");}
 @Bean JwtEncoder jwtEncoder(SecretKey k){return new NimbusJwtEncoder(new ImmutableSecret<>(k));}
 @Bean JwtDecoder jwtDecoder(SecretKey k){return NimbusJwtDecoder.withSecretKey(k).macAlgorithm(MacAlgorithm.HS256).build();}
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean BearerTokenResolver cookieTokenResolver(){return r->{String h=r.getHeader("Authorization");if(h!=null&&h.startsWith("Bearer "))return h.substring(7);Cookie[] cs=r.getCookies();if(cs!=null)for(Cookie c:cs)if("ACCESS_TOKEN".equals(c.getName()))return c.getValue();return null;};}
 @Bean JwtAuthenticationConverter jwtAuthenticationConverter(){JwtAuthenticationConverter c=new JwtAuthenticationConverter();c.setJwtGrantedAuthoritiesConverter(j->{Object r=j.getClaims().get("roles");if(r instanceof Collection<?> v)return v.stream().<GrantedAuthority>map(x->new SimpleGrantedAuthority(x.toString())).toList();return List.of();});return c;}
 @Bean SecurityFilterChain filterChain(HttpSecurity h,BearerTokenResolver resolver,JwtAuthenticationConverter converter)throws Exception{
  h.csrf(AbstractHttpConfigurer::disable).cors(Customizer.withDefaults()).sessionManagement(s->s.sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a->a
   .requestMatchers("/api/v1/auth/login","/api/v1/auth/register","/api/v1/auth/me","/api/v1/auth/logout","/api/v1/auth/refresh","/v3/api-docs/**","/swagger-ui/**","/swagger-ui.html","/actuator/health").permitAll()
   .requestMatchers(HttpMethod.GET,"/api/v1/products/**").permitAll().requestMatchers("/api/v1/auth/**").authenticated().requestMatchers("/api/v1/users/**").hasRole("ADMIN")
   .requestMatchers(HttpMethod.POST,"/api/v1/products/**").hasRole("ADMIN").requestMatchers(HttpMethod.PUT,"/api/v1/products/**").hasRole("ADMIN").requestMatchers(HttpMethod.DELETE,"/api/v1/products/**").hasRole("ADMIN")
   .requestMatchers(HttpMethod.GET,"/api/v1/orders/**").hasAnyRole("ADMIN","VENDEDOR")
   .requestMatchers(HttpMethod.POST,"/api/v1/orders/**").hasAnyRole("ADMIN","VENDEDOR","CLIENTE")
   .requestMatchers(HttpMethod.PATCH,"/api/v1/orders/**").hasAnyRole("ADMIN","VENDEDOR")
   .anyRequest().authenticated()).oauth2ResourceServer(o->o.bearerTokenResolver(resolver).jwt(j->j.jwtAuthenticationConverter(converter)));return h.build();
 }
 @Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origin}") String origin){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(List.of(origin));c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Content-Type","Authorization","X-Requested-With"));c.setAllowCredentials(true);UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;}
}

