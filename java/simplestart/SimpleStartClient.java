package simplestart;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public class SimpleStartClient implements ClientModInitializer {
    private BrushPayload showing;
    private int timeLeft;

    @Override
    public void onInitializeClient() {
        MenuScreens.register(Leather.KILN_MENU, KilnScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlock(Leather.KILN, RenderType.cutout());
        // Tell the world when the sprint key (Ctrl) is held
        boolean[] sent = {false};
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                sent[0] = false;
                return;
            }
            boolean held = client.options.keySprint.isDown();
            if (held != sent[0] && ClientPlayNetworking.canSend(CtrlPayload.TYPE)) {
                ClientPlayNetworking.send(new CtrlPayload(held));
                sent[0] = held;
            }
        });
        BlockRenderLayerMap.INSTANCE.putBlock(Fire.RESIN, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(Fire.TINDER, RenderType.cutout());
        ClientPlayNetworking.registerGlobalReceiver(BrushPayload.TYPE, (payload, context) -> {
            showing = payload;
            timeLeft = 15;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || (timeLeft > 0 && --timeLeft == 0)) showing = null;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (showing == null || showing.stack().isEmpty() || context.consumers() == null) return;
            Minecraft client = Minecraft.getInstance();
            Direction face = showing.face();
            // Starts mostly inside the block and slides out with each stage
            double out = 0.42 + 0.05 * showing.stage();
            Vec3 camera = context.camera().getPosition();
            Vec3 at = Vec3.atCenterOf(showing.pos())
                    .add(face.getStepX() * out, face.getStepY() * out, face.getStepZ() * out);
            PoseStack matrices = context.matrixStack();
            matrices.pushPose();
            matrices.translate(at.x - camera.x, at.y - camera.y - 0.05, at.z - camera.z);
            if (face.getAxis() == Direction.Axis.X) matrices.mulPose(Axis.YP.rotationDegrees(90));
            matrices.scale(0.6F, 0.6F, 0.6F);
            client.getItemRenderer().renderStatic(showing.stack(), ItemDisplayContext.GROUND,
                    LevelRenderer.getLightColor(client.level, showing.pos().relative(face)),
                    OverlayTexture.NO_OVERLAY, matrices, context.consumers(), client.level, 0);
            matrices.popPose();
        });
    }
}
