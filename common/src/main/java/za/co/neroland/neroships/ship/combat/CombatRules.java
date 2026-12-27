package za.co.neroland.neroships.ship.combat;

/** Who may harm what at sea. Pure; the world side is {@code server.ShipCombat}. */
public final class CombatRules {

    /** Who a shot, a bite or a ram comes from. */
    public enum Attacker {
        PLAYER,
        PIRATE,
        MONSTER
    }

    /** How long after a hit a ship may not be moored or switched to sail in peace, in ticks. */
    public static final int FIGHT_TICKS = 600;

    private CombatRules() {
    }

    /**
     * Whether a hit counts against a ship.
     *
     * @param hostile         the ship is a pirate ship with crew left
     * @param owned           a player owns the ship
     * @param peaceful        she sails in peace
     * @param own             the attacker stands aboard her, or fired from her
     * @param attackerInPeace the attacker's own ship sails in peace
     * @param dangerousSeas   the server's setting, on a world that is not Peaceful
     * @param shipCombat      the server lets players' ships fight each other
     */
    public static boolean mayDamage(Attacker attacker, boolean hostile, boolean owned, boolean peaceful, boolean own,
            boolean attackerInPeace, boolean dangerousSeas, boolean shipCombat) {
        if (hostile) {
            return attacker == Attacker.PLAYER && !attackerInPeace;
        }
        if (!owned || peaceful || own) {
            return false;
        }
        return attacker == Attacker.PLAYER ? shipCombat && !attackerInPeace : dangerousSeas;
    }

    /** Whether a ship last hit at {@code lastHit} is still in a fight at {@code now}. */
    public static boolean fighting(Long lastHit, long now) {
        return lastHit != null && now - lastHit < FIGHT_TICKS && now >= lastHit;
    }
}
