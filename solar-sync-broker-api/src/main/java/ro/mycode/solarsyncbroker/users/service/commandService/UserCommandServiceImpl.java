package ro.mycode.solarsyncbroker.users.service.commandService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.solarsyncbroker.users.dtos.UserRequest;
import ro.mycode.solarsyncbroker.users.dtos.UserResponse;
import ro.mycode.solarsyncbroker.users.exceptions.AdminAccountCreationException;
import ro.mycode.solarsyncbroker.users.exceptions.UserAlreadyExistsException;
import ro.mycode.solarsyncbroker.users.mapper.UserMapper;
import ro.mycode.solarsyncbroker.users.model.User;
import ro.mycode.solarsyncbroker.users.model.UserType;
import ro.mycode.solarsyncbroker.users.repository.UserRepository;

@Service
public class UserCommandServiceImpl implements UserCommandService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserCommandServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserResponse addUser(UserRequest userRequest) {
        if (userRequest.userType() == UserType.ADMIN) {
            throw new AdminAccountCreationException();
        }
        if (userRepository.existsUserByEmail(userRequest.email())) {
            throw new UserAlreadyExistsException();
        }
        User user = User.builder()
                .firstName(userRequest.firstName())
                .lastName(userRequest.lastName())
                .email(userRequest.email())
                .password(passwordEncoder.encode(userRequest.password()))
                .age(userRequest.age())
                .userType(userRequest.userType())
                .build();

        return UserMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, User user) {
        return null;
    }

    @Override
    @Transactional
    public UserResponse patchUser(Long id, User user) {
        return null;
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {

    }
}
