package com.example.pregomod.network;

import com.example.pregomod.RaceManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: escolha de habilidade no menu. */
public class SelectAbilityPacket {
    private final int ability;

    public SelectAbilityPacket(int ability) {
        this.ability = ability;
    }

    public static void encode(SelectAbilityPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.ability);
    }

    public static SelectAbilityPacket decode(FriendlyByteBuf buf) {
        return new SelectAbilityPacket(buf.readInt());
    }

    public static void handle(SelectAbilityPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && RaceManager.isLavaBeing(player)) {
                RaceManager.setAbility(player, packet.ability);
                player.displayClientMessage(Component.translatable("message.pregomod.ability_selected",
                        Component.translatable(RaceManager.abilityKey(RaceManager.getAbility(player)))), true);
            }
        });
        ctx.setPacketHandled(true);
    }
}
