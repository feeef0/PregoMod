package com.example.pregomod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * As 15 magias (5 elementos x 3 formatos). O poder P é o número de círculos (1 a 6):
 * quase tudo (dano, cura, duração, raio) cresce com P. Inimigos = monstros (e jogadores, se a config permitir);
 * aliados = jogadores, pets do dono, colegas de time e criaturas não hostis.
 */
public final class RitualEffects {

    public static String spellKey(RitualElement element, RitualType type) {
        return "ritual.pregomod.spell." + element.name().toLowerCase(Locale.ROOT) + "."
                + type.name().toLowerCase(Locale.ROOT);
    }

    /** Executa a magia (para o passivo, cada chamada é um "pulso" a cada segundo). */
    public static void cast(ServerLevel level, UUID ownerId, Vec3 c, RitualElement element, RitualType type, int power) {
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
        switch (element) {
            case WATER -> water(level, owner, c, type, power);
            case FIRE -> fire(level, owner, c, type, power);
            case LIGHTNING -> lightning(level, owner, c, type, power);
            case EARTH -> earth(level, owner, c, type, power);
            case AIR -> air(level, owner, c, type, power);
        }
    }

    // ------------------------------------------------------------------ ÁGUA

    private static void water(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, RitualType type, int p) {
        switch (type) {
            case INSTANT -> { // Chuva Curativa
                double r = radius(p);
                for (LivingEntity e : allies(level, owner, c, r)) {
                    e.heal(2.0F * p);
                    e.clearFire();
                    puff(level, ParticleTypes.HEART, e, 3);
                }
                ring(level, ParticleTypes.FALLING_WATER, c, r, 1.2D);
                sound(level, c, SoundEvents.BUCKET_EMPTY, 1.0F, 1.2F);
            }
            case TRAP -> { // Bolha Gélida
                double r = 2.5D + 0.3D * p;
                int ticks = (4 + 2 * p) * 20;
                for (LivingEntity e : hostiles(level, owner, c, r)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, Math.min(p + 1, 5)));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
                }
                burst(level, ParticleTypes.SPLASH, c, 50, r * 0.4D);
                sound(level, c, SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F);
            }
            case PASSIVE -> { // Fonte Serena
                for (LivingEntity e : allies(level, owner, c, radius(p))) {
                    e.heal(0.5F * p);
                    e.clearFire();
                }
            }
        }
    }

    // ------------------------------------------------------------------ FOGO

    private static void fire(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, RitualType type, int p) {
        switch (type) {
            case INSTANT -> { // Explosão Flamejante
                double r = radius(p);
                for (LivingEntity e : hostiles(level, owner, c, r)) {
                    e.hurt(level.damageSources().inFire(), 3.0F * p);
                    e.setSecondsOnFire(4 + 2 * p);
                }
                ring(level, ParticleTypes.FLAME, c, r, 0.2D);
                burst(level, ParticleTypes.FLAME, c, 80, r * 0.4D);
                sound(level, c, SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
                sound(level, c, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.2F);
            }
            case TRAP -> { // Armadilha Incendiária
                double r = 2.0D + 0.5D * p;
                for (LivingEntity e : hostiles(level, owner, c, r)) {
                    e.hurt(level.damageSources().inFire(), 4.0F * p);
                    e.setSecondsOnFire(5 + 2 * p);
                }
                burst(level, ParticleTypes.FLAME, c, 100, r * 0.4D);
                burst(level, ParticleTypes.LAVA, c, 20, r * 0.3D);
                sound(level, c, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.0F);
            }
            case PASSIVE -> { // Brasa Eterna
                for (LivingEntity e : hostiles(level, owner, c, radius(p))) {
                    e.hurt(level.damageSources().inFire(), 1.0F * p);
                    e.setSecondsOnFire(3);
                }
            }
        }
    }

    // ------------------------------------------------------------------ RAIO

    private static void lightning(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, RitualType type, int p) {
        switch (type) {
            case INSTANT -> { // Relâmpago
                strike(level, c);
                for (LivingEntity e : hostiles(level, owner, c, 3.0D + 0.5D * p)) {
                    e.hurt(source(level, owner), 4.0F * p);
                }
            }
            case TRAP -> { // Choque Paralisante
                strike(level, c);
                int ticks = (2 + p) * 20;
                for (LivingEntity e : hostiles(level, owner, c, 3.0D)) {
                    e.hurt(source(level, owner), 2.0F * p);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1));
                }
            }
            case PASSIVE -> { // Torre de Choque: um raio a cada 3 s no inimigo mais próximo
                if (level.getGameTime() % 60L != 0L) {
                    return;
                }
                LivingEntity nearest = null;
                double best = Double.MAX_VALUE;
                for (LivingEntity e : hostiles(level, owner, c, radius(p))) {
                    double d = e.distanceToSqr(c);
                    if (d < best) {
                        best = d;
                        nearest = e;
                    }
                }
                if (nearest != null) {
                    strike(level, nearest.position());
                    nearest.hurt(source(level, owner), 2.0F * p);
                }
            }
        }
    }

    // ------------------------------------------------------------------ TERRA

    private static void earth(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, RitualType type, int p) {
        switch (type) {
            case INSTANT -> { // Escudo de Pedra
                double r = radius(p);
                int resistance = p >= 3 ? 1 : 0;
                for (LivingEntity e : allies(level, owner, c, r)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, (20 + 10 * p) * 20, resistance));
                    e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 30 * 20, Math.min(p - 1, 4)));
                    puff(level, ParticleTypes.ASH, e, 12);
                }
                ring(level, ParticleTypes.ASH, c, r, 0.3D);
                sound(level, c, SoundEvents.STONE_PLACE, 1.0F, 0.7F);
            }
            case TRAP -> { // Espinhos de Pedra
                int ticks = (3 + p) * 20;
                for (LivingEntity e : hostiles(level, owner, c, 2.5D)) {
                    e.hurt(source(level, owner), 3.0F * p);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 1));
                    e.push(0.0D, 0.5D, 0.0D);
                    e.hurtMarked = true;
                }
                burst(level, ParticleTypes.ASH, c, 60, 1.0D);
                sound(level, c, SoundEvents.STONE_BREAK, 1.0F, 0.6F);
            }
            case PASSIVE -> { // Santuário
                int resistance = p >= 3 ? 1 : 0;
                for (LivingEntity e : allies(level, owner, c, radius(p))) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, resistance, true, true));
                }
            }
        }
    }

    // ------------------------------------------------------------------ AR

    private static void air(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, RitualType type, int p) {
        switch (type) {
            case INSTANT -> { // Rajada
                double r = radius(p);
                for (LivingEntity e : hostiles(level, owner, c, r)) {
                    Vec3 away = new Vec3(e.getX() - c.x, 0.0D, e.getZ() - c.z).normalize();
                    double force = 0.8D + 0.25D * p;
                    e.push(away.x * force, 0.4D, away.z * force);
                    e.hurtMarked = true;
                }
                int ticks = (5 + 3 * p) * 20;
                for (LivingEntity e : allies(level, owner, c, r)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0));
                }
                ring(level, ParticleTypes.CLOUD, c, r, 0.3D);
                burst(level, ParticleTypes.CLOUD, c, 60, r * 0.3D);
                sound(level, c, SoundEvents.PHANTOM_FLAP, 1.0F, 0.6F);
            }
            case TRAP -> { // Catapulta de Vento
                for (LivingEntity e : hostiles(level, owner, c, 2.0D)) {
                    e.setDeltaMovement(e.getDeltaMovement().x, 0.9D + 0.3D * p, e.getDeltaMovement().z);
                    e.hurtMarked = true;
                }
                burst(level, ParticleTypes.CLOUD, c, 60, 0.8D);
                sound(level, c, SoundEvents.PHANTOM_FLAP, 1.0F, 0.5F);
            }
            case PASSIVE -> { // Corrente Ascendente
                int jump = p >= 3 ? 2 : 1;
                for (LivingEntity e : allies(level, owner, c, radius(p))) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.JUMP, 80, jump, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, true));
                }
            }
        }
    }

    // ------------------------------------------------------------ alvos

    /** Monstros (e jogadores se a config permitir), exceto o dono, pets e colegas de time. */
    public static boolean isHostile(@Nullable ServerPlayer owner, LivingEntity e) {
        if (!e.isAlive() || e instanceof ArmorStand) {
            return false;
        }
        if (owner != null) {
            if (e == owner || owner.isAlliedTo(e)) {
                return false;
            }
            if (e instanceof TamableAnimal pet && pet.isOwnedBy(owner)) {
                return false;
            }
        }
        if (e instanceof Player) {
            return PregoConfig.RITUALS_AFFECT_PLAYERS.get();
        }
        return e instanceof Enemy;
    }

    /** Jogadores, pets do dono, colegas de time e qualquer criatura não hostil. */
    public static boolean isAlly(@Nullable ServerPlayer owner, LivingEntity e) {
        if (!e.isAlive() || e instanceof ArmorStand) {
            return false;
        }
        if (e instanceof Player) {
            return true;
        }
        if (owner != null && (owner.isAlliedTo(e) || (e instanceof TamableAnimal pet && pet.isOwnedBy(owner)))) {
            return true;
        }
        return !(e instanceof Enemy);
    }

    private static List<LivingEntity> hostiles(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, double r) {
        return inSphere(level, c, r, e -> isHostile(owner, e));
    }

    private static List<LivingEntity> allies(ServerLevel level, @Nullable ServerPlayer owner, Vec3 c, double r) {
        return inSphere(level, c, r, e -> isAlly(owner, e));
    }

    private static List<LivingEntity> inSphere(ServerLevel level, Vec3 c, double r,
                                               java.util.function.Predicate<LivingEntity> filter) {
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r))) {
            if (e.distanceToSqr(c) <= r * r && filter.test(e)) {
                result.add(e);
            }
        }
        return result;
    }

    // ---------------------------------------------------------- utilidades

    private static double radius(int p) {
        return Math.min(2.0D + p, 10.0D);
    }

    private static DamageSource source(ServerLevel level, @Nullable ServerPlayer owner) {
        return owner != null ? level.damageSources().indirectMagic(owner, owner) : level.damageSources().magic();
    }

    /** Raio apenas visual (não incendeia nem machuca por conta própria). */
    private static void strike(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void sound(ServerLevel level, Vec3 c, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, c.x, c.y, c.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void burst(ServerLevel level, ParticleOptions particle, Vec3 c, int count, double spread) {
        level.sendParticles(particle, c.x, c.y, c.z, count, spread, spread * 0.5D, spread, 0.05D);
    }

    private static void puff(ServerLevel level, ParticleOptions particle, LivingEntity e, int count) {
        level.sendParticles(particle, e.getX(), e.getY() + e.getBbHeight() * 0.8D, e.getZ(),
                count, 0.3D, 0.3D, 0.3D, 0.02D);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 c, double radius, double yOffset) {
        int points = Math.max(8, (int) (radius * 8.0D));
        for (int i = 0; i < points; i++) {
            double angle = 2.0D * Math.PI * i / points;
            level.sendParticles(particle, c.x + Math.cos(angle) * radius, c.y - 0.4D + yOffset,
                    c.z + Math.sin(angle) * radius, 1, 0.0D, 0.05D, 0.0D, 0.01D);
        }
    }

    private RitualEffects() {}
}
