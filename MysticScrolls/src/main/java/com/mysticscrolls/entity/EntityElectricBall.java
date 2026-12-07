package com.mysticscrolls.entity;

import com.mysticscrolls.ModPotions;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.SoundEvents;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityElectricBall extends EntityThrowable {

    private static final DataParameter<Float> CHARGE = EntityDataManager.createKey(EntityElectricBall.class, DataSerializers.FLOAT);

    public EntityElectricBall(World world) {
        super(world);
    }

    public EntityElectricBall(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CHARGE, 0.2F);
    }

    public void setCharge(float charge) {
        this.dataManager.set(CHARGE, charge);
    }

    public float getCharge() {
        return this.dataManager.get(CHARGE);
    }

    @Override
    protected float getGravityVelocity() {
        return 0.0F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.ticksExisted % 2 == 0) {
                this.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
            }
        } else if (this.ticksExisted > 70) {
            this.setDead();
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (this.world.isRemote) return;
        EntityLivingBase thrower = this.getThrower();
        float c = getCharge();
        float damage = 4.0F + c * 9.0F;
        double radius = 2.0D + c * 2.2D;
        int duration = 100 + (int) (c * 100.0F);

        AxisAlignedBB box = this.getEntityBoundingBox().grow(radius);
        for (EntityLivingBase target : this.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (target == thrower) continue;
            target.attackEntityFrom(DamageSource.causeThrownDamage(this, thrower), damage);
            target.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, duration, 0));
        }

        WorldServer ws = (WorldServer) this.world;
        ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, this.posX, this.posY, this.posZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        ws.spawnParticle(EnumParticleTypes.END_ROD, this.posX, this.posY, this.posZ, 25, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.12D);
        this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 1.0F, 1.4F);
        this.setDead();
    }
}
