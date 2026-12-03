package com.mysticscrolls.potion;

import com.mysticscrolls.MysticScrolls;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Perd de la vie comme le poison, et ralentit. */
public class PotionElectrocution extends Potion {

    public PotionElectrocution() {
        super(true, 0x4FC3FF);
        setPotionName("effect." + MysticScrolls.MODID + ".electrocution");
        setRegistryName(new ResourceLocation(MysticScrolls.MODID, "electrocution"));
        registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED,
                "3B4D2F10-6A1E-4C7B-9D21-5F0A8E7C1B44", -0.30D, 2);
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        entity.attackEntityFrom(DamageSource.MAGIC, 1.0F + amplifier);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration % 25 == 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasStatusIcon() {
        return false;
    }
}
