package kr.lastclass.client.renderer;

import kr.lastclass.client.model.SpecterModel;
import kr.lastclass.client.model.SpecterModelLayers;
import kr.lastclass.client.model.SpecterRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.PathfinderMob;

public final class SpecterRenderer<T extends PathfinderMob> extends MobRenderer<T, SpecterRenderState, SpecterModel> {
    private final Identifier texture;

    public SpecterRenderer(EntityRendererProvider.Context context, Identifier texture, float shadowSize) {
        super(context, new SpecterModel(context.bakeLayer(SpecterModelLayers.MAIN)), shadowSize);
        this.texture = texture;
    }

    @Override
    public SpecterRenderState createRenderState() {
        return new SpecterRenderState();
    }

    @Override
    public Identifier getTextureLocation(SpecterRenderState state) {
        return this.texture;
    }
}
