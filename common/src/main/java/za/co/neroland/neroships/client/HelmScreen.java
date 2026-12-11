package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.crew.ShipNames;

/**
 * The helm screen: the ship's name, size, state, weight and draft (with a warning when overloaded), and the bridge
 * buttons (wheel, anchor, moor, claim); for the owner also the name field, public boarding and a crew page to add
 * players by name and remove them. The client decides nothing: it draws the server's {@link ShipPayloads.HelmView}, sends the button index through vanilla's menu-button
 * packet and each edit as one {@link ShipPayloads.HelmEdit}; the server checks both. Client only.
 */
public class HelmScreen extends AbstractContainerScreen<HelmMenu> {

    private static final int W = 248;
    private static final int H = 196;
    private static final int PER_PAGE = 6;
    private static final int LIST_TOP = 64;
    private static final int PANEL = 0xF00D1322;
    private static final int EDGE = 0xFF26344F;
    private static final int ACCENT = 0xFF52D9F2;
    private static final int TEXT = 0xFFE6F2FF;
    private static final int SUBTLE = 0xFF93A4BF;
    private static final int WARN = 0xFFF2C94C;

    private ShipPayloads.HelmView view;
    private boolean crewPage;
    private int page;
    private String shape = "";
    private EditBox nameBox;
    private EditBox playerBox;
    private String nameText;
    private String playerText = "";

    public HelmScreen(HelmMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, W, H);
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
        }
    }

    private String shapeOf(ShipPayloads.HelmView v) {
        return v == null ? "" : v.flags() + "/" + v.captains().size() + "/" + v.crew().size() + "/" + crewPage + "/"
                + page;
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
        shape = shapeOf(view);
        if (view == null) {
            return;
        }
        int x = leftPos + 8;
        int y = topPos + 52;
        boolean command = view.has(ShipPayloads.HelmView.CAN_COMMAND);
        boolean manage = view.has(ShipPayloads.HelmView.CAN_MANAGE);
        if (!crewPage) {
            Button wheel = button(view.has(ShipPayloads.HelmView.YOU_PILOT) ? "neroships.helm.button.leave_wheel"
                    : "neroships.helm.button.take_wheel", x, y, 76, HelmMenu.BUTTON_WHEEL);
            wheel.active = command;
            boolean anchored = view.has(ShipPayloads.HelmView.ANCHORED) || view.has(ShipPayloads.HelmView.ANCHORING);
            Button anchor = button(anchored ? "neroships.helm.button.weigh" : "neroships.helm.button.anchor",
                    x + 80, y, 76, anchored ? HelmMenu.BUTTON_WEIGH : HelmMenu.BUTTON_ANCHOR);
            anchor.active = command;
            Button moor = button("neroships.helm.button.moor", x + 160, y, 72, HelmMenu.BUTTON_MOOR);
            moor.active = command;
            y += 24;
            if (!view.has(ShipPayloads.HelmView.OWNED)) {
                Button claim = button("neroships.helm.button.claim", x, y, 112, HelmMenu.BUTTON_CLAIM);
                claim.active = view.has(ShipPayloads.HelmView.CAN_CLAIM);
            }
            if (manage) {
                button(view.has(ShipPayloads.HelmView.PUBLIC_BOARDING) ? "neroships.helm.button.boarding_on"
                        : "neroships.helm.button.boarding_off", x, y, 148, HelmMenu.BUTTON_BOARDING);
                addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.crew"), b -> {
                    crewPage = true;
                    page = 0;
                    rebuildWidgets();
                }).bounds(x + 152, y, 80, 20).build());
                y += 26;
                nameBox = new EditBox(font, x, y, 156, 18, Component.translatable("neroships.helm.name"));
                nameBox.setMaxLength(ShipNames.MAX_LENGTH);
                nameBox.setValue(nameText == null ? "" : nameText);
                nameBox.setHint(Component.translatable("neroships.helm.name.hint"));
                nameBox.setResponder(t -> nameText = t);
                addRenderableWidget(nameBox);
                addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.rename"),
                        b -> edit(ShipPayloads.HelmEdit.RENAME, 0, nameBox.getValue()))
                        .bounds(x + 160, y - 1, 72, 20).build());
            }
        } else {
            addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.back"), b -> {
                crewPage = false;
                rebuildWidgets();
            }).bounds(x, topPos + 6, 52, 18).build());
            int by = topPos + 40;
            playerBox = new EditBox(font, x, by, 108, 18, Component.translatable("neroships.helm.player"));
            playerBox.setMaxLength(16);
            playerBox.setValue(playerText);
            playerBox.setHint(Component.translatable("neroships.helm.player.hint"));
            playerBox.setResponder(t -> playerText = t);
            addRenderableWidget(playerBox);
            addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.add_captain"),
                    b -> edit(ShipPayloads.HelmEdit.ADD_CAPTAIN, 0, playerBox.getValue()))
                    .bounds(x + 112, by - 1, 60, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.add_crew"),
                    b -> edit(ShipPayloads.HelmEdit.ADD_CREW, 0, playerBox.getValue()))
                    .bounds(x + 174, by - 1, 58, 20).build());
            List<Entry> entries = entries();
            int pages = Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
            page = Math.min(page, pages - 1);
            int ly = topPos + LIST_TOP;
            for (int i = page * PER_PAGE; i < Math.min(entries.size(), (page + 1) * PER_PAGE); i++) {
                Entry e = entries.get(i);
                addRenderableWidget(Button.builder(Component.translatable("neroships.helm.button.remove"),
                        b -> edit(e.captain ? ShipPayloads.HelmEdit.REMOVE_CAPTAIN : ShipPayloads.HelmEdit.REMOVE_CREW,
                                e.index, "")).bounds(x + 180, ly, 52, 14).build());
                ly += 16;
            }
            if (pages > 1) {
                Button prev = Button.builder(Component.literal("<"), b -> {
                    page--;
                    rebuildWidgets();
                }).bounds(x + 160, topPos + H - 22, 20, 16).build();
                prev.active = page > 0;
                addRenderableWidget(prev);
                Button next = Button.builder(Component.literal(">"), b -> {
                    page++;
                    rebuildWidgets();
                }).bounds(x + 212, topPos + H - 22, 20, 16).build();
                next.active = page < pages - 1;
                addRenderableWidget(next);
            }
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

    private Button button(String key, int x, int y, int w, int id) {
        return addRenderableWidget(Button.builder(Component.translatable(key), b -> {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }
        }).bounds(x, y, w, 20).build());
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

    @Override
    //? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    *///?}
        graphics.fill(leftPos, topPos, leftPos + W, topPos + H, PANEL);
        graphics.fill(leftPos, topPos, leftPos + W, topPos + 1, EDGE);
        graphics.fill(leftPos, topPos + H - 1, leftPos + W, topPos + H, EDGE);
        graphics.fill(leftPos, topPos, leftPos + 1, topPos + H, EDGE);
        graphics.fill(leftPos + W - 1, topPos, leftPos + W, topPos + H, EDGE);
        graphics.fill(leftPos, topPos, leftPos + W, topPos + 2, ACCENT);
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        if (view == null) {
            graphics.text(font, Component.translatable("neroships.helm.loading"), 8, 8, SUBTLE, false);
            return;
        }
        if (crewPage) {
            graphics.text(font, Component.translatable("neroships.helm.crew.title"), 66, 11, ACCENT, false);
            graphics.text(font, Component.translatable("neroships.helm.crew.counts", view.captains().size(),
                    view.crew().size()), 8, 28, SUBTLE, false);
            List<Entry> entries = entries();
            int ly = LIST_TOP;
            if (entries.isEmpty()) {
                graphics.text(font, Component.translatable("neroships.helm.crew.empty"), 8, ly + 3, SUBTLE, false);
            }
            for (int i = page * PER_PAGE; i < Math.min(entries.size(), (page + 1) * PER_PAGE); i++) {
                Entry e = entries.get(i);
                graphics.text(font, Component.translatable(e.captain ? Role.CAPTAIN.langKey() : Role.CREW.langKey()),
                        8, ly + 3, e.captain ? ACCENT : SUBTLE, false);
                graphics.text(font, Component.literal(e.name), 60, ly + 3, TEXT, false);
                ly += 16;
            }
        } else {
            Component name = view.name().isEmpty() ? Component.translatable("neroships.helm.unnamed")
                    : Component.literal(view.name());
            graphics.text(font, name, 8, 8, ACCENT, false);
            Component owner = !view.has(ShipPayloads.HelmView.OWNED) ? Component.translatable("neroships.helm.unowned")
                    : view.ownerName().isEmpty() ? Component.translatable("neroships.helm.owned")
                    : Component.translatable("neroships.helm.owned_by", view.ownerName());
            graphics.text(font, owner, 8, 20, SUBTLE, false);
            Role role = Role.values()[Math.min(view.role(), Role.values().length - 1)];
            graphics.text(font, Component.translatable("neroships.helm.your_role",
                    Component.translatable(role.langKey())), 140, 20, SUBTLE, false);
            String stateKey = view.has(ShipPayloads.HelmView.ANCHORED) ? "neroships.helm.state.anchored"
                    : view.has(ShipPayloads.HelmView.ANCHORING) ? "neroships.helm.state.anchoring"
                    : "neroships.helm.state.under_way";
            graphics.text(font, Component.translatable("neroships.helm.size", view.blocks(), view.size().x(),
                    view.size().y(), view.size().z()), 8, 32, TEXT, false);
            graphics.text(font, Component.translatable(stateKey), 140, 32, TEXT, false);
            if (view.tonnes() > 0) {
                graphics.text(font, Component.translatable("neroships.helm.weight",
                        String.format(Locale.ROOT, "%.1f", view.tonnes()),
                        String.format(Locale.ROOT, "%.2f", view.draft())), 8, 42, SUBTLE, false);
                String warning = view.has(ShipPayloads.HelmView.SINKING) ? "neroships.helm.sinking"
                        : view.has(ShipPayloads.HelmView.FLOODING) ? "neroships.helm.flooding"
                        : view.has(ShipPayloads.HelmView.OVERLOADED) ? "neroships.helm.overloaded" : null;
                if (warning != null) {
                    graphics.text(font, Component.translatable(warning), 140, 42, WARN, false);
                }
            }
        }
        graphics.textWithWordWrap(font, view.status(), 8, H - 20, crewPage ? 148 : W - 16, TEXT);
    }
}
