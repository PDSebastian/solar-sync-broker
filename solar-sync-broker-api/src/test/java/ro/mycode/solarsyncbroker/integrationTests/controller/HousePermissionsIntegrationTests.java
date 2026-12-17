package ro.mycode.solarsyncbroker.integrationTests.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.house.dtos.HouseRequest;
import ro.mycode.solarsyncbroker.house.model.House;
import ro.mycode.solarsyncbroker.house.repository.HouseRepository;
import ro.mycode.solarsyncbroker.integrationTests.support.LoginTestHelper;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HousePermissionsIntegrationTests {

    private static final String HOUSE_NAME = "Casa Permisiuni";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private HouseRepository houseRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private LoginTestHelper login;
    private User owner;
    private House house;

    @BeforeEach
    void setUp() {
        login = new LoginTestHelper(mockMvc, objectMapper, userRepository, passwordEncoder);
        owner = login.saveUser("owner.houses@solarsync.ro", UserType.USER);
        house = houseRepository.save(House.builder()
                .name(HOUSE_NAME).pvPeakPowerKw(5.0)
                .maxImportPowerKw(10.0).maxExportPowerKw(10.0)
                .enabled(true).owner(owner).build());
    }

    private String tokenOf(UserType type) throws Exception {
        String email = type.name().toLowerCase() + ".houses@solarsync.ro";
        login.saveUser(email, type);
        return login.tokenFor(email);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private String json(String name) throws Exception {
        return objectMapper.writeValueAsString(new HouseRequest(name, 6.0, 11.0, 9.0, owner.getId()));
    }

    private MockHttpServletRequestBuilder createRequest(String name) throws Exception {
        return post("/api/v1/houses").contentType(MediaType.APPLICATION_JSON).content(json(name));
    }

    private MockHttpServletRequestBuilder updateRequest(String name) throws Exception {
        return put("/api/v1/houses/{id}", house.getId()).contentType(MediaType.APPLICATION_JSON).content(json(name));
    }

    private MockHttpServletRequestBuilder patchRequest(String name) {
        return patch("/api/v1/houses/{id}", house.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}");
    }

    @ParameterizedTest
    @EnumSource(value = UserType.class, names = {"ADMIN", "OPERATOR"})
    void getAllHouses_asAdminOrOperator_seesAllHouses(UserType type) throws Exception {
        send(get("/api/v1/houses"), tokenOf(type))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '" + HOUSE_NAME + "')]").exists());
    }

    @Test
    void getAllHouses_asOwner_seesOwnHouse() throws Exception {
        send(get("/api/v1/houses"), login.tokenFor(owner.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '" + HOUSE_NAME + "')]").exists());
    }

    @Test
    void getAllHouses_asOtherUser_doesNotSeeForeignHouse() throws Exception {
        send(get("/api/v1/houses"), tokenOf(UserType.USER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '" + HOUSE_NAME + "')]").doesNotExist());
    }

    @Test
    void getHouse_asOwner_returns200() throws Exception {
        send(get("/api/v1/houses/{id}", house.getId()), login.tokenFor(owner.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(HOUSE_NAME));
    }

    @Test
    void getHouse_asAdmin_returns200() throws Exception {
        send(get("/api/v1/houses/{id}", house.getId()), tokenOf(UserType.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(owner.getId()));
    }

    @Test
    void getHouse_asOtherUser_returns403() throws Exception {
        send(get("/api/v1/houses/{id}", house.getId()), tokenOf(UserType.USER))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void getAllHouses_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/houses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createHouse_asAdmin_returns201() throws Exception {
        send(createRequest("Casa Admin"), tokenOf(UserType.ADMIN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Casa Admin"));
        assertThat(houseRepository.existsByName("Casa Admin")).isTrue();
    }

    @Test
    void updateHouse_asAdmin_returns200() throws Exception {
        send(updateRequest("Casa Actualizata"), tokenOf(UserType.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Casa Actualizata"))
                .andExpect(jsonPath("$.pvPeakPowerKw").value(6.0));
    }

    @Test
    void patchHouse_asAdmin_returns200() throws Exception {
        send(patchRequest("Casa Redenumita"), tokenOf(UserType.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Casa Redenumita"))
                .andExpect(jsonPath("$.pvPeakPowerKw").value(5.0));
    }

    @Test
    void deleteHouse_asAdmin_returns204() throws Exception {
        send(delete("/api/v1/houses/{id}", house.getId()), tokenOf(UserType.ADMIN))
                .andExpect(status().isNoContent());
        assertThat(houseRepository.existsById(house.getId())).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = UserType.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void createHouse_withoutHouseManage_returns403(UserType type) throws Exception {
        send(createRequest("Casa Refuzata"), tokenOf(type))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        assertThat(houseRepository.existsByName("Casa Refuzata")).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = UserType.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void updateHouse_withoutHouseManage_returns403(UserType type) throws Exception {
        send(updateRequest("Casa Refuzata"), tokenOf(type))
                .andExpect(status().isForbidden());
        assertThat(houseRepository.existsByName("Casa Refuzata")).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = UserType.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void patchHouse_withoutHouseManage_returns403(UserType type) throws Exception {
        send(patchRequest("Casa Refuzata"), tokenOf(type))
                .andExpect(status().isForbidden());
        assertThat(houseRepository.existsByName("Casa Refuzata")).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = UserType.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void deleteHouse_withoutHouseManage_returns403(UserType type) throws Exception {
        send(delete("/api/v1/houses/{id}", house.getId()), tokenOf(type))
                .andExpect(status().isForbidden());
        assertThat(houseRepository.existsById(house.getId())).isTrue();
    }

    @Test
    void deleteHouse_asOwnerWithoutHouseManage_returns403() throws Exception {
        send(delete("/api/v1/houses/{id}", house.getId()), login.tokenFor(owner.getEmail()))
                .andExpect(status().isForbidden());
        assertThat(houseRepository.existsById(house.getId())).isTrue();
    }
}
