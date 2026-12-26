package lv;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.player.PlayerEntity;
import org.lwjgl.glfw.GLFW;
import java.util.Locale;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Hud {
    private static float hpShown = 1f;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static Module dragged;
    private static boolean wasDown;
    private static int gx, gy;
    private static double mouseX, mouseY;
    private static boolean chat, down;

    /** Начало элемента; в открытом чате его можно тащить мышкой. */
    private static void begin(DrawContext c, Module m, int x, int y, int w, int h) {
        float s = m.scale;
        x += m.x; y += m.y;
        if (chat && down && !wasDown && dragged == null
                && mouseX >= x && mouseX < x + w * s && mouseY >= y && mouseY < y + h * s) {
            dragged = m;
            gx = (int) mouseX - m.x; gy = (int) mouseY - m.y;
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(s, s);
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        var f = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        chat = mc.currentScreen instanceof ChatScreen;
        down = chat && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        mouseX = mc.mouse.getScaledX(mc.getWindow());
        mouseY = mc.mouse.getScaledY(mc.getWindow());
        if (dragged != null && down) { dragged.x = (int) mouseX - gx; dragged.y = (int) mouseY - gy; }
        if (dragged != null && !down) { dragged = null; Module.save(); }

        Module m = Module.WATERMARK;
        if (m.on) {
            int ping = 0;
            if (mc.getNetworkHandler() != null) {
                PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            String title = "✦ s1mplevisual";
            String info = "  |  " + mc.getCurrentFps() + " fps  |  " + ping + " ms  |  "
                    + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            int tw = f.getWidth(title);
            begin(c, m, 6, 6, tw + f.getWidth(info) + 16, 19);
            Glass.panel(c, 0, 0, tw + f.getWidth(info) + 16, 19, 8, m.rgb());
            Glass.gradientText(c, f, title, 8, 6, m.rgb());
            c.drawText(f, info, 8 + tw, 6, 0xFFD0D4E0, false);
            c.getMatrices().popMatrix();
        }

        m = Module.INFO;
        if (m.on) {
            String a = String.format("XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            double dx = mc.player.getX() - mc.player.lastX, dz = mc.player.getZ() - mc.player.lastZ;
            String b = String.format("Скорость %.1f б/с", Math.sqrt(dx * dx + dz * dz) * 20);
            begin(c, m, 6, sh - (int) (34 * m.scale), 110, 28);
            Glass.panel(c, 0, 0, Math.max(f.getWidth(a), f.getWidth(b)) + 14, 28, 7, m.rgb());
            c.drawText(f, a, 7, 5, 0xFFFFFFFF, true);
            c.drawText(f, b, 7, 16, 0xFF000000 | m.rgb(), true);
            c.getMatrices().popMatrix();
        }

        m = Module.ARMOR;
        if (m.on) {
            begin(c, m, sw / 2 + 98, sh - (int) (24 * m.scale), 80, 22);
            Glass.panel(c, 0, 0, 80, 22, 7, m.rgb());
            for (int i = 0; i < 4; i++) {
                ItemStack s = mc.player.getEquippedStack(SLOTS[i]);
                c.drawItem(s, 4 + i * 18, 3);
                c.drawStackOverlay(f, s, 4 + i * 18, 3);
            }
            c.getMatrices().popMatrix();
        }

        m = Module.POTIONS;
        if (m.on && (chat || !mc.player.getStatusEffects().isEmpty())) {
            begin(c, m, 6, 32, 130, 8 + mc.player.getStatusEffects().size() * 11);
            Glass.panel(c, 0, 0, 130, 8 + mc.player.getStatusEffects().size() * 11, 7, m.rgb());
            int y = 5;
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String name = e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1);
                String time = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
                c.drawText(f, f.trimToWidth(name, 90), 7, y, 0xFFFFFFFF, true);
                c.drawText(f, time, 123 - f.getWidth(time), y, 0xFF000000 | m.rgb(), true);
                y += 11;
            }
            c.getMatrices().popMatrix();
        }

        m = Module.TARGETHUD;
        LivingEntity t = Main.target != null ? Main.target : chat ? mc.player : null;
        if (m.on && t != null) {
            float k = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
            hpShown += (k - hpShown) * 0.1f;
            begin(c, m, sw / 2 - 65, sh / 2 + 50, 130, 32);
            Glass.rect(c, 0, 0, 130, 32, 7, 0xD0202024);
            PlayerListEntry skin = t instanceof PlayerEntity && mc.getNetworkHandler() != null
                    ? mc.getNetworkHandler().getPlayerListEntry(t.getUuid()) : null;
            if (skin != null) PlayerSkinDrawer.draw(c, skin.getSkinTextures(), 4, 4, 24);
            else {
                Glass.rect(c, 4, 4, 24, 24, 4, 0xFF34343A);
                c.drawText(f, "?", 13, 12, 0xFFA0A0A8, false);
            }
            c.drawText(f, f.trimToWidth(t.getName().getString(), 68), 33, 7, 0xFFFFFFFF, false);
            c.drawText(f, String.format(Locale.ROOT, "%.1fm", mc.player.distanceTo(t)), 33, 18, 0xFF9A9AA4, false);
            for (int i = 0; i < 120; i++) {
                double a = i * Math.PI / 60 - Math.PI / 2;
                int px = 114 + (int) Math.round(Math.cos(a) * 11), py = 16 + (int) Math.round(Math.sin(a) * 11);
                c.fill(px - 1, py - 1, px + 1, py + 1, i < hpShown * 120 ? 0xFF000000 | m.rgb() : 0xFF404048);
            }
            String hp = String.valueOf((int) Math.ceil(t.getHealth()));
            c.drawText(f, hp, 114 - f.getWidth(hp) / 2, 12, 0xFFFFFFFF, false);
            c.getMatrices().popMatrix();
        }
        wasDown = down;
    }
}
