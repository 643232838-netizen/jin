package com.example.inventory.security;

import com.example.inventory.model.User;

public record AuthContext(User user) {
}
