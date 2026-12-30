package br.net.fabiozumbi12.RedProtect.Bukkit.listeners;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindChargeProtectionPolicyTest {

    @Test
    void deniesWindChargeInRegionWhenShooterCannotPushAndPull() {
        assertTrue(WindChargeProtectionPolicy.shouldCancel(true, false));
    }

    @Test
    void allowsWindChargeInRegionWhenShooterCanPushAndPull() {
        assertFalse(WindChargeProtectionPolicy.shouldCancel(true, true));
    }

    @Test
    void doesNotChangeWildernessBehavior() {
        assertFalse(WindChargeProtectionPolicy.shouldCancel(false, false));
    }

    @Test
    void allowsRegionEffectForTrustedShooter() {
        assertTrue(WindChargeProtectionPolicy.canAffectRegion(true, true, false));
        assertTrue(WindChargeProtectionPolicy.canAffectRegion(true, false, true));
    }

    @Test
    void deniesRegionEffectForOutsiderOrWhenPushAndPullDisabled() {
        assertFalse(WindChargeProtectionPolicy.canAffectRegion(true, false, false));
        assertFalse(WindChargeProtectionPolicy.canAffectRegion(false, true, true));
    }

    @Test
    void allowsPlayerPushOnlyInPvpRegion() {
        assertTrue(WindChargeProtectionPolicy.canPushTarget(false, true, true));
        assertTrue(WindChargeProtectionPolicy.canPushTarget(true, true, true));
        assertFalse(WindChargeProtectionPolicy.canPushTarget(true, false, true));
    }

    @Test
    void allowsMobPushOnlyForTrustedShooter() {
        assertTrue(WindChargeProtectionPolicy.canPushTarget(true, false, false));
        assertFalse(WindChargeProtectionPolicy.canPushTarget(false, true, false));
    }

    @Test
    void detectsExplosionSphereTouchingRegionBeyondItsCenter() {
        assertTrue(WindChargeProtectionPolicy.sphereIntersectsBox(
                0.0, 64.5, 0.5, 2.0,
                1.5, 63.0, 0.0, 5.0, 66.0, 1.0));
    }

    @Test
    void ignoresRegionOutsideExplosionRadius() {
        assertFalse(WindChargeProtectionPolicy.sphereIntersectsBox(
                0.0, 64.5, 0.5, 1.0,
                1.5, 63.0, 0.0, 5.0, 66.0, 1.0));
    }
}