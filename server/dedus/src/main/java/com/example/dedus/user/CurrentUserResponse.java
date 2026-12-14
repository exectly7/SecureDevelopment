package com.example.dedus.user;

import java.util.Set;

public record CurrentUserResponse(long id, String email, boolean emailVerified, Set<UserRole> roles) {
}
