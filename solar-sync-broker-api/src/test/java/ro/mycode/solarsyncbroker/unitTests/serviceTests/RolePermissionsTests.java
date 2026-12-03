package ro.mycode.solarsyncbroker.unitTests.serviceTests;

import org.junit.jupiter.api.Test;
import ro.mycode.solarsyncbroker.system.security.RolePermissions;
import ro.mycode.solarsyncbroker.users.model.UserType;

import static org.assertj.core.api.Assertions.assertThat;
import static ro.mycode.solarsyncbroker.system.security.UserPermissions.*;

class RolePermissionsTests {

    @Test
    void user_hasExactlySixPermissions() {
        assertThat(RolePermissions.of(UserType.USER)).containsExactlyInAnyOrder(
                HOUSE_VIEW, BATTERY_VIEW, BATTERY_CONFIG, BATTERY_COMMAND, TELEMETRY_VIEW, FINANCIAL_VIEW);
    }

    @Test
    void operator_matchesMatrix() {
        assertThat(RolePermissions.of(UserType.OPERATOR)).containsExactlyInAnyOrder(
                HOUSE_VIEW, BATTERY_VIEW, BATTERY_COMMAND, TELEMETRY_VIEW, FINANCIAL_VIEW,
                COMMUNITY_VIEW, GRID_VIEW, AGENT_VIEW, AGENT_APPROVE);
    }

    @Test
    void admin_hasEverythingExceptAgentPropose() {
        assertThat(RolePermissions.of(UserType.ADMIN)).hasSize(13).doesNotContain(AGENT_PROPOSE);
    }

    @Test
    void agent_cannotCommandBattery() {
        assertThat(RolePermissions.of(UserType.AGENT)).containsExactlyInAnyOrder(
                HOUSE_VIEW, BATTERY_VIEW, TELEMETRY_VIEW, COMMUNITY_VIEW, GRID_VIEW, AGENT_VIEW, AGENT_PROPOSE);
    }

    @Test
    void onlyAdmin_hasUserManage() {
        for (UserType type : UserType.values()) {
            assertThat(RolePermissions.of(type).contains(USER_MANAGE)).isEqualTo(type == UserType.ADMIN);
        }
    }
}
