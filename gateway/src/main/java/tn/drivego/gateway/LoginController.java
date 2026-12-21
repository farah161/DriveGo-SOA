package tn.drivego.gateway;
import java.time.Instant;import java.util.Map;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import org.springframework.security.oauth2.jwt.*;import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
@RestController public class LoginController {
 private final JwtEncoder encoder; private final String username,password;
 public LoginController(JwtEncoder encoder,@Value("${drivego.username}") String username,@Value("${drivego.password}") String password){this.encoder=encoder;this.username=username;this.password=password;}
 record Credentials(String username,String password){}
 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Credentials c){if(!same(username,c.username())||!same(password,c.password()))return ResponseEntity.status(401).body(Map.of("message","Identifiants incorrects"));Instant now=Instant.now();var claims=JwtClaimsSet.builder().issuer("drivego").subject(username).issuedAt(now).expiresAt(now.plusSeconds(3600)).claim("scope","reservation").build();var jwt=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims));return ResponseEntity.ok(Map.of("access_token",jwt.getTokenValue(),"token_type","Bearer","expires_in",3600));}
 private boolean same(String a,String b){return b!=null&&MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8));}
}