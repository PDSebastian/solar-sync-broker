package ro.mycode.solarsyncbroker.auth.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.auth.dtos.AuthLoginrequest;
import ro.mycode.solarsyncbroker.auth.dtos.AuthReqisterRequest;
import ro.mycode.solarsyncbroker.system.security.JWTTokenProvider;
import ro.mycode.solarsyncbroker.system.security.RolePermissions;
import ro.mycode.solarsyncbroker.users.dtos.UserResponse;
import ro.mycode.solarsyncbroker.users.exceptions.UserAlreadyExistsException;
import ro.mycode.solarsyncbroker.users.exceptions.UserNotFoundException;
import ro.mycode.solarsyncbroker.users.mapper.UserMapper;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

import java.time.LocalDateTime;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JWTTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserRepository userRepository,
                           AuthenticationManager authenticationManager,
                           JWTTokenProvider jwtTokenProvider,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserResponse register(AuthReqisterRequest authReqisterRequest) {
        if (userRepository.findByEmail(authReqisterRequest.email()).isPresent()) {
            throw new UserAlreadyExistsException();
        }

        User user = User.builder()
                .firstName(authReqisterRequest.firstName())
                .lastName(authReqisterRequest.lastName())
                .email(authReqisterRequest.email())
                .password(passwordEncoder.encode(authReqisterRequest.password()))
                .age(authReqisterRequest.age())
                .userType(UserType.USER)
                .build();

        return UserMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional()
    public UserResponse login(AuthLoginrequest authLoginrequest) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(authLoginrequest.email(), authLoginrequest.password())
        );

        User user = userRepository.findByEmail(authLoginrequest.email())
                .orElseThrow(() -> new UserNotFoundException());

        String token = jwtTokenProvider.generateToken(user);

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getUserType(),
                RolePermissions.of(user.getUserType()),
               LocalDateTime.now(),
                token
        );
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        return userRepository.findByEmail(email)
                .map(UserMapper::toResponse)
                .orElseThrow(UserNotFoundException::new);
    }
}