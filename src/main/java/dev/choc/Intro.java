package dev.choc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Chocolate flood intro shown over the title screen once per launch. */
public class Intro {
    private static long start = -1;
    private static boolean played = false;

    public static boolean shouldPlay() { return !played && Modules.get("Startup Animation").enabled; }
    public static void begin() { played = true; start = System.currentTimeMillis(); }

    public static void render(DrawContext ctx) {
        if (start < 0) return;
        float total = (float) Modules.get("Startup Animation").n("Duration");
        float t = (System.currentTimeMillis() - start) / 1000f;
        if (t >= total) { start = -1; return; }
        float p = t / total;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int gold = Draw.accentArgb();
        int step = 4;

        for (int x = 0; x < w; x += step) {
            float seed = ((x / step * 37) % 23) / 23f;
            int top = 0, bottom = h;
            if (p < 0.35f) bottom = Math.min(h, (int) ((p / 0.35f) * h * (1f + 0.8f * seed)));
            else if (p > 0.75f) top = Math.min(h, (int) (((p - 0.75f) / 0.25f) * h * (1f + 0.8f * seed)));
            if (bottom <= top) continue;
            int col = Draw.lerp(0xFF3E2013, 0xFF22110A, seed);
            ctx.fill(x, top, x + step, bottom, col);
            ctx.fill(x, top, x + 1, bottom, Draw.mul(col, 1.25f));
            if (p < 0.35f && bottom < h) { ctx.fill(x, bottom, x + step, bottom + 3, gold); ctx.fill(x, bottom + 3, x + step, bottom + 5, Draw.mul(gold, 0.6f)); }
            if (p > 0.75f && top > 0) { ctx.fill(x, top - 3, x + step, top, gold); }
        }

        float a = p < 0.25f ? 0f : p < 0.4f ? (p - 0.25f) / 0.15f : p < 0.7f ? 1f : Math.max(0f, 1f - (p - 0.7f) / 0.1f);
        int al = (int) (a * 255);
        if (al < 12) return;

        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int cx = w / 2, cy = h / 2;
        // chocolate bar logo: 3x2 squares with a gold wrapper strip
        for (int row = 0; row < 2; row++)
            for (int col = 0; col < 3; col++) {
                int bx = cx - 30 + col * 21, by = cy - 52 + row * 21;
                Draw.choc(ctx, bx, by, 19, 19, 3, Draw.argb(0x5A3219, al));
                Draw.round(ctx, bx + 4, by + 4, 11, 11, 2, Draw.argb(0x3A1D11, al), Draw.argb(0x6B4128, al));
            }
        Draw.round(ctx, cx - 34, cy - 8, 68, 7, 3, Draw.argb(0xFFD98A, al), Draw.argb(0xB8772A, al));
        ctx.drawCenteredTextWithShadow(tr, Text.literal("C  H  O  C     C  L  I  E  N  T"), cx, cy + 6, Draw.argb(0xFFD98A, al));
        ctx.drawCenteredTextWithShadow(tr, Text.literal("the sweetest client experience"), cx, cy + 19, Draw.argb(0xF6E8D0, al));
        float prog = Math.max(0f, Math.min(1f, (p - 0.1f) / 0.65f));
        int bw = 140;
        Draw.round(ctx, cx - bw / 2 - 1, cy + 34, bw + 2, 7, 3, Draw.argb(0xB8772A, al), Draw.argb(0x6B4128, al));
        Draw.round(ctx, cx - bw / 2, cy + 35, bw, 5, 2, Draw.argb(0x160A05, al), Draw.argb(0x22110A, al));
        if (prog > 0.02f) Draw.round(ctx, cx - bw / 2, cy + 35, (int) (bw * prog), 5, 2, Draw.argb(0xFFD98A, al), Draw.argb(0xC8861F, al));
    }
}
