package com.example.pregomod.client;

import com.example.pregomod.ClientManaData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Barra de mana no canto inferior direito. Aparece quando a mana muda ou não está cheia. */
public final class ManaOverlay {
    private static final long STAY_MS = 4000L;
    private static final long FADE_MS = 1000L;

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        float mana = ClientManaData.mana;
        int max = Math.max(1, ClientManaData.max);

        float alpha = 1.0F;
        if (mana >= max) { // cheia: some depois de uns segundos
            long elapsed = System.currentTimeMillis() - ClientManaData.lastChangeMs;
            if (elapsed > STAY_MS + FADE_MS) {
                return;
            }
            if (elapsed > STAY_MS) {
                alpha = 1.0F - (elapsed - STAY_MS) / (float) FADE_MS;
            }
        }
        if (alpha < 0.08F) {
            return;
        }

        int a = (int) (alpha * 255.0F) << 24;
        int barW = 100;
        int barH = 8;
        int x = width - barW - 12;
        int y = height - 22;
        int filled = (int) (barW * Math.min(1.0F, mana / max));

        g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, a | 0x0C0C18);
        g.fill(x, y, x + barW, y + barH, a | 0x28304A);
        g.fill(x, y, x + filled, y + barH, a | 0x3D8BFF);
        g.fill(x, y, x + filled, y + 2, a | 0x8CC2FF);
        g.drawString(mc.font, Component.translatable("hud.pregomod.mana", (int) mana, max), x, y - 11, a | 0xBFD8FF, true);
    }

    private ManaOverlay() {}
}
