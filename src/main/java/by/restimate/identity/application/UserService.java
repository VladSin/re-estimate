package by.restimate.identity.application;

import by.restimate.common.api.NotFoundException;
import by.restimate.identity.api.dto.UserProfileResponse;
import by.restimate.identity.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        return users.findById(userId)
                .map(UserProfileResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
