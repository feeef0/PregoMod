package com.example.pregomod.network;

import com.example.pregomod.RitualManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: o desenho montado no menu do giz. */
public class InscribeRitualPacket {
    private final BlockPos pos;
    private final Direction face;
    private final int type;
    private final int element;
    private final int circles;

    public InscribeRitualPacket(BlockPos pos, Direction face, int type, int element, int circles) {
        this.pos = pos;
        this.face = face;
        this.type = type;
        this.element = element;
        this.circles = circles;
    }

    public static void encode(InscribeRitualPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
        buf.writeEnum(packet.face);
        buf.writeInt(packet.type);
        buf.writeInt(packet.element);
        buf.writeInt(packet.circles);
    }

    public static InscribeRitualPacket decode(FriendlyByteBuf buf) {
        return new InscribeRitualPacket(buf.readBlockPos(), buf.readEnum(Direction.class),
                buf.readInt(), buf.readInt(), buf.readInt());
    }

    public static void handle(InscribeRitualPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                RitualManager.inscribe(player, packet.pos, packet.face, packet.type, packet.element, packet.circles);
            }
        });
        ctx.setPacketHandled(true);
    }
}
