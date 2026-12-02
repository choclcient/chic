package dev.choc.mixin;

import dev.choc.ChocClient;
import dev.choc.Module;
import dev.choc.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Unique private static float chocZoom = 1f;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void choc$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        Module z = Modules.get("Zoom");
        float target = (z.enabled && ChocClient.zoomKey != null && ChocClient.zoomKey.isPressed()) ? (float) z.n("Factor") : 1f;
        chocZoom = z.b("Smooth") ? chocZoom + (target - chocZoom) * 0.2f : target;
        if (Math.abs(chocZoom - 1f) > 0.01f) cir.setReturnValue(cir.getReturnValue() / chocZoom);
    }
}
