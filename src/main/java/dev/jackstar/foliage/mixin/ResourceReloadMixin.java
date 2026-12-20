package dev.jackstar.foliage.mixin;

import dev.jackstar.foliage.Foliage;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableResourceManager.class)
abstract class ResourceReloadMixin {
    @Shadow @Final private PackType type;
    @Unique private ForkJoinPool foliage$preparation;

    // Only the first executor prepares client assets. Keep apply tasks on the game thread.
    // A work-stealing pool can compensate for joins in nested resource loaders.
    @ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Executor foliage$prepare(Executor original) {
        if (type != PackType.CLIENT_RESOURCES || !Foliage.stableReload()) return original;
        if (foliage$preparation == null) foliage$preparation = new ForkJoinPool(1);
        return foliage$preparation;
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void foliage$close(CallbackInfo ci) {
        if (foliage$preparation != null) {
            foliage$preparation.shutdown();
            foliage$preparation = null;
        }
    }
}
