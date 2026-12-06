// RenderInfectedCocoon.java
package com.mysticscrolls.client;

import com.mysticscrolls.Power;
import com.mysticscrolls.entity.EntityInfectedCocoon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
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

        // Cocon noir organique avec aura rouge sombre
        BeamAndChargeRenderer.drawSphere(0.0D, 0.0D, 0.0D, 0.78F, 0.05F, 0.02F, 0.05F, 0.96F);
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

    /** Dessine les yeux rouges lumineux sur le joueur noir quand le pouvoir Infection est actif. */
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
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

            // Oeil gauche et oeil droit rouge vif sur le devant de la tete
            BeamAndChargeRenderer.drawSphere(-0.11D, -0.25D, -0.26D, 0.045F, 1.0F, 0.08F, 0.08F, 1.0F);
            BeamAndChargeRenderer.drawSphere(0.11D, -0.25D, -0.26D, 0.045F, 1.0F, 0.08F, 0.08F, 1.0F);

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
}
