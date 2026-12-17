package ro.mycode.solarsyncbroker.unitTests.serviceTests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ro.mycode.solarsyncbroker.users.dtos.UserRequest;
import ro.mycode.solarsyncbroker.users.exceptions.AdminAccountCreationException;
import ro.mycode.solarsyncbroker.users.exceptions.UserAlreadyExistsException;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;
import ro.mycode.solarsyncbroker.users.service.commandService.UserCommandServiceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCommandServiceTests {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserCommandServiceImpl userCommandService;

    private UserRequest request(UserType type) {
        return new UserRequest("mihai@solarsync.ro", "parola123", "Mihai", "Rus", 34, type);
    }

    @Test
    void addUser_savesPasswordAgeAndType() {
        when(passwordEncoder.encode("parola123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        userCommandService.addUser(request(UserType.OPERATOR));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("encoded");
        assertThat(saved.getValue().getAge()).isEqualTo(34);
        assertThat(saved.getValue().getUserType()).isEqualTo(UserType.OPERATOR);
    }

    @Test
    void addUser_adminType_rejected() {
        assertThatThrownBy(() -> userCommandService.addUser(request(UserType.ADMIN)))
                .isInstanceOf(AdminAccountCreationException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void addUser_duplicateEmail_throws() {
        when(userRepository.existsUserByEmail("mihai@solarsync.ro")).thenReturn(true);

        assertThatThrownBy(() -> userCommandService.addUser(request(UserType.USER)))
                .isInstanceOf(UserAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }
}
