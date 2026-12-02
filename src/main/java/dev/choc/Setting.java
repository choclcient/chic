package dev.choc;

import java.util.Locale;

public abstract class Setting {
    public final String name;
    protected Setting(String name) { this.name = name; }

    public static class Bool extends Setting {
        public boolean value;
        public Bool(String n, boolean v) { super(n); value = v; }
    }

    public static class Num extends Setting {
        public final double min, max, step;
        public double value;
        public Num(String n, double min, double max, double step, double v) { super(n); this.min = min; this.max = max; this.step = step; this.value = v; }
        public void setFromT(double t) {
            double v = min + (max - min) * Math.max(0, Math.min(1, t));
            if (step > 0) v = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, v));
        }
        public double t() { return (value - min) / (max - min); }
        public String display() {
            if (step >= 1) return Integer.toString((int) Math.round(value));
            return String.format(Locale.ROOT, step < 0.1 ? "%.2f" : "%.1f", value);
        }
    }

    public static class Mode extends Setting {
        public final String[] opts;
        public int index;
        public Mode(String n, int idx, String... opts) { super(n); this.opts = opts; this.index = idx; }
        public String value() { return opts[index]; }
        public void cycle(int d) { index = Math.floorMod(index + d, opts.length); }
    }
}
