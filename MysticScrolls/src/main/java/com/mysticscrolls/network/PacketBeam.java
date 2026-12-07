package com.mysticscrolls.network;

import com.mysticscrolls.client.ClientState;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketBeam implements IMessage {

    public static final int TYPE_LIGHTNING  = 0;
    public static final int TYPE_VOID_SLASH = 1;
    public static final int TYPE_GUARDIAN   = 2;

    public double startX, startY, startZ;
    public double endX, endY, endZ;
    public int beamType;
    public int duration;

    public PacketBeam() {}

    public PacketBeam(double sx, double sy, double sz, double ex, double ey, double ez, int beamType, int duration) {
        this.startX = sx;
        this.startY = sy;
        this.startZ = sz;
        this.endX = ex;
        this.endY = ey;
        this.endZ = ez;
        this.beamType = beamType;
        this.duration = duration;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        startX = buf.readDouble();
        startY = buf.readDouble();
        startZ = buf.readDouble();
        endX = buf.readDouble();
        endY = buf.readDouble();
        endZ = buf.readDouble();
        beamType = buf.readInt();
        duration = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeDouble(startX);
        buf.writeDouble(startY);
        buf.writeDouble(startZ);
        buf.writeDouble(endX);
        buf.writeDouble(endY);
        buf.writeDouble(endZ);
        buf.writeInt(beamType);
        buf.writeInt(duration);
    }

    public static class Handler implements IMessageHandler<PacketBeam, IMessage> {
        @Override
        public IMessage onMessage(final PacketBeam msg, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() ->
                    ClientState.addBeam(msg.startX, msg.startY, msg.startZ, msg.endX, msg.endY, msg.endZ, msg.beamType, msg.duration));
            return null;
        }
    }
}
