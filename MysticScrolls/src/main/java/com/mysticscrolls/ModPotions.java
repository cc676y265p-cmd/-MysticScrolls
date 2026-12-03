package com.mysticscrolls;

import com.mysticscrolls.potion.PotionElectrocution;
import com.mysticscrolls.potion.PotionStaticFatigue;

import net.minecraft.potion.Potion;

public final class ModPotions {
    public static final Potion ELECTROCUTION = new PotionElectrocution();
    public static final Potion STATIC_FATIGUE = new PotionStaticFatigue();

    private ModPotions() {}
}
