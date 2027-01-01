package simplestart;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

// Uses the game's own furnace artwork
public class KilnScreen extends AbstractContainerScreen<KilnMenu> {
    private static final ResourceLocation BACK = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final ResourceLocation FLAME = ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    private static final ResourceLocation ARROW = ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    public KilnScreen(KilnMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACK, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.burning()) {
            int height = Mth.ceil(menu.flame() * 13) + 1;
            graphics.blitSprite(FLAME, 14, 14, 0, 14 - height, leftPos + 56, topPos + 50 - height, 14, height);
        }
        graphics.blitSprite(ARROW, 24, 16, 0, 0, leftPos + 79, topPos + 34, Mth.ceil(menu.arrow() * 24), 16);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
