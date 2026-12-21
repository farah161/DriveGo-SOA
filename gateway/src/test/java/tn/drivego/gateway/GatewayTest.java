package tn.drivego.gateway;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.test.web.reactive.server.WebTestClient;import java.util.Map;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"drivego.jwt-secret=unit-test-secret-at-least-32-bytes-long","drivego.username=demo","drivego.password=testing","management.server.port=0"})
class GatewayTest {
 @Autowired WebTestClient client;
 @Test void noToken(){client.get().uri("/api/v1/clients").exchange().expectStatus().isUnauthorized();}
 @Test void invalidLogin(){client.post().uri("/login").bodyValue(Map.of("username","demo","password","bad")).exchange().expectStatus().isUnauthorized();}
 @Test void validLoginAndTamperedToken(){var response=client.post().uri("/login").bodyValue(Map.of("username","demo","password","testing")).exchange().expectStatus().isOk().expectBody(Map.class).returnResult().getResponseBody();String token=(String)response.get("access_token");String[] parts=token.split("\\.");String bad=parts[0]+"."+parts[1]+"."+(parts[2].startsWith("A")?"B":"A")+parts[2].substring(1);client.get().uri("/api/v1/clients").headers(h->h.setBearerAuth(bad)).exchange().expectStatus().isUnauthorized();}
}