package com.mysticscrolls.entity;

import com.mysticscrolls.ModPotions;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Sphere d'electricite lancee par le joueur. Plus elle est chargee, plus elle fait de degats. */
public class EntityElectricBall extends EntityThrowable {

    private float charge = 0.0F; // 0.0 a 1.0

    public EntityElectricBall(World world) {
        super(world);
    }

    public EntityElectricBall(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public void setCharge(float charge) {
        this.charge = charge;
    }

    @Override
    protected float getGravityVelocity() {
        return 0.0F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            for (int i = 0; i < 4; i++) {
                double ox = (this.rand.nextDouble() - 0.5D) * 0.4D;
                double oy = (this.rand.nextDouble() - 0.5D) * 0.4D;
                double oz = (this.rand.nextDouble() - 0.5D) * 0.4D;
                this.world.spawnParticle(EnumParticleTypes.END_ROD, this.posX + ox, this.posY + oy, this.posZ + oz, 0.0D, 0.0D, 0.0D);
            }
            this.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, this.posX, this.posY, this.posZ,
                    (this.rand.nextDouble() - 0.5D) * 0.3D, (this.rand.nextDouble() - 0.5D) * 0.3D, (this.rand.nextDouble() - 0.5D) * 0.3D);
        } else if (this.ticksExisted > 60) {
            this.setDead();
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (this.world.isRemote) {
            return;
        }
        EntityLivingBase thrower = this.getThrower();
        float damage = 4.0F + this.charge * 8.0F;
        double radius = 2.0D + this.charge * 2.0D;
        int duration = 100 + (int) (this.charge * 100.0F);

        AxisAlignedBB box = this.getEntityBoundingBox().grow(radius);
        for (EntityLivingBase target : this.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (target == thrower) {
                continue;
            }
            target.attackEntityFrom(DamageSource.causeThrownDamage(this, thrower), damage);
            target.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, duration, 0));
        }

        WorldServer ws = (WorldServer) this.world;
        ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, this.posX, this.posY, this.posZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        ws.spawnParticle(EnumParticleTypes.END_ROD, this.posX, this.posY, this.posZ, 40, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.15D);
        ws.spawnParticle(EnumParticleTypes.CRIT_MAGIC, this.posX, this.posY, this.posZ, 30, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.3D);
        this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 1.0F, 1.4F);
        this.setDead();
    }
}
