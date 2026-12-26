package com.example.pregomod;

import java.util.Locale;

/** Formato do ritual. A ordem (0,1,2) é a mesma dos botões do menu: triângulo, círculo, quadrado. */
public enum RitualType {
    TRAP,      // triângulo: armadilha, ativa ao toque
    INSTANT,   // círculo: instantâneo
    PASSIVE;   // quadrado: passivo, fica ativo até ser apagado

    public String key() {
        return "ritual.pregomod.type." + name().toLowerCase(Locale.ROOT);
    }

    public static RitualType byId(int id) {
        RitualType[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }
}
