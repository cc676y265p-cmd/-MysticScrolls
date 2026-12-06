// RenderVoidEntities.java
package com.mysticscrolls.client;

import com.mysticscrolls.entity.EntityVoidOrb;
import com.mysticscrolls.entity.EntityVoidSingularity;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public final class RenderVoidEntities {

    public static class Orb extends Render<EntityVoidOrb> {
        public Orb(RenderManager manager) { super(manager); }

        @Override
        public void doRender(EntityVoidOrb entity, double x, double y, double z, float entityYaw, float partialTicks) {
            float radius = 0.20F + entity.getCharge() * 0.35F;
            GlStateManager.pushMatrix();
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.disableCull();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

            double cy = y + entity.height * 0.5D;
            BeamAndChargeRenderer.drawSphere(x, cy, z, radius * 0.65F, 0.03F, 0.01F, 0.06F, 0.98F);
            BeamAndChargeRenderer.drawSphere(x, cy, z, radius, 0.65F, 0.20F, 0.98F, 0.55F);

            GlStateManager.enableCull();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityVoidOrb entity) { return null; }
    }

    public static class Singularity extends Render<EntityVoidSingularity> {
        public Singularity(RenderManager manager) { super(manager); }

        @Override
        public void doRender(EntityVoidSingularity entity, double x, double y, double z, float entityYaw, float partialTicks) {
            float pulse = 1.0F + 0.12F * (float) Math.sin((entity.ticksExisted + partialTicks) * 0.5F);
            GlStateManager.pushMatrix();
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.disableCull();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

            double cy = y + 0.5D;
            BeamAndChargeRenderer.drawSphere(x, cy, z, 0.55F * pulse, 0.01F, 0.0F, 0.03F, 1.0F);
            BeamAndChargeRenderer.drawSphere(x, cy, z, 0.85F * pulse, 0.58F, 0.15F, 0.95F, 0.42F);

            GlStateManager.enableCull();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityVoidSingularity entity) { return null; }
    }
}
