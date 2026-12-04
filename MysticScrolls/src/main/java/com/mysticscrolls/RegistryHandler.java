// RegistryHandler.java
package com.mysticscrolls;

import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = MysticScrolls.MODID)
public class RegistryHandler {

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(
                ModItems.SCROLL_LIGHTNING,
                ModItems.SCROLL_INFECTION,
                ModItems.SCROLL_VOID
        );
    }

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        event.getRegistry().registerAll(ModPotions.ELECTROCUTION, ModPotions.STATIC_FATIGUE);
    }
}
