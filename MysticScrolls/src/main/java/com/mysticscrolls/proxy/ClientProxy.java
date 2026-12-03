package com.mysticscrolls.proxy;

import com.mysticscrolls.client.ClientEvents;
import com.mysticscrolls.client.ClientState;
import com.mysticscrolls.client.GuiPowers;
import com.mysticscrolls.client.RenderElectricBall;
import com.mysticscrolls.entity.EntityElectricBall;
import com.mysticscrolls.network.PacketSync;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityElectricBall.class, RenderElectricBall::new);
        ClientEvents.registerKeys();
    }

    @Override
    public void handleSync(final PacketSync message) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            ClientState.update(message.active, message.unlocked, message.surchargeTicks, message.weaponTicks);
            if (message.openGui) {
                mc.displayGuiScreen(new GuiPowers());
            }
        });
    }
}
