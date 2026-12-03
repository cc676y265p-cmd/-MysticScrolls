package com.mysticscrolls.network;

import com.mysticscrolls.MysticScrolls;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Serveur -> client : etat des pouvoirs du joueur (pour l'interface et les touches). */
public class PacketSync implements IMessage {

    public int active;
    public int unlocked;
    public int surchargeTicks;
    public int weaponTicks;
    public boolean openGui;

    public PacketSync() {}

    public PacketSync(int active, int unlocked, int surchargeTicks, int weaponTicks, boolean openGui) {
        this.active = active;
        this.unlocked = unlocked;
        this.surchargeTicks = surchargeTicks;
        this.weaponTicks = weaponTicks;
        this.openGui = openGui;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        active = buf.readInt();
        unlocked = buf.readInt();
        surchargeTicks = buf.readInt();
        weaponTicks = buf.readInt();
        openGui = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(active);
        buf.writeInt(unlocked);
        buf.writeInt(surchargeTicks);
        buf.writeInt(weaponTicks);
        buf.writeBoolean(openGui);
    }

    public static class Handler implements IMessageHandler<PacketSync, IMessage> {
        @Override
        public IMessage onMessage(PacketSync message, MessageContext ctx) {
            MysticScrolls.proxy.handleSync(message);
            return null;
        }
    }
}
