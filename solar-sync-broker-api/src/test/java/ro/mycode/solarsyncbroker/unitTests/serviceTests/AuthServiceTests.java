package ro.mycode.solarsyncbroker.unitTests.serviceTests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import ro.mycode.solarsyncbroker.auth.dtos.AuthReqisterRequest;
import ro.mycode.solarsyncbroker.auth.service.AuthServiceImpl;
import ro.mycode.solarsyncbroker.system.security.JWTTokenProvider;
import ro.mycode.solarsyncbroker.users.exceptions.UserAlreadyExistsException;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JWTTokenProvider jwtTokenProvider;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AuthServiceImpl authService;

    private final AuthReqisterRequest request =
            new AuthReqisterRequest("Ana", "Pop", "ana@solarsync.ro", "parola123", 25);

    @Test
    void register_alwaysCreatesUserType() {
        when(userRepository.findByEmail("ana@solarsync.ro")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("parola123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        authService.register(request);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getUserType()).isEqualTo(UserType.USER);
        assertThat(saved.getValue().getPassword()).isEqualTo("encoded");
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.findByEmail("ana@solarsync.ro")).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> authService.register(request)).isInstanceOf(UserAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }
}
