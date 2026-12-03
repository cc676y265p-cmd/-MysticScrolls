package com.mysticscrolls.client;

import com.mysticscrolls.entity.EntityElectricBall;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** La sphere n'a pas de modele : elle est dessinee uniquement avec des particules (voir EntityElectricBall). */
public class RenderElectricBall extends Render<EntityElectricBall> {

    public RenderElectricBall(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityElectricBall entity, double x, double y, double z, float entityYaw, float partialTicks) {
        // rien a dessiner
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityElectricBall entity) {
        return null;
    }
}
