package com.example.pregomod;

import com.example.pregomod.network.ModNetwork;
import com.example.pregomod.network.SyncRacePacket;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Raça do jogador (guardada nos dados persistentes dele) e a lógica das habilidades (só no servidor). */
public final class RaceManager {
    public static final String LAVA_BEING = "lava_being";
    public static final int ABILITY_PULAO = 0;
    public static final int ABILITY_COMPAIXAO = 1;
    public static final int ABILITY_COUNT = 2;

    private static final String ROOT = "PregoRace";

    /** Jogadores no meio de um Pulão: uuid -> tick do jogo em que saltaram. */
    private static final Map<UUID, Long> PULAO_ACTIVE = new HashMap<>();

    // ------------------------------------------------------------------ dados

    public static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, Tag.TAG_COMPOUND)) {
            root.put(ROOT, new CompoundTag());
        }
        return root.getCompound(ROOT);
    }

    /** Funciona nos dois lados: no cliente lê a cópia sincronizada. */
    public static boolean isLavaBeing(Player player) {
        if (player.level().isClientSide) {
            return ClientRaceData.isLavaBeing();
        }
        return LAVA_BEING.equals(data(player).getString("Race"));
    }

    public static int getAbility(Player player) {
        int value = data(player).getInt("Ability");
        return Math.max(0, Math.min(ABILITY_COUNT - 1, value));
    }

    public static void setRace(ServerPlayer player, String race) {
        data(player).putString("Race", race);
        sync(player);
    }

    public static void clearRace(ServerPlayer player) {
        data(player).remove("Race");
        PULAO_ACTIVE.remove(player.getUUID());
        sync(player);
    }

    public static void setAbility(ServerPlayer player, int ability) {
        data(player).putInt("Ability", Math.max(0, Math.min(ABILITY_COUNT - 1, ability)));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncRacePacket(data(player).getString("Race"), getAbility(player)));
    }

    public static void copyData(Player from, Player to) {
        CompoundTag old = from.getPersistentData();
        if (old.contains(ROOT, Tag.TAG_COMPOUND)) {
            to.getPersistentData().put(ROOT, old.getCompound(ROOT).copy());
        }
    }

    public static void forget(UUID uuid) {
        PULAO_ACTIVE.remove(uuid);
    }

    public static String abilityKey(int ability) {
        return ability == ABILITY_COMPAIXAO ? "ability.pregomod.compaixao" : "ability.pregomod.pulao";
    }

    // ------------------------------------------------------------ transformação

    public static void becomeLavaBeing(ServerPlayer player) {
        setRace(player, LAVA_BEING);
        player.displayClientMessage(Component.translatable("message.pregomod.became_lava"), false);
        applyPassive(player);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0D, player.getZ(),
                60, 0.5D, 0.8D, 0.5D, 0.08D);
        level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0D, player.getZ(),
                20, 0.5D, 0.8D, 0.5D, 0.0D);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    // ------------------------------------------------------------------ passiva

    private static void applyPassive(ServerPlayer player) {
        refresh(player, MobEffects.FIRE_RESISTANCE);
        refresh(player, MobEffects.REGENERATION);
    }

    private static void refresh(ServerPlayer player, MobEffect effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.getDuration() < 100) {
            player.addEffect(new MobEffectInstance(effect, 300, 0, true, false, true));
        }
    }

    /** Chamado todo tick de cada jogador no servidor. */
    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 0 && isLavaBeing(player)) {
            applyPassive(player);
        }
        Long launched = PULAO_ACTIVE.get(player.getUUID());
        if (launched != null) {
            long age = player.level().getGameTime() - launched;
            if (age > 400L) {
                PULAO_ACTIVE.remove(player.getUUID());
            } else if (age >= 10L && player.onGround()) {
                landPulao(player);
            }
        }
    }

    // --------------------------------------------------------------- habilidades

    public static void useAbility(ServerPlayer player) {
        if (!isLavaBeing(player)) {
            player.displayClientMessage(Component.translatable("message.pregomod.no_race"), true);
            return;
        }
        int ability = getAbility(player);
        String cdKey = "Cd" + ability;
        CompoundTag data = data(player);
        long now = player.level().getGameTime();
        long until = data.getLong(cdKey);
        if (now < until) {
            long seconds = (until - now + 19L) / 20L;
            player.displayClientMessage(Component.translatable("message.pregomod.cooldown", seconds), true);
            return;
        }

        int manaCost = ability == ABILITY_PULAO
                ? PregoConfig.PULAO_MANA_COST.get() : PregoConfig.COMPAIXAO_MANA_COST.get();
        if (!ManaManager.consume(player, manaCost)) {
            player.displayClientMessage(Component.translatable("message.pregomod.no_mana", manaCost), true);
            return;
        }

        if (ability == ABILITY_PULAO) {
            startPulao(player);
            data.putLong(cdKey, now + PregoConfig.PULAO_COOLDOWN.get() * 20L);
        } else {
            castCompaixao(player);
            data.putLong(cdKey, now + PregoConfig.COMPAIXAO_COOLDOWN.get() * 20L);
        }
    }

    // ---- Pulão

    private static void startPulao(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, PregoConfig.PULAO_VELOCITY.get(), motion.z);
        player.hurtMarked = true; // envia a nova velocidade ao cliente
        player.fallDistance = 0.0F;
        PULAO_ACTIVE.put(player.getUUID(), level.getGameTime());

        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(),
                40, 0.4D, 0.1D, 0.4D, 0.1D);
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /** Chamado pelo evento de queda. Retorna true se a queda deve ser anulada (sem dano). */
    public static boolean onFall(ServerPlayer player) {
        Long launched = PULAO_ACTIVE.get(player.getUUID());
        if (launched == null) {
            return false;
        }
        if (player.level().getGameTime() - launched >= 6L) {
            landPulao(player);
        }
        return true;
    }

    private static void landPulao(ServerPlayer player) {
        PULAO_ACTIVE.remove(player.getUUID());
        lavaBurst(player);
    }

    private static void lavaBurst(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        final double radius = PregoConfig.PULAO_RADIUS.get();
        float damage = PregoConfig.PULAO_DAMAGE.get().floatValue();
        int fireSeconds = PregoConfig.PULAO_FIRE_SECONDS.get();

        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> isPulaoTarget(player, e, radius))) {
            target.hurt(level.damageSources().inFire(), damage);
            target.setSecondsOnFire(fireSeconds);
            Vec3 away = target.position().subtract(player.position());
            Vec3 dir = new Vec3(away.x, 0.0D, away.z).normalize();
            target.push(dir.x * 0.6D, 0.45D, dir.z * 0.6D);
            target.hurtMarked = true;
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        level.sendParticles(ParticleTypes.LAVA, x, y + 0.3D, z, 80, radius * 0.4D, 0.3D, radius * 0.4D, 0.2D);
        level.sendParticles(ParticleTypes.FLAME, x, y + 0.2D, z, 120, radius * 0.45D, 0.2D, radius * 0.45D, 0.12D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.5D, z, 25, radius * 0.3D, 0.3D, radius * 0.3D, 0.05D);
        for (double r = 1.0D; r <= radius; r += 1.0D) {
            ring(level, ParticleTypes.FLAME, x, y + 0.1D, z, r, (int) (r * 10.0D));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, player.blockPosition(), SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    private static boolean isPulaoTarget(ServerPlayer caster, LivingEntity e, double radius) {
        if (e == caster || !e.isAlive() || e instanceof ArmorStand) {
            return false;
        }
        if (e.distanceToSqr(caster) > radius * radius) {
            return false;
        }
        if (e instanceof TamableAnimal pet && pet.isOwnedBy(caster)) {
            return false;
        }
        if (caster.isAlliedTo(e)) {
            return false;
        }
        return !(e instanceof Player) || PregoConfig.PULAO_DAMAGES_PLAYERS.get();
    }

    // ---- Compaixão

    private static void castCompaixao(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        final double radius = PregoConfig.COMPAIXAO_RADIUS.get();
        float heal = PregoConfig.COMPAIXAO_HEAL.get().floatValue();
        int fireSeconds = PregoConfig.COMPAIXAO_FIRE_SECONDS.get();

        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> isAlly(player, e, radius))) {
            target.heal(heal);
            target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, fireSeconds * 20, 0, false, true));
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight() + 0.2D,
                    target.getZ(), 4, 0.3D, 0.2D, 0.3D, 0.02D);
            level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 0.5D, target.getZ(),
                    12, 0.3D, 0.5D, 0.3D, 0.02D);
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        for (double r = 1.0D; r <= radius; r += 1.0D) {
            ring(level, ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.1D, z, r, (int) (r * 10.0D));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    /** Aliado = o próprio jogador, outros jogadores, pets dele, colegas de time e qualquer criatura não hostil. */
    private static boolean isAlly(ServerPlayer caster, LivingEntity e, double radius) {
        if (!e.isAlive() || e instanceof ArmorStand) {
            return false;
        }
        if (e.distanceToSqr(caster) > radius * radius) {
            return false;
        }
        if (e == caster || e instanceof Player || caster.isAlliedTo(e)) {
            return true;
        }
        if (e instanceof TamableAnimal pet && pet.isOwnedBy(caster)) {
            return true;
        }
        return !(e instanceof Enemy);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, double x, double y, double z,
                             double radius, int points) {
        for (int i = 0; i < points; i++) {
            double angle = 2.0D * Math.PI * i / points;
            level.sendParticles(particle, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius,
                    1, 0.0D, 0.05D, 0.0D, 0.01D);
        }
    }

    private RaceManager() {}
}
