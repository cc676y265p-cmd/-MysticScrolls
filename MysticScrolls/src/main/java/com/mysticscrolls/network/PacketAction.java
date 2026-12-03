package com.mysticscrolls.network;

import com.mysticscrolls.PowerLogic;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client -> serveur : une action (choisir un pouvoir, lancer une sphere, etc.). */
public class PacketAction implements IMessage {

    public static final int SELECT = 0;
    public static final int SPHERE = 1;
    public static final int STRIKE = 2;
    public static final int SELF = 3;
    public static final int LASER = 4;
    public static final int WEAPONS = 5;

    public int type;
    public int value;

    public PacketAction() {}

    public PacketAction(int type, int value) {
        this.type = type;
        this.value = value;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        type = buf.readInt();
        value = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(type);
        buf.writeInt(value);
    }

    public static class Handler implements IMessageHandler<PacketAction, IMessage> {
        @Override
        public IMessage onMessage(final PacketAction message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> PowerLogic.handleAction(player, message.type, message.value));
            return null;
        }
    }
}
