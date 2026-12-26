package lv;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Esp {
    public static void render(WorldRenderContext ctx) {
        LivingEntity e = Main.target;
        if (e == null) return;
        float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
        Vec3d p = e.getLerpedPos(delta).subtract(ctx.worldState().cameraRenderState.pos);
        float t = (System.currentTimeMillis() % 1_000_000) / 1000f;
        float h = e.getHeight(), w = e.getWidth();
        MatrixStack ms = ctx.matrices();

        ms.push();
        ms.translate(p.x, p.y, p.z);

        if (Module.SKULL.on) {
            VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.debugQuads());
            billboard(ms, ctx, h * 0.75f);
            Skull.skull(b, ms.peek().getPositionMatrix(), e.getHealth(), Module.SKULL);
            ms.pop();
        }

        // свечение: слой lightning складывает цвета
        VertexConsumer glow = ctx.consumers().getBuffer(RenderLayers.lightning());
        if (Module.SOULS.on) souls(glow, ms, ctx, t, h, w, Module.SOULS);
        if (Module.RING.on) ring(glow, ms.peek().getPositionMatrix(), t, h, w, Module.RING);
        if (Module.RHOMB.on) {
            billboard(ms, ctx, h / 2);
            frame(glow, ms, t, Module.RHOMB, false);
            ms.pop();
        }
        if (Module.ROUND.on) {
            billboard(ms, ctx, h / 2);
            frame(glow, ms, t, Module.ROUND, true);
            ms.pop();
        }
        ms.pop();
    }

    private static void billboard(MatrixStack ms, WorldRenderContext ctx, float y) {
        ms.push();
        ms.translate(0, y, 0);
        ms.multiply(ctx.worldState().cameraRenderState.orientation);
    }

    private static void v(VertexConsumer b, Matrix4f m, float x, float y, float z, int color) {
        b.vertex(m, x, y, z).color(color);
    }

    /** Четырёхугольник с двух сторон: слой lightning отсекает обратные грани. */
    private static void both(VertexConsumer b, Matrix4f m, float[] p, int c1, int c2) {
        int[] col = {c1, c1, c2, c2};
        for (int i = 0; i < 4; i++) v(b, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], col[i]);
        for (int i = 3; i >= 0; i--) v(b, m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], col[i]);
    }

    private static void quad(VertexConsumer b, Matrix4f m, float x, float y, float s, int color) {
        v(b, m, x, y, 0, color);
        v(b, m, x + s, y, 0, color);
        v(b, m, x + s, y + s, 0, color);
        v(b, m, x, y + s, 0, color);
    }

    private static void souls(VertexConsumer b, MatrixStack ms, WorldRenderContext ctx, float t, float h, float w, Module mod) {
        for (int soul = 0; soul < 3; soul++) {
            for (int i = 0; i < 24; i++) {
                float a = t * 2.5f - i * 0.09f + soul * 2.094f;
                float r = w * 0.9f + 0.15f;
                float y = h * 0.5f + (float) Math.sin(a * 1.3f + soul) * h * 0.35f;
                float size = 0.14f * mod.scale * (1 - i / 28f);
                ms.push();
                ms.translate(Math.cos(a) * r, y, Math.sin(a) * r);
                ms.multiply(ctx.worldState().cameraRenderState.orientation);
                Matrix4f m = ms.peek().getPositionMatrix();
                disc(b, m, size, Glass.argb(90 - i * 3, mod.rgb()));
                if (i == 0) disc(b, m, size * 0.45f, 0xE0FFFFFF);
                ms.pop();
            }
        }
    }

    private static void disc(VertexConsumer b, Matrix4f m, float r, int color) {
        int clear = color & 0xFFFFFF;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, c = (i + 1) * Math.PI / 6;
            both(b, m, new float[]{0, 0, 0, 0, 0, 0,
                    (float) Math.cos(c) * r, (float) Math.sin(c) * r, 0,
                    (float) Math.cos(a) * r, (float) Math.sin(a) * r, 0}, color, clear);
        }
    }

    private static void ring(VertexConsumer b, Matrix4f m, float t, float h, float w, Module mod) {
        float r = (w * 0.85f + 0.1f) * mod.scale;
        float y = (float) (Math.sin(t * 2.2) * 0.5 + 0.5) * h;
        float trail = (float) -Math.cos(t * 2.2) * 0.35f;
        int bright = Glass.argb(220, mod.rgb()), clear = Glass.argb(0, mod.rgb());
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI / 32, c = (i + 1) * Math.PI / 32;
            float x1 = (float) Math.cos(a) * r, z1 = (float) Math.sin(a) * r;
            float x2 = (float) Math.cos(c) * r, z2 = (float) Math.sin(c) * r;
            both(b, m, new float[]{x1, y, z1, x2, y, z2, x2, y + trail, z2, x1, y + trail, z1}, bright, clear);
            both(b, m, new float[]{x1, y - 0.02f, z1, x2, y - 0.02f, z2, x2, y + 0.02f, z2, x1, y + 0.02f, z1}, bright, bright);
        }
    }

    /** Четыре светящиеся скобы поверх цели: уголки (ромб) или дуги. */
    private static void frame(VertexConsumer b, MatrixStack ms, float t, Module mod, boolean arcs) {
        ms.translate(0, 0, 0.7f); // ближе к камере, чем тело; за стенами не видно
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(t * 1.4) * (arcs ? 90 : 12)));
        Matrix4f m = ms.peek().getPositionMatrix();
        float size = 0.55f * mod.scale * (1 + 0.05f * (float) Math.sin(t * 4));
        int[] tint = {0xFF9AD5, 0xFFF0A0, 0xFF9AD5, 0xFFF0A0};
        for (int side = 0; side < 4; side++) {
            int rgb = Glass.mix(tint[side], mod.rgb(), 0.35f);
            float[][] pts = new float[13][2];
            for (int i = 0; i <= 12; i++) {
                float k = i / 6f - 1;
                double a = side * Math.PI / 2 + Math.PI / 4 + k * 0.55;
                double base = side * Math.PI / 2;
                if (arcs) {
                    pts[i][0] = (float) Math.cos(a) * size;
                    pts[i][1] = (float) Math.sin(a) * size;
                } else {
                    float out = size * (1 - 0.3f * Math.abs(k)), across = size * 0.4f * k;
                    pts[i][0] = (float) (Math.cos(base) * out - Math.sin(base) * across);
                    pts[i][1] = (float) (Math.sin(base) * out + Math.cos(base) * across);
                }
            }
            for (float[] layer : new float[][]{{0.09f, 35}, {0.055f, 90}, {0.028f, 235}}) {
                int color = Glass.argb((int) layer[1], rgb);
                for (int i = 0; i < 12; i++) line(b, m, pts[i], pts[i + 1], layer[0] * mod.scale, color);
                disc(b, m, pts[0], layer[0] * mod.scale, color);
                disc(b, m, pts[12], layer[0] * mod.scale, color);
            }
        }
    }

    private static void line(VertexConsumer b, Matrix4f m, float[] p, float[] q, float r, int color) {
        float dx = q[0] - p[0], dy = q[1] - p[1], len = (float) Math.sqrt(dx * dx + dy * dy);
        float nx = -dy / len * r, ny = dx / len * r;
        both(b, m, new float[]{p[0] + nx, p[1] + ny, 0, q[0] + nx, q[1] + ny, 0,
                q[0] - nx, q[1] - ny, 0, p[0] - nx, p[1] - ny, 0}, color, color);
    }

    private static void disc(VertexConsumer b, Matrix4f m, float[] o, float r, int color) {
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5, c = (i + 1) * Math.PI / 5;
            both(b, m, new float[]{o[0], o[1], 0, o[0], o[1], 0,
                    o[0] + (float) Math.cos(c) * r, o[1] + (float) Math.sin(c) * r, 0,
                    o[0] + (float) Math.cos(a) * r, o[1] + (float) Math.sin(a) * r, 0}, color, color);
        }
    }
}
