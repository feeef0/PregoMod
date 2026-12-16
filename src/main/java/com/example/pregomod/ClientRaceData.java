package com.example.pregomod;

/** Cópia, no cliente, dos dados de raça do jogador local (enviada pelo servidor). Sem imports de cliente. */
public final class ClientRaceData {
    public static String race = "";
    public static int ability = 0;

    public static boolean isLavaBeing() {
        return RaceManager.LAVA_BEING.equals(race);
    }

    public static void reset() {
        race = "";
        ability = 0;
    }

    private ClientRaceData() {}
}
