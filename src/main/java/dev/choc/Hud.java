package dev.choc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Hud {
    static final int CREAM = 0xFFF6E8D0, MUTED = 0xFFB99B80;

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Cps.poll(mc);
        if (mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) return;
        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        if (on("Low Health Warning")) lowHealth(ctx, mc, sw, sh);
        if (on("Info HUD")) info(ctx, mc, tr, sw, sh);
        if (on("Keystrokes")) keystrokes(ctx, mc, tr, sw, sh);
        if (on("Armor HUD")) armor(ctx, mc, tr, sw, sh);
        if (on("Potion HUD")) potions(ctx, mc, tr, sw, sh);
        if (on("Compass")) compass(ctx, mc, tr, sw);
        if (on("Watermark")) watermark(ctx, tr, sw);
        if (on("Crosshair Accent")) crosshair(ctx, sw, sh);
    }

    private static boolean on(String n) { return Modules.get(n).enabled; }

    private static void info(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sw, int sh) {
        Module info = Modules.get("Info HUD");
        List<String> lines = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (!m.enabled || m.lineFn == null) continue;
            String s = m.lineFn.apply(m);
            if (s != null && !s.isEmpty()) lines.add(s);
        }
        if (lines.isEmpty()) return;
        int lh = 11, maxW = 0;
        for (String s : lines) maxW = Math.max(maxW, tr.getWidth(s));
        int bw = maxW + 12, bh = lines.size() * lh + 6;
        String pos = info.m("Position");
        int x = pos.endsWith("Right") ? sw - bw - 6 : 6;
        int y = pos.startsWith("Bottom") ? sh - bh - 6 : 6;
        float op = (float) info.n("Opacity");
        if (info.b("Background")) {
            Draw.round(ctx, x, y, bw, bh, 4, Draw.argb(0x3A1D11, (int) (op * 235)), Draw.argb(0x1B0D07, (int) (op * 235)));
            ctx.fill(x + 4, y + 1, x + bw - 4, y + 2, Draw.argb(0xA06A3C, (int) (op * 200)));
        }
        if (info.b("Accent bar")) ctx.fill(x + 2, y + 4, x + 4, y + bh - 4, Draw.accentArgb());
        int ty = y + 4;
        for (String s : lines) { ctx.drawTextWithShadow(tr, s, x + 8, ty, CREAM); ty += lh; }
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sw, int sh) {
        Module m = Modules.get("Keystrokes");
        float op = (float) m.n("Opacity");
        int s = 19, g = 2;
        int rows = 2 + (m.b("Show jump") ? 1 : 0) + (m.b("Show mouse") ? 1 : 0);
        int total = s * 3 + g * 2;
        int bx = m.m("Position").endsWith("Right") ? sw - total - 8 : 8;
        int by = sh - (s * rows + g * (rows - 1)) - 8;
        key(ctx, tr, "W", mc.options.forwardKey.isPressed(), bx + s + g, by, s, s, op);
        key(ctx, tr, "A", mc.options.leftKey.isPressed(), bx, by + s + g, s, s, op);
        key(ctx, tr, "S", mc.options.backKey.isPressed(), bx + s + g, by + s + g, s, s, op);
        key(ctx, tr, "D", mc.options.rightKey.isPressed(), bx + 2 * (s + g), by + s + g, s, s, op);
        int y = by + 2 * (s + g);
        if (m.b("Show mouse")) {
            int hw = (total - g) / 2;
            key(ctx, tr, "LMB " + Cps.left(), mc.options.attackKey.isPressed(), bx, y, hw, s, op);
            key(ctx, tr, "RMB " + Cps.right(), mc.options.useKey.isPressed(), bx + hw + g, y, hw, s, op);
            y += s + g;
        }
        if (m.b("Show jump")) key(ctx, tr, "JUMP", mc.options.jumpKey.isPressed(), bx, y, total, s - 5, op);
    }

    private static void key(DrawContext ctx, TextRenderer tr, String label, boolean down, int x, int y, int w, int h, float op) {
        int acc = Draw.accentArgb();
        if (down) Draw.round(ctx, x, y, w, h, 3, Draw.fade(Draw.mul(acc, 1.1f), Math.min(1f, op + 0.2f)), Draw.fade(Draw.mul(acc, 0.7f), Math.min(1f, op + 0.2f)));
        else Draw.choc(ctx, x, y, w, h, 3, Draw.fade(0xFF4A2616, op));
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (w - tw) / 2, y + (h - 8) / 2, down ? 0xFF2A1408 : CREAM);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sw, int sh) {
        Module m = Modules.get("Armor HUD");
        EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
        boolean right = m.m("Side").equals("Right");
        int x = right ? sw - 62 : 6;
        int y = sh / 2 - 38;
        for (EquipmentSlot sl : slots) {
            ItemStack st = mc.player.getEquippedStack(sl);
            if (!st.isEmpty()) {
                ctx.drawItem(st, x, y);
                if (m.b("Durability") && st.isDamageable()) {
                    int left = st.getMaxDamage() - st.getDamage();
                    ctx.drawTextWithShadow(tr, Integer.toString(left), x + 19, y + 4, CREAM);
                }
            }
            y += 19;
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sw, int sh) {
        Module m = Modules.get("Potion HUD");
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            String s = e.getEffectType().value().getName().getString();
            if (e.getAmplifier() > 0) s += " " + (e.getAmplifier() + 1);
            if (m.b("Show time") && e.getDuration() >= 0) {
                int sec = e.getDuration() / 20;
                s += String.format(Locale.ROOT, "  %d:%02d", sec / 60, sec % 60);
            }
            lines.add(s);
        }
        if (lines.isEmpty()) return;
        boolean right = m.m("Side").equals("Right");
        int y = sh / 2 + 30;
        for (String s : lines) {
            int w = tr.getWidth(s);
            int x = right ? sw - w - 8 : 8;
            ctx.drawTextWithShadow(tr, s, x, y, Draw.accentArgb());
            y += 11;
        }
    }

    private static void compass(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int sw) {
        Module m = Modules.get("Compass");
        int bw = (int) m.n("Width");
        int x = (sw - bw) / 2, y = 4;
        Draw.round(ctx, x, y, bw, 14, 4, 0xDD3A1D11, 0xDD1B0D07);
        float yaw = mc.player.getYaw();
        String[] names = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };
        int acc = Draw.accentArgb();
        for (int i = 0; i < 8; i++) {
            float diff = (((i * 45f - yaw) % 360f) + 540f) % 360f - 180f;
            if (Math.abs(diff) > 85f) continue;
            int px = x + bw / 2 + (int) (diff / 90f * (bw / 2f));
            String s = names[i];
            ctx.drawTextWithShadow(tr, s, px - tr.getWidth(s) / 2, y + 3, s.length() == 1 ? acc : MUTED);
        }
        ctx.fill(x + bw / 2, y + 14, x + bw / 2 + 1, y + 18, acc);
        if (m.b("Show degrees")) {
            String d = String.format(Locale.ROOT, "%.0f", ((yaw % 360f) + 540f) % 360f);
            ctx.drawCenteredTextWithShadow(tr, Text.literal(d), x + bw / 2, y + 20, MUTED);
        }
    }

    private static void watermark(DrawContext ctx, TextRenderer tr, int sw) {
        boolean compact = Modules.get("Watermark").m("Style").equals("Compact");
        String s = compact ? "CHOC" : "CHOC CLIENT";
        int w = tr.getWidth(s) + 20;
        int x = sw - w - 6, y = 6;
        if (!Modules.get("Info HUD").enabled || !Modules.get("Info HUD").m("Position").equals("Top Right")) {
            Draw.round(ctx, x, y, w, 14, 4, 0xDD3A1D11, 0xDD1B0D07);
            Draw.choc(ctx, x + 4, y + 4, 6, 6, 1, 0xFF5A3219);
            ctx.drawTextWithShadow(tr, s, x + 14, y + 3, Draw.accentArgb());
        }
    }

    private static void crosshair(DrawContext ctx, int sw, int sh) {
        Module m = Modules.get("Crosshair Accent");
        int s = (int) m.n("Size"), d = (int) m.n("Gap");
        int cx = sw / 2, cy = sh / 2, col = Draw.accentArgb();
        corner(ctx, cx - d, cy - d, 1, 1, s, col);
        corner(ctx, cx + d, cy - d, -1, 1, s, col);
        corner(ctx, cx - d, cy + d, 1, -1, s, col);
        corner(ctx, cx + d, cy + d, -1, -1, s, col);
    }
    private static void corner(DrawContext ctx, int x, int y, int sx, int sy, int s, int col) {
        if (sx > 0) ctx.fill(x, y, x + s, y + 1, col); else ctx.fill(x - s + 1, y, x + 1, y + 1, col);
        if (sy > 0) ctx.fill(x, y, x + 1, y + s, col); else ctx.fill(x, y - s + 1, x + 1, y + 1, col);
    }

    private static void lowHealth(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        float hearts = mc.player.getHealth() / 2f;
        if (hearts <= 0 || hearts > Modules.get("Low Health Warning").n("Hearts")) return;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 200.0);
        for (int i = 0; i < 12; i++) {
            int al = (int) ((70 + 60 * pulse) * (1f - i / 12f));
            int col = Draw.argb(0xB01010, al), t = i * 2;
            ctx.fill(0, t, sw, t + 2, col);
            ctx.fill(0, sh - t - 2, sw, sh - t, col);
            ctx.fill(t, 0, t + 2, sh, col);
            ctx.fill(sw - t - 2, 0, sw - t, sh, col);
        }
    }
}
