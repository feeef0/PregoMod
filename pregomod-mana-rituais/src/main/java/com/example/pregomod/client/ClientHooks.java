package com.example.pregomod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Ponte para abrir telas só no cliente (chamada pelo giz via DistExecutor). */
public final class ClientHooks {
    public static void openRitualScreen(BlockPos pos, Direction face) {
        Minecraft.getInstance().setScreen(new RitualScreen(pos, face));
    }

    private ClientHooks() {}
}
