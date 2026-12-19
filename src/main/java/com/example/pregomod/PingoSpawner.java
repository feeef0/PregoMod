package com.example.pregomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Spawn do Pingo: de tempos em tempos, procura poças de lava na superfície perto de cada jogador
 * (só no Overworld) e, se achar uma em floresta ou deserto, faz o Pingo aparecer ao lado dela.
 * Não depende do sistema de spawn do jogo (limite de mobs, ciclo de 400 ticks etc.).
 */
public final class PingoSpawner {
    public enum Result { SPAWNED, NO_LAVA, NO_SPOT, WRONG_DIMENSION, TOO_MANY, COOLDOWN }

    private static final int CHECK_INTERVAL_TICKS = 100;   // tenta a cada 5 s por jogador
    private static final float CHANCE_PER_CHECK = 0.35F;
    private static final int SEARCH_RADIUS = 40;
    private static final int STEP = 2;                     // acha poças de 2x2 blocos ou maiores
    private static final int NEARBY_CHECK_RADIUS = 96;

    private static final Map<UUID, Long> LAST_SPAWN = new HashMap<>();

    /** Chamado todo tick de cada jogador no servidor. */
    public static void tick(ServerPlayer player) {
        if (!PregoConfig.PINGO_SPAWN_ENABLED.get()) return;
        if (player.tickCount % CHECK_INTERVAL_TICKS != 0 || player.isSpectator()) return;
        if (player.getRandom().nextFloat() >= CHANCE_PER_CHECK) return;
        trySpawn(player, false);
    }

    public static void forget(UUID uuid) {
        LAST_SPAWN.remove(uuid);
    }

    /** force = true ignora a recarga (usado pelo comando de teste). */
    public static Result trySpawn(ServerPlayer player, boolean force) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) {
            return Result.WRONG_DIMENSION;
        }
        long now = level.getGameTime();
        if (!force) {
            Long last = LAST_SPAWN.get(player.getUUID());
            long cooldown = PregoConfig.PINGO_SPAWN_COOLDOWN.get() * 20L;
            if (last != null && now - last < cooldown) {
                return Result.COOLDOWN;
            }
        }
        int nearby = level.getEntitiesOfClass(PingoEntity.class,
                player.getBoundingBox().inflate(NEARBY_CHECK_RADIUS)).size();
        if (nearby >= PregoConfig.PINGO_MAX_NEARBY.get()) {
            return Result.TOO_MANY;
        }
        BlockPos lava = findLava(level, player);
        if (lava == null) {
            return Result.NO_LAVA;
        }
        BlockPos spot = findSpot(level, lava, player);
        if (spot == null) {
            return Result.NO_SPOT;
        }
        PingoEntity pingo = ModEntities.PINGO.get().spawn(level, spot, MobSpawnType.EVENT);
        if (pingo == null) {
            return Result.NO_SPOT;
        }
        LAST_SPAWN.put(player.getUUID(), now);
        return Result.SPAWNED;
    }

    /** Lava mais próxima do jogador cuja superfície esteja exposta (poça/lago/rio na superfície). */
    private static BlockPos findLava(ServerLevel level, ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx += STEP) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz += STEP) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue; // nunca carrega chunks novos
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                p.set(x, top - 1, z);
                if (level.getFluidState(p).is(FluidTags.LAVA)) {
                    int dist = dx * dx + dz * dz;
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = p.immutable();
                    }
                }
            }
        }
        return best;
    }

    /** Lugar firme, em floresta ou deserto, de 3 a 8 blocos da lava e a pelo menos 6 do jogador. */
    private static BlockPos findSpot(ServerLevel level, BlockPos lava, ServerPlayer player) {
        RandomSource random = level.random;
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 3.0D + random.nextDouble() * 5.0D;
            int x = lava.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = lava.getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (pos.distSqr(player.blockPosition()) < 36.0D) {
                continue;
            }
            if (isValidSpot(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isValidSpot(ServerLevel level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND))) {
            return false;
        }
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                || !level.getFluidState(pos).isEmpty()) {
            return false;
        }
        BlockPos above = pos.above();
        if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
            return false;
        }
        Holder<Biome> biome = level.getBiome(pos);
        return biome.is(BiomeTags.IS_FOREST) || biome.is(Biomes.DESERT);
    }

    private PingoSpawner() {}
}
