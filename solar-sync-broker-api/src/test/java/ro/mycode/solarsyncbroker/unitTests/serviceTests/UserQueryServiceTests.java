package ro.mycode.solarsyncbroker.unitTests.serviceTests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ro.mycode.solarsyncbroker.users.dtos.UserResponse;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;
import ro.mycode.solarsyncbroker.users.service.queryService.UserQueryServiceImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserQueryServiceTests {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserQueryServiceImpl userQueryService;

    @Test
    void getAllUsers_mapsEveryAccountWithoutToken() {
        User ana = User.builder().id(1L).email("ana@solarsync.ro").userType(UserType.USER).build();
        User mihai = User.builder().id(2L).email("mihai@solarsync.ro").userType(UserType.OPERATOR).build();
        when(userRepository.findAll(Sort.by("id"))).thenReturn(List.of(ana, mihai));

        List<UserResponse> users = userQueryService.getAllUsers();

        assertThat(users).extracting(UserResponse::email)
                .containsExactly("ana@solarsync.ro", "mihai@solarsync.ro");
        assertThat(users).extracting(UserResponse::token).containsOnlyNulls();
        assertThat(users.get(1).permissions()).hasSize(9);
    }
}
