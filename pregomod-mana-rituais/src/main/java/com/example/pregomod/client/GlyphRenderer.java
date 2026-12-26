package com.example.pregomod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Desenha, no menu, os símbolos dos rituais com traços vetoriais (sem texturas):
 * glifos dos 5 elementos, as 3 formas (triângulo, círculo, quadrado) e círculos de poder.
 * Coordenadas dos glifos: -1..1, com y para baixo.
 */
public final class GlyphRenderer {
    private static final float[][][] GLYPHS = new float[5][][];

    static {
        // 0 = água: espiral que fecha para o centro
        GLYPHS[0] = new float[][]{spiral()};
        // 1 = fogo: barra no topo e um "V" que desce
        GLYPHS[1] = new float[][]{
                {-0.7F, -0.7F, 0.7F, -0.7F},
                {-0.55F, -0.7F, 0.0F, 0.8F, 0.7F, -0.7F},
                {-0.75F, -0.2F, -0.4F, 0.25F}};
        // 2 = raio: zigue-zague
        GLYPHS[2] = new float[][]{{0.35F, -0.9F, -0.5F, 0.05F, 0.1F, 0.05F, -0.35F, 0.9F}};
        // 3 = terra: arco com um traço dentro
        GLYPHS[3] = new float[][]{
                {-0.6F, 0.8F, -0.6F, -0.6F, 0.6F, -0.6F, 0.6F, 0.8F},
                {-0.2F, 0.05F, 0.2F, 0.05F}};
        // 4 = ar: "c" aberto com cauda
        GLYPHS[4] = new float[][]{arc(0.0F, -0.15F, 0.55F, 40.0F, 320.0F, 20), {-0.1F, 0.4F, 0.15F, 0.65F, 0.45F, 0.85F}};
    }

    private static float[] spiral() {
        int n = 30;
        float[] p = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double angle = Math.PI * 0.2D + t * Math.PI * 3.0D;
            double radius = 0.9D - 0.75D * t;
            p[i * 2] = (float) (Math.cos(angle) * radius);
            p[i * 2 + 1] = (float) (Math.sin(angle) * radius);
        }
        return p;
    }

    private static float[] arc(float cx, float cy, float r, float fromDeg, float toDeg, int n) {
        float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * i / n);
            p[i * 2] = cx + (float) Math.cos(a) * r;
            p[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        return p;
    }

    // ------------------------------------------------------------------ API

    /** Glifo de um elemento (0 água, 1 fogo, 2 raio, 3 terra, 4 ar), com "scale" pixels de meia-largura. */
    public static void glyph(GuiGraphics g, int element, float cx, float cy, float scale, float thickness, int color) {
        Batch batch = Batch.begin(g, color);
        for (float[] stroke : GLYPHS[element]) {
            for (int i = 0; i + 3 < stroke.length; i += 2) {
                batch.segment(cx + stroke[i] * scale, cy + stroke[i + 1] * scale,
                        cx + stroke[i + 2] * scale, cy + stroke[i + 3] * scale, thickness);
            }
        }
        batch.end();
    }

    /** Forma do ritual: 0 = triângulo, 1 = círculo, 2 = quadrado. */
    public static void shape(GuiGraphics g, int type, float cx, float cy, float radius, float thickness, int color) {
        if (type == 1) {
            circle(g, cx, cy, radius, thickness, color);
            return;
        }
        int sides = type == 0 ? 3 : 4;
        double offset = type == 0 ? -Math.PI / 2.0D : -Math.PI / 4.0D;
        float r = type == 0 ? radius : radius * 1.0F;
        Batch batch = Batch.begin(g, color);
        for (int i = 0; i < sides; i++) {
            double a0 = offset + 2.0D * Math.PI * i / sides;
            double a1 = offset + 2.0D * Math.PI * (i + 1) / sides;
            batch.segment(cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r,
                    cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, thickness);
        }
        batch.end();
    }

    public static void circle(GuiGraphics g, float cx, float cy, float radius, float thickness, int color) {
        int n = Math.max(24, (int) (radius * 1.2F));
        Batch batch = Batch.begin(g, color);
        for (int i = 0; i < n; i++) {
            double a0 = 2.0D * Math.PI * i / n;
            double a1 = 2.0D * Math.PI * (i + 1) / n;
            batch.segment(cx + (float) Math.cos(a0) * radius, cy + (float) Math.sin(a0) * radius,
                    cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius, thickness);
        }
        batch.end();
    }

    // ------------------------------------------------------------ desenho de traços

    /** Junta vários traços numa única chamada de desenho. */
    private static final class Batch {
        private final BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        private final Matrix4f matrix;
        private final float r, g, b, a;

        private Batch(Matrix4f matrix, int argb) {
            this.matrix = matrix;
            this.a = ((argb >>> 24) & 255) / 255.0F;
            this.r = ((argb >>> 16) & 255) / 255.0F;
            this.g = ((argb >>> 8) & 255) / 255.0F;
            this.b = (argb & 255) / 255.0F;
        }

        static Batch begin(GuiGraphics graphics, int argb) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            Batch batch = new Batch(graphics.pose().last().pose(), argb);
            batch.buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            return batch;
        }

        void segment(float x1, float y1, float x2, float y2, float thickness) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 0.001F) {
                return;
            }
            float ux = dx / len;
            float uy = dy / len;
            float half = thickness * 0.5F;
            // prolonga um pouco as pontas para as emendas não ficarem com buracos
            x1 -= ux * half;
            y1 -= uy * half;
            x2 += ux * half;
            y2 += uy * half;
            float nx = -uy * half;
            float ny = ux * half;
            vertex(x1 + nx, y1 + ny);
            vertex(x2 + nx, y2 + ny);
            vertex(x2 - nx, y2 - ny);
            vertex(x1 - nx, y1 - ny);
        }

        private void vertex(float x, float y) {
            buffer.vertex(matrix, x, y, 0.0F).color(r, g, b, a).endVertex();
        }

        void end() {
            BufferUploader.drawWithShader(buffer.end());
            RenderSystem.disableBlend();
        }
    }

    private GlyphRenderer() {}
}
