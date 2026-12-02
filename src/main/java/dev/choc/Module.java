package dev.choc;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class Module {
    public enum Category {
        HUD("HUD"), VISUAL("Visual"), UTILITY("Utility"), SETTINGS("Settings");
        public final String label;
        Category(String l) { label = l; }
    }

    public final String name, desc;
    public final Category cat;
    public boolean enabled;
    public boolean toggleable = true;
    public final List<Setting> settings = new ArrayList<>();
    public Function<Module, String> lineFn;
    public BiConsumer<Module, MinecraftClient> tickFn;
    public Runnable offFn;

    public Module(String name, String desc, Category cat, boolean on) {
        this.name = name; this.desc = desc; this.cat = cat; this.enabled = on;
    }

    public Module bool(String n, boolean v) { settings.add(new Setting.Bool(n, v)); return this; }
    public Module num(String n, double min, double max, double step, double v) { settings.add(new Setting.Num(n, min, max, step, v)); return this; }
    public Module mode(String n, int idx, String... o) { settings.add(new Setting.Mode(n, idx, o)); return this; }
    public Module line(Function<Module, String> f) { lineFn = f; return this; }
    public Module tick(BiConsumer<Module, MinecraftClient> f) { tickFn = f; return this; }
    public Module off(Runnable r) { offFn = r; return this; }
    public Module locked() { toggleable = false; enabled = true; return this; }

    private Setting find(String n) {
        for (Setting s : settings) if (s.name.equals(n)) return s;
        throw new IllegalStateException("No setting " + n + " on " + name);
    }
    public boolean b(String n) { return ((Setting.Bool) find(n)).value; }
    public double n(String n) { return ((Setting.Num) find(n)).value; }
    public String m(String n) { return ((Setting.Mode) find(n)).value(); }

    public void toggle() {
        if (!toggleable) return;
        enabled = !enabled;
        if (!enabled && offFn != null) offFn.run();
    }
}
