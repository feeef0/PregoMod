package com.example.pregomod;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos do jogo (barramento Forge) que rodam no servidor. */
@Mod.EventBusSubscriber(modid = PregoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RaceManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RaceManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RaceManager.forget(event.getEntity().getUUID());
    }

    /** A raça sobrevive à morte. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        RaceManager.copyData(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            RaceManager.tick(player);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RaceManager.onFall(player)) {
            event.setCanceled(true); // sem dano de queda após o Pulão
        }
    }

    /** /pregomod race lava  |  /pregomod race clear  (para testes; exige permissão de operador). */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pregomod")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("race")
                        .then(Commands.literal("lava").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            RaceManager.becomeLavaBeing(player);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            RaceManager.clearRace(player);
                            return 1;
                        }))));
    }
}
