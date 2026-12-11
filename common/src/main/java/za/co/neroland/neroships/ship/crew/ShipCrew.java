package za.co.neroland.neroships.ship.crew;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/**
 * Who a ship belongs to and who may do what aboard. Game UUIDs only: never a name. Kept on the ship's record for as
 * long as the ship is afloat, and erased with Core's player-data erasure. Pure and immutable.
 *
 * @param owner          the player who launched or claimed the ship; empty for an unowned ship
 * @param captains       players who may take the wheel, anchor, moor and change blocks (at most {@value #MAX_CAPTAINS})
 * @param crew           players who may use the blocks aboard, containers included (at most {@value #MAX_CREW})
 * @param publicBoarding whether anyone may use the ship's blocks that are not containers
 */
public record ShipCrew(Optional<UUID> owner, List<UUID> captains, List<UUID> crew, boolean publicBoarding) {

    /** Most captains a ship lists. */
    public static final int MAX_CAPTAINS = 16;
    /** Most crew a ship lists. */
    public static final int MAX_CREW = 32;

    /** An unowned ship with public boarding: what every ship launched before ownership existed reads as. */
    public static final ShipCrew NONE = new ShipCrew(Optional.empty(), List.of(), List.of(), true);

    public static final Codec<ShipCrew> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(ShipCrew::owner),
            UUIDUtil.CODEC.listOf().optionalFieldOf("captains", List.of()).forGetter(ShipCrew::captains),
            UUIDUtil.CODEC.listOf().optionalFieldOf("crew", List.of()).forGetter(ShipCrew::crew),
            Codec.BOOL.optionalFieldOf("public_boarding", true).forGetter(ShipCrew::publicBoarding))
            .apply(i, ShipCrew::new));

    /** What adding a player to a list came to. */
    public enum Outcome {
        ADDED,
        ALREADY,
        FULL,
        IS_OWNER
    }

    /** A changed crew and what the change came to (the crew is unchanged unless the outcome is {@code ADDED}). */
    public record Change(ShipCrew crew, Outcome outcome) {
    }

    /**
     * Normalises the lists: no duplicates, the owner on neither list, a captain not also crew, each list cut to its
     * cap (a damaged file never grows a list past it).
     */
    public ShipCrew {
        owner = owner == null ? Optional.empty() : owner;
        UUID own = owner.orElse(null);
        LinkedHashSet<UUID> caps = new LinkedHashSet<>();
        for (UUID u : captains == null ? List.<UUID>of() : captains) {
            if (u != null && !u.equals(own) && caps.size() < MAX_CAPTAINS) {
                caps.add(u);
            }
        }
        LinkedHashSet<UUID> hands = new LinkedHashSet<>();
        for (UUID u : crew == null ? List.<UUID>of() : crew) {
            if (u != null && !u.equals(own) && !caps.contains(u) && hands.size() < MAX_CREW) {
                hands.add(u);
            }
        }
        captains = List.copyOf(caps);
        crew = List.copyOf(hands);
    }

    /** A new ship's crew: owned by {@code owner}, nobody listed, public boarding on. */
    public static ShipCrew ownedBy(UUID owner) {
        return new ShipCrew(Optional.of(owner), List.of(), List.of(), true);
    }

    public boolean owned() {
        return owner.isPresent();
    }

    /** {@code player}'s role on this ship. */
    public Role roleOf(UUID player) {
        if (player == null) {
            return Role.NONE;
        }
        if (owner.isPresent() && owner.get().equals(player)) {
            return Role.OWNER;
        }
        if (captains.contains(player)) {
            return Role.CAPTAIN;
        }
        return crew.contains(player) ? Role.CREW : Role.NONE;
    }

    /** Whether {@code player} appears anywhere on this crew. */
    public boolean mentions(UUID player) {
        return roleOf(player) != Role.NONE;
    }

    /** {@code player} listed as {@code role} (captain or crew), moved off the other list. */
    public Change with(UUID player, Role role) {
        if (role != Role.CAPTAIN && role != Role.CREW) {
            throw new IllegalArgumentException("only captains and crew are listed: " + role);
        }
        Role now = roleOf(player);
        if (now == Role.OWNER) {
            return new Change(this, Outcome.IS_OWNER);
        }
        if (now == role) {
            return new Change(this, Outcome.ALREADY);
        }
        List<UUID> target = role == Role.CAPTAIN ? captains : crew;
        int cap = role == Role.CAPTAIN ? MAX_CAPTAINS : MAX_CREW;
        if (target.size() >= cap) {
            return new Change(this, Outcome.FULL);
        }
        ShipCrew off = without(player);
        List<UUID> caps = new ArrayList<>(off.captains);
        List<UUID> hands = new ArrayList<>(off.crew);
        (role == Role.CAPTAIN ? caps : hands).add(player);
        return new Change(new ShipCrew(owner, caps, hands, publicBoarding), Outcome.ADDED);
    }

    /** {@code player} taken off both lists (the owner stays the owner). */
    public ShipCrew without(UUID player) {
        List<UUID> caps = new ArrayList<>(captains);
        List<UUID> hands = new ArrayList<>(crew);
        caps.remove(player);
        hands.remove(player);
        return new ShipCrew(owner, caps, hands, publicBoarding);
    }

    /**
     * {@code player}'s data erased: taken off both lists, and if they owned the ship it becomes unowned (claimable)
     * with empty lists, so nothing the erased owner chose about other players is kept either.
     */
    public ShipCrew erase(UUID player) {
        if (owner.isPresent() && owner.get().equals(player)) {
            return new ShipCrew(Optional.empty(), List.of(), List.of(), publicBoarding);
        }
        return without(player);
    }

    /** The ship claimed by {@code player}: they own it and the lists start empty. */
    public ShipCrew claimedBy(UUID player) {
        return new ShipCrew(Optional.of(player), List.of(), List.of(), publicBoarding);
    }

    public ShipCrew withPublicBoarding(boolean on) {
        return new ShipCrew(owner, captains, crew, on);
    }
}
