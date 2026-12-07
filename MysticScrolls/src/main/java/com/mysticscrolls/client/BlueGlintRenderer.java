package com.mysticscrolls.client;

import java.util.List;

import org.lwjgl.opengl.GL11;

import com.mysticscrolls.Power;
import com.mysticscrolls.ServerEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHandSide;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.model.pipeline.LightUtil;

public final class BlueGlintRenderer {

    private BlueGlintRenderer() {}

    public static boolean isWeaponChargedClient() {
        return ClientState.active == Power.LIGHTNING.getId() && ClientState.weaponTicks > 0;
    }

    public static void renderItemWithBlueGlint(ItemStack stack, EntityLivingBase entity, ItemCameraTransforms.TransformType transform) {
        if (stack.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        IBakedModel model = mc.getRenderItem().getItemModelWithOverrides(stack, entity.world, entity);

        GlStateManager.pushMatrix();
        model = ForgeHooksClient.handleCameraTransforms(model, transform, false);
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        // 1. Rendu normal 100% fidele de l'arme
        renderModelQuads(model, -1);

        // 2. Halo bleu electrique subtil autour de la lame (silhouette legere additive)
        float pulse = 1.035F + 0.015F * (float) Math.sin(Minecraft.getSystemTime() / 160.0D);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        GlStateManager.scale(pulse, pulse, 1.08F);
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);

        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.depthMask(false);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        // Contour bleu cyan translucide (alpha 0x42)
        renderModelQuads(model, 0x4220B8FF);

        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();

        GlStateManager.popMatrix();
    }

    private static void renderModelQuads(IBakedModel model, int color) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
        for (EnumFacing facing : EnumFacing.values()) {
            putQuads(buffer, model.getQuads(null, facing, 0L), color);
        }
        putQuads(buffer, model.getQuads(null, null, 0L), color);
        tessellator.draw();
    }

    private static void putQuads(BufferBuilder buffer, List<BakedQuad> quads, int color) {
        for (BakedQuad quad : quads) {
            LightUtil.renderQuadColor(buffer, quad, color);
        }
    }

    public static class LayerChargedWeapon implements LayerRenderer<EntityLivingBase> {
        private final RenderPlayer renderer;

        public LayerChargedWeapon(RenderPlayer renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            if (entity != Minecraft.getMinecraft().player || !isWeaponChargedClient()) return;
            ItemStack stack = entity.getHeldItemMainhand();
            if (!ServerEvents.isToolOrWeapon(stack)) return;

            GlStateManager.pushMatrix();
            if (entity.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }
            this.renderer.getMainModel().postRenderArm(0.0625F, EnumHandSide.RIGHT);
            GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0625F, 0.125F, -0.625F);
            renderItemWithBlueGlint(stack, entity, ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
