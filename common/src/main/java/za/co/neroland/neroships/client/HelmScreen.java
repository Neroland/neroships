package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.server.StarTravel;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.crew.ShipNames;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.star.StarChart;
import za.co.neroland.neroships.ship.voyage.Voyage;

import static za.co.neroland.neroships.client.HelmLayout.COLUMN;
import static za.co.neroland.neroships.client.HelmLayout.INNER;
import static za.co.neroland.neroships.client.HelmLayout.PAD;
import static za.co.neroland.neroships.client.HelmLayout.ROW;
import static za.co.neroland.neroships.client.HelmLayout.ROW_GAP;
import static za.co.neroland.neroships.client.HelmLayout.WIDTH;
import static za.co.neroland.neroships.client.HelmLayout.columnX;
import static za.co.neroland.neroships.client.HelmLayout.span;

/**
 * The helm screen, in the flat navy look of {@link HelmStyle} on the grid of {@link HelmLayout}: a header with the
 * ship's name and state chips, the owner and your role; tiles for blocks, size, weight and draft; the bridge buttons
 * (wheel, anchor, moor); for the ship's own people the route page (home berth, stops, course) and behind it the ferry
 * page (passengers and the fare, set by the owner); for the owner the name field, the visitors switch and the crew page; the claim button on a ship with no owner; and a footer with the last
 * outcome and Done. The panel is as tall as the rows shown. The client
 * decides nothing: it draws the server's {@link ShipPayloads.HelmView}, sends the button index through vanilla's
 * menu-button packet and each edit as one {@link ShipPayloads.HelmEdit}; the server checks both. Client only.
 */
public class HelmScreen extends AbstractContainerScreen<HelmMenu> {

    private enum Page { MAIN, CREW, ROUTE, FERRY, STARS }

    private ShipPayloads.HelmView view;
    private ShipPayloads.HelmRoute route;
    private ShipPayloads.HelmFerry ferry;
    private ShipPayloads.HelmStars stars;
    /** The Star Chart as it is laid out, and the body picked on it. */
    private StarChartLayout.Chart chart;
    private String chosenName;
    private StarChart.Kind chosenKind;
    private HelmStyle.Flat starGo;
    /** Whether a screen opened from a Chart Table has shown the Star Chart, which it does once. */
    private boolean fronted;
    private Page shown = Page.MAIN;
    private int page;
    private String shape = "";
    private EditBox nameBox;
    private EditBox playerBox;
    private HelmStyle.Flat renameButton;
    private String nameText;
    private String playerText = "";
    /** The panel's height for the rows shown (the container is made at the tallest). */
    private int panelHeight = HelmLayout.MAX_HEIGHT;
    /** Where the name and player fields' backgrounds are drawn, relative to the panel; empty width when hidden. */
    private int nameFieldX;
    private int nameFieldY;
    private int nameFieldW;
    private int playerFieldX;
    private int playerFieldY;
    private int playerFieldW;

    public HelmScreen(HelmMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HelmLayout.MAX_HEIGHT);
    }

    /** A fresh view arrived from the server. */
    void onView(ShipPayloads.HelmView next) {
        if (next.containerId() != menu.containerId) {
            return;
        }
        view = next;
        if (nameText == null) {
            nameText = next.name();
        }
        if (!shapeOf(next).equals(shape)) {
            rebuildWidgets();
        } else {
            updateRename();
        }
    }

    /** The ship's route arrived from the server. */
    void onRoute(ShipPayloads.HelmRoute next) {
        if (next.containerId() != menu.containerId) {
            return;
        }
        route = next;
        if (!shapeOf(view).equals(shape)) {
            rebuildWidgets();
        }
    }

    /** The ship's ferry settings arrived from the server. */
    void onFerry(ShipPayloads.HelmFerry next) {
        if (next.containerId() != menu.containerId) {
            return;
        }
        ferry = next;
        if (!shapeOf(view).equals(shape)) {
            rebuildWidgets();
        }
    }

    /** What the ship's Star Drives hold and where they reach arrived from the server. */
    void onStars(ShipPayloads.HelmStars next) {
        if (next.containerId() != menu.containerId) {
            return;
        }
        stars = next;
        if (!fronted && stars.front() && view != null) {
            fronted = true;
            shown = Page.STARS;
        }
        if (!shapeOf(view).equals(shape)) {
            rebuildWidgets();
        }
    }

    private String shapeOf(ShipPayloads.HelmView v) {
        return v == null ? "" : v.flags() + "/" + v.captains().size() + "/" + v.crew().size() + "/" + shown + "/"
                + page + "/" + (route == null ? "" : route.docked() + "/" + route.course() + "/"
                + route.home().map(ShipPayloads.RouteStop::cargo) + "/"
                + route.stops().stream().map(ShipPayloads.RouteStop::cargo).toList()) + "/"
                + (ferry == null ? "" : ferry.open() + "/" + ferry.fare() + "/" + ferry.maxFare() + "/" + ferry.choice()
                        + "/" + ferry.company())
                + "/" + (stars == null ? "" : stars.state() + "/" + stars.bodies());
    }

    private boolean has(int flag) {
        return view != null && view.has(flag);
    }

    @Override
    protected void init() {
        super.init();
        if (view == null) {
            view = ClientHelm.view(menu.containerId);
            if (view != null && nameText == null) {
                nameText = view.name();
            }
        }
        if (route == null) {
            route = ClientHelm.route(menu.containerId);
        }
        if (ferry == null) {
            ferry = ClientHelm.ferry(menu.containerId);
        }
        if (stars == null) {
            stars = ClientHelm.stars(menu.containerId);
        }
        if (!fronted && stars != null && stars.front() && view != null) {
            fronted = true;
            shown = Page.STARS;
        }
        shape = shapeOf(view);
        nameBox = null;
        playerBox = null;
        renameButton = null;
        nameFieldW = 0;
        playerFieldW = 0;
        if (view == null) {
            panelHeight = HelmLayout.mainHeight(0);
        } else if (shown != Page.MAIN) {
            panelHeight = HelmLayout.CREW_HEIGHT;
        } else {
            panelHeight = HelmLayout.mainHeight(shipRows());
        }
        topPos = (height - panelHeight) / 2;
        if (view == null) {
            return;
        }
        switch (shown) {
            case CREW -> initCrewPage();
            case ROUTE -> initRoutePage();
            case FERRY -> initFerryPage();
            case STARS -> initStarsPage();
            default -> initMainPage();
        }
        int footer = HelmLayout.footerY(shown != Page.MAIN ? HelmLayout.CREW_DIVIDER : footerDivider());
        addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), topPos + footer, COLUMN, ROW,
                Component.translatable("gui.done"), HelmStyle.Kind.NORMAL, b -> onClose()));
    }

    private int shipRows() {
        return HelmLayout.shipRows(has(ShipPayloads.HelmView.CAN_MANAGE), !has(ShipPayloads.HelmView.OWNED),
                has(ShipPayloads.HelmView.DANGEROUS_SEAS));
    }

    private int footerDivider() {
        return HelmLayout.footerDivider(shipRows());
    }

    private void initMainPage() {
        boolean command = has(ShipPayloads.HelmView.CAN_COMMAND);
        boolean manage = has(ShipPayloads.HelmView.CAN_MANAGE);
        int y = topPos + HelmLayout.BRIDGE_Y;
        menuButton(has(ShipPayloads.HelmView.YOU_PILOT) ? "neroships.helm.button.leave_wheel"
                : "neroships.helm.button.take_wheel", 0, 1, y, HelmMenu.BUTTON_WHEEL, HelmStyle.Kind.PRIMARY, command);
        boolean anchored = has(ShipPayloads.HelmView.ANCHORED) || has(ShipPayloads.HelmView.ANCHORING);
        menuButton(anchored ? "neroships.helm.button.weigh" : "neroships.helm.button.anchor", 1, 1, y,
                anchored ? HelmMenu.BUTTON_WEIGH : HelmMenu.BUTTON_ANCHOR, HelmStyle.Kind.NORMAL, command);
        menuButton("neroships.helm.button.moor", 2, 1, y, HelmMenu.BUTTON_MOOR, HelmStyle.Kind.NORMAL, command);
        if (route != null) {
            addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), topPos + HelmLayout.ROUTE_BUTTON_Y, COLUMN,
                    HelmLayout.SMALL_ROW, Component.translatable("neroships.helm.button.route"),
                    HelmStyle.Kind.NORMAL, b -> show(Page.ROUTE)));
        }
        y = topPos + HelmLayout.SHIP_Y;
        if (manage) {
            nameFieldX = columnX(0);
            nameFieldY = y - topPos;
            nameFieldW = span(2);
            nameBox = new EditBox(font, leftPos + nameFieldX + 5, y + 6, nameFieldW - 10, ROW - 6,
                    Component.translatable("neroships.helm.name"));
            nameBox.setBordered(false);
            nameBox.setTextColor(HelmStyle.TEXT);
            nameBox.setMaxLength(ShipNames.MAX_LENGTH);
            nameBox.setValue(nameText == null ? "" : nameText);
            nameBox.setHint(Component.translatable("neroships.helm.name.hint"));
            nameBox.setResponder(t -> {
                nameText = t;
                updateRename();
            });
            addRenderableWidget(nameBox);
            renameButton = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), y, COLUMN, ROW,
                    Component.translatable("neroships.helm.button.rename"), HelmStyle.Kind.NORMAL, b -> rename()));
            updateRename();
            y += ROW + ROW_GAP;
            boolean boarding = has(ShipPayloads.HelmView.PUBLIC_BOARDING);
            addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(0), y, span(2), ROW,
                    Component.translatable("neroships.helm.boarding"), HelmStyle.Kind.SWITCH, boarding,
                    b -> click(HelmMenu.BUTTON_BOARDING)));
            int people = view.captains().size() + view.crew().size();
            addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), y, COLUMN, ROW,
                    Component.translatable("neroships.helm.button.crew_count", people), HelmStyle.Kind.NORMAL,
                    b -> show(Page.CREW)));
            y += ROW + ROW_GAP;
            if (has(ShipPayloads.HelmView.DANGEROUS_SEAS)) {
                addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(0), y, span(3), ROW,
                        Component.translatable("neroships.helm.peace"), HelmStyle.Kind.SWITCH,
                        has(ShipPayloads.HelmView.PEACEFUL), b -> click(HelmMenu.BUTTON_PEACE)));
                y += ROW + ROW_GAP;
            }
        }
        if (!has(ShipPayloads.HelmView.OWNED)) {
            menuButton("neroships.helm.button.claim", 0, 2, y, HelmMenu.BUTTON_CLAIM, HelmStyle.Kind.NORMAL,
                    has(ShipPayloads.HelmView.CAN_CLAIM));
        }
    }

    private void show(Page next) {
        shown = next;
        page = 0;
        rebuildWidgets();
    }

    private void backButton(Page to) {
        addRenderableWidget(new HelmStyle.Flat(leftPos + WIDTH - PAD - 56, topPos + PAD - 2, 56,
                HelmLayout.SMALL_ROW, Component.translatable("neroships.helm.button.back"), HelmStyle.Kind.NORMAL,
                b -> show(to)));
    }

    /** One berth on the route page: the stop's place in {@link ShipPayloads.HelmRoute}, or {@code Voyage.HOME}. */
    private record Call(ShipPayloads.RouteStop stop, int index) {
    }

    private List<Call> calls() {
        List<Call> out = new ArrayList<>();
        if (route != null) {
            route.home().ifPresent(h -> out.add(new Call(h, Voyage.HOME)));
            for (int i = 0; i < route.stops().size(); i++) {
                out.add(new Call(route.stops().get(i), i));
            }
        }
        return out;
    }

    private void initRoutePage() {
        backButton(Page.MAIN);
        if (route == null) {
            return;
        }
        if (ferry != null) {
            addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), topPos + HelmLayout.FERRY_BUTTON_Y, COLUMN,
                    HelmLayout.SMALL_ROW, Component.translatable("neroships.helm.button.ferry"),
                    HelmStyle.Kind.NORMAL, b -> show(Page.FERRY)));
        }
        if (stars != null) {
            addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(1), topPos + HelmLayout.FERRY_BUTTON_Y, COLUMN,
                    HelmLayout.SMALL_ROW, Component.translatable("neroships.helm.button.stars"),
                    HelmStyle.Kind.NORMAL, b -> show(Page.STARS)));
        }
        boolean command = has(ShipPayloads.HelmView.CAN_COMMAND);
        int y = topPos + HelmLayout.CREW_ADD_Y;
        routeButton("neroships.helm.button.set_home", 0, y, ShipPayloads.HelmEdit.SET_HOME, 0,
                command && route.docked());
        routeButton("neroships.helm.button.add_stop", 1, y, ShipPayloads.HelmEdit.ADD_STOP, 0,
                command && route.docked() && route.stops().size() < Voyage.MAX_STOPS);
        routeButton("neroships.helm.button.clear_course", 2, y, ShipPayloads.HelmEdit.SET_COURSE, Voyage.NONE,
                command && route.course() != Voyage.NONE);
        List<Call> calls = calls();
        int pages = HelmLayout.pages(calls.size());
        page = Math.min(page, pages - 1);
        int ly = topPos + HelmLayout.CREW_LIST_Y;
        for (Call c : calls.subList(page * HelmLayout.PER_PAGE,
                Math.min(calls.size(), (page + 1) * HelmLayout.PER_PAGE))) {
            HelmStyle.Flat go = addRenderableWidget(new HelmStyle.Flat(leftPos + HelmLayout.ROUTE_SAIL_X, ly + 1,
                    HelmLayout.ROUTE_SAIL_W, 14, Component.translatable("neroships.helm.button.sail_to"),
                    HelmStyle.Kind.NORMAL, b -> edit(ShipPayloads.HelmEdit.SET_COURSE, c.index, "")));
            go.active = command && route.course() != c.index;
            String cargo = c.stop.cargo().id();
            HelmStyle.Flat order = addRenderableWidget(new HelmStyle.Flat(leftPos + HelmLayout.ROUTE_CARGO_X, ly + 1,
                    HelmLayout.ROUTE_CARGO_W, 14, Component.translatable("neroships.helm.cargo." + cargo),
                    HelmStyle.Kind.NORMAL, b -> edit(ShipPayloads.HelmEdit.STOP_CARGO, c.index, "")));
            order.active = command;
            order.setTooltip(Tooltip.create(Component.translatable("neroships.helm.cargo." + cargo + ".tooltip")));
            HelmStyle.Flat remove = addRenderableWidget(new HelmStyle.Flat(leftPos + HelmLayout.ROUTE_REMOVE_X, ly + 1,
                    HelmLayout.ROUTE_REMOVE_W, 14, Component.translatable("neroships.helm.button.remove_stop"),
                    HelmStyle.Kind.NORMAL, b -> edit(ShipPayloads.HelmEdit.REMOVE_STOP, c.index, "")));
            remove.setTooltip(Tooltip.create(Component.translatable("neroships.helm.button.remove_stop.tooltip")));
            remove.active = command;
            ly += HelmLayout.LIST_ROW;
        }
        pager(pages);
    }

    private void routeButton(String key, int column, int y, int op, int index, boolean active) {
        HelmStyle.Flat b = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(column), y, COLUMN, ROW,
                Component.translatable(key), HelmStyle.Kind.NORMAL, x -> edit(op, index, "")));
        b.active = active;
    }

    private void initFerryPage() {
        backButton(Page.ROUTE);
        if (ferry == null) {
            return;
        }
        boolean manage = has(ShipPayloads.HelmView.CAN_MANAGE);
        boolean open = ferry.open();
        HelmStyle.Flat carry = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(0),
                topPos + HelmLayout.FERRY_SWITCH_Y, span(3), ROW, Component.translatable("neroships.helm.ferry.carry"),
                HelmStyle.Kind.SWITCH, open, b -> edit(ShipPayloads.HelmEdit.FERRY_OPEN, open ? 0 : 1, "")));
        carry.active = manage;
        for (int i = 0; i < HelmLayout.FERRY_STEPS.length; i++) {
            int step = HelmLayout.FERRY_STEPS[i];
            int next = HelmLayout.fareAfter(ferry.fare(), step, ferry.maxFare());
            HelmStyle.Flat b = addRenderableWidget(new HelmStyle.Flat(leftPos + HelmLayout.ferryStepX(i),
                    topPos + HelmLayout.FERRY_FARE_Y, HelmLayout.FERRY_STEP_W, ROW,
                    Component.literal((step > 0 ? "+" : "") + step), HelmStyle.Kind.NORMAL,
                    x -> edit(ShipPayloads.HelmEdit.FERRY_FARE, next, "")));
            b.active = manage && next != ferry.fare();
        }
        if (ferry.choice()) {
            HelmStyle.Flat payee = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(1),
                    topPos + HelmLayout.FERRY_PAYEE_Y, span(2), HelmLayout.FERRY_PAYEE_H, ferry.company().isEmpty()
                            ? Component.translatable("neroships.helm.ferry.payee.you")
                            : Component.literal(ferry.company()), HelmStyle.Kind.NORMAL,
                    b -> edit(ShipPayloads.HelmEdit.FERRY_PAYEE, 0, "")));
            payee.setTooltip(Tooltip.create(Component.translatable("neroships.helm.ferry.payee.tooltip")));
        }
    }

    private boolean starState(StarTravel.State state) {
        return stars != null && stars.state() == state.ordinal();
    }

    private void initStarsPage() {
        backButton(Page.ROUTE);
        starGo = null;
        if (stars == null) {
            return;
        }
        List<StarChart.Body> bodies = stars.bodies();
        chart = StarChartLayout.lay(bodies, INNER, HelmLayout.STARS_CHART_H);
        if (chosen() == null) {
            choose(StarBodyButton.first(bodies));
        }
        for (int i = 0; i < bodies.size(); i++) {
            StarChart.Body body = bodies.get(i);
            if (body.status() != StarChart.Status.NONE) {
                addRenderableWidget(new StarBodyButton(leftPos + PAD, topPos + HelmLayout.STARS_CHART_Y,
                        chart.spots().get(i), body, () -> body.equals(chosen()), b -> choose(body)));
            }
        }
        boolean leaving = starState(StarTravel.State.LEAVING);
        starGo = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), topPos + HelmLayout.STARS_INFO_Y,
                COLUMN, ROW, Component.translatable(leaving ? "neroships.helm.button.star_stay"
                        : "neroships.helm.button.star_go"), HelmStyle.Kind.PRIMARY, b -> {
                    if (leaving) {
                        edit(ShipPayloads.HelmEdit.STAR_STAY, 0, "");
                    } else if (chosen() != null) {
                        edit(ShipPayloads.HelmEdit.STAR_GO, 0, chosen().key());
                    }
                }));
        choose(chosen());
    }

    /** The body picked on the Star Chart, or null. Found by its name, so a fresh chart keeps it. */
    private StarChart.Body chosen() {
        return stars == null || chosenName == null ? null : stars.bodies().stream()
                .filter(b -> b.status() != StarChart.Status.NONE && b.name().equals(chosenName)
                        && b.kind() == chosenKind).findFirst().orElse(null);
    }

    private void choose(StarChart.Body body) {
        chosenName = body == null ? null : body.name();
        chosenKind = body == null ? null : body.kind();
        if (starGo != null) {
            starGo.active = has(ShipPayloads.HelmView.CAN_COMMAND) && (starState(StarTravel.State.LEAVING)
                    || starState(StarTravel.State.READY) && body != null
                    && body.status() == StarChart.Status.REACHABLE);
        }
    }

    private void initCrewPage() {
        backButton(Page.MAIN);
        int y = topPos + HelmLayout.CREW_ADD_Y;
        playerFieldX = columnX(0);
        playerFieldY = HelmLayout.CREW_ADD_Y;
        playerFieldW = COLUMN;
        playerBox = new EditBox(font, leftPos + playerFieldX + 5, y + 6, playerFieldW - 10, ROW - 6,
                Component.translatable("neroships.helm.player"));
        playerBox.setBordered(false);
        playerBox.setTextColor(HelmStyle.TEXT);
        playerBox.setMaxLength(16);
        playerBox.setValue(playerText);
        playerBox.setHint(Component.translatable("neroships.helm.player.hint"));
        playerBox.setResponder(t -> playerText = t);
        addRenderableWidget(playerBox);
        addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(1), y, COLUMN, ROW,
                Component.translatable("neroships.helm.button.add_captain"), HelmStyle.Kind.NORMAL,
                b -> edit(ShipPayloads.HelmEdit.ADD_CAPTAIN, 0, playerBox.getValue())));
        addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(2), y, COLUMN, ROW,
                Component.translatable("neroships.helm.button.add_crew"), HelmStyle.Kind.NORMAL,
                b -> edit(ShipPayloads.HelmEdit.ADD_CREW, 0, playerBox.getValue())));
        List<Entry> entries = entries();
        int pages = HelmLayout.pages(entries.size());
        page = Math.min(page, pages - 1);
        int ly = topPos + HelmLayout.CREW_LIST_Y;
        for (int i = page * HelmLayout.PER_PAGE; i < Math.min(entries.size(), (page + 1) * HelmLayout.PER_PAGE);
                i++) {
            Entry e = entries.get(i);
            addRenderableWidget(new HelmStyle.Flat(leftPos + HelmLayout.REMOVE_X, ly + 1, HelmLayout.REMOVE_W, 14,
                    Component.translatable("neroships.helm.button.remove"), HelmStyle.Kind.NORMAL,
                    b -> edit(e.captain ? ShipPayloads.HelmEdit.REMOVE_CAPTAIN : ShipPayloads.HelmEdit.REMOVE_CREW,
                            e.index, "")));
            ly += HelmLayout.LIST_ROW;
        }
        pager(pages);
    }

    private void pager(int pages) {
        if (pages > 1) {
            int centre = leftPos + WIDTH / 2;
            int py = topPos + HelmLayout.CREW_PAGER_Y;
            HelmStyle.Flat prev = addRenderableWidget(new HelmStyle.Flat(centre - 60, py, 20, 16,
                    Component.literal("<"), HelmStyle.Kind.NORMAL, b -> {
                        page--;
                        rebuildWidgets();
                    }));
            prev.active = page > 0;
            HelmStyle.Flat next = addRenderableWidget(new HelmStyle.Flat(centre + 40, py, 20, 16,
                    Component.literal(">"), HelmStyle.Kind.NORMAL, b -> {
                        page++;
                        rebuildWidgets();
                    }));
            next.active = page < pages - 1;
        }
    }

    private record Entry(String name, boolean captain, int index) {
    }

    private List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        if (view == null) {
            return out;
        }
        for (int i = 0; i < view.captains().size(); i++) {
            out.add(new Entry(view.captains().get(i), true, i));
        }
        for (int i = 0; i < view.crew().size(); i++) {
            out.add(new Entry(view.crew().get(i), false, i));
        }
        return out;
    }

    /** A grid button that sends {@code id} through vanilla's menu-button packet. */
    private void menuButton(String key, int column, int columns, int y, int id, HelmStyle.Kind kind,
            boolean active) {
        HelmStyle.Flat b = addRenderableWidget(new HelmStyle.Flat(leftPos + columnX(column), y, span(columns), ROW,
                Component.translatable(key), kind, x -> click(id)));
        b.active = active;
    }

    private void click(int id) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void updateRename() {
        if (renameButton != null && view != null) {
            renameButton.active = HelmLayout.canRename(nameText, view.name());
        }
    }

    private void rename() {
        if (nameBox != null && view != null && HelmLayout.canRename(nameBox.getValue(), view.name())) {
            edit(ShipPayloads.HelmEdit.RENAME, 0, nameBox.getValue());
        }
    }

    private void edit(int op, int index, String text) {
        String t = text == null ? "" : text;
        if (t.length() > ShipPayloads.HelmEdit.MAX_TEXT) {
            t = t.substring(0, ShipPayloads.HelmEdit.MAX_TEXT);
        }
        Services.NETWORK.sendToServer(new ShipPayloads.HelmEdit(menu.containerId, op, index, t));
        if (op == ShipPayloads.HelmEdit.ADD_CAPTAIN || op == ShipPayloads.HelmEdit.ADD_CREW) {
            playerText = "";
            if (playerBox != null) {
                playerBox.setValue("");
            }
        }
    }

    /** The text field that has the focus and takes typing, if any. */
    private EditBox typingBox() {
        if (nameBox != null && nameBox.canConsumeInput()) {
            return nameBox;
        }
        return playerBox != null && playerBox.canConsumeInput() ? playerBox : null;
    }

    /**
     * Enter in the name field renames; while a field takes typing, every other key but Escape and Tab goes to it, so
     * the inventory key types a letter instead of closing the screen.
     */
    //? if >=1.21.9 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        EditBox box = typingBox();
        if (box == null || key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_TAB) {
            return super.keyPressed(event);
        }
        if (box == nameBox && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            rename();
            return true;
        }
        box.keyPressed(event);
        return true;
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        EditBox box = typingBox();
        if (box == null || key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_TAB) {
            return super.keyPressed(key, scanCode, modifiers);
        }
        if (box == nameBox && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            rename();
            return true;
        }
        box.keyPressed(key, scanCode, modifiers);
        return true;
    }
    *///?}

    // The panel is as tall as its rows, so a click below it is outside even though the container is made taller.
    //? if >=26.4 {
    @Override
    protected boolean hasClickedOutside(double mx, double my) {
        return outside(mx, my);
    }
    //?} else if >=1.21.9 {
    /*@Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top) {
        return outside(mx, my);
    }
    *///?} else {
    /*@Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return outside(mx, my);
    }
    *///?}

    private boolean outside(double mx, double my) {
        return mx < leftPos || my < topPos || mx >= leftPos + WIDTH || my >= topPos + panelHeight;
    }

    @Override
    //? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    *///?}
        int x = leftPos;
        int y = topPos;
        HelmStyle.frame(graphics, x, y, WIDTH, panelHeight, HelmStyle.PANEL, HelmStyle.EDGE);
        graphics.fill(x, y, x + WIDTH, y + 2, HelmStyle.ACCENT);
        if (nameBox != null && nameFieldW > 0) {
            HelmStyle.field(graphics, x + nameFieldX, y + nameFieldY, nameFieldW, ROW, nameBox.isFocused());
        }
        if (playerBox != null && playerFieldW > 0) {
            HelmStyle.field(graphics, x + playerFieldX, y + playerFieldY, playerFieldW, ROW, playerBox.isFocused());
        }
        if (view != null && shown == Page.STARS && stars != null && chart != null
                && chart.spots().size() == stars.bodies().size()) {
            StarBodyButton.sky(graphics, chart, stars.bodies(), x + PAD, y + HelmLayout.STARS_CHART_Y);
        }
        if (view != null && (shown == Page.CREW || shown == Page.ROUTE)) {
            int all = shown == Page.CREW ? entries().size() : calls().size();
            int rows = Math.min(HelmLayout.PER_PAGE, all - page * HelmLayout.PER_PAGE);
            for (int i = 0; i < rows; i++) {
                if (i % 2 == 1) {
                    int ry = y + HelmLayout.CREW_LIST_Y + i * HelmLayout.LIST_ROW;
                    graphics.fill(x + PAD, ry, x + PAD + INNER, ry + HelmLayout.LIST_ROW, 0x14FFFFFF);
                }
            }
        }
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        if (view == null) {
            graphics.text(font, Component.translatable("neroships.helm.loading"), PAD, PAD, HelmStyle.SUBTLE, false);
            return;
        }
        switch (shown) {
            case CREW -> labelsCrew(graphics);
            case ROUTE -> labelsRoute(graphics);
            case FERRY -> labelsFerry(graphics);
            case STARS -> labelsStars(graphics);
            default -> labelsMain(graphics);
        }
        footer(graphics, shown != Page.MAIN ? HelmLayout.CREW_DIVIDER : footerDivider());
    }

    private void labelsMain(GuiGraphicsExtractor graphics) {
        // Header: chips at the right, then the name at 1.5x in the room left.
        HelmLayout.Chip state = HelmLayout.stateChip(has(ShipPayloads.HelmView.ANCHORED),
                has(ShipPayloads.HelmView.ANCHORING), has(ShipPayloads.HelmView.FLOODING),
                has(ShipPayloads.HelmView.SINKING));
        int right = WIDTH - PAD;
        int chipY = HelmLayout.HEADER_Y;
        right = drawChip(graphics, state, right, chipY);
        if (HelmLayout.overloadChip(has(ShipPayloads.HelmView.OVERLOADED), has(ShipPayloads.HelmView.SINKING))) {
            right = drawChip(graphics, HelmLayout.Chip.OVERLOADED, right - 4, chipY);
        }
        String name = view.name().isEmpty() ? Component.translatable("neroships.helm.unnamed").getString()
                : view.name();
        int nameRoom = (int) ((right - 6 - PAD) / 1.5f);
        HelmStyle.text(graphics, font, HelmLayout.ellipsize(name, nameRoom, font::width), PAD, HelmLayout.HEADER_Y,
                HelmStyle.ACCENT, 1.5f);

        // Owner on the left, your role on the right.
        Role role = Role.values()[Math.min(view.role(), Role.values().length - 1)];
        String roleName = Component.translatable(role.langKey()).getString();
        String you = Component.translatable("neroships.helm.your_role", "").getString();
        int roleWidth = font.width(roleName);
        int youX = WIDTH - PAD - roleWidth - font.width(you);
        graphics.text(font, you, youX, HelmLayout.SUBTITLE_Y, HelmStyle.SUBTLE, false);
        graphics.text(font, roleName, WIDTH - PAD - roleWidth, HelmLayout.SUBTITLE_Y,
                role == Role.OWNER || role == Role.CAPTAIN ? HelmStyle.ACCENT : HelmStyle.SUBTLE, false);
        Component owner = !has(ShipPayloads.HelmView.OWNED) ? Component.translatable("neroships.helm.unowned")
                : view.ownerName().isEmpty() ? Component.translatable("neroships.helm.owned")
                : Component.translatable("neroships.helm.owned_by", view.ownerName());
        HelmStyle.fitted(graphics, font, owner.getString(), PAD, HelmLayout.SUBTITLE_Y, youX - PAD - 8,
                HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
        HelmStyle.divider(graphics, PAD, HelmLayout.DIVIDER_1, INNER);

        // Stat tiles: blocks | size (two columns); weight | draft (two columns).
        int wide = span(2);
        int draftRoom = route == null ? wide : COLUMN;
        int row1 = HelmLayout.STATS_Y;
        int row2 = HelmLayout.STATS_Y + HelmLayout.TILE;
        tile(graphics, "neroships.helm.caption.blocks", String.format(Locale.ROOT, "%,d", view.blocks()),
                columnX(0), row1, COLUMN, HelmStyle.TEXT);
        HelmLayout.Dimensions d = HelmLayout.dimensions(view.size().x(), view.size().y(), view.size().z());
        String worded = Component.translatable("neroships.helm.size.words", d.length(), d.beam(), d.height())
                .getString();
        if (HelmLayout.compactSize(font.width(worded), wide)) {
            tile(graphics, "neroships.helm.caption.size_compact", Component.translatable("neroships.helm.size.compact",
                    d.length(), d.beam(), d.height()).getString(), columnX(1), row1, wide, HelmStyle.TEXT);
        } else {
            tile(graphics, "neroships.helm.caption.size", worded, columnX(1), row1, wide, HelmStyle.TEXT);
        }
        if (view.tonnes() > 0) {
            boolean heavy = has(ShipPayloads.HelmView.OVERLOADED);
            tile(graphics, "neroships.helm.caption.weight", Component.translatable("neroships.helm.tonnes",
                    String.format(Locale.ROOT, "%,.1f", view.tonnes())).getString(), columnX(0), row2, COLUMN,
                    heavy ? HelmStyle.WARN : HelmStyle.TEXT);
            tile(graphics, "neroships.helm.caption.draft", Component.translatable("neroships.helm.draft_value",
                    String.format(Locale.ROOT, "%.2f", view.draft())).getString(), columnX(1), row2,
                    draftRoom, HelmStyle.TEXT);
        } else {
            String weighing = Component.translatable("neroships.helm.weighing").getString();
            tile(graphics, "neroships.helm.caption.weight", weighing, columnX(0), row2, COLUMN, HelmStyle.SUBTLE);
            tile(graphics, "neroships.helm.caption.draft", weighing, columnX(1), row2, draftRoom, HelmStyle.SUBTLE);
        }
        HelmStyle.divider(graphics, PAD, HelmLayout.DIVIDER_2, INNER);

        HelmStyle.caption(graphics, font, Component.translatable("neroships.helm.caption.bridge"), PAD,
                HelmLayout.BRIDGE_CAPTION_Y);
        if (shipRows() > 0) {
            HelmStyle.caption(graphics, font, Component.translatable("neroships.helm.caption.ship"), PAD,
                    HelmLayout.SHIP_CAPTION_Y);
        }
    }

    /** Draws a chip whose right edge is {@code right}; returns its left edge. */
    private int drawChip(GuiGraphicsExtractor graphics, HelmLayout.Chip chip, int right, int y) {
        String text = Component.translatable(chip.key()).getString();
        int left = right - HelmStyle.chipWidth(font, text);
        HelmStyle.chip(graphics, font, text, left, y, chip.fill(), chip.text());
        return left;
    }

    private void tile(GuiGraphicsExtractor graphics, String captionKey, String value, int x, int y, int w,
            int color) {
        HelmStyle.caption(graphics, font, Component.translatable(captionKey), x, y);
        HelmStyle.fitted(graphics, font, value, x, y + HelmLayout.TILE_VALUE, w, color, HelmStyle.Align.LEFT);
    }

    private void labelsCrew(GuiGraphicsExtractor graphics) {
        HelmStyle.text(graphics, font, Component.translatable("neroships.helm.crew.title").getString(), PAD,
                HelmLayout.HEADER_Y, HelmStyle.ACCENT, 1.5f);
        String captains = Component.translatable("neroships.helm.crew.chip.captains", view.captains().size())
                .getString();
        HelmStyle.chip(graphics, font, captains, PAD, HelmLayout.CREW_CHIPS_Y, HelmStyle.SLATE, HelmStyle.ACCENT);
        String crew = Component.translatable("neroships.helm.crew.chip.crew", view.crew().size()).getString();
        HelmStyle.chip(graphics, font, crew, PAD + HelmStyle.chipWidth(font, captains) + 4, HelmLayout.CREW_CHIPS_Y,
                HelmStyle.SLATE, HelmStyle.TEXT);
        HelmStyle.divider(graphics, PAD, HelmLayout.CREW_ADD_Y - 5, INNER);
        List<Entry> entries = entries();
        int ly = HelmLayout.CREW_LIST_Y;
        if (entries.isEmpty()) {
            graphics.text(font, Component.translatable("neroships.helm.crew.empty"), PAD + 4, ly + 4,
                    HelmStyle.SUBTLE, false);
        }
        int nameX = PAD + 60;
        int removeX = HelmLayout.REMOVE_X;
        for (int i = page * HelmLayout.PER_PAGE; i < Math.min(entries.size(), (page + 1) * HelmLayout.PER_PAGE);
                i++) {
            Entry e = entries.get(i);
            HelmStyle.fitted(graphics, font, Component.translatable(e.captain ? Role.CAPTAIN.langKey()
                    : Role.CREW.langKey()).getString(), PAD + 4, ly + 4, nameX - PAD - 8,
                    e.captain ? HelmStyle.ACCENT : HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
            HelmStyle.fitted(graphics, font, e.name, nameX, ly + 4, removeX - nameX - 6, HelmStyle.TEXT,
                    HelmStyle.Align.LEFT);
            ly += HelmLayout.LIST_ROW;
        }
        pagerLabel(graphics, HelmLayout.pages(entries.size()));
    }

    private void labelsRoute(GuiGraphicsExtractor graphics) {
        HelmStyle.text(graphics, font, Component.translatable("neroships.helm.route.title").getString(), PAD,
                HelmLayout.HEADER_Y, HelmStyle.ACCENT, 1.5f);
        if (route == null) {
            return;
        }
        if (route.freight() > 0) {
            HelmStyle.fitted(graphics, font, Component.translatable("neroships.helm.route.freight", route.freight())
                    .getString(), columnX(1), HelmLayout.HEADER_Y + 3, COLUMN, HelmStyle.TEXT, HelmStyle.Align.LEFT);
        }
        String here = !route.docked() ? Component.translatable("neroships.helm.route.chip.not_docked").getString()
                : route.berth().isEmpty() ? Component.translatable("neroships.helm.route.chip.docked").getString()
                : Component.translatable("neroships.helm.route.chip.docked_at", route.berth()).getString();
        HelmStyle.chip(graphics, font, HelmLayout.ellipsize(here, (stars == null ? span(2) : COLUMN) - HelmStyle.chipWidth(font, ""), font::width),
                PAD, HelmLayout.CREW_CHIPS_Y, HelmStyle.SLATE, route.docked() ? HelmStyle.ACCENT : HelmStyle.SUBTLE);
        HelmStyle.divider(graphics, PAD, HelmLayout.CREW_ADD_Y - 5, INNER);
        List<Call> calls = calls();
        int ly = HelmLayout.CREW_LIST_Y;
        if (calls.isEmpty()) {
            for (String line : HelmLayout.wrap(Component.translatable("neroships.helm.route.empty").getString(),
                    INNER - 8, 3, font::width)) {
                graphics.text(font, line, PAD + 4, ly + 4, HelmStyle.SUBTLE, false);
                ly += 10;
            }
            return;
        }
        for (Call c : calls.subList(Math.min(calls.size(), page * HelmLayout.PER_PAGE),
                Math.min(calls.size(), (page + 1) * HelmLayout.PER_PAGE))) {
            boolean course = route.course() == c.index;
            HelmStyle.fitted(graphics, font, c.index == Voyage.HOME
                    ? Component.translatable("neroships.helm.route.home").getString() : Integer.toString(c.index + 1),
                    PAD + 4, ly + 4, HelmLayout.ROUTE_NAME_X - PAD - 8, course ? HelmStyle.ACCENT : HelmStyle.SUBTLE,
                    HelmStyle.Align.LEFT);
            String name = c.stop.name().isEmpty()
                    ? Component.translatable("neroships.pilot.panel.berth").getString() : c.stop.name();
            HelmStyle.fitted(graphics, font, name, HelmLayout.ROUTE_NAME_X, ly + 4,
                    HelmLayout.ROUTE_WAY_X - HelmLayout.ROUTE_NAME_X - 6, course ? HelmStyle.ACCENT : HelmStyle.TEXT,
                    HelmStyle.Align.LEFT);
            HelmStyle.fitted(graphics, font, way(c.stop).getString(), HelmLayout.ROUTE_WAY_X, ly + 4,
                    HelmLayout.ROUTE_CARGO_X - HelmLayout.ROUTE_WAY_X - 4,
                    c.stop.gone() ? HelmStyle.WARN : HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
            ly += HelmLayout.LIST_ROW;
        }
        pagerLabel(graphics, HelmLayout.pages(calls.size()));
    }

    private void labelsFerry(GuiGraphicsExtractor graphics) {
        HelmStyle.text(graphics, font, Component.translatable("neroships.helm.ferry.title").getString(), PAD,
                HelmLayout.HEADER_Y, HelmStyle.ACCENT, 1.5f);
        if (ferry == null) {
            return;
        }
        HelmStyle.chip(graphics, font, Component.translatable(ferry.running() ? "neroships.helm.ferry.chip.running"
                : "neroships.helm.ferry.chip.not_running").getString(), PAD, HelmLayout.CREW_CHIPS_Y, HelmStyle.SLATE,
                ferry.running() ? HelmStyle.ACCENT : HelmStyle.SUBTLE);
        HelmStyle.divider(graphics, PAD, HelmLayout.CREW_ADD_Y - 5, INNER);
        int fare = Math.min(ferry.fare(), ferry.maxFare());
        HelmStyle.fitted(graphics, font, (fare == 0 ? Component.translatable("neroships.helm.ferry.fare.free")
                : Component.translatable("neroships.helm.ferry.fare", String.format(Locale.ROOT, "%,d", fare)))
                .getString(), PAD, HelmLayout.FERRY_FARE_Y + 6, COLUMN, HelmStyle.TEXT, HelmStyle.Align.LEFT);
        String next = !ferry.bound() ? Component.translatable("neroships.helm.ferry.no_course").getString()
                : ferry.next().isEmpty() ? Component.translatable("neroships.pilot.panel.berth").getString()
                : ferry.next();
        int y = HelmLayout.FERRY_FACTS_Y;
        y = fact(graphics, "neroships.helm.ferry.next", next, y);
        y = fact(graphics, "neroships.helm.ferry.passengers", Integer.toString(ferry.passengers()), y);
        fact(graphics, "neroships.helm.ferry.tickets", Integer.toString(ferry.tickets()), y);
        if (ferry.choice()) {
            HelmStyle.fitted(graphics, font, Component.translatable("neroships.helm.ferry.payee").getString(), PAD,
                    HelmLayout.FERRY_PAYEE_Y + 4, COLUMN, HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
        }
        int hy = ferry.choice() ? HelmLayout.FERRY_HINT_LOW_Y : HelmLayout.FERRY_HINT_Y;
        for (String line : HelmLayout.wrap(Component.translatable(ferry.currency() ? "neroships.helm.ferry.hint"
                : "neroships.helm.ferry.hint.no_currency").getString(), INNER, HelmLayout.FERRY_HINT_LINES,
                font::width)) {
            graphics.text(font, line, PAD, hy, HelmStyle.SUBTLE, false);
            hy += 10;
        }
    }

    private static String world(String name, boolean literal) {
        return literal ? name : Component.translatable(name).getString();
    }

    private void labelsStars(GuiGraphicsExtractor graphics) {
        HelmStyle.text(graphics, font, Component.translatable("neroships.helm.stars.title").getString(), PAD,
                HelmLayout.HEADER_Y, HelmStyle.ACCENT, 1.5f);
        if (stars == null) {
            return;
        }
        StarTravel.State state = StarTravel.State.values()[Math.min(stars.state(),
                StarTravel.State.values().length - 1)];
        String said = switch (state) {
            case READY -> Component.translatable("neroships.helm.stars.state.ready").getString();
            case NOT_FLYING -> Component.translatable("neroships.helm.stars.state.not_flying").getString();
            case TOO_LOW -> Component.translatable("neroships.helm.stars.state.too_low", stars.value()).getString();
            case LOW_ENERGY -> Component.translatable("neroships.helm.stars.state.low_energy").getString();
            case LEAVING -> Component.translatable("neroships.helm.stars.state.leaving",
                    world(stars.bound(), stars.boundLiteral()), stars.value()).getString();
        };
        // While she counts down there is nothing to say about the charge, and the state gets the whole row.
        boolean leaving = state == StarTravel.State.LEAVING;
        HelmStyle.chip(graphics, font, HelmLayout.ellipsize(said,
                (leaving ? INNER : HelmLayout.STARS_STATE_W) - HelmStyle.chipWidth(font, ""), font::width),
                PAD, HelmLayout.CREW_CHIPS_Y, HelmStyle.SLATE,
                state == StarTravel.State.READY || leaving ? HelmStyle.ACCENT
                        : HelmStyle.WARN);
        if (!leaving) {
            HelmStyle.fitted(graphics, font, Component.translatable("neroships.helm.stars.charge", stars.charge(),
                    stars.cost()).getString(), PAD + HelmLayout.STARS_STATE_W + 6, HelmLayout.CREW_CHIPS_Y + 2,
                    INNER - HelmLayout.STARS_STATE_W - 6,
                    state == StarTravel.State.LOW_ENERGY ? HelmStyle.WARN : HelmStyle.SUBTLE, HelmStyle.Align.RIGHT);
        }
        if (chart == null || chart.spots().size() != stars.bodies().size()) {
            return;
        }
        StarBodyButton.names(graphics, font, chart, stars.bodies(), chosen(), PAD, HelmLayout.STARS_CHART_Y, INNER,
                HelmLayout.STARS_CHART_H);
        StarChart.Body body = chosen();
        if (body == null) {
            return;
        }
        int ty = HelmLayout.STARS_INFO_Y;
        HelmStyle.fitted(graphics, font, StarBodyButton.name(body), PAD, ty, span(2), HelmStyle.TEXT,
                HelmStyle.Align.LEFT);
        String about = StarBodyButton.about(body);
        List<String> lines = HelmLayout.wrap(about, span(2), 2, font::width);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), PAD, ty + 11 + i * 10,
                    body.airless() && body.status() == StarChart.Status.REACHABLE ? HelmStyle.WARN : HelmStyle.SUBTLE,
                    false);
        }
    }

    /** One "label, value" line of the ferry page; returns the next line's y. */
    private int fact(GuiGraphicsExtractor graphics, String key, String value, int y) {
        HelmStyle.fitted(graphics, font, Component.translatable(key).getString(), PAD, y, COLUMN, HelmStyle.SUBTLE,
                HelmStyle.Align.LEFT);
        HelmStyle.fitted(graphics, font, value, columnX(1), y, span(2), HelmStyle.TEXT, HelmStyle.Align.LEFT);
        return y + HelmLayout.FERRY_FACT;
    }

    /** How far a berth is and in which direction, or why that is not said. */
    private static Component way(ShipPayloads.RouteStop stop) {
        if (stop.gone()) {
            return Component.translatable("neroships.helm.route.gone");
        }
        if (!stop.world().isEmpty()) {
            return Component.translatable(stop.world());
        }
        return Component.translatable("neroships.helm.route.way",
                String.format(Locale.ROOT, "%,d", Math.round(stop.distance())),
                Component.translatable(Compass.pointKey(stop.bearing())));
    }

    private void pagerLabel(GuiGraphicsExtractor graphics, int pages) {
        if (pages > 1) {
            String label = Component.translatable("neroships.helm.page", page + 1, pages).getString();
            graphics.text(font, label, WIDTH / 2 - font.width(label) / 2, HelmLayout.CREW_PAGER_Y + 4,
                    HelmStyle.SUBTLE, false);
        }
    }

    /** The footer: a divider, the last outcome (or a hint) at the left, Done at the right. */
    private void footer(GuiGraphicsExtractor graphics, int divider) {
        HelmStyle.divider(graphics, PAD, divider, INNER);
        int y = HelmLayout.footerY(divider);
        int w = span(2);
        String status = view.status().getString();
        if (status.isBlank()) {
            HelmStyle.fitted(graphics, font, Component.translatable("neroships.helm.hint").getString(), PAD, y + 6,
                    w, HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
            return;
        }
        List<String> lines = HelmLayout.wrap(status, w, HelmLayout.STATUS_LINES, font::width);
        int ty = lines.size() == 1 ? y + 6 : y + 1;
        for (String line : lines) {
            graphics.text(font, line, PAD, ty, HelmStyle.TEXT, false);
            ty += 10;
        }
    }
}
