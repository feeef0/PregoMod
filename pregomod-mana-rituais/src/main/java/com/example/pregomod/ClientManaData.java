package com.example.pregomod;

/** Cópia, no cliente, da mana do jogador local (enviada pelo servidor). Sem imports de cliente. */
public final class ClientManaData {
    public static float mana = 100.0F;
    public static int max = 100;
    /** Momento (ms) da última mudança de mana: o HUD fica visível um tempo depois dela. */
    public static long lastChangeMs = 0L;

    public static void set(float newMana, int newMax) {
        if ((int) newMana != (int) mana || newMax != max) {
            lastChangeMs = System.currentTimeMillis();
        }
        mana = newMana;
        max = newMax;
    }

    public static void reset() {
        mana = 100.0F;
        max = 100;
        lastChangeMs = 0L;
    }

    private ClientManaData() {}
}
