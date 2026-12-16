package com.example.pregomod.network;

import com.example.pregomod.RaceManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: o jogador apertou a tecla da habilidade. */
public class UseAbilityPacket {

    public static void encode(UseAbilityPacket packet, FriendlyByteBuf buf) {
    }

    public static UseAbilityPacket decode(FriendlyByteBuf buf) {
        return new UseAbilityPacket();
    }

    public static void handle(UseAbilityPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                RaceManager.useAbility(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
