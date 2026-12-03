package ro.mycode.solarsyncbroker.system.security;

import ro.mycode.solarsyncbroker.users.model.UserType;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static ro.mycode.solarsyncbroker.system.security.UserPermissions.*;

/** The single place that maps an account type to its permissions (the matrix in PLAN.pdf). */
public final class RolePermissions {

    private RolePermissions() {
    }

    public static Set<UserPermissions> of(UserType userType) {
        EnumSet<UserPermissions> permissions = switch (userType) {
            case USER -> EnumSet.of(
                    HOUSE_VIEW, BATTERY_VIEW, BATTERY_CONFIG, BATTERY_COMMAND,
                    TELEMETRY_VIEW, FINANCIAL_VIEW);
            case OPERATOR -> EnumSet.of(
                    HOUSE_VIEW, BATTERY_VIEW, BATTERY_COMMAND, TELEMETRY_VIEW, FINANCIAL_VIEW,
                    COMMUNITY_VIEW, GRID_VIEW, AGENT_VIEW, AGENT_APPROVE);
            case ADMIN -> EnumSet.of(
                    HOUSE_VIEW, HOUSE_MANAGE, BATTERY_VIEW, BATTERY_CONFIG, BATTERY_COMMAND,
                    TELEMETRY_VIEW, FINANCIAL_VIEW, COMMUNITY_VIEW, GRID_VIEW, SIMULATION_CONTROL,
                    AGENT_VIEW, AGENT_APPROVE, USER_MANAGE);
            case AGENT -> EnumSet.of(
                    HOUSE_VIEW, BATTERY_VIEW, TELEMETRY_VIEW, COMMUNITY_VIEW, GRID_VIEW,
                    AGENT_VIEW, AGENT_PROPOSE);
        };
        return Collections.unmodifiableSet(permissions);
    }
}
