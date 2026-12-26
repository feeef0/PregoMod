package com.example.pregomod.client;

import com.example.pregomod.ClientManaData;
import com.example.pregomod.ClientRaceData;
import com.example.pregomod.PregoMod;
import com.example.pregomod.network.ModNetwork;
import com.example.pregomod.network.UseAbilityPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Teclas e limpeza de dados no cliente (barramento Forge). */
@Mod.EventBusSubscriber(modid = PregoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        while (ModKeys.OPEN_MENU.consumeClick()) {
            if (ClientRaceData.isLavaBeing()) {
                mc.setScreen(new AbilityMenuScreen());
            } else {
                mc.player.displayClientMessage(Component.translatable("message.pregomod.no_race"), true);
            }
        }

        while (ModKeys.USE_ABILITY.consumeClick()) {
            if (ClientRaceData.isLavaBeing()) {
                ModNetwork.CHANNEL.sendToServer(new UseAbilityPacket());
            } else {
                mc.player.displayClientMessage(Component.translatable("message.pregomod.no_race"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientRaceData.reset();
        ClientManaData.reset();
    }
}
