package com.example.pregomod;

import net.minecraftforge.common.ForgeConfigSpec;

/** Valores ajustáveis (arquivo config/pregomod-common.toml). */
public final class PregoConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue PULAO_VELOCITY;
    public static final ForgeConfigSpec.DoubleValue PULAO_RADIUS;
    public static final ForgeConfigSpec.DoubleValue PULAO_DAMAGE;
    public static final ForgeConfigSpec.IntValue PULAO_FIRE_SECONDS;
    public static final ForgeConfigSpec.IntValue PULAO_COOLDOWN;
    public static final ForgeConfigSpec.BooleanValue PULAO_DAMAGES_PLAYERS;

    public static final ForgeConfigSpec.DoubleValue COMPAIXAO_RADIUS;
    public static final ForgeConfigSpec.DoubleValue COMPAIXAO_HEAL;
    public static final ForgeConfigSpec.IntValue COMPAIXAO_FIRE_SECONDS;
    public static final ForgeConfigSpec.IntValue COMPAIXAO_COOLDOWN;

    public static final ForgeConfigSpec.BooleanValue PINGO_SPAWN_ENABLED;
    public static final ForgeConfigSpec.IntValue PINGO_SPAWN_COOLDOWN;
    public static final ForgeConfigSpec.IntValue PINGO_MAX_NEARBY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Habilidade Pulão").push("pulao");
        PULAO_VELOCITY = b.comment("Velocidade vertical do salto (1.8 sobe cerca de 20 blocos)")
                .defineInRange("launchVelocity", 1.8D, 0.5D, 4.0D);
        PULAO_RADIUS = b.comment("Raio da explosão de lava ao pousar (blocos)")
                .defineInRange("radius", 5.0D, 1.0D, 20.0D);
        PULAO_DAMAGE = b.comment("Dano de fogo da explosão (2 = 1 coração)")
                .defineInRange("damage", 8.0D, 0.0D, 100.0D);
        PULAO_FIRE_SECONDS = b.comment("Segundos em chamas depois da explosão")
                .defineInRange("fireSeconds", 6, 0, 60);
        PULAO_COOLDOWN = b.comment("Recarga em segundos")
                .defineInRange("cooldownSeconds", 15, 0, 600);
        PULAO_DAMAGES_PLAYERS = b.comment("A explosão machuca outros jogadores? (aliados do mesmo time e pets nunca são atingidos)")
                .define("damagesPlayers", false);
        b.pop();

        b.comment("Habilidade Compaixão").push("compaixao");
        COMPAIXAO_RADIUS = b.comment("Raio da chama de cura (blocos)")
                .defineInRange("radius", 6.0D, 1.0D, 30.0D);
        COMPAIXAO_HEAL = b.comment("Cura em pontos de vida (2 = 1 coração)")
                .defineInRange("heal", 8.0D, 0.0D, 100.0D);
        COMPAIXAO_FIRE_SECONDS = b.comment("Segundos de Resistência ao Fogo dada aos aliados")
                .defineInRange("fireResistanceSeconds", 30, 0, 600);
        COMPAIXAO_COOLDOWN = b.comment("Recarga em segundos")
                .defineInRange("cooldownSeconds", 20, 0, 600);
        b.pop();

        b.comment("Spawn do Pingo (florestas e desertos do Overworld, ao lado de poças de lava)").push("pingo");
        PINGO_SPAWN_ENABLED = b.comment("Liga/desliga o spawn automático do Pingo (o ovo de spawn sempre funciona)")
                .define("spawnEnabled", true);
        PINGO_SPAWN_COOLDOWN = b.comment("Segundos mínimos entre dois spawns para o mesmo jogador")
                .defineInRange("spawnCooldownSeconds", 300, 0, 86400);
        PINGO_MAX_NEARBY = b.comment("Máximo de Pingos vivos num raio de 96 blocos do jogador")
                .defineInRange("maxNearby", 1, 1, 10);
        b.pop();

        SPEC = b.build();
    }

    private PregoConfig() {}
}
