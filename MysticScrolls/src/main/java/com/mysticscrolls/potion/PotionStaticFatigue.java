package com.mysticscrolls.potion;

import com.mysticscrolls.MysticScrolls;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Apres le laser : ralenti et empeche de courir (le blocage de la course est dans ClientEvents). */
public class PotionStaticFatigue extends Potion {

    public PotionStaticFatigue() {
        super(true, 0x8A97B0);
        setPotionName("effect." + MysticScrolls.MODID + ".static_fatigue");
        setRegistryName(new ResourceLocation(MysticScrolls.MODID, "static_fatigue"));
        registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED,
                "9C1E6A52-2D4F-4B8A-A3E7-61B0D5F2C789", -0.25D, 2);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasStatusIcon() {
        return false;
    }
}
