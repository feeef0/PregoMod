package com.example.pregomod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/** Teclas padrão: Z usa a habilidade escolhida; Shift+Z abre o menu. Mudam em Opções > Controles. */
public final class ModKeys {
    public static final String CATEGORY = "key.categories.pregomod";

    public static final KeyMapping USE_ABILITY = new KeyMapping(
            "key.pregomod.use_ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Z),
            CATEGORY);

    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key.pregomod.open_menu",
            KeyConflictContext.IN_GAME,
            KeyModifier.SHIFT,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Z),
            CATEGORY);

    private ModKeys() {}
}
