// ModelHandler.java
package com.mysticscrolls;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(value = Side.CLIENT, modid = MysticScrolls.MODID)
public class ModelHandler {

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(ModItems.SCROLL_LIGHTNING, 0,
                new ModelResourceLocation(ModItems.SCROLL_LIGHTNING.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(ModItems.SCROLL_INFECTION, 0,
                new ModelResourceLocation(ModItems.SCROLL_INFECTION.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(ModItems.SCROLL_VOID, 0,
                new ModelResourceLocation(ModItems.SCROLL_VOID.getRegistryName(), "inventory"));
    }
}
