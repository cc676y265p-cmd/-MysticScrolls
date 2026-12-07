package com.mysticscrolls.client;

import org.lwjgl.opengl.GL11;

import com.mysticscrolls.Power;
import com.mysticscrolls.entity.EntityInfectedCocoon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

public class RenderInfectedCocoon extends Render<EntityInfectedCocoon> {

    public RenderInfectedCocoon(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityInfectedCocoon entity, double x, double y, double z, float entityYaw, float partialTicks) {
        float pulse = 1.0F + 0.04F * (float) Math.sin((entity.ticksExisted + partialTicks) * 0.25F);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + 0.95D, z);
        GlStateManager.scale(0.65F * pulse, 1.15F, 0.65F * pulse);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();

        BeamAndChargeRenderer.drawSphere(0.0D, 0.0D, 0.0D, 0.78F, 0.06F, 0.02F, 0.06F, 0.96F);
        BeamAndChargeRenderer.drawSphere(0.0D, 0.0D, 0.0D, 0.88F, 0.65F, 0.05F, 0.12F, 0.35F);

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityInfectedCocoon entity) {
        return null;
    }

    /** Dessine deux yeux rouges lumineux plaqués proprement sur le visage du joueur infecté. */
    public static class LayerInfectedEyes implements LayerRenderer<EntityLivingBase> {
        private final RenderPlayer renderer;

        public LayerInfectedEyes(RenderPlayer renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            if (entity != Minecraft.getMinecraft().player || ClientState.active != Power.INFECTION.getId()) {
                return;
            }
            GlStateManager.pushMatrix();
            if (entity.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }
            this.renderer.getMainModel().bipedHead.postRender(0.0625F);

            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.disableCull();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

            // Yeux rouges nets plaques sur la face avant du skin (z = -0.252)
            drawEyeQuad(-0.145D, -0.255D, -0.252D, -0.055D, -0.215D);
            drawEyeQuad(0.055D, -0.255D, -0.252D, 0.145D, -0.215D);

            GlStateManager.enableCull();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    /** Dessine les yeux rouges lumineux devant la tete d'un mob ou boss possede. */
    public static void renderPossessedMobEyes(EntityLivingBase mob, double x, double y, double z, float partialTicks) {
        float yaw = mob.prevRotationYawHead + (mob.rotationYawHead - mob.prevRotationYawHead) * partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + mob.getEyeHeight(), z);
        GlStateManager.rotate(-yaw, 0.0F, 1.0F, 0.0F);

        double forward = Math.max(0.32D, mob.width * 0.48D);
        double spread = Math.max(0.11D, mob.width * 0.18D);
        double eyeSize = Math.max(0.045D, mob.width * 0.06D);

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        drawEyeQuad(-spread - eyeSize, -eyeSize * 0.6D, forward, -spread + eyeSize, eyeSize * 0.6D);
        drawEyeQuad(spread - eyeSize, -eyeSize * 0.6D, forward, spread + eyeSize, eyeSize * 0.6D);

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void drawEyeQuad(double x1, double y1, double z, double x2, double y2) {
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(x1, y1, z).color(1.0F, 0.06F, 0.06F, 1.0F).endVertex();
        buf.pos(x2, y1, z).color(1.0F, 0.06F, 0.06F, 1.0F).endVertex();
        buf.pos(x2, y2, z).color(1.0F, 0.18F, 0.18F, 1.0F).endVertex();
        buf.pos(x1, y2, z).color(1.0F, 0.18F, 0.18F, 1.0F).endVertex();
        tess.draw();
    }
}
