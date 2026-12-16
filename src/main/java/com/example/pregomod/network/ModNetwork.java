package com.example.pregomod.network;

import com.example.pregomod.PregoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PregoMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, UseAbilityPacket.class,
                UseAbilityPacket::encode, UseAbilityPacket::decode, UseAbilityPacket::handle);
        CHANNEL.registerMessage(id++, SelectAbilityPacket.class,
                SelectAbilityPacket::encode, SelectAbilityPacket::decode, SelectAbilityPacket::handle);
        CHANNEL.registerMessage(id++, SyncRacePacket.class,
                SyncRacePacket::encode, SyncRacePacket::decode, SyncRacePacket::handle);
    }

    private ModNetwork() {}
}
