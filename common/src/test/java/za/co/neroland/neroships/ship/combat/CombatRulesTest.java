package za.co.neroland.neroships.ship.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;

class CombatRulesTest {

    @Test
    void piratesAndMonstersOnlyHurtOwnedShipsOnDangerousSeas() {
        for (Attacker a : new Attacker[] {Attacker.PIRATE, Attacker.MONSTER}) {
            assertTrue(CombatRules.mayDamage(a, false, true, false, false, false, true, false));
            assertFalse(CombatRules.mayDamage(a, false, true, true, false, false, true, false), "sails in peace");
            assertFalse(CombatRules.mayDamage(a, false, true, false, false, false, false, false), "switched off");
            assertFalse(CombatRules.mayDamage(a, false, false, false, false, false, true, false), "nobody's ship");
            assertFalse(CombatRules.mayDamage(a, true, false, false, false, false, true, false), "a pirate ship");
        }
    }

    @Test
    void playersFightPiratesAndEachOtherOnlyWhereTheServerAllowsIt() {
        assertTrue(CombatRules.mayDamage(Attacker.PLAYER, true, false, false, false, false, true, false));
        assertFalse(CombatRules.mayDamage(Attacker.PLAYER, true, false, false, false, true, true, false));
        assertFalse(CombatRules.mayDamage(Attacker.PLAYER, false, true, false, false, false, true, false));
        assertTrue(CombatRules.mayDamage(Attacker.PLAYER, false, true, false, false, false, true, true));
        assertFalse(CombatRules.mayDamage(Attacker.PLAYER, false, true, false, true, false, true, true), "own ship");
        assertFalse(CombatRules.mayDamage(Attacker.PLAYER, false, true, false, false, true, true, true));
    }

    @Test
    void aFightLastsHalfAMinuteAfterTheLastHit() {
        assertFalse(CombatRules.fighting(null, 100));
        assertTrue(CombatRules.fighting(100L, 100 + CombatRules.FIGHT_TICKS - 1));
        assertFalse(CombatRules.fighting(100L, 100 + CombatRules.FIGHT_TICKS));
        assertFalse(CombatRules.fighting(500L, 100), "the clock was set back");
    }
}
