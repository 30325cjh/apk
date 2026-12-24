package kr.lastclass.client.renderer;

import kr.lastclass.LastClass;
import kr.lastclass.client.model.AshChaserModel;
import kr.lastclass.client.model.AshChaserModelLayers;
import kr.lastclass.client.model.SpecterRenderState;
import kr.lastclass.entity.HallwayChaserEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class AshChaserRenderer
        extends MobRenderer<HallwayChaserEntity, SpecterRenderState, AshChaserModel> {
    private static final Identifier TEXTURE = LastClass.id("textures/entity/ash_chaser.png");

    public AshChaserRenderer(EntityRendererProvider.Context context) {
        super(context, new AshChaserModel(context.bakeLayer(AshChaserModelLayers.MAIN)), 0.68F);
    }

    @Override
    public SpecterRenderState createRenderState() {
        return new SpecterRenderState();
    }

    @Override
    public Identifier getTextureLocation(SpecterRenderState state) {
        return TEXTURE;
    }
}
