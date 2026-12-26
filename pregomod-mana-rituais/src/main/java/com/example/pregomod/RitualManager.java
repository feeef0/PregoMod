package com.example.pregomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Lógica de servidor dos rituais: inscrever, apagar e processar armadilhas/passivos a cada tick. */
public final class RitualManager {

    // ---------------------------------------------------------------- inscrever

    public static void inscribe(ServerPlayer player, BlockPos pos, Direction face,
                                int typeId, int elementId, int circles) {
        InteractionHand hand = chalkHand(player);
        if (hand == null) {
            player.displayClientMessage(Component.translatable("message.pregomod.ritual.no_chalk"), true);
            return;
        }
        RitualType type = RitualType.byId(typeId);
        RitualElement element = RitualElement.byId(elementId);
        if (type == null || element == null || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0D) {
            return;
        }
        circles = Mth.clamp(circles, 1, PregoConfig.RITUAL_MAX_CIRCLES.get());

        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        BlockPos front = pos.relative(face);
        if (!state.isFaceSturdy(level, pos, face)
                || !level.getBlockState(front).getCollisionShape(level, front).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.pregomod.ritual.bad_surface"), true);
            return;
        }

        RitualSavedData data = RitualSavedData.get(level);
        if (type != RitualType.INSTANT) {
            if (data.get(pos, face) != null) {
                player.displayClientMessage(Component.translatable("message.pregomod.ritual.exists"), true);
                return;
            }
            if (data.countOwnedBy(player.getUUID()) >= PregoConfig.RITUAL_MAX_PER_PLAYER.get()) {
                player.displayClientMessage(Component.translatable("message.pregomod.ritual.limit"), true);
                return;
            }
        }

        int cost = circles * PregoConfig.RITUAL_MANA_PER_CIRCLE.get();
        if (!ManaManager.consume(player, cost)) {
            player.displayClientMessage(Component.translatable("message.pregomod.no_mana", cost), true);
            return;
        }

        ItemStack chalk = player.getItemInHand(hand);
        chalk.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));

        Vec3 center = Ritual.faceCenter(pos, face);
        if (type == RitualType.INSTANT) {
            RitualEffects.cast(level, player.getUUID(), center, element, type, circles);
        } else {
            data.add(new Ritual(pos, face, type, element, circles, player.getUUID()));
            level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z, 20, 0.3D, 0.3D, 0.3D, 0.5D);
        }
        player.displayClientMessage(Component.translatable("message.pregomod.ritual.inscribed",
                Component.translatable(RitualEffects.spellKey(element, type))), true);
    }

    public static void erase(ServerPlayer player, BlockPos pos, Direction face) {
        ServerLevel level = player.serverLevel();
        RitualSavedData data = RitualSavedData.get(level);
        Ritual ritual = data.get(pos, face);
        if (ritual == null) {
            return;
        }
        data.remove(ritual);
        Vec3 c = ritual.center();
        level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 12, 0.25D, 0.25D, 0.25D, 0.02D);
        player.displayClientMessage(Component.translatable("message.pregomod.ritual.erased"), true);
    }

    private static InteractionHand chalkHand(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof ChalkItem) {
            return InteractionHand.MAIN_HAND;
        }
        if (player.getOffhandItem().getItem() instanceof ChalkItem) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    // ----------------------------------------------------------- tick por dimensão

    public static void tickLevel(ServerLevel level) {
        RitualSavedData data = RitualSavedData.get(level);
        List<Ritual> rituals = data.all();
        if (rituals.isEmpty()) {
            return;
        }
        long time = level.getGameTime();
        for (Ritual ritual : rituals) {
            if (!level.hasChunkAt(ritual.pos)) {
                continue;
            }
            // o bloco foi quebrado/trocado: o desenho some junto
            if (!level.getBlockState(ritual.pos).isFaceSturdy(level, ritual.pos, ritual.face)) {
                data.remove(ritual);
                continue;
            }
            if (time % 20L == 0L) {
                showMark(level, ritual);
            }
            if (ritual.type == RitualType.TRAP) {
                if (time % 5L == 0L && hasTrigger(level, ritual)) {
                    RitualEffects.cast(level, ritual.owner, ritual.center(), ritual.element, ritual.type, ritual.power);
                    data.remove(ritual); // a armadilha se desfaz depois de ativada
                }
            } else if (ritual.type == RitualType.PASSIVE && time % 20L == 0L) {
                RitualEffects.cast(level, ritual.owner, ritual.center(), ritual.element, ritual.type, ritual.power);
            }
        }
    }

    private static boolean hasTrigger(ServerLevel level, Ritual ritual) {
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ritual.owner);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, ritual.touchBox())) {
            if (RitualEffects.isHostile(owner, e)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ marca visível

    /** O desenho no bloco é mostrado com partículas do elemento: contorno do formato + um anel por poder. */
    private static void showMark(ServerLevel level, Ritual ritual) {
        Vec3 c = ritual.center();
        if (level.getNearestPlayer(c.x, c.y, c.z, 48.0D, false) == null) {
            return;
        }
        Vec3 base = Vec3.atCenterOf(ritual.pos).add(ritual.face.getStepX() * 0.51D,
                ritual.face.getStepY() * 0.51D, ritual.face.getStepZ() * 0.51D);
        Vec3[] axes = planeAxes(ritual.face);
        var particle = ritual.element.particle();

        List<double[]> points = new ArrayList<>();
        shapePoints(ritual.type, 0.16D, points);
        int rings = Math.min(ritual.power, 3);
        for (int k = 1; k <= rings; k++) {
            double radius = 0.16D + 0.09D * k;
            for (int i = 0; i < 8; i++) {
                double angle = 2.0D * Math.PI * i / 8.0D;
                points.add(new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius});
            }
        }
        points.add(new double[]{0.0D, 0.0D}); // o elemento, no centro

        for (double[] pt : points) {
            Vec3 p = base.add(axes[0].scale(pt[0])).add(axes[1].scale(pt[1]));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static Vec3[] planeAxes(Direction face) {
        switch (face.getAxis()) {
            case Y: return new Vec3[]{new Vec3(1, 0, 0), new Vec3(0, 0, 1)};
            case X: return new Vec3[]{new Vec3(0, 0, 1), new Vec3(0, 1, 0)};
            default: return new Vec3[]{new Vec3(1, 0, 0), new Vec3(0, 1, 0)};
        }
    }

    private static void shapePoints(RitualType type, double radius, List<double[]> out) {
        int sides = type == RitualType.TRAP ? 3 : type == RitualType.PASSIVE ? 4 : 0;
        if (sides == 0) { // círculo
            for (int i = 0; i < 10; i++) {
                double angle = 2.0D * Math.PI * i / 10.0D;
                out.add(new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius});
            }
            return;
        }
        double offset = sides == 3 ? -Math.PI / 2.0D : -Math.PI / 4.0D;
        int perEdge = 3;
        for (int s = 0; s < sides; s++) {
            double a0 = offset + 2.0D * Math.PI * s / sides;
            double a1 = offset + 2.0D * Math.PI * (s + 1) / sides;
            for (int k = 0; k < perEdge; k++) {
                double t = k / (double) perEdge;
                double x = Math.cos(a0) + (Math.cos(a1) - Math.cos(a0)) * t;
                double y = Math.sin(a0) + (Math.sin(a1) - Math.sin(a0)) * t;
                out.add(new double[]{x * radius, y * radius});
            }
        }
    }

    private RitualManager() {}
}
