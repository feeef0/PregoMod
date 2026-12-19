package com.example.pregomod;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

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
        PingoSpawner.forget(event.getEntity().getUUID());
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
            PingoSpawner.tick(player);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RaceManager.onFall(player)) {
            event.setCanceled(true); // sem dano de queda após o Pulão
        }
    }

    /**
     * Comandos de teste (exigem permissão de operador):
     *   /pregomod race lava | clear
     *   /pregomod pingo spawn   (tenta fazer o Pingo aparecer agora e diz o resultado)
     */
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
                        })))
                .then(Commands.literal("pingo")
                        .then(Commands.literal("spawn").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            PingoSpawner.Result result = PingoSpawner.trySpawn(player, true);
                            String key = "message.pregomod.spawn." + result.name().toLowerCase(Locale.ROOT);
                            ctx.getSource().sendSuccess(() -> Component.translatable(key), false);
                            return result == PingoSpawner.Result.SPAWNED ? 1 : 0;
                        }))));
    }
}
