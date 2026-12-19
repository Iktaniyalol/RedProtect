package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockBreakPolicyTest {

    @Test
    void denyBreakFlagDoesNotOverrideExplicitWarBuildPermission() {
        assertFalse(BlockBreakPolicy.shouldDeny(true, true));
    }

    @Test
    void denyBreakFlagStillAppliesWithoutBuildPermission() {
        assertTrue(BlockBreakPolicy.shouldDeny(true, false));
    }

    @Test
    void absentDenyBreakFlagDoesNotDeny() {
        assertFalse(BlockBreakPolicy.shouldDeny(false, false));
    }
}
