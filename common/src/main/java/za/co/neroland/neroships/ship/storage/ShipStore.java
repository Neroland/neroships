package za.co.neroland.neroships.ship.storage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.SeaLife;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.transfer.ShipJournal;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * NeroShips' one store (schema {@value #SCHEMA}): every ship record, each ship's home berth and route
 * ({@link Voyage}) and ferry settings ({@link Ferry}), both gone with their ship and its erased owner, the open transfer's journal entry (at most one), and
 * where the gallery fixture stands. Its only player data is each afloat ship's crew (game UUIDs of the owner,
 * captains and crew; never a name): kept while the ship is afloat, gone when it moors, and erased by
 * {@link #erase} through Core's player-data erasure ({@code data/ShipData}). Kept on the overworld and read through
 * Neroland Core's {@link SavedDataRecovery}, so a corrupt file never becomes a repeating crash. Server thread only.
 */
public final class ShipStore extends SavedData {

    public static final int SCHEMA = 2;
    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "ships");
    private static final String NAME = ID.toString();

    /**
     * Where the gallery was built, the ship it launched ({@code 0} when it launched none) and the ships of its fleet,
     * so {@code gallery clear} moors that ship back, removes the fleet and removes exactly the gallery.
     */
    public record GallerySite(String dimension, Cell origin, int ship, List<Integer> fleet) {
        public static final Codec<GallerySite> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(GallerySite::dimension),
                Cell.CODEC.fieldOf("origin").forGetter(GallerySite::origin),
                Codec.INT.optionalFieldOf("ship", 0).forGetter(GallerySite::ship),
                Codec.INT.listOf().optionalFieldOf("fleet", List.of()).forGetter(GallerySite::fleet))
                .apply(i, GallerySite::new));

        public GallerySite {
            fleet = List.copyOf(fleet);
        }

        /** A site with no fleet ships (yet). */
        public GallerySite(String dimension, Cell origin, int ship) {
            this(dimension, origin, ship, List.of());
        }

        /** This site with fleet ship {@code id} added. */
        public GallerySite withFleetShip(int id) {
            List<Integer> next = new ArrayList<>(fleet);
            next.add(id);
            return new GallerySite(dimension, origin, ship, next);
        }
    }

    /** One ship's saved voyage. */
    private record Route(int ship, Voyage voyage) {
        static final Codec<Route> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ship").forGetter(Route::ship),
                Voyage.CODEC.fieldOf("voyage").forGetter(Route::voyage))
                .apply(i, Route::new));
    }

    /** One ship's saved ferry settings. */
    private record Service(int ship, Ferry ferry) {
        static final Codec<Service> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ship").forGetter(Service::ship),
                Ferry.CODEC.fieldOf("ferry").forGetter(Service::ferry))
                .apply(i, Service::new));
    }

    /** A ship in the air or set down on land. */
    private record Flying(int ship, boolean landed) {
        static final Codec<Flying> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ship").forGetter(Flying::ship),
                Codec.BOOL.optionalFieldOf("landed", false).forGetter(Flying::landed))
                .apply(i, Flying::new));
    }

    /** What dangerous seas left on one ship. */
    private record Sea(int ship, SeaLife life) {
        static final Codec<Sea> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ship").forGetter(Sea::ship),
                SeaLife.MAP_CODEC.forGetter(Sea::life))
                .apply(i, Sea::new));
    }

    public static final Codec<ShipStore> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("schema", SCHEMA).forGetter(s -> SCHEMA),
            Codec.INT.optionalFieldOf("next_id", 1).forGetter(s -> s.nextId),
            ShipRecord.CODEC.listOf().optionalFieldOf("ships", List.of()).forGetter(s -> List.copyOf(s.ships.values())),
            ShipJournal.CODEC.optionalFieldOf("journal").forGetter(s -> Optional.ofNullable(s.journal)),
            GallerySite.CODEC.optionalFieldOf("gallery").forGetter(s -> Optional.ofNullable(s.gallery)),
            Route.CODEC.listOf().optionalFieldOf("voyages", List.of()).forGetter(ShipStore::routes),
            Service.CODEC.listOf().optionalFieldOf("ferries", List.of()).forGetter(ShipStore::services),
            Flying.CODEC.listOf().optionalFieldOf("flying", List.of()).forGetter(ShipStore::flying),
            Sea.CODEC.listOf().optionalFieldOf("seas", List.of()).forGetter(ShipStore::seaRows),
            Codec.INT.optionalFieldOf("pirates_sent", 0).forGetter(s -> s.piratesSent),
            Codec.INT.optionalFieldOf("pirates_beaten", 0).forGetter(s -> s.piratesBeaten))
            .apply(i, ShipStore::new));

    private int nextId = 1;
    private final Map<Integer, ShipRecord> ships = new TreeMap<>();
    private final Map<Integer, Voyage> voyages = new TreeMap<>();
    private final Map<Integer, Ferry> ferries = new TreeMap<>();
    /** Ships in the air or on land; a ship that is not here floats. */
    private final Map<Integer, Flight.Phase> flights = new TreeMap<>();
    /** Peace, hull damage and pirates; a ship that is not here has none of them. */
    private final Map<Integer, SeaLife> seas = new TreeMap<>();
    /** World totals: pirate ships that ever came, and those that were beaten. */
    private int piratesSent;
    private int piratesBeaten;
    private ShipJournal journal;
    private GallerySite gallery;

    public ShipStore() {
    }

    private ShipStore(int schema, int nextId, List<ShipRecord> ships, Optional<ShipJournal> journal,
            Optional<GallerySite> gallery, List<Route> voyages, List<Service> ferries, List<Flying> flying,
            List<Sea> seas, int piratesSent, int piratesBeaten) {
        this.piratesSent = piratesSent;
        this.piratesBeaten = piratesBeaten;
        this.nextId = Math.max(1, nextId);
        for (ShipRecord r : ships) {
            this.ships.put(r.id(), r);
            this.nextId = Math.max(this.nextId, r.id() + 1);
        }
        this.journal = journal.orElse(null);
        this.gallery = gallery.orElse(null);
        for (Route r : voyages) {
            if (this.ships.containsKey(r.ship())) {
                this.voyages.put(r.ship(), r.voyage());
            }
        }
        for (Service s : ferries) {
            if (this.ships.containsKey(s.ship())) {
                this.ferries.put(s.ship(), s.ferry());
            }
        }
        for (Flying f : flying) {
            if (this.ships.containsKey(f.ship())) {
                this.flights.put(f.ship(), f.landed() ? Flight.Phase.LANDED : Flight.Phase.AIRBORNE);
            }
        }
        for (Sea s : seas) {
            if (this.ships.containsKey(s.ship())) {
                this.seas.put(s.ship(), s.life());
            }
        }
    }

    private List<Sea> seaRows() {
        List<Sea> out = new ArrayList<>();
        seas.forEach((ship, life) -> out.add(new Sea(ship, life)));
        return out;
    }

    private List<Flying> flying() {
        List<Flying> out = new ArrayList<>();
        flights.forEach((ship, phase) -> out.add(new Flying(ship, phase == Flight.Phase.LANDED)));
        return out;
    }

    private List<Service> services() {
        List<Service> out = new ArrayList<>();
        ferries.forEach((ship, ferry) -> out.add(new Service(ship, ferry)));
        return out;
    }

    private List<Route> routes() {
        List<Route> out = new ArrayList<>();
        voyages.forEach((ship, voyage) -> out.add(new Route(ship, voyage)));
        return out;
    }

    /** The store, created lazily on the overworld and read through Core's recovery guard. */
    public static ShipStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), type(), ShipStore::new, NAME);
    }

    /** Writes every changed store on the overworld to disk now (the journal's durability points). */
    public static void saveNow(MinecraftServer server) {
        SavedDataCompat.saveNow(server.overworld());
    }

    /** The saved-data type (held in a nested class so plain-JVM tests never build it). */
    public static SavedDataType<ShipStore> type() {
        return Types.TYPE;
    }

    private static final class Types {
        static final SavedDataType<ShipStore> TYPE = SavedDataCompat.type(ID, ShipStore::new, CODEC);
    }

    // ---- ships ------------------------------------------------------------------------------------------------

    /** A fresh opaque id. */
    public int claimId() {
        setDirty();
        return nextId++;
    }

    /**
     * Ships ever launched in this world (ids handed out, pirate ships left out): the {@code neroships:ships_launched}
     * channel's value.
     */
    public int launches() {
        return nextId - 1 - piratesSent;
    }

    /** A fresh id for a pirate ship, which nobody launched. */
    public int claimPirateId() {
        piratesSent++;
        return claimId();
    }

    /** Counts a beaten pirate ship: the {@code neroships:pirates_beaten} channel's value. */
    public int countPirateBeaten() {
        setDirty();
        return ++piratesBeaten;
    }

    public Optional<ShipRecord> ship(int id) {
        return Optional.ofNullable(ships.get(id));
    }

    public Collection<ShipRecord> ships() {
        return Collections.unmodifiableCollection(ships.values());
    }

    /** The afloat ship with the lowest id (the proof sails one ship at a time). */
    public Optional<ShipRecord> firstAfloat() {
        return ships.values().stream().filter(r -> r.state() == ShipLifecycle.AFLOAT).findFirst();
    }

    public void put(ShipRecord record) {
        ships.put(record.id(), record);
        setDirty();
    }

    public void remove(int id) {
        voyages.remove(id);
        ferries.remove(id);
        flights.remove(id);
        seas.remove(id);
        if (ships.remove(id) != null) {
            setDirty();
        }
    }

    // ---- voyages ----------------------------------------------------------------------------------------------

    /** Ship {@code id}'s home berth and route; {@link Voyage#EMPTY} when it has none. */
    public Voyage voyage(int id) {
        return voyages.getOrDefault(id, Voyage.EMPTY);
    }

    /** Keeps {@code voyage} for ship {@code id} (nothing for a ship that is not stored). */
    public void setVoyage(int id, Voyage voyage) {
        if (!ships.containsKey(id) || voyage.equals(voyage(id))) {
            return;
        }
        if (voyage.isEmpty()) {
            voyages.remove(id);
        } else {
            voyages.put(id, voyage);
        }
        setDirty();
    }

    /** Ship {@code id}'s ferry settings; {@link Ferry#CLOSED} when it has none. */
    public Ferry ferry(int id) {
        return ferries.getOrDefault(id, Ferry.CLOSED);
    }

    /** Keeps {@code ferry} for ship {@code id} (nothing for a ship that is not stored). */
    public void setFerry(int id, Ferry ferry) {
        if (!ships.containsKey(id) || ferry.equals(ferry(id))) {
            return;
        }
        if (ferry.equals(Ferry.CLOSED)) {
            ferries.remove(id);
        } else {
            ferries.put(id, ferry);
        }
        setDirty();
    }

    /** Whether ship {@code id} floats, flies or stands on land. */
    public Flight.Phase phase(int id) {
        return flights.getOrDefault(id, Flight.Phase.WATER);
    }

    /** Keeps ship {@code id}'s phase of flight (nothing for a ship that is not stored). */
    public void setPhase(int id, Flight.Phase phase) {
        if (!ships.containsKey(id) || phase == phase(id)) {
            return;
        }
        if (phase == Flight.Phase.WATER) {
            flights.remove(id);
        } else {
            flights.put(id, phase);
        }
        setDirty();
    }

    /** Peace, hull damage and pirate state of ship {@code id}. */
    public SeaLife sea(int id) {
        return seas.getOrDefault(id, SeaLife.NONE);
    }

    /** Keeps {@code life} for ship {@code id} (nothing for a ship that is not stored). */
    public void setSea(int id, SeaLife life) {
        if (!ships.containsKey(id) || life.equals(sea(id))) {
            return;
        }
        if (life.plain()) {
            seas.remove(id);
        } else {
            seas.put(id, life);
        }
        setDirty();
    }

    /** Every ship with a pirate state, whatever its stage. */
    public List<ShipRecord> pirates() {
        List<ShipRecord> out = new ArrayList<>();
        seas.forEach((id, life) -> {
            if (life.pirate().isPresent()) {
                out.add(ships.get(id));
            }
        });
        return out;
    }

    /** The lowest first-layout plot index no record in {@code dimension} uses. */
    public int freePlotIndex(String dimension) {
        return freePlotIndex(dimension, PlotLayout.V1);
    }

    /** The lowest plot index of {@code layout} in {@code dimension} that no ship (or open transfer) uses. */
    public int freePlotIndex(String dimension, int layout) {
        Set<Integer> used = new HashSet<>();
        for (ShipRecord r : ships.values()) {
            if (r.dimension().equals(dimension) && r.layout() == layout) {
                used.add(r.plotIndex());
            }
        }
        for (ShipRecord r : journalShips()) {
            if (r.dimension().equals(dimension) && r.layout() == layout) {
                used.add(r.plotIndex());
            }
        }
        int i = 0;
        while (used.contains(i)) {
            i++;
        }
        return i;
    }

    // ---- journal ----------------------------------------------------------------------------------------------

    public Optional<ShipJournal> journal() {
        return Optional.ofNullable(journal);
    }

    /** Every ship record the open journal entry holds: the ship, and for a journey the ship at its destination. */
    private List<ShipRecord> journalShips() {
        if (journal == null) {
            return List.of();
        }
        return journal.target().map(t -> List.of(journal.ship(), t)).orElseGet(() -> List.of(journal.ship()));
    }

    public void setJournal(ShipJournal entry) {
        this.journal = entry;
        setDirty();
    }

    public void clearJournal() {
        this.journal = null;
        setDirty();
    }

    // ---- gallery ----------------------------------------------------------------------------------------------

    public Optional<GallerySite> gallery() {
        return Optional.ofNullable(gallery);
    }

    public void setGallery(GallerySite site) {
        this.gallery = site;
        setDirty();
    }

    // ---- player data ------------------------------------------------------------------------------------------

    /** Whether any record (the open journal entry's included) names {@code player}. */
    public boolean mentions(UUID player) {
        for (ShipRecord r : ships.values()) {
            if (r.crew().mentions(player)) {
                return true;
            }
        }
        return journalShips().stream().anyMatch(r -> r.crew().mentions(player));
    }

    /**
     * Erases {@code player} from every crew: taken off every list, and every ship they owned becomes unowned (and
     * claimable) with empty lists, no name, no home berth, no route and no ferry service. The open journal entry's
     * copy of the record is scrubbed the same way. Returns how many records changed.
     */
    public int erase(UUID player) {
        int changed = 0;
        for (ShipRecord r : new ArrayList<>(ships.values())) {
            if (r.crew().mentions(player)) {
                if (r.crew().roleOf(player) == za.co.neroland.neroships.ship.crew.Role.OWNER) {
                    voyages.remove(r.id());
                    ferries.remove(r.id());
                }
                ships.put(r.id(), erased(r, player));
                changed++;
            }
        }
        if (journalShips().stream().anyMatch(r -> r.crew().mentions(player))) {
            journal = journal.mapShips(r -> r.crew().mentions(player) ? erased(r, player) : r);
            changed++;
        }
        if (changed > 0) {
            setDirty();
        }
        return changed;
    }

    /** {@code ship} with {@code player} erased; a ship they owned also loses its name (the owner's own text). */
    private static ShipRecord erased(ShipRecord ship, UUID player) {
        boolean owner = ship.crew().roleOf(player) == za.co.neroland.neroships.ship.crew.Role.OWNER;
        ShipRecord out = ship.withCrew(ship.crew().erase(player));
        return owner ? out.withName("") : out;
    }

    /** Every afloat ship whose crew names {@code player}, by id. */
    public List<ShipRecord> shipsOf(UUID player) {
        List<ShipRecord> out = new ArrayList<>();
        for (ShipRecord r : ships.values()) {
            if (r.crew().mentions(player)) {
                out.add(r);
            }
        }
        return out;
    }

    /** Every record, copied (for iteration while records change). */
    public List<ShipRecord> snapshot() {
        return new ArrayList<>(ships.values());
    }
}
