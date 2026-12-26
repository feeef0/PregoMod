package com.example.pregomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Um ritual inscrito numa face de bloco (armadilha ou passivo; os instantâneos não ficam gravados). */
public final class Ritual {
    public final BlockPos pos;
    public final Direction face;
    public final RitualType type;
    public final RitualElement element;
    public final int power;
    public final UUID owner;

    public Ritual(BlockPos pos, Direction face, RitualType type, RitualElement element, int power, UUID owner) {
        this.pos = pos;
        this.face = face;
        this.type = type;
        this.element = element;
        this.power = power;
        this.owner = owner;
    }

    public static String key(BlockPos pos, Direction face) {
        return pos.asLong() + ":" + face.get3DDataValue();
    }

    public String key() {
        return key(pos, face);
    }

    /** Ponto logo à frente da face, onde a magia acontece. */
    public Vec3 center() {
        return faceCenter(pos, face);
    }

    public static Vec3 faceCenter(BlockPos pos, Direction face) {
        return Vec3.atCenterOf(pos).add(face.getStepX() * 0.55D, face.getStepY() * 0.55D, face.getStepZ() * 0.55D);
    }

    /** Espaço de ar encostado na face: quem entra aqui "toca" o ritual. */
    public AABB touchBox() {
        return new AABB(pos.relative(face)).inflate(0.05D);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Pos", pos.asLong());
        tag.putInt("Face", face.get3DDataValue());
        tag.putInt("Type", type.ordinal());
        tag.putInt("Element", element.ordinal());
        tag.putInt("Power", power);
        tag.putUUID("Owner", owner);
        return tag;
    }

    public static Ritual load(CompoundTag tag) {
        RitualType type = RitualType.byId(tag.getInt("Type"));
        RitualElement element = RitualElement.byId(tag.getInt("Element"));
        if (type == null || element == null || !tag.hasUUID("Owner")) {
            return null;
        }
        return new Ritual(BlockPos.of(tag.getLong("Pos")), Direction.from3DDataValue(tag.getInt("Face")),
                type, element, tag.getInt("Power"), tag.getUUID("Owner"));
    }
}
