package com.example.inventory.model;

import java.util.Set;

public record User(long id, String username, String password, String fullName, Set<RoleType> roles) {
}
