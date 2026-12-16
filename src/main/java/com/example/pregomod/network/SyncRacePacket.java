package com.example.pregomod.network;

import com.example.pregomod.ClientRaceData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: raça e habilidade escolhida do jogador. */
public class SyncRacePacket {
    private final String race;
    private final int ability;

    public SyncRacePacket(String race, int ability) {
        this.race = race;
        this.ability = ability;
    }

    public static void encode(SyncRacePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.race);
        buf.writeInt(packet.ability);
    }

    public static SyncRacePacket decode(FriendlyByteBuf buf) {
        return new SyncRacePacket(buf.readUtf(), buf.readInt());
    }

    public static void handle(SyncRacePacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ClientRaceData.race = packet.race;
            ClientRaceData.ability = packet.ability;
        });
        ctx.setPacketHandled(true);
    }
}
