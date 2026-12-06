package com.mysticscrolls.network;

import com.mysticscrolls.PowerLogic;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketAction implements IMessage {

    public static final int SELECT       = 0;
    public static final int SKILL_1      = 1; // R (Sphere / Orbe du Vide / Posseder ou Attaque 1)
    public static final int SKILL_2      = 2; // G (Foudre ciblee / Faille / Attaque 2)
    public static final int SKILL_3      = 3; // V (Surcharge / Singularite / Attaque 3)
    public static final int SKILL_4      = 4; // B (Laser / Rayon du Vide)
    public static final int SKILL_5      = 5; // N (Armes / Pas Astral)
    public static final int EXIT_POSSESS = 6; // X (Quitter l'hote -> tue le mob)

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
