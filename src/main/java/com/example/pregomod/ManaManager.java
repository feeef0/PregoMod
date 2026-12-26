package com.example.pregomod;

import com.example.pregomod.network.ModNetwork;
import com.example.pregomod.network.SyncManaPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mana do jogador (guardada nos dados persistentes). Só recupera com fome e vida cheias,
 * e bem mais rápido quando o jogador está parado (descansando).
 */
public final class ManaManager {
    private static final String ROOT = "PregoMana";
    private static final int REST_TICKS = 60; // 3 s parado = descansando

    private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Integer> STILL_TICKS = new HashMap<>();

    public static int max(Player player) {
        return PregoConfig.BASE_MANA.get();
    }

    public static float get(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, Tag.TAG_COMPOUND) || !root.getCompound(ROOT).contains("Mana")) {
            return max(player); // jogador novo começa com a mana cheia
        }
        return Mth.clamp(root.getCompound(ROOT).getFloat("Mana"), 0.0F, max(player));
    }

    private static void store(Player player, float value) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, Tag.TAG_COMPOUND)) {
            root.put(ROOT, new CompoundTag());
        }
        root.getCompound(ROOT).putFloat("Mana", Mth.clamp(value, 0.0F, max(player)));
    }

    /** Define a mana e avisa o cliente. */
    public static void set(ServerPlayer player, float value) {
        store(player, value);
        sync(player);
    }

    /** Gasta a mana se houver o bastante. Retorna false (sem gastar nada) se faltar. */
    public static boolean consume(ServerPlayer player, float amount) {
        if (amount <= 0.0F) {
            return true;
        }
        float current = get(player);
        if (current + 0.0001F < amount) {
            return false;
        }
        set(player, current - amount);
        return true;
    }

    public static void sync(ServerPlayer player) {
        float mana = get(player);
        LAST_SENT.put(player.getUUID(), (int) Math.floor(mana));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncManaPacket(mana, max(player)));
    }

    public static void copyData(Player from, Player to) {
        CompoundTag old = from.getPersistentData();
        if (old.contains(ROOT, Tag.TAG_COMPOUND)) {
            to.getPersistentData().put(ROOT, old.getCompound(ROOT).copy());
        }
    }

    public static void forget(UUID uuid) {
        LAST_SENT.remove(uuid);
        LAST_POS.remove(uuid);
        STILL_TICKS.remove(uuid);
    }

    /** Chamado todo tick de cada jogador no servidor. */
    public static void tick(ServerPlayer player) {
        UUID id = player.getUUID();

        Vec3 pos = player.position();
        Vec3 last = LAST_POS.put(id, pos);
        int still = 0;
        if (last != null && last.distanceToSqr(pos) < 1.0E-4D) {
            still = STILL_TICKS.getOrDefault(id, 0) + 1;
        }
        STILL_TICKS.put(id, still);

        float mana = get(player);
        int max = max(player);
        if (mana < max && player.getFoodData().getFoodLevel() >= 20
                && player.getHealth() >= player.getMaxHealth()) {
            double perSecond = still >= REST_TICKS
                    ? PregoConfig.MANA_REGEN_RESTING.get()
                    : PregoConfig.MANA_REGEN_MOVING.get();
            store(player, (float) Math.min(max, mana + perSecond / 20.0D));
        }

        int shown = (int) Math.floor(get(player));
        Integer sent = LAST_SENT.get(id);
        if (sent == null || sent != shown) {
            sync(player);
        }
    }

    private ManaManager() {}
}
