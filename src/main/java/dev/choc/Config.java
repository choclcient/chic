package dev.choc;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Config {
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("choc-client.properties"); }

    public static void save() {
        Properties p = new Properties();
        for (Module m : Modules.ALL) {
            p.setProperty(m.name + "/on", Boolean.toString(m.enabled));
            for (Setting s : m.settings) {
                String v;
                if (s instanceof Setting.Bool b) v = Boolean.toString(b.value);
                else if (s instanceof Setting.Num n) v = Double.toString(n.value);
                else v = Integer.toString(((Setting.Mode) s).index);
                p.setProperty(m.name + "/" + s.name, v);
            }
        }
        try (OutputStream o = Files.newOutputStream(file())) { p.store(o, "Choc Client"); } catch (IOException ignored) {}
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (InputStream i = Files.newInputStream(f)) { p.load(i); } catch (IOException e) { return; }
        for (Module m : Modules.ALL) {
            String on = p.getProperty(m.name + "/on");
            if (on != null && m.toggleable) m.enabled = Boolean.parseBoolean(on);
            for (Setting s : m.settings) {
                String v = p.getProperty(m.name + "/" + s.name);
                if (v == null) continue;
                try {
                    if (s instanceof Setting.Bool b) b.value = Boolean.parseBoolean(v);
                    else if (s instanceof Setting.Num n) n.value = Math.max(n.min, Math.min(n.max, Double.parseDouble(v)));
                    else { Setting.Mode md = (Setting.Mode) s; md.index = Math.floorMod(Integer.parseInt(v), md.opts.length); }
                } catch (NumberFormatException ignored) {}
            }
        }
    }
}
