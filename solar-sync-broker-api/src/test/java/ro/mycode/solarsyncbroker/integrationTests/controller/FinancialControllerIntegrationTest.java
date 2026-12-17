package ro.mycode.solarsyncbroker.integrationTests.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.financial.model.FinancialTransaction;
import ro.mycode.solarsyncbroker.financial.repository.FinancialTransactionRepository;
import ro.mycode.solarsyncbroker.house.model.House;
import ro.mycode.solarsyncbroker.house.repository.HouseRepository;
import ro.mycode.solarsyncbroker.integrationTests.support.LoginTestHelper;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FinancialControllerIntegrationTest {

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
    @Autowired
    private FinancialTransactionRepository transactionRepository;

    private LoginTestHelper login;
    private Long houseId;

    @BeforeEach
    void setUp() {
        login = new LoginTestHelper(mockMvc, objectMapper, userRepository, passwordEncoder);
        transactionRepository.deleteAll();

        User owner = login.saveUser("fin-owner@test.ro", UserType.USER);
        login.saveUser("fin-intruder@test.ro", UserType.USER);
        login.saveUser("fin-admin@test.ro", UserType.ADMIN);
        login.saveUser("fin-operator@test.ro", UserType.OPERATOR);

        House house = houseRepository.save(House.builder()
                .name("Casa Financiar").pvPeakPowerKw(5.0)
                .maxImportPowerKw(10.0).maxExportPowerKw(10.0)
                .enabled(true).owner(owner).build());
        houseId = house.getId();

        FinancialTransaction tx = new FinancialTransaction();
        tx.setTimestamp(LocalDateTime.now());
        tx.setHouseId(houseId);
        tx.setTransactionType("BUY");
        tx.setAmountKwh(20.0);
        tx.setUnitPrice(0.50);
        tx.setTotalValue(10.0);
        transactionRepository.save(tx);
    }

    private org.springframework.test.web.servlet.ResultActions summaryAs(String email, Long id) throws Exception {
        return mockMvc.perform(get("/houses/" + id + "/financial-summary")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + login.tokenFor(email)));
    }

    @Test
    void owner_seesOwnHouse() throws Exception {
        summaryAs("fin-owner@test.ro", houseId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].houseId").value(houseId))
                .andExpect(jsonPath("$[0].transactionType").value("BUY"))
                .andExpect(jsonPath("$[0].totalValue").value(10.0));
    }

    @Test
    void otherUser_cannotSeeSomeoneElsesHouse_returns403() throws Exception {
        summaryAs("fin-intruder@test.ro", houseId).andExpect(status().isForbidden());
    }

    @Test
    void admin_seesAnyHouse() throws Exception {
        summaryAs("fin-admin@test.ro", houseId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void operator_seesAnyHouse() throws Exception {
        summaryAs("fin-operator@test.ro", houseId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unknownHouse_returns404() throws Exception {
        summaryAs("fin-admin@test.ro", 999_999L).andExpect(status().isNotFound());
    }

    @Test
    void withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/houses/" + houseId + "/financial-summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "WRONG_AUTHORITY")
    void withoutFinancialView_returns403() throws Exception {
        mockMvc.perform(get("/houses/" + houseId + "/financial-summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "COMMUNITY_VIEW")
    void community_returnsAllTransactions() throws Exception {
        mockMvc.perform(get("/houses/community/financial-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
