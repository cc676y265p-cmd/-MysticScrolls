package com.mysticscrolls.network;

import com.mysticscrolls.MysticScrolls;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class Network {

    public static SimpleNetworkWrapper CHANNEL;

    private Network() {}

    public static void init() {
        CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(MysticScrolls.MODID);
        CHANNEL.registerMessage(PacketSync.Handler.class, PacketSync.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(PacketAction.Handler.class, PacketAction.class, 1, Side.SERVER);
        CHANNEL.registerMessage(PacketBeam.Handler.class, PacketBeam.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(PacketPossessInput.Handler.class, PacketPossessInput.class, 3, Side.SERVER);
    }
}
