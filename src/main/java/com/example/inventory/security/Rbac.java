package com.example.inventory.security;

import com.example.inventory.model.Permission;
import com.example.inventory.model.RoleType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class Rbac {
    private static final Map<RoleType, Set<Permission>> ROLE_PERMISSIONS = new EnumMap<>(RoleType.class);

    static {
        ROLE_PERMISSIONS.put(RoleType.ADMIN, EnumSet.allOf(Permission.class));
        ROLE_PERMISSIONS.put(RoleType.WAREHOUSE, EnumSet.of(
                Permission.PRODUCT_VIEW, Permission.STOCK_IN, Permission.STOCK_OUT, Permission.STOCK_ADJUST,
                Permission.INVENTORY_VIEW, Permission.MOVEMENT_VIEW, Permission.REPORT_VIEW,
                Permission.REPORT_EXPORT, Permission.LOG_VIEW
        ));
        ROLE_PERMISSIONS.put(RoleType.FINANCE, EnumSet.of(
                Permission.PRODUCT_VIEW, Permission.INVENTORY_VIEW, Permission.MOVEMENT_VIEW,
                Permission.REPORT_VIEW, Permission.REPORT_EXPORT, Permission.LOG_VIEW
        ));
    }

    private Rbac() {}

    public static boolean hasPermission(AuthContext auth, Permission permission) {
        return auth.user().roles().stream().anyMatch(role -> ROLE_PERMISSIONS.getOrDefault(role, Set.of()).contains(permission));
    }
}
