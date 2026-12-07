package com.mysticscrolls.network;

import com.mysticscrolls.PlayerPowers;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketPossessInput implements IMessage {

    public float forward;
    public float strafe;
    public boolean jump;
    public boolean sneak;
    public float yaw;
    public float pitch;

    public PacketPossessInput() {}

    public PacketPossessInput(float forward, float strafe, boolean jump, boolean sneak, float yaw, float pitch) {
        this.forward = forward;
        this.strafe = strafe;
        this.jump = jump;
        this.sneak = sneak;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        forward = buf.readFloat();
        strafe = buf.readFloat();
        jump = buf.readBoolean();
        sneak = buf.readBoolean();
        yaw = buf.readFloat();
        pitch = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(forward);
        buf.writeFloat(strafe);
        buf.writeBoolean(jump);
        buf.writeBoolean(sneak);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
    }

    private static boolean isFlyingMob(Entity e) {
        return e instanceof EntityDragon || e instanceof EntityWither || e instanceof EntityBlaze
                || e instanceof EntityGhast || e instanceof EntityBat || e instanceof EntityVex;
    }

    public static class Handler implements IMessageHandler<PacketPossessInput, IMessage> {
        @Override
        public IMessage onMessage(final PacketPossessInput msg, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (!PlayerPowers.isPossessing(player)) return;
                Entity e = player.world.getEntityByID(PlayerPowers.getPossessedMobId(player));
                if (!(e instanceof EntityLiving) || !e.isEntityAlive()) return;
                EntityLiving mob = (EntityLiving) e;

                mob.stepHeight = 1.1F;
                mob.rotationYaw = msg.yaw;
                mob.rotationYawHead = msg.yaw;
                mob.renderYawOffset = msg.yaw;
                mob.rotationPitch = msg.pitch;

                float rad = msg.yaw * 0.017453292F;
                double sin = MathHelper.sin(rad);
                double cos = MathHelper.cos(rad);
                double speed = (mob instanceof EntityDragon) ? 0.65D : 0.34D;

                double mx = (msg.strafe * cos - msg.forward * sin) * speed;
                double mz = (msg.forward * cos + msg.strafe * sin) * speed;

                mob.motionX = mx;
                mob.motionZ = mz;

                if (isFlyingMob(mob)) {
                    mob.fallDistance = 0.0F;
                    if (msg.jump) {
                        mob.motionY = 0.35D;
                    } else if (msg.sneak) {
                        mob.motionY = -0.35D;
                    } else {
                        mob.motionY = 0.0D;
                    }
                    mob.setPositionAndRotation(mob.posX + mob.motionX, mob.posY + mob.motionY, mob.posZ + mob.motionZ, msg.yaw, msg.pitch);
                } else {
                    if (msg.jump && mob.onGround) {
                        mob.motionY = 0.48D;
                    }
                    mob.move(MoverType.SELF, mob.motionX, mob.motionY, mob.motionZ);
                }
                mob.velocityChanged = true;
            });
            return null;
        }
    }
}
