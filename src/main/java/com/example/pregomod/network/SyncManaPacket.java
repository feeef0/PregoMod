package com.example.pregomod.network;

import com.example.pregomod.ClientManaData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: mana atual e máxima. */
public class SyncManaPacket {
    private final float mana;
    private final int max;

    public SyncManaPacket(float mana, int max) {
        this.mana = mana;
        this.max = max;
    }

    public static void encode(SyncManaPacket packet, FriendlyByteBuf buf) {
        buf.writeFloat(packet.mana);
        buf.writeInt(packet.max);
    }

    public static SyncManaPacket decode(FriendlyByteBuf buf) {
        return new SyncManaPacket(buf.readFloat(), buf.readInt());
    }

    public static void handle(SyncManaPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> ClientManaData.set(packet.mana, packet.max));
        ctx.setPacketHandled(true);
    }
}
