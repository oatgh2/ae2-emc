package com.ae2emc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import appeng.api.client.AEKeyRenderHandler;

import com.ae2emc.AE2Emc;
import com.ae2emc.emc.EmcKey;

/**
 * Client render handler for {@link EmcKey}: draws a 16x16 EMC icon in GUIs and a flat quad on block faces.
 */
@OnlyIn(Dist.CLIENT)
public class EmcKeyRenderHandler implements AEKeyRenderHandler<EmcKey> {
    public static final ResourceLocation TEXTURE = AE2Emc.id("textures/gui/emc.png");

    @Override
    public void drawInGui(Minecraft minecraft, GuiGraphics guiGraphics, int x, int y, EmcKey stack) {
        guiGraphics.blit(TEXTURE, x, y, 0, 0, 16, 16, 16, 16);
    }

    @Override
    public void drawOnBlockFace(PoseStack poseStack, MultiBufferSource buffers, EmcKey what, float scale,
            int combinedLight, Level level) {
        poseStack.pushPose();
        // Push it out of the block face a bit to avoid z-fighting
        poseStack.translate(0, 0, 0.01f);

        // Our texture is a standalone file (not in an atlas), so use an entity render type bound to it.
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        // Slightly smaller than the full area, like AE2's fluid rendering
        scale -= 0.05f;

        // y is flipped here
        float x0 = -scale / 2;
        float y0 = scale / 2;
        float x1 = scale / 2;
        float y1 = -scale / 2;

        Matrix4f transform = poseStack.last().pose();
        vertex(buffer, transform, x0, y1, 0f, 1f, combinedLight);
        vertex(buffer, transform, x1, y1, 1f, 1f, combinedLight);
        vertex(buffer, transform, x1, y0, 1f, 0f, combinedLight);
        vertex(buffer, transform, x0, y0, 0f, 0f, combinedLight);

        poseStack.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f transform, float x, float y, float u, float v,
            int light) {
        buffer.addVertex(transform, x, y, 0)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(0, 0, 1);
    }

    @Override
    public Component getDisplayName(EmcKey stack) {
        return stack.getDisplayName();
    }
}
