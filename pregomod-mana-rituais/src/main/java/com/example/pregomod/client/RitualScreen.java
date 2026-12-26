package com.example.pregomod.client;

import com.example.pregomod.ClientManaData;
import com.example.pregomod.PregoConfig;
import com.example.pregomod.RitualElement;
import com.example.pregomod.RitualEffects;
import com.example.pregomod.RitualType;
import com.example.pregomod.network.InscribeRitualPacket;
import com.example.pregomod.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * Menu do giz: o jogador monta o desenho (formato + elemento + círculos de poder) e o inscreve no bloco.
 * O desenho é montado com símbolos prontos, então a forma é sempre reconhecida corretamente.
 */
public class RitualScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 240;
    private static final int WHITE = 0xFFFFFFFF;

    private final BlockPos pos;
    private final Direction face;

    private int type = RitualType.INSTANT.ordinal();
    private int element = 0;
    private int circles = 1;

    private int left;
    private int top;
    private final Button[] typeButtons = new Button[3];
    private final Button[] elementButtons = new Button[5];

    public RitualScreen(BlockPos pos, Direction face) {
        super(Component.translatable("screen.pregomod.ritual"));
        this.pos = pos;
        this.face = face;
    }

    @Override
    protected void init() {
        left = (this.width - PANEL_W) / 2;
        top = (this.height - PANEL_H) / 2;
        int maxCircles = PregoConfig.RITUAL_MAX_CIRCLES.get();

        for (int i = 0; i < 3; i++) {
            final int id = i;
            typeButtons[i] = this.addRenderableWidget(Button.builder(
                            Component.translatable(RitualType.byId(i).key()), b -> type = id)
                    .bounds(left + 40, top + 34 + i * 26, 100, 22).build());
        }
        for (int i = 0; i < 5; i++) {
            final int id = i;
            elementButtons[i] = this.addRenderableWidget(Button.builder(Component.empty(), b -> element = id)
                    .bounds(left + 10 + i * 26, top + 128, 24, 24).build());
            elementButtons[i].setTooltip(Tooltip.create(Component.translatable(RitualElement.byId(i).key())));
        }
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> circles = Math.max(1, circles - 1))
                .bounds(left + 10, top + 166, 22, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> circles = Math.min(maxCircles, circles + 1))
                .bounds(left + 108, top + 166, 22, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.pregomod.ritual.inscribe"),
                        b -> inscribe())
                .bounds(left + 10, top + 208, 120, 22).build());
    }

    private void inscribe() {
        ModNetwork.CHANNEL.sendToServer(new InscribeRitualPacket(pos, face, type, element, circles));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xE0181820);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFFB0A080);
        g.drawCenteredString(this.font, this.title, left + PANEL_W / 2, top + 10, 0xFFFFFF);

        // destaque do que está escolhido
        outline(g, typeButtons[type]);
        outline(g, elementButtons[element]);

        super.render(g, mouseX, mouseY, partialTick);

        // ícones sobre os botões
        for (int i = 0; i < 3; i++) {
            GlyphRenderer.shape(g, i, typeButtons[i].getX() - 16, typeButtons[i].getY() + 11, 8, 1.6F, WHITE);
        }
        for (int i = 0; i < 5; i++) {
            GlyphRenderer.glyph(g, i, elementButtons[i].getX() + 12, elementButtons[i].getY() + 12, 8, 1.5F, WHITE);
        }

        // textos de controle
        g.drawString(this.font, Component.translatable("screen.pregomod.ritual.type"), left + 10, top + 24 - 10, 0xAAAAAA, false);
        g.drawString(this.font, Component.translatable("screen.pregomod.ritual.element"), left + 10, top + 116, 0xAAAAAA, false);
        g.drawCenteredString(this.font, Component.translatable("screen.pregomod.ritual.circles", circles),
                left + 70, top + 172, 0xFFFFFF);

        int cost = circles * PregoConfig.RITUAL_MANA_PER_CIRCLE.get();
        int color = ClientManaData.mana + 0.01F >= cost ? 0x7FD0FF : 0xFF6060;
        g.drawString(this.font, Component.translatable("screen.pregomod.ritual.cost", cost,
                (int) ClientManaData.mana, ClientManaData.max), left + 10, top + 194, color, false);

        // pré-visualização do desenho
        float cx = left + 235;
        float cy = top + 105;
        GlyphRenderer.glyph(g, element, cx, cy, 20.0F, 2.2F, 0xFFFFFFFF);
        GlyphRenderer.shape(g, type, cx, cy, 32.0F, 2.2F, 0xFFFFE9A0);
        for (int k = 1; k <= circles; k++) {
            GlyphRenderer.circle(g, cx, cy, 32.0F + 9.0F * k, 1.8F, 0xFF9CD0FF);
        }

        // nome e descrição da magia que esse desenho faz
        String spell = RitualEffects.spellKey(RitualElement.byId(element), RitualType.byId(type));
        g.drawCenteredString(this.font, Component.translatable(spell), left + 235, top + PANEL_H - 42, 0xFFE070);
        g.drawWordWrap(this.font, Component.translatable(spell + ".desc"), left + 150, top + PANEL_H - 30, 180, 0xBBBBBB);
    }

    private void outline(GuiGraphics g, Button b) {
        g.renderOutline(b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4, 0xFFFFAA00);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
