package ro.mycode.solarsyncbroker.integrationTests.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.solarsyncbroker.auth.dtos.AuthLoginrequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Baza separata: adminul creat la pornire nu trebuie sa ramana in H2 comuna celorlalte teste.
@SpringBootTest(properties = {
        "ADMIN_EMAIL=bootstrap.admin@solarsync.ro",
        "ADMIN_PASSWORD=parola-falsa-de-test",
        "spring.datasource.url=jdbc:h2:mem:adminBootstrap;DB_CLOSE_DELAY=-1;MODE=MySQL"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminBootstrapTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void adminFromEnvironment_logsInWithUserManage() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthLoginrequest("bootstrap.admin@solarsync.ro", "parola-falsa-de-test"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(body).get("token").asText();

        assertThat(jwtDecoder.decode(token).getClaimAsStringList("authorities")).contains("USER_MANAGE");
    }
}
