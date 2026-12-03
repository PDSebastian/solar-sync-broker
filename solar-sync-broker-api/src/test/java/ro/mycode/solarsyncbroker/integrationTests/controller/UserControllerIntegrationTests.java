package ro.mycode.solarsyncbroker.integrationTests.controller;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.integrationTests.support.LoginTestHelper;
import ro.mycode.solarsyncbroker.users.dtos.UserRequest;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private LoginTestHelper login;

    @BeforeEach
    void setUp() {
        login = new LoginTestHelper(mockMvc, objectMapper, userRepository, passwordEncoder);
    }

    private String tokenOf(UserType type) throws Exception {
        String email = type.name().toLowerCase() + ".users@solarsync.ro";
        login.saveUser(email, type);
        return login.tokenFor(email);
    }

    private UserRequest request(String email, UserType type) {
        return new UserRequest(email, "parola123", "Mihai", "Rus", 34, type);
    }

    private ResultActions addUser(String token, String json) throws Exception {
        return mockMvc.perform(post("/api/v1/users")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions addUser(String token, UserRequest request) throws Exception {
        return addUser(token, objectMapper.writeValueAsString(request));
    }

    @Test
    void addUser_asAdmin_returns201WithBody() throws Exception {
        addUser(tokenOf(UserType.ADMIN), request("mihai@solarsync.ro", UserType.OPERATOR))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("mihai@solarsync.ro"))
                .andExpect(jsonPath("$.userType").value("OPERATOR"))
                .andExpect(jsonPath("$.permissions", hasSize(9)))
                .andExpect(jsonPath("$.token").value(nullValue()))
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmail("mihai@solarsync.ro").orElseThrow();
        assertThat(saved.getAge()).isEqualTo(34);
        assertThat(passwordEncoder.matches("parola123", saved.getPassword())).isTrue();
        assertThat(login.tokenFor("mihai@solarsync.ro")).isNotBlank();
    }

    @Test
    void addUser_asUser_returns403() throws Exception {
        addUser(tokenOf(UserType.USER), request("m.user@solarsync.ro", UserType.OPERATOR))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
        assertThat(userRepository.findByEmail("m.user@solarsync.ro")).isEmpty();
    }

    @Test
    void addUser_asOperator_returns403() throws Exception {
        addUser(tokenOf(UserType.OPERATOR), request("m.operator@solarsync.ro", UserType.USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void addUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request("m.anon@solarsync.ro", UserType.USER))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addUser_adminType_returns400WithBody() throws Exception {
        addUser(tokenOf(UserType.ADMIN), request("m.admin@solarsync.ro", UserType.ADMIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Cannot create ADMIN accounts"))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
        assertThat(userRepository.findByEmail("m.admin@solarsync.ro")).isEmpty();
    }

    @Test
    void addUser_duplicateEmail_returns409() throws Exception {
        String token = tokenOf(UserType.ADMIN);

        addUser(token, request("admin.users@solarsync.ro", UserType.USER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("User already exists"));
    }

    @Test
    void addUser_invalidBody_returns400() throws Exception {
        String token = tokenOf(UserType.ADMIN);

        addUser(token, new UserRequest("m.pw@solarsync.ro", "parola1", "Mihai", "Rus", 34, UserType.USER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("password: ")));
        addUser(token, new UserRequest("m.age@solarsync.ro", "parola123", "Mihai", "Rus", 17, UserType.USER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("age: ")));
        addUser(token, new UserRequest("m.type@solarsync.ro", "parola123", "Mihai", "Rus", 34, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("userType: ")));
        addUser(token, "{\"userType\":\"BOSS\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("userType: valoare invalida"));
        addUser(token, "{")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }

    private ResultActions listUsers(String token) throws Exception {
        return mockMvc.perform(get("/api/v1/users")
                .header("Authorization", "Bearer " + token));
    }

    @Test
    void getAllUsers_asAdmin_returnsEveryAccountWithoutSecrets() throws Exception {
        User ana = login.saveUser("ana.list@solarsync.ro", UserType.USER);

        String body = listUsers(tokenOf(UserType.ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode users = objectMapper.readTree(body);
        assertThat(users).hasSize((int) userRepository.count());
        assertThat(users).allSatisfy(user -> {
            assertThat(user.has("password")).isFalse();
            assertThat(user.get("token").isNull()).isTrue();
        });
        assertThat(users)
                .filteredOn(user -> user.get("email").asText().equals("ana.list@solarsync.ro"))
                .singleElement()
                .satisfies(user -> {
                    assertThat(user.get("id").asLong()).isEqualTo(ana.getId());
                    assertThat(user.get("firstName").asText()).isEqualTo(ana.getFirstName());
                    assertThat(user.get("lastName").asText()).isEqualTo(ana.getLastName());
                    assertThat(user.get("userType").asText()).isEqualTo("USER");
                    assertThat(user.get("permissions")).hasSize(6);
                });
    }

    @Test
    void getAllUsers_asUser_returns403() throws Exception {
        listUsers(tokenOf(UserType.USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }

    @Test
    void getAllUsers_asOperator_returns403() throws Exception {
        listUsers(tokenOf(UserType.OPERATOR))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_asAgent_returns403() throws Exception {
        listUsers(tokenOf(UserType.AGENT))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void oldAddPath_isGone() throws Exception {
        mockMvc.perform(post("/api/v1/user/add")
                        .header("Authorization", "Bearer " + tokenOf(UserType.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request("m.old@solarsync.ro", UserType.USER))))
                .andExpect(status().isNotFound());
        assertThat(userRepository.findByEmail("m.old@solarsync.ro")).isEmpty();
    }
}
