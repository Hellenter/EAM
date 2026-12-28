package io.github.hellenter.eam.client.mobs.duergar;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.hellenter.eam.mobs.entity.duergar.DuergarBomb;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * The lit duergar bomb as a flat sprite turned to the camera, like a thrown item, but pivoting about the sprite's own
 * middle half a sprite above the bomb's feet: lying on a floor it sits wholly on top of it, from any angle, instead of
 * sinking its lower half into the ground.
 */
public class DuergarBombRenderer extends EntityRenderer<DuergarBomb, ThrownItemRenderState> {
	/** Half the sprite's height: a flat item drawn in the ground context is half a block tall. */
	private static final float HALF_HEIGHT = 0.25F;
	/** The ground context lifts a flat item by 2 pixels of the model; undone so the sprite is centred on the pivot. */
	private static final float GROUND_LIFT = 0.125F;

	private final ItemModelResolver itemModelResolver;

	public DuergarBombRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.getItemModelResolver();
	}

	@Override
	public void submit(ThrownItemRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, HALF_HEIGHT, 0.0F);
		poseStack.rotate(camera.orientation);
		poseStack.translate(0.0F, -GROUND_LIFT, 0.0F);
		state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, submitNodeCollector, camera);
	}

	@Override
	public ThrownItemRenderState createRenderState() {
		return new ThrownItemRenderState();
	}

	@Override
	public void extractRenderState(DuergarBomb entity, ThrownItemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		itemModelResolver.updateForNonLiving(state.item, entity.getItem(), ItemDisplayContext.GROUND, entity);
	}
}
