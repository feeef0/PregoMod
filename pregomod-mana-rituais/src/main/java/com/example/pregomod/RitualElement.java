package com.example.pregomod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.Locale;

/** Elementos base: água, fogo, raio, terra, ar (ordem igual à dos botões do menu). */
public enum RitualElement {
    WATER, FIRE, LIGHTNING, EARTH, AIR;

    public String key() {
        return "ritual.pregomod.element." + name().toLowerCase(Locale.ROOT);
    }

    public ParticleOptions particle() {
        switch (this) {
            case WATER: return ParticleTypes.SPLASH;
            case FIRE: return ParticleTypes.FLAME;
            case LIGHTNING: return ParticleTypes.ELECTRIC_SPARK;
            case EARTH: return ParticleTypes.ASH;
            default: return ParticleTypes.CLOUD;
        }
    }

    public static RitualElement byId(int id) {
        RitualElement[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }
}
