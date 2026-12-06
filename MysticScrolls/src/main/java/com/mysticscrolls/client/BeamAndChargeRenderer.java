package com.mysticscrolls.client;

import org.lwjgl.opengl.GL11;

import com.mysticscrolls.Power;
import com.mysticscrolls.network.PacketBeam;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;

public final class BeamAndChargeRenderer {

    private BeamAndChargeRenderer() {}

    public static void renderWorldEffects(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null) return;

        double camX = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        double camY = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        double camZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;

        GlStateManager.pushMatrix();
        GlStateManager.translate(-camX, -camY, -camZ);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        // 1. Sphere en cours de chargement devant le joueur (maintien de [R])
        if (ClientState.sphereCharge > 0) {
            float progress = ClientState.sphereCharge / 40.0F;
            Vec3d eye = player.getPositionEyes(partialTicks);
            Vec3d look = player.getLook(partialTicks);
            Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();
            Vec3d handPos = eye.add(look.scale(1.05D)).add(right.scale(0.32D)).add(0.0D, -0.22D, 0.0D);

            float radius = 0.07F + progress * 0.28F;
            if (ClientState.active == Power.LIGHTNING.getId()) {
                drawSphere(handPos.x, handPos.y, handPos.z, radius * 0.55F, 1.0F, 1.0F, 1.0F, 0.95F);
                drawSphere(handPos.x, handPos.y, handPos.z, radius, 0.15F, 0.72F, 1.0F, 0.55F);
            } else if (ClientState.active == Power.VOID.getId()) {
                drawSphere(handPos.x, handPos.y, handPos.z, radius * 0.65F, 0.04F, 0.01F, 0.08F, 0.98F);
                drawSphere(handPos.x, handPos.y, handPos.z, radius, 0.65F, 0.20F, 0.95F, 0.55F);
            }
        }

        // 2. Faisceaux laser 3D actifs
        for (ClientState.ActiveBeam beam : ClientState.BEAMS) {
            float alpha = Math.min(1.0F, (beam.ticksLeft - partialTicks) / (float) beam.maxTicks);
            if (alpha <= 0.0F) continue;
            if (beam.type == PacketBeam.TYPE_LIGHTNING) {
                drawBeam(beam.start, beam.end, 0.10F * alpha, 1.0F, 1.0F, 1.0F, 0.95F * alpha);
                drawBeam(beam.start, beam.end, 0.26F * alpha, 0.15F, 0.72F, 1.0F, 0.45F * alpha);
            } else {
                drawBeam(beam.start, beam.end, 0.11F * alpha, 0.05F, 0.01F, 0.10F, 0.95F * alpha);
                drawBeam(beam.start, beam.end, 0.28F * alpha, 0.68F, 0.22F, 0.98F, 0.50F * alpha);
            }
        }

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    public static void drawSphere(double cx, double cy, double cz, float radius, float r, float g, float b, float a) {
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        int stacks = 12;
        int slices = 16;

        for (int i = 0; i < stacks; i++) {
            double lat0 = Math.PI * (-0.5D + (double) i / stacks);
            double z0 = Math.sin(lat0) * radius;
            double zr0 = Math.cos(lat0) * radius;

            double lat1 = Math.PI * (-0.5D + (double) (i + 1) / stacks);
            double z1 = Math.sin(lat1) * radius;
            double zr1 = Math.cos(lat1) * radius;

            buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int j = 0; j <= slices; j++) {
                double lng = 2.0D * Math.PI * (double) j / slices;
                double x = Math.cos(lng);
                double y = Math.sin(lng);

                buf.pos(cx + x * zr0, cy + z0, cz + y * zr0).color(r, g, b, a).endVertex();
                buf.pos(cx + x * zr1, cy + z1, cz + y * zr1).color(r, g, b, a).endVertex();
            }
            tess.draw();
        }
    }

    private static void drawBeam(Vec3d start, Vec3d end, float radius, float r, float g, float b, float a) {
        Vec3d dir = end.subtract(start);
        double len = dir.length();
        if (len < 0.01D) return;
        Vec3d forward = dir.normalize();
        Vec3d up = Math.abs(forward.y) > 0.95D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
        Vec3d side1 = forward.crossProduct(up).normalize().scale(radius);
        Vec3d side2 = forward.crossProduct(side1).normalize().scale(radius);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        int sides = 8;
        buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= sides; i++) {
            double angle = 2.0D * Math.PI * i / sides;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3d offset = side1.scale(cos).add(side2.scale(sin));

            buf.pos(start.x + offset.x, start.y + offset.y, start.z + offset.z).color(r, g, b, a).endVertex();
            buf.pos(end.x + offset.x, end.y + offset.y, end.z + offset.z).color(r, g, b, a).endVertex();
        }
        tess.draw();
    }
}
