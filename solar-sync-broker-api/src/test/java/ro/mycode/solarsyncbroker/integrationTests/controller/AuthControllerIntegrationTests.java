package ro.mycode.solarsyncbroker.integrationTests.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.auth.dtos.AuthLoginrequest;
import ro.mycode.solarsyncbroker.auth.dtos.AuthReqisterRequest;
import ro.mycode.solarsyncbroker.integrationTests.support.LoginTestHelper;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AuthControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;


    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUpUser(){
        User user = User.builder()
                .firstName("Andrei")
                .lastName("Pop")
                .email("andrei1.popescu4@solarsync.ro")
                .password(passwordEncoder.encode("ParolaSecurizata1234567!"))
                .userType(UserType.USER)
                .build();

        userRepository.save(user);
    }
    @Test
    void loginSuccess() throws Exception{
        AuthLoginrequest authLoginrequest=new AuthLoginrequest("andrei1.popescu4@solarsync.ro","ParolaSecurizata1234567!");
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(authLoginrequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.email").value("andrei1.popescu4@solarsync.ro"));
    }
    @Test
    void loginReturns401() throws Exception {
        AuthLoginrequest authLoginrequest=new AuthLoginrequest("PopAndrei@.com","1234");
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(authLoginrequest)))
                .andExpect(status().isUnauthorized());


    }
    @Test
    void testlogingWithInvalidPassword() throws Exception{
        AuthLoginrequest authLoginrequest=new AuthLoginrequest("PopAndrei@.com","1234");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authLoginrequest)))
                .andExpect(status().isUnauthorized());


    }

    @Test
    void me_withToken_returnsAccount() throws Exception {
        LoginTestHelper login = new LoginTestHelper(mockMvc, objectMapper, userRepository, passwordEncoder);
        User ana = login.saveUser("ana.me@solarsync.ro", UserType.USER);
        String token = login.tokenFor(ana.getEmail());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ana.getId()))
                .andExpect(jsonPath("$.firstName").value(ana.getFirstName()))
                .andExpect(jsonPath("$.lastName").value(ana.getLastName()))
                .andExpect(jsonPath("$.email").value("ana.me@solarsync.ro"))
                .andExpect(jsonPath("$.userType").value("USER"))
                .andExpect(jsonPath("$.permissions", containsInAnyOrder("HOUSE_VIEW", "BATTERY_VIEW",
                        "BATTERY_CONFIG", "BATTERY_COMMAND", "TELEMETRY_VIEW", "FINANCIAL_VIEW")))
                .andExpect(jsonPath("$.token").value(nullValue()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void me_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Trebuie sa fii autentificat pentru a accesa aceasta resursa."))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/me"));
    }

    @Test
    void me_withInvalidToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_withoutToken_staysPublic() throws Exception {
        AuthReqisterRequest request = new AuthReqisterRequest(
                "Ana", "Pop", "ana.register@solarsync.ro", "parola123", 25);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void register_withAdminInBody_createsUser() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("ana.admin@solarsync.ro", "parola123", "\"userType\":\"ADMIN\",")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userType").value("USER"))
                .andExpect(jsonPath("$.permissions", hasSize(6)))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void register_invalidEmail_returns400WithBody() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("nu-e-email", "parola123", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("email: Formatul email-ului este invalid"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("ana.short@solarsync.ro", "parola1", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_duplicate_returns409WithBody() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("andrei1.popescu4@solarsync.ro", "parola123", "")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("User already exists"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
    }

    private String registerJson(String email, String password, String extraFields) {
        return "{" + extraFields + "\"firstName\":\"Ana\",\"lastName\":\"Pop\",\"email\":\"" + email
                + "\",\"password\":\"" + password + "\",\"age\":25}";
    }

}
