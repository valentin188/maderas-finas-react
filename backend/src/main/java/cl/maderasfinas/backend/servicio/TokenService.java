package cl.maderasfinas.backend.servicio;
import cl.maderasfinas.backend.modelo.UserAccount;import org.springframework.beans.factory.annotation.Value;import org.springframework.security.oauth2.jwt.*;import org.springframework.security.oauth2.jose.jws.MacAlgorithm;import org.springframework.stereotype.Service;import java.time.Instant;import java.util.List;
@Service public class TokenService {
 private final JwtEncoder encoder;@Value("${app.jwt.cookie-secure:false}") private boolean secure;
 public TokenService(JwtEncoder e){encoder=e;}
 public String issue(UserAccount u){Instant n=Instant.now();String role="ROLE_"+u.getRole().name();var claims=JwtClaimsSet.builder().issuer("maderas-finas").issuedAt(n).expiresAt(n.plusSeconds(14400)).subject(u.getEmail()).claim("roles",List.of(role)).claim("nombre",u.getNombre()).claim("tipo",switch(u.getRole()){case ADMIN->"Admin";case VENDEDOR->"Vendedor";case CLIENTE->"Cliente";}).build();return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();}
 public String cookie(String t){return "ACCESS_TOKEN="+t+"; Path=/; HttpOnly; SameSite=Strict; Max-Age=14400"+(secure?"; Secure":"");}
 public String clearCookie(){return "ACCESS_TOKEN=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0"+(secure?"; Secure":"");}
}

