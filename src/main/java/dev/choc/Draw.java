package dev.choc;

import net.minecraft.client.gui.DrawContext;

/** Chocolate-style drawing helpers: rounded gradients with bevelled highlights. */
public class Draw {
    public static int accent() {
        switch (Modules.get("Theme").m("Accent")) {
            case "Caramel": return 0xD08A3C;
            case "Mint": return 0x7FD6A8;
            case "Rose": return 0xE88AA0;
            case "Cream": return 0xF6E8D0;
            case "Sky": return 0x7FB8E8;
            default: return 0xE8B04A;
        }
    }
    public static int accentArgb() { return 0xFF000000 | accent(); }
    public static int argb(int rgb, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }
    public static int fade(int argb, float f) { int a = (int) ((argb >>> 24) * f); return (Math.max(0, Math.min(255, a)) << 24) | (argb & 0xFFFFFF); }
    public static int mul(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
    public static int lerp(int a, int b, float t) {
        int aa = (int) ((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
        int rr = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bb = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    /** Rounded rectangle with a vertical gradient. */
    public static void round(DrawContext c, int x, int y, int w, int h, int r, int top, int bot) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int inset = 0;
            if (i < r) { double d = r - i - 0.5; inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d))); }
            else if (i >= h - r) { double d = i - (h - r) + 0.5; inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d))); }
            int col = h <= 1 ? top : lerp(top, bot, i / (float) (h - 1));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
        }
    }

    /** A chocolate-bar piece: gradient body, bright top edge, dark bottom edge. */
    public static void choc(DrawContext c, int x, int y, int w, int h, int r, int base) {
        round(c, x, y, w, h, r, mul(base, 1.18f), mul(base, 0.80f));
        if (w > 2 * r + 2 && h > 4) {
            c.fill(x + r, y + 1, x + w - r, y + 2, mul(base, 1.5f));
            c.fill(x + r, y + h - 2, x + w - r, y + h - 1, mul(base, 0.55f));
        }
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y, x + 1, y + h, col);
        c.fill(x + w - 1, y, x + w, y + h, col);
    }
}
