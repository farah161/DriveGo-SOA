package tn.drivego.gateway;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.SecretKey;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.http.HttpMethod;
@Configuration @EnableWebFluxSecurity
public class SecurityConfig {
 @Bean SecretKey key(@Value("${drivego.jwt-secret}") String secret) {byte[] b=secret.getBytes(StandardCharsets.UTF_8); if(b.length<32) throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes"); return new SecretKeySpec(b,"HmacSHA256");}
 @Bean JwtEncoder encoder(SecretKey key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
 @Bean ReactiveJwtDecoder decoder(SecretKey key){var d=NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();d.setJwtValidator(JwtValidators.createDefaultWithIssuer("drivego"));return d;}
 @Bean SecurityWebFilterChain security(ServerHttpSecurity http){return http.csrf(ServerHttpSecurity.CsrfSpec::disable).httpBasic(ServerHttpSecurity.HttpBasicSpec::disable).formLogin(ServerHttpSecurity.FormLoginSpec::disable).authorizeExchange(a->a.pathMatchers(HttpMethod.POST,"/login").permitAll().pathMatchers("/actuator/health").permitAll().anyExchange().authenticated()).oauth2ResourceServer(o->o.jwt(j->{})).build();}
}