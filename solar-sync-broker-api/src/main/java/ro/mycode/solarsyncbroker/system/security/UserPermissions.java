package ro.mycode.solarsyncbroker.system.security;

import lombok.Getter;

@Getter
public enum UserPermissions {
    HOUSE_VIEW,
    HOUSE_MANAGE,
    BATTERY_VIEW,
    BATTERY_CONFIG,
    BATTERY_COMMAND,
    TELEMETRY_VIEW,
    FINANCIAL_VIEW,
    COMMUNITY_VIEW,
    GRID_VIEW,
    SIMULATION_CONTROL,
    AGENT_VIEW,
    AGENT_PROPOSE,
    AGENT_APPROVE,
    USER_MANAGE ("user:manage");

    /** The string granted at login and checked by {@code hasAuthority}. */
    private final String authority;

    UserPermissions() {
        this.authority = name();
    }

    UserPermissions(String authority) {
        this.authority = authority;
    }
}
