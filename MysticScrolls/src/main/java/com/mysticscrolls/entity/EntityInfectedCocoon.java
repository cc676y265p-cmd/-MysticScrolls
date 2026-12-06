package com.mysticscrolls.entity;

import java.util.UUID;
import com.mysticscrolls.PlayerPowers;
import com.mysticscrolls.PowerLogic;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

public class EntityInfectedCocoon extends Entity {

    private UUID ownerId;

    public EntityInfectedCocoon(World world) {
        super(world);
        this.setSize(0.9F, 1.9F);
    }

    public EntityInfectedCocoon(World world, EntityPlayer owner, EntityLiving host) {
        this(world);
        this.ownerId = owner.getUniqueID();
    }

    @Override
    protected void entityInit() {}

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!this.world.isRemote && amount > 0.0F) {
            // Si le cocon est attaque/brise, la possession s'interrompt et le mob meurt
            EntityPlayer owner = (ownerId != null) ? this.world.getPlayerEntityByUUID(ownerId) : null;
            if (owner instanceof EntityPlayerMP && PlayerPowers.isPossessing(owner)) {
                PowerLogic.endPossession((EntityPlayerMP) owner, true);
            } else {
                this.setDead();
            }
            return true;
        }
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.ticksExisted % 4 == 0) {
                this.world.spawnParticle(EnumParticleTypes.SPELL_WITCH,
                        this.posX + (this.rand.nextDouble() - 0.5D) * 0.8D,
                        this.posY + this.rand.nextDouble() * 1.8D,
                        this.posZ + (this.rand.nextDouble() - 0.5D) * 0.8D,
                        0.0D, 0.02D, 0.0D);
            }
            return;
        }
        EntityPlayer owner = (ownerId != null) ? this.world.getPlayerEntityByUUID(ownerId) : null;
        if (owner == null || !owner.isEntityAlive() || !PlayerPowers.isPossessing(owner)) {
            this.setDead();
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
