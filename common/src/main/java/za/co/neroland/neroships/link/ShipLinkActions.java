package za.co.neroland.neroships.link;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkActionHandler;
import za.co.neroland.nerolandcore.link.LinkActionResult;
import za.co.neroland.neroships.fleet.FleetRules;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.ship.crew.CrewRules;

/**
 * The link module's one action, {@code anchor}: drop the anchor of a ship the requester may pilot.
 *
 * <p>The ship is found only among the requester's own ships (owner, captain or crew), so "not yours" and "does not
 * exist" answer the same {@code NOT_OWNER}. The rule is {@link CrewRules#mayAnchor} with no operator pass (an
 * operator acts in game, never over the link), then the helm's own anchor path, which checks again. Online only.
 * At most {@link #PER_MINUTE} requests a minute per player; a repeated {@code requestId} gets the first answer back
 * without acting twice (the older name {@code request_id} still works). The rate windows and the request ids are session memory, dropped on erasure.
 */
public final class ShipLinkActions implements LinkActionHandler {

    /** Requests a player may make in a minute. */
    public static final int PER_MINUTE = 6;
    /** How long a request id is remembered, in milliseconds. */
    public static final long REQUEST_TTL_MS = 5 * 60_000L;
    /** Longest accepted request id. */
    public static final int MAX_REQUEST_ID = 64;
    /** Most request ids remembered at once. */
    static final int MAX_REMEMBERED = 1024;

    private record Remembered(LinkActionResult result, long at) {
    }

    private final ShipLinkSource source;
    private final LongSupplier clock;
    private final Map<UUID, Deque<Long>> windows = new HashMap<>();
    private final Map<String, Remembered> requests = new HashMap<>();

    public ShipLinkActions(ShipLinkSource source) {
        this(source, System::currentTimeMillis);
    }

    ShipLinkActions(ShipLinkSource source, LongSupplier clock) {
        this.source = source;
        this.clock = clock;
    }

    @Override
    public String moduleId() {
        return ShipLinkModule.MODULE_ID;
    }

    @Override
    public List<String> actionIds() {
        return ShipLinkModule.ACTIONS;
    }

    @Override
    public synchronized LinkActionResult execute(UUID playerId, String actionId, JsonObject params) {
        if (playerId == null || !ShipLinkModule.ACTION_ANCHOR.equals(actionId)) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION, "unknown action");
        }
        long now = clock.getAsLong();
        expire(now);
        String requestId = string(params, "requestId");
        if (requestId == null) {
            requestId = string(params, "request_id"); // the name before 0.1.0-beta.23
        }
        if (requestId != null && (requestId.isEmpty() || requestId.length() > MAX_REQUEST_ID)) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION, "bad requestId");
        }
        String key = requestId == null ? null : playerId + "|" + requestId;
        if (key != null) {
            Remembered seen = requests.get(key);
            if (seen != null) {
                return seen.result();
            }
        }
        if (!allow(playerId, now)) {
            return LinkActionResult.error(LinkActionResult.Error.ACTION_DISABLED, "too many requests");
        }
        LinkActionResult result = anchor(playerId, params);
        if (key != null && requests.size() < MAX_REMEMBERED) {
            requests.put(key, new Remembered(result, now));
        }
        return result;
    }

    private LinkActionResult anchor(UUID player, JsonObject params) {
        String handle = string(params, ShipLinkModule.PARAM_SHIP);
        if (handle == null || !ShipHandles.wellFormed(handle)) {
            return LinkActionResult.error(LinkActionResult.Error.VALIDATION, "ship handle required");
        }
        if (!source.online(player)) {
            return LinkActionResult.error(LinkActionResult.Error.PLAYER_OFFLINE_REQUIRED, "join the server first");
        }
        Optional<FleetView> ship = ShipHandles.resolve(FleetRules.visibleTo(source.ships(), player), handle);
        if (ship.isEmpty() || !CrewRules.mayAnchor(ship.get().crew(), player, false)) {
            return LinkActionResult.error(LinkActionResult.Error.NOT_OWNER, "not your ship");
        }
        ShipLinkSource.AnchorOutcome out = source.anchor(player, ship.get().id());
        return switch (out) {
            case ANCHORING, ALREADY_ANCHORED -> {
                JsonObject state = new JsonObject();
                state.addProperty("ship", handle);
                state.addProperty("anchor", out == ShipLinkSource.AnchorOutcome.ANCHORING ? "anchoring" : "anchored");
                yield LinkActionResult.ok(state);
            }
            case GONE -> LinkActionResult.error(LinkActionResult.Error.NOT_OWNER, "not your ship");
            case REFUSED -> LinkActionResult.error(LinkActionResult.Error.NOT_OWNER, "not allowed");
        };
    }

    private boolean allow(UUID player, long now) {
        Deque<Long> w = windows.computeIfAbsent(player, k -> new ArrayDeque<>());
        while (!w.isEmpty() && now - w.peekFirst() >= 60_000L) {
            w.pollFirst();
        }
        if (w.size() >= PER_MINUTE) {
            return false;
        }
        w.addLast(now);
        return true;
    }

    private void expire(long now) {
        for (Iterator<Remembered> it = requests.values().iterator(); it.hasNext();) {
            if (now - it.next().at() >= REQUEST_TTL_MS) {
                it.remove();
            }
        }
        windows.values().removeIf(w -> w.isEmpty() || now - w.peekLast() >= 60_000L);
    }

    /** Drops every trace of {@code player} (erasure). */
    public synchronized void forget(UUID player) {
        windows.remove(player);
        requests.keySet().removeIf(k -> k.startsWith(player + "|"));
    }

    /** Drops everything (a new server). */
    public synchronized void clear() {
        windows.clear();
        requests.clear();
    }

    private static String string(JsonObject params, String key) {
        if (params == null) {
            return null;
        }
        JsonElement e = params.get(key);
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
            return null;
        }
        return e.getAsString();
    }
}
