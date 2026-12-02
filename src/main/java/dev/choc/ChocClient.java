package dev.choc;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ChocClient implements ClientModInitializer {
    public static KeyBinding menuKey, zoomKey, markKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("choc", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.choc.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.choc.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));
        markKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.choc.mark", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) mc.setScreen(new ChocScreen());
            if (mc.player == null) return;
            while (markKey.wasPressed()) {
                if (Modules.get("Waypoint Marker").enabled) {
                    Modules.hasMark = true;
                    Modules.markX = mc.player.getX(); Modules.markY = mc.player.getY(); Modules.markZ = mc.player.getZ();
                    mc.player.sendMessage(Text.literal("Marker set"), true);
                }
            }
            for (Module m : Modules.ALL)
                if (m.enabled && m.tickFn != null) m.tickFn.accept(m, mc);
        });

        HudRenderCallback.EVENT.register(Hud::render);

        // Chocolate intro: plays once, the first time the title screen appears.
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen && Intro.shouldPlay()) {
                Intro.begin();
                ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> Intro.render(ctx));
            }
        });
    }
}
