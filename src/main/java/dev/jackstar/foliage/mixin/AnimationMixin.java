package dev.jackstar.foliage.mixin;

import dev.jackstar.foliage.Breeze;

import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.AnimationState.class)
abstract class AnimationMixin implements Breeze.Control {
    @Shadow private int frame;
    @Shadow private boolean isDirty;
    @Unique private Breeze foliage$sprite;

    public void foliage$set(Breeze sprite) {
        foliage$sprite = sprite;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void foliage$select(CallbackInfo ci) {
        if (foliage$sprite == null) return;
        int next = foliage$sprite.target();
        isDirty = frame != next;
        frame = next;
        ci.cancel();
    }
}
