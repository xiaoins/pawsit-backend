package com.pawsit.common;

import com.pawsit.common.enums.UserRole;

public record LoginUser(Long id, UserRole role, String nickname) {
}
