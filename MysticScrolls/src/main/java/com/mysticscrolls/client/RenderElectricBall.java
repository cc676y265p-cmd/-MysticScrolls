package com.mysticscrolls.client;

import com.mysticscrolls.entity.EntityElectricBall;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderElectricBall extends Render<EntityElectricBall> {

    public RenderElectricBall(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityElectricBall entity, double x, double y, double z, float entityYaw, float partialTicks) {
        float charge = entity.getCharge();
        float pulse = 1.0F + 0.08F * (float) Math.sin((entity.ticksExisted + partialTicks) * 0.9F);
        float radius = (0.18F + charge * 0.34F) * pulse;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        double cy = y + entity.height * 0.5D;
        // Noyau blanc intense
        BeamAndChargeRenderer.drawSphere(x, cy, z, radius * 0.58F, 1.0F, 1.0F, 1.0F, 0.96F);
        // Halo externe bleu electrique
        BeamAndChargeRenderer.drawSphere(x, cy, z, radius, 0.15F, 0.72F, 1.0F, 0.55F);

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityElectricBall entity) {
        return null;
    }
}
