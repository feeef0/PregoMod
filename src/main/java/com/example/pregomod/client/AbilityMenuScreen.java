package com.example.pregomod.client;

import com.example.pregomod.ClientRaceData;
import com.example.pregomod.RaceManager;
import com.example.pregomod.network.ModNetwork;
import com.example.pregomod.network.SelectAbilityPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Menu de Habilidades: duas opções, com ícones de itens do próprio Minecraft. */
public class AbilityMenuScreen extends Screen {
    private static final int BUTTON_W = 110;
    private static final int BUTTON_H = 24;
    private static final int GAP = 8;

    public AbilityMenuScreen() {
        super(Component.translatable("screen.pregomod.abilities"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("ability.pregomod.pulao"),
                        button -> choose(RaceManager.ABILITY_PULAO))
                .bounds(cx - BUTTON_W - GAP, cy, BUTTON_W, BUTTON_H).build());
        this.addRenderableWidget(Button.builder(Component.translatable("ability.pregomod.compaixao"),
                        button -> choose(RaceManager.ABILITY_COMPAIXAO))
                .bounds(cx + GAP, cy, BUTTON_W, BUTTON_H).build());
    }

    private void choose(int ability) {
        ClientRaceData.ability = ability;
        ModNetwork.CHANNEL.sendToServer(new SelectAbilityPacket(ability));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int cx = this.width / 2;
        int cy = this.height / 2;

        graphics.drawCenteredString(this.font, this.title, cx, cy - 70, 0xFFFFFF);

        int leftX = cx - BUTTON_W - GAP;
        int rightX = cx + GAP;

        // destaque da habilidade escolhida
        int selectedX = ClientRaceData.ability == RaceManager.ABILITY_COMPAIXAO ? rightX : leftX;
        graphics.renderOutline(selectedX - 2, cy - 2, BUTTON_W + 4, BUTTON_H + 4, 0xFFFFAA00);

        super.render(graphics, mouseX, mouseY, partialTick);

        // ícones (itens do Minecraft) acima dos botões
        graphics.renderItem(new ItemStack(Items.FIRE_CHARGE), leftX + BUTTON_W / 2 - 8, cy - 28);
        graphics.renderItem(new ItemStack(Items.GOLDEN_APPLE), rightX + BUTTON_W / 2 - 8, cy - 28);

        // descrição da habilidade escolhida
        Component desc = Component.translatable(RaceManager.abilityKey(ClientRaceData.ability) + ".desc");
        graphics.drawCenteredString(this.font, desc, cx, cy + BUTTON_H + 14, 0xBBBBBB);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
