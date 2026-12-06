package com.mysticscrolls.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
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

public class EntityVoidOrb extends EntityThrowable {

    private static final DataParameter<Float> CHARGE = EntityDataManager.createKey(EntityVoidOrb.class, DataSerializers.FLOAT);

    public EntityVoidOrb(World world) {
        super(world);
    }

    public EntityVoidOrb(World world, EntityLivingBase thrower) {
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
        if (!this.world.isRemote) {
            if (this.ticksExisted > 70) {
                this.setDead();
                return;
            }
            // Attraction gravitationnelle legere autour de l'orbe
            AxisAlignedBB pullBox = this.getEntityBoundingBox().grow(3.5D);
            for (EntityLivingBase e : this.world.getEntitiesWithinAABB(EntityLivingBase.class, pullBox)) {
                if (e == this.getThrower()) continue;
                e.motionX += (this.posX - e.posX) * 0.08D;
                e.motionY += (this.posY - e.posY) * 0.08D;
                e.motionZ += (this.posZ - e.posZ) * 0.08D;
                e.velocityChanged = true;
            }
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (this.world.isRemote) return;
        EntityLivingBase thrower = this.getThrower();
        float c = getCharge();
        float damage = 5.0F + c * 10.0F;
        double radius = 2.5D + c * 2.5D;

        AxisAlignedBB box = this.getEntityBoundingBox().grow(radius);
        for (EntityLivingBase target : this.world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (target == thrower) continue;
            // Implosion vers le centre
            target.motionX = (this.posX - target.posX) * 0.45D;
            target.motionY = 0.35D;
            target.motionZ = (this.posZ - target.posZ) * 0.45D;
            target.velocityChanged = true;
            target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, thrower), damage);
            target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100, 1));
            target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0));
        }

        WorldServer ws = (WorldServer) this.world;
        ws.spawnParticle(EnumParticleTypes.DRAGON_BREATH, this.posX, this.posY, this.posZ, 35, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.08D);
        this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.2F, 0.5F);
        this.setDead();
    }
}
