package dev.choc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Chocolate-bar menu: category sidebar | module list | settings panel. Mouse is polled via GLFW. */
public class ChocScreen extends Screen {
    static final int W = 450, H = 280;
    static final int CREAM = 0xFFF6E8D0, MUTED = 0xFFB99B80;

    private static int wx = -1, wy = -1;
    private static Module.Category cat = Module.Category.HUD;
    private static Module selected = null;
    private static int scroll = 0;

    private boolean wasL, wasR, dragWin;
    private int dragDX, dragDY, dragX, dragW;
    private Setting.Num dragNum;

    public ChocScreen() { super(Text.literal("Choc Client")); }

    @Override protected void init() {
        if (wx < 0) { wx = (width - W) / 2; wy = (height - H) / 2; }
    }
    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { super.removed(); Config.save(); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { scroll -= (int) (v * 24); return true; }

    private static boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void text(DrawContext c, String s, int x, int y, int col) { c.drawTextWithShadow(textRenderer, s, x, y, col); }

    private void pill(DrawContext c, int x, int y, boolean on, int acc) {
        if (on) {
            Draw.round(c, x, y, 26, 12, 6, Draw.mul(acc, 1.1f), Draw.mul(acc, 0.7f));
            Draw.round(c, x + 14, y + 2, 10, 8, 4, 0xFF3A1D11, 0xFF24120A);
        } else {
            Draw.round(c, x, y, 26, 12, 6, 0xFF160A05, 0xFF2A150C);
            Draw.round(c, x + 2, y + 2, 10, 8, 4, 0xFFB99B80, 0xFF8A6F58);
        }
    }

    private List<String> wrap(String s, int w) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (textRenderer.getWidth(t) > w && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Module menu = Modules.get("Menu");
        float op = (float) menu.n("Opacity");
        int acc = Draw.accentArgb();
        if (menu.b("Dim background")) ctx.fill(0, 0, width, height, 0xAA120804);

        long hnd = MinecraftClient.getInstance().getWindow().getHandle();
        boolean downL = GLFW.glfwGetMouseButton(hnd, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean downR = GLFW.glfwGetMouseButton(hnd, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean pressL = downL && !wasL, pressR = downR && !wasR;
        wasL = downL; wasR = downR;

        if (dragWin) {
            if (downL) { wx = Math.max(-W + 60, Math.min(width - 60, mx - dragDX)); wy = Math.max(0, Math.min(height - 30, my - dragDY)); }
            else dragWin = false;
        }
        if (dragNum != null) {
            if (downL) dragNum.setFromT((mx - dragX) / (double) dragW); else dragNum = null;
        }

        // ---- window ----
        Draw.round(ctx, wx - 1, wy - 1, W + 2, H + 2, 7, Draw.fade(0xFFD9A441, op), Draw.fade(0xFF5A3418, op));
        Draw.round(ctx, wx, wy, W, H, 6, Draw.fade(0xFF3A1D11, op), Draw.fade(0xFF1B0D07, op));
        if (menu.b("Chocolate grid")) {
            for (int gx = wx + 24; gx < wx + W - 4; gx += 24) ctx.fill(gx, wy + 31, gx + 1, wy + H - 4, 0x16000000);
            for (int gy = wy + 56; gy < wy + H - 4; gy += 24) ctx.fill(wx + 4, gy, wx + W - 4, gy + 1, 0x16000000);
        }

        // ---- header ----
        Draw.round(ctx, wx, wy, W, 28, 6, Draw.fade(0xFF4E2917, op), Draw.fade(0xFF2A150C, op));
        ctx.fill(wx + 3, wy + 28, wx + W - 3, wy + 29, acc);
        for (int i = 0; i < 3; i++) Draw.choc(ctx, wx + 10 + i * 8, wy + 10, 7, 7, 2, 0xFF6B4128);
        Text title = Text.literal("CHOC").formatted(Formatting.BOLD);
        ctx.drawTextWithShadow(textRenderer, title, wx + 38, wy + 10, acc);
        text(ctx, "CLIENT", wx + 38 + textRenderer.getWidth(title) + 4, wy + 10, CREAM);
        int on = 0; for (Module m : Modules.ALL) if (m.enabled && m.toggleable) on++;
        String cnt = on + " active";
        text(ctx, cnt, wx + W - 30 - textRenderer.getWidth(cnt), wy + 10, MUTED);
        boolean hovX = in(mx, my, wx + W - 22, wy + 5, 16, 18);
        text(ctx, "x", wx + W - 17, wy + 10, hovX ? 0xFFFF8C7A : MUTED);
        if (pressL && hovX) { close(); return; }
        if (pressL && in(mx, my, wx, wy, W - 24, 28)) { dragWin = true; dragDX = mx - wx; dragDY = my - wy; }

        int top = wy + 36, bodyH = H - 36 - 26;

        // ---- sidebar ----
        int sx = wx + 8, sw = 84;
        Module.Category[] cats = Module.Category.values();
        for (int i = 0; i < cats.length; i++) {
            int y = top + i * 27;
            boolean sel = cats[i] == cat, hov = in(mx, my, sx, y, sw, 24);
            Draw.choc(ctx, sx, y, sw, 24, 4, sel ? 0xFF65391D : (hov ? 0xFF4C2916 : 0xFF3B1E11));
            if (sel) ctx.fill(sx + 1, y + 5, sx + 3, y + 19, acc);
            text(ctx, cats[i].label, sx + 9, y + 8, sel ? acc : CREAM);
            String n = Integer.toString(Modules.inCategory(cats[i]).size());
            text(ctx, n, sx + sw - 6 - textRenderer.getWidth(n), y + 8, MUTED);
            if (pressL && hov) { cat = cats[i]; scroll = 0; selected = null; }
        }
        text(ctx, "Right Shift", sx + 4, top + bodyH - 20, MUTED);
        text(ctx, "opens menu", sx + 4, top + bodyH - 10, MUTED);

        // ---- module list ----
        int lx = wx + 100, lw = 170, ly = top, lh = bodyH;
        Draw.round(ctx, lx - 2, ly - 2, lw + 4, lh + 4, 4, 0x55000000, 0x55000000);
        List<Module> mods = Modules.inCategory(cat);
        int rowH = 26, gap = 3;
        int maxScroll = Math.max(0, mods.size() * (rowH + gap) + 2 - lh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        ctx.enableScissor(lx, ly, lx + lw, ly + lh);
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int ry = ly + 2 + i * (rowH + gap) - scroll;
            if (ry + rowH < ly || ry > ly + lh) continue;
            boolean hov = in(mx, my, lx, ry, lw, rowH) && in(mx, my, lx, ly, lw, lh);
            boolean act = m.enabled && m.toggleable;
            int base = act ? 0xFF65391D : 0xFF432315;
            if (hov) base = Draw.mul(base, 1.18f);
            Draw.choc(ctx, lx, ry, lw, rowH, 4, base);
            if (m == selected) Draw.outline(ctx, lx, ry, lw, rowH, acc);
            if (act) ctx.fill(lx + 1, ry + 5, lx + 3, ry + rowH - 5, acc);
            text(ctx, m.name, lx + 8, ry + 4, act ? acc : CREAM);
            text(ctx, textRenderer.trimToWidth(m.desc, lw - 50), lx + 8, ry + 15, MUTED);
            if (m.toggleable) pill(ctx, lx + lw - 33, ry + 7, m.enabled, acc);
            else text(ctx, ">", lx + lw - 14, ry + 9, MUTED);
            if (hov && pressL) { m.toggle(); selected = m; }
            if (hov && pressR) selected = m;
        }
        ctx.disableScissor();
        if (maxScroll > 0) {
            int th = Math.max(16, lh * lh / (lh + maxScroll));
            int ty = ly + (lh - th) * scroll / maxScroll;
            ctx.fill(lx + lw - 2, ty, lx + lw, ty + th, Draw.fade(acc, 0.7f));
        }

        // ---- settings panel ----
        int px = wx + 278, pw = W - 278 - 8;
        Draw.round(ctx, px, ly, pw, lh, 4, 0xFF2C160D, 0xFF1F0F09);
        if (selected == null) {
            List<String> hint = wrap("Click a module to select it. Right-click selects without toggling.", pw - 16);
            int hy = ly + lh / 2 - hint.size() * 5;
            for (String s : hint) { text(ctx, s, px + 8, hy, MUTED); hy += 11; }
        } else {
            Module m = selected;
            Text nm = Text.literal(m.name).formatted(Formatting.BOLD);
            ctx.drawTextWithShadow(textRenderer, nm, px + 8, ly + 7, acc);
            ctx.fill(px + 8, ly + 19, px + pw - 8, ly + 20, Draw.fade(acc, 0.5f));
            int sy = ly + 25;
            for (String s : wrap(m.desc, pw - 16)) { text(ctx, s, px + 8, sy, MUTED); sy += 10; }
            sy += 4;
            if (m.settings.isEmpty()) text(ctx, "No settings.", px + 8, sy, MUTED);
            for (Setting s : m.settings) {
                if (s instanceof Setting.Bool b) {
                    int rh = 18; boolean hov = in(mx, my, px + 4, sy, pw - 8, rh);
                    Draw.round(ctx, px + 4, sy, pw - 8, rh, 3, hov ? 0xFF3C1F12 : 0xFF2F170E, 0xFF24120A);
                    text(ctx, s.name, px + 9, sy + 5, CREAM);
                    pill(ctx, px + pw - 36, sy + 3, b.value, acc);
                    if (hov && pressL) b.value = !b.value;
                    sy += rh + 3;
                } else if (s instanceof Setting.Num n) {
                    int rh = 28; boolean hov = in(mx, my, px + 4, sy, pw - 8, rh);
                    Draw.round(ctx, px + 4, sy, pw - 8, rh, 3, hov ? 0xFF3C1F12 : 0xFF2F170E, 0xFF24120A);
                    text(ctx, s.name, px + 9, sy + 4, CREAM);
                    String v = n.display();
                    text(ctx, v, px + pw - 9 - textRenderer.getWidth(v), sy + 4, acc);
                    int tx = px + 10, tw = pw - 20;
                    Draw.round(ctx, tx, sy + 18, tw, 5, 2, 0xFF120804, 0xFF24120A);
                    int fw = (int) (tw * n.t());
                    if (fw > 1) Draw.round(ctx, tx, sy + 18, fw, 5, 2, Draw.mul(acc, 1.1f), Draw.mul(acc, 0.7f));
                    Draw.choc(ctx, tx + fw - 3, sy + 15, 7, 11, 2, 0xFFE8C98F);
                    if (pressL && hov) { dragNum = n; dragX = tx; dragW = tw; n.setFromT((mx - tx) / (double) tw); }
                    sy += rh + 3;
                } else if (s instanceof Setting.Mode md) {
                    int rh = 18; boolean hov = in(mx, my, px + 4, sy, pw - 8, rh);
                    Draw.round(ctx, px + 4, sy, pw - 8, rh, 3, hov ? 0xFF3C1F12 : 0xFF2F170E, 0xFF24120A);
                    text(ctx, s.name, px + 9, sy + 5, CREAM);
                    String v = "< " + md.value() + " >";
                    text(ctx, v, px + pw - 9 - textRenderer.getWidth(v), sy + 5, acc);
                    if (hov && pressL) md.cycle(1);
                    if (hov && pressR) md.cycle(-1);
                    sy += rh + 3;
                }
            }
        }

        // ---- footer ----
        Draw.round(ctx, wx + 8, wy + H - 22, W - 16, 14, 4, 0xFF2A150C, 0xFF1F0F09);
        String f = "Left click: toggle    Right click: settings    Scroll: list    ESC: close";
        text(ctx, f, wx + (W - textRenderer.getWidth(f)) / 2, wy + H - 19, MUTED);
    }
}
