package com.sunnymod.client;

import com.sunnymod.SunnyEntity;
import com.sunnymod.SunnyMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * Usa o corpo humanoide do jogo (cabeca, tronco, 2 bracos, 2 pernas) com a textura do Sunny.
 * O "chapeu" da textura e a coroa de raios do sol em volta do rostinho.
 */
public class SunnyRenderer extends HumanoidMobRenderer<SunnyEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final Identifier TEXTURE = SunnyMod.id("textures/entity/sunny.png");

    public SunnyRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.3f);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }

    /** Sentado: usa a pose de "montado" do corpo humanoide (pernas para frente). */
    @Override
    public void extractRenderState(SunnyEntity entity, HumanoidRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (entity.isSitting()) {
            state.isPassenger = true;
        }
    }

    /** Sunny brilha: sempre com luz maxima (sem @Override de proposito, ver README). */
    protected int getBlockLightLevel(SunnyEntity entity, BlockPos pos) {
        return 15;
    }
}
