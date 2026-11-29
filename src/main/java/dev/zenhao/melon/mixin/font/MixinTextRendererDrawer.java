package dev.zenhao.melon.mixin.font;

import dev.zenhao.melon.mixins.ITextRendererDrawer;
import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TextRenderer.Drawer.class)
public class MixinTextRendererDrawer implements ITextRendererDrawer {
    @Shadow
    float x;
    @Shadow
    float y;

    @Override
    public float getX() {
        return x;
    }

    @Override
    public void setX(Float x) {
        this.x = x;
    }

    @Override
    public float getY() {
        return y;
    }

    @Override
    public void setY(Float y) {
        this.y = y;
    }
}
