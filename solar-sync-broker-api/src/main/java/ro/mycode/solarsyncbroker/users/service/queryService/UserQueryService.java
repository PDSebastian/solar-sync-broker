package ro.mycode.solarsyncbroker.users.service.queryService;

import ro.mycode.solarsyncbroker.users.dtos.UserResponse;

import java.util.List;

public interface UserQueryService {
    List<UserResponse> getAllUsers();
}
