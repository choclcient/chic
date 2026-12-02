package dev.choc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.choc.Module.Category.*;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    public static final long SESSION_START = System.currentTimeMillis();

    public static boolean hasMark;
    public static double markX, markY, markZ;
    private static double lastX, lastZ, speed;
    private static boolean wasDead, fovApplied, nvApplied;
    private static int origFov = 70, durTicks;

    private static Module reg(Module m) { ALL.add(m); return m; }
    public static Module get(String n) {
        for (Module m : ALL) if (m.name.equals(n)) return m;
        throw new IllegalStateException("No module " + n);
    }
    public static List<Module> inCategory(Module.Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : ALL) if (m.cat == c) out.add(m);
        return out;
    }

    private static String cap(String s) { return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1); }
    private static String hms(long sec, boolean showSec) {
        long h = sec / 3600, m = (sec / 60) % 60, s = sec % 60;
        return showSec ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", h, m);
    }

    static {
        // ---------------- HUD ----------------
        reg(new Module("Info HUD", "Master panel that shows every enabled stat line.", HUD, true)
            .mode("Position", 0, "Top Left", "Top Right", "Bottom Left", "Bottom Right")
            .bool("Background", true).bool("Accent bar", true).num("Opacity", 0.2, 1, 0.05, 0.8));

        reg(new Module("FPS", "Frames per second.", HUD, true).bool("Label", true)
            .line(m -> (m.b("Label") ? "FPS " : "") + MinecraftClient.getInstance().getCurrentFps()));

        reg(new Module("CPS", "Clicks per second.", HUD, true).bool("Right click", false)
            .line(m -> "CPS " + Cps.left() + (m.b("Right click") ? " | " + Cps.right() : "")));

        reg(new Module("Ping", "Latency to the server.", HUD, false).bool("Label", true)
            .line(m -> {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.getNetworkHandler() == null) return "";
                var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                return e == null ? "" : (m.b("Label") ? "Ping " : "") + e.getLatency() + "ms";
            }));

        reg(new Module("Server", "Address of the server you are on.", HUD, false).bool("Hide port", true)
            .line(m -> {
                var s = MinecraftClient.getInstance().getCurrentServerEntry();
                if (s == null) return "";
                String a = s.address;
                if (m.b("Hide port") && a.contains(":")) a = a.substring(0, a.indexOf(':'));
                return a;
            }));

        reg(new Module("Coordinates", "Your XYZ position.", HUD, true)
            .num("Decimals", 0, 3, 1, 1).bool("Nether coords", false)
            .line(m -> {
                var p = MinecraftClient.getInstance().player;
                String f = "%." + (int) m.n("Decimals") + "f";
                String s = String.format(Locale.ROOT, "XYZ " + f + " " + f + " " + f, p.getX(), p.getY(), p.getZ());
                if (m.b("Nether coords")) s += String.format(Locale.ROOT, "  (N " + f + " " + f + ")", p.getX() / 8, p.getZ() / 8);
                return s;
            }));

        reg(new Module("Direction", "Which way you are facing.", HUD, true).bool("Show degrees", false)
            .line(m -> {
                var p = MinecraftClient.getInstance().player;
                String s = "Facing " + cap(p.getHorizontalFacing().toString());
                if (m.b("Show degrees")) s += String.format(Locale.ROOT, " (%.0f)", MathHelper.wrapDegrees(p.getYaw()));
                return s;
            }));

        reg(new Module("Speed", "Your current horizontal speed.", HUD, false).mode("Unit", 0, "Blocks/s", "Blocks/tick")
            .tick((m, mc) -> {
                if (mc.player == null) return;
                double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
                speed = Math.sqrt(dx * dx + dz * dz) * 20;
                lastX = mc.player.getX(); lastZ = mc.player.getZ();
            })
            .line(m -> m.m("Unit").equals("Blocks/s") ? String.format(Locale.ROOT, "Speed %.2f b/s", speed) : String.format(Locale.ROOT, "Speed %.3f b/t", speed / 20)));

        reg(new Module("Clock", "Real-world time.", HUD, false).bool("24 hour", true).bool("Seconds", false)
            .line(m -> {
                String pat = m.b("24 hour") ? (m.b("Seconds") ? "HH:mm:ss" : "HH:mm") : (m.b("Seconds") ? "hh:mm:ss a" : "hh:mm a");
                return LocalTime.now().format(DateTimeFormatter.ofPattern(pat, Locale.ENGLISH));
            }));

        reg(new Module("Session Time", "How long you have been playing.", HUD, false).bool("Seconds", true)
            .line(m -> "Played " + hms((System.currentTimeMillis() - SESSION_START) / 1000, m.b("Seconds"))));

        reg(new Module("Day Counter", "World day and in-game time.", HUD, false).bool("Show time", true)
            .line(m -> {
                long t = MinecraftClient.getInstance().world.getTime();
                String s = "Day " + (t / 24000 + 1);
                if (m.b("Show time")) {
                    long tod = t % 24000;
                    s += String.format(Locale.ROOT, " (%02d:%02d)", (tod / 1000 + 6) % 24, (tod % 1000) * 60 / 1000);
                }
                return s;
            }));

        reg(new Module("Light Level", "Light level at your feet.", HUD, false).bool("Warn when dark", true)
            .line(m -> {
                var mc = MinecraftClient.getInstance();
                int l = mc.world.getLightLevel(mc.player.getBlockPos());
                return "Light " + l + (m.b("Warn when dark") && l <= 7 ? " (dark)" : "");
            }));

        reg(new Module("Looking At", "Name of the block or entity under your crosshair.", HUD, false).bool("Show entities", true)
            .line(m -> {
                var mc = MinecraftClient.getInstance();
                HitResult h = mc.crosshairTarget;
                if (h instanceof BlockHitResult bh && h.getType() == HitResult.Type.BLOCK)
                    return mc.world.getBlockState(bh.getBlockPos()).getBlock().getName().getString();
                if (m.b("Show entities") && h instanceof EntityHitResult eh)
                    return eh.getEntity().getName().getString();
                return "";
            }));

        reg(new Module("Memory", "Game memory use.", HUD, false).mode("Display", 0, "MB", "Percent")
            .line(m -> {
                Runtime rt = Runtime.getRuntime();
                long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
                if (m.m("Display").equals("MB")) return "Mem " + used + " MB";
                return "Mem " + (used * 100 / (rt.maxMemory() / 1048576L)) + "%";
            }));

        reg(new Module("Held Item", "Durability of the item in your hand.", HUD, false).bool("Percent", false)
            .line(m -> {
                ItemStack s = MinecraftClient.getInstance().player.getMainHandStack();
                if (s.isEmpty() || !s.isDamageable()) return "";
                int left = s.getMaxDamage() - s.getDamage();
                return m.b("Percent") ? "Durability " + (left * 100 / s.getMaxDamage()) + "%" : "Durability " + left + "/" + s.getMaxDamage();
            }));

        reg(new Module("Keystrokes", "WASD, jump and mouse buttons on screen.", HUD, true)
            .bool("Show jump", true).bool("Show mouse", true).num("Opacity", 0.2, 1, 0.05, 0.7)
            .mode("Position", 0, "Bottom Right", "Bottom Left"));

        reg(new Module("Armor HUD", "Your armor pieces with durability.", HUD, true)
            .bool("Durability", true).mode("Side", 0, "Right", "Left"));

        reg(new Module("Potion HUD", "Active potion effects with timers.", HUD, true)
            .bool("Show time", true).mode("Side", 0, "Left", "Right"));

        reg(new Module("Compass", "A heading bar at the top of the screen.", HUD, true)
            .num("Width", 100, 260, 10, 160).bool("Show degrees", true));

        reg(new Module("Watermark", "Small CHOC CLIENT badge.", HUD, true).mode("Style", 0, "Full", "Compact"));

        // ---------------- VISUAL ----------------
        reg(new Module("Zoom", "Hold the zoom key to look closer.", VISUAL, true)
            .num("Factor", 1.5, 10, 0.5, 4).bool("Smooth", true));

        reg(new Module("Fullbright", "See clearly in the dark.", VISUAL, false)
            .tick((m, mc) -> {
                if (mc.player == null) return;
                var cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
                if (cur == null || cur.getDuration() < 300)
                    mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
                nvApplied = true;
            })
            .off(() -> {
                var mc = MinecraftClient.getInstance();
                if (nvApplied && mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                nvApplied = false;
            }));

        reg(new Module("FOV Changer", "Set your field of view beyond the slider.", VISUAL, false)
            .num("FOV", 30, 110, 1, 90)
            .tick((m, mc) -> {
                if (!fovApplied) { origFov = mc.options.getFov().getValue(); fovApplied = true; }
                mc.options.getFov().setValue((int) m.n("FOV"));
            })
            .off(() -> {
                if (fovApplied) MinecraftClient.getInstance().options.getFov().setValue(origFov);
                fovApplied = false;
            }));

        reg(new Module("Low Health Warning", "Pulsing red edges when you are low on health.", VISUAL, false)
            .num("Hearts", 1, 10, 1, 4));

        reg(new Module("Crosshair Accent", "Corner brackets around your crosshair.", VISUAL, false)
            .num("Size", 2, 10, 1, 4).num("Gap", 3, 14, 1, 7));

        // ---------------- UTILITY ----------------
        reg(new Module("Toggle Sprint", "Keeps you sprinting while you walk forward.", UTILITY, false)
            .bool("Ignore hunger", false)
            .tick((m, mc) -> {
                var p = mc.player;
                if (p == null || !mc.options.forwardKey.isPressed() || p.isSneaking()) return;
                if (m.b("Ignore hunger") || p.getHungerManager().getFoodLevel() > 6) p.setSprinting(true);
            }));

        reg(new Module("Death Coordinates", "Prints where you died in chat.", UTILITY, true)
            .bool("Show dimension", false)
            .tick((m, mc) -> {
                var p = mc.player;
                if (p == null) return;
                boolean dead = p.getHealth() <= 0f;
                if (dead && !wasDead)
                    p.sendMessage(Text.literal(String.format(Locale.ROOT, "You died at %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())), false);
                wasDead = dead;
            }));

        reg(new Module("Durability Warning", "Warns you when your held tool is nearly broken.", UTILITY, false)
            .num("Percent", 5, 50, 5, 15)
            .tick((m, mc) -> {
                if (mc.player == null || ++durTicks < 100) return;
                durTicks = 0;
                ItemStack s = mc.player.getMainHandStack();
                if (s.isEmpty() || !s.isDamageable()) return;
                int left = s.getMaxDamage() - s.getDamage();
                if (left * 100 / s.getMaxDamage() <= m.n("Percent"))
                    mc.player.sendMessage(Text.literal("Low durability: " + left + " left"), true);
            }));

        reg(new Module("Waypoint Marker", "Press J to mark a spot, then see how far it is.", UTILITY, false)
            .bool("Show coords", false)
            .line(m -> {
                if (!hasMark) return "";
                var p = MinecraftClient.getInstance().player;
                double dx = markX - p.getX(), dy = markY - p.getY(), dz = markZ - p.getZ();
                String s = "Marker " + (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + "m";
                if (m.b("Show coords")) s += String.format(Locale.ROOT, " (%.0f %.0f %.0f)", markX, markY, markZ);
                return s;
            }));

        // ---------------- SETTINGS ----------------
        reg(new Module("Theme", "Pick the accent color used everywhere.", SETTINGS, true)
            .mode("Accent", 0, "Gold", "Caramel", "Mint", "Rose", "Cream", "Sky").locked());

        reg(new Module("Startup Animation", "Chocolate flood intro on the title screen.", SETTINGS, true)
            .num("Duration", 2, 8, 0.5, 4));

        reg(new Module("Menu", "How this menu looks.", SETTINGS, true)
            .bool("Dim background", true).bool("Chocolate grid", true).num("Opacity", 0.6, 1, 0.05, 0.96).locked());
    }

    private Modules() {}
}
