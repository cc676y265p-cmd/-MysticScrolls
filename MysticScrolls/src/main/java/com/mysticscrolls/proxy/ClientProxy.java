package com.mysticscrolls.proxy;

import java.util.Map;

import com.mysticscrolls.client.BlueGlintRenderer;
import com.mysticscrolls.client.ClientEvents;
import com.mysticscrolls.client.ClientState;
import com.mysticscrolls.client.GuiPowers;
import com.mysticscrolls.client.RenderElectricBall;
import com.mysticscrolls.client.RenderInfectedCocoon;
import com.mysticscrolls.client.RenderVoidEntities;
import com.mysticscrolls.entity.EntityElectricBall;
import com.mysticscrolls.entity.EntityInfectedCocoon;
import com.mysticscrolls.entity.EntityVoidOrb;
import com.mysticscrolls.entity.EntityVoidSingularity;
import com.mysticscrolls.network.PacketSync;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityElectricBall.class, RenderElectricBall::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityVoidOrb.class, RenderVoidEntities.Orb::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityVoidSingularity.class, RenderVoidEntities.Singularity::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityInfectedCocoon.class, RenderInfectedCocoon::new);
        ClientEvents.registerKeys();
    }

    @Override
    public void init() {
        // Ajoute les couches de rendu 3e personne : aura bleue sur armes + yeux rouges / corps noir Infection
        Map<String, RenderPlayer> skinMap = Minecraft.getMinecraft().getRenderManager().getSkinMap();
        for (RenderPlayer renderPlayer : skinMap.values()) {
            renderPlayer.addLayer(new BlueGlintRenderer.LayerChargedWeapon(renderPlayer));
            renderPlayer.addLayer(new RenderInfectedCocoon.LayerInfectedEyes(renderPlayer));
        }
    }

    @Override
    public void handleSync(final PacketSync message) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            ClientState.update(message.active, message.unlocked, message.surchargeTicks,
                    message.weaponTicks, message.strikeCdTicks, message.possessedMobId);
            if (message.openGui) {
                mc.displayGuiScreen(new GuiPowers());
            }
        });
    }
}
