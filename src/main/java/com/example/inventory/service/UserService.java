package com.example.inventory.service;

import com.example.inventory.dao.InMemoryDatabase;
import com.example.inventory.model.RoleType;
import com.example.inventory.model.User;
import java.util.EnumSet;
import java.util.List;

public class UserService {
    private final InMemoryDatabase db;
    private final OperationLogService logService;

    public UserService(InMemoryDatabase db, OperationLogService logService) {
        this.db = db;
        this.logService = logService;
    }

    public List<User> list() {
        return db.users().stream().sorted(java.util.Comparator.comparingLong(User::id)).toList();
    }

    public User assignRoles(long userId, List<String> roleNames, String operator) {
        User origin = db.users().stream().filter(u -> u.id() == userId).findFirst().orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        EnumSet<RoleType> roles = EnumSet.noneOf(RoleType.class);
        roleNames.forEach(role -> roles.add(RoleType.valueOf(role.toUpperCase())));
        User updated = new User(origin.id(), origin.username(), origin.password(), origin.fullName(), roles);
        db.saveUser(updated);
        logService.log(operator, "ASSIGN_ROLE", "为用户 " + origin.username() + " 分配角色: " + roles);
        return updated;
    }
}
