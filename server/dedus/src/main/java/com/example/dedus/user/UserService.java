package com.example.dedus.user;

import com.example.dedus.auth.exeption.UserNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public CurrentUserResponse getCurrentUser(long actorId) {
        User user = userRepository.findById(actorId).orElseThrow(AuthenticatedUserNotFoundException::new);
        return response(user);
    }

    private CurrentUserResponse response(User user) {
        return new CurrentUserResponse(user.getId(), user.getEmail(), user.isEmailVerified(), user.getRole());
    }

    @Transactional
    public List<CurrentUserResponse> list(long actorId, String email, int page) {
        requireSuperuser(actorId);
        var pageable = PageRequest.of(page, 10, Sort.by("id"));
        return userRepository.findByEmailContainingIgnoreCase(email, pageable).stream().map(this::response).toList();
    }

    private void requireSuperuser(long actorId) {
        User actor = userRepository.findById(actorId).orElseThrow(AuthenticatedUserNotFoundException::new);
        if (!actor.isEmailVerified() || !actor.getRole().contains(UserRole.SUPERUSER)) {
            throw new InsufficientRoleException(UserRole.SUPERUSER);
        }
    }

    private User roleTarget(long actorId, long userId, UserRole role) {
        requireSuperuser(actorId);
        if (role != UserRole.ADMIN && role != UserRole.ENGINEER) {
            throw new RoleNotAssignableException(role);
        }
        return userRepository.findForUpdateById(userId).orElseThrow(UserNotFoundException::new);
    }

    @Transactional
    public void giveRole(Long actorId, Long userId, UserRole role) {
        User target = roleTarget(actorId, userId, role);
        if (!target.isEmailVerified()) throw new RoleNotAssignableException(role);
        target.addRole(role);
    }

    @Transactional
    public void removeRole(Long actorId, Long userId, UserRole role) {
        User user = roleTarget(actorId, userId, role);
        user.removeRole(role);
    }
}
