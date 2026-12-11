package za.co.neroland.neroships.compat;

// Before 26.1 a container screen takes its size through imageWidth/imageHeight and draws its panel in renderBg(..);
// 26.1 passes the size to the constructor and calls extractBackground(..). On older lines the build points the
// screens at this base (see the renames in stonecutter.gradle.kts): their extractBackground(..) runs as the
// background pass and the inherited super.extractBackground(..) is a no-op. Compiled only below 26.1.
//? if <26.1 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class LegacyContainerScreen<T extends AbstractContainerMenu>
        extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<T> {

    protected LegacyContainerScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        this.inventoryLabelY = height - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        extractBackground(graphics, mouseX, mouseY, partialTick);
    }

    // The screens' panel pass; their call to the super version draws nothing here.
    public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
*///?}
