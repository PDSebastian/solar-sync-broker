package ro.mycode.solarsyncbroker.integrationTests.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.solarsyncbroker.system.security.SecurityConstants;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtValidationIntegrationTests {

    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private MockMvc mockMvc;
    @Value("${application.jwt.secretKey}")
    private String secretKey;

    private String token(String issuer, String audience) {
        SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .issuer(issuer)
                .audience().add(audience).and()
                .subject("someone@test.ro")
                .claim(SecurityConstants.AUTHORITIES, new String[]{"HOUSE_VIEW"})
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key, Jwts.SIG.HS512)
                .compact();
    }

    @Test
    void tokenWithOurIssuerAndAudience_isAccepted() {
        String jwt = token(SecurityConstants.ISSUER, SecurityConstants.AUDIENCE);
        assertThat(jwtDecoder.decode(jwt).getSubject()).isEqualTo("someone@test.ro");
    }

    @Test
    void tokenFromAnotherIssuer_isRejected() {
        String jwt = token("controllerPractice-api", SecurityConstants.AUDIENCE);
        assertThatThrownBy(() -> jwtDecoder.decode(jwt)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenForAnotherAudience_isRejected() {
        String jwt = token(SecurityConstants.ISSUER, "controllerPractice-audience");
        assertThatThrownBy(() -> jwtDecoder.decode(jwt)).isInstanceOf(JwtException.class);
    }

    @Test
    void endpointRejectsTokenFromAnotherIssuer_with401() throws Exception {
        String jwt = token("controllerPractice-api", SecurityConstants.AUDIENCE);
        mockMvc.perform(get("/api/v1/houses").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isUnauthorized());
    }
}
