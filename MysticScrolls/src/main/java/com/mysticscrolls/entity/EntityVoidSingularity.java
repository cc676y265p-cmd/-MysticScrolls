package com.mysticscrolls.entity;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

public class EntityVoidSingularity extends Entity {

    private UUID ownerId;

    public EntityVoidSingularity(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.noClip = true;
    }

    public EntityVoidSingularity(World world, EntityPlayer owner) {
        this(world);
        this.ownerId = owner.getUniqueID();
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            for (int i = 0; i < 4; i++) {
                double angle = (this.ticksExisted * 0.4D) + i * (Math.PI / 2.0D);
                double r = 2.5D;
                this.world.spawnParticle(EnumParticleTypes.PORTAL,
                        this.posX + Math.cos(angle) * r,
                        this.posY + (this.rand.nextDouble() - 0.5D),
                        this.posZ + Math.sin(angle) * r,
                        -Math.cos(angle) * 0.5D, 0.0D, -Math.sin(angle) * 0.5D);
            }
            return;
        }

        if (this.ticksExisted > 100) { // 5 secondes
            this.setDead();
            return;
        }

        EntityPlayer owner = (ownerId != null) ? this.world.getPlayerEntityByUUID(ownerId) : null;
        AxisAlignedBB pullZone = this.getEntityBoundingBox().grow(7.5D);
        for (EntityLivingBase target : this.world.getEntitiesWithinAABB(EntityLivingBase.class, pullZone)) {
            if (target == owner) continue;
            double dx = this.posX - target.posX;
            double dy = (this.posY + 0.5D) - target.posY;
            double dz = this.posZ - target.posZ;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.1D;

            target.motionX += (dx / dist) * 0.22D;
            target.motionY += (dy / dist) * 0.18D;
            target.motionZ += (dz / dist) * 0.22D;
            target.velocityChanged = true;

            if (this.ticksExisted % 15 == 0 && dist < 3.0D) {
                target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, owner), 4.0F);
                target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
            }
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        if (compound.hasUniqueId("owner")) this.ownerId = compound.getUniqueId("owner");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        if (this.ownerId != null) compound.setUniqueId("owner", this.ownerId);
    }
}
