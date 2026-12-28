package io.github.hellenter.eam.client.mobs.beetle;

import io.github.hellenter.eam.Eam;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * An ember beetle, about the size of a rabbit: two domed coal wing cases parted by a seam over a segmented belly whose
 * glowing tip shows behind them, a narrower shield behind the head, a head with a short horn, bulging eyes, hooked mandibles
 * that clack and clubbed feelers, and six jointed legs, each a raised thigh and a shin bent down to the ground. The
 * cracks, eyes and joints glow, drawn by the renderer's glow layer.
 */
public class EmberBeetleModel extends EntityModel<LivingEntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Eam.id("ember_beetle"), "main");
	private static final String[] LEGS = {"right_front_leg", "right_middle_leg", "right_hind_leg", "left_front_leg", "left_middle_leg",
			"left_hind_leg"};
	/** How far each pair of legs fans forward (front) or back (hind) from straight out sideways. */
	private static final float[] FAN = {0.6F, 0.05F, -0.55F};
	/** Where each pair of legs joins the belly, front to back. */
	private static final float[] HIP_Z = {-3.5F, -1.0F, 1.5F};
	private static final float BODY_Y = 21.5F;
	/** The thigh rises from the hip, and the shin bends down from the knee to the ground. */
	private static final float THIGH_RISE = 0.5F;
	private static final float KNEE_BEND = 1.7F;
	private static final float MANDIBLE_YAW = 0.35F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightMandible;
	private final ModelPart leftMandible;
	private final ModelPart rightFeeler;
	private final ModelPart leftFeeler;
	private final ModelPart[] legs = new ModelPart[LEGS.length];

	public EmberBeetleModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = body.getChild("head");
		rightMandible = head.getChild("right_mandible");
		leftMandible = head.getChild("left_mandible");
		rightFeeler = head.getChild("right_feeler");
		leftFeeler = head.getChild("left_feeler");
		for (int i = 0; i < LEGS.length; i++) {
			legs[i] = root.getChild(LEGS[i]);
		}
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				// The shield behind the head.
				.texOffs(40, 0).addBox(-2.5F, -3.0F, -5.0F, 5.0F, 2.0F, 3.0F)
				// The belly, and its glowing tip poking out behind the wing cases.
				.texOffs(0, 9).addBox(-2.0F, -1.0F, -5.0F, 4.0F, 2.0F, 9.0F)
				.texOffs(26, 9).addBox(-1.5F, -0.5F, 4.0F, 3.0F, 1.0F, 2.0F), PartPose.offset(0.0F, BODY_Y, 0.0F));
		// The wing cases slope down to the sides from the seam and a little towards the back.
		body.addOrReplaceChild("right_wing_case", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.0F, -2.0F, 0.0F, 3.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -2.0F, -0.05F, 0.0F, -0.12F));
		body.addOrReplaceChild("left_wing_case", CubeListBuilder.create()
				.texOffs(20, 0).addBox(0.0F, -2.0F, 0.0F, 3.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -2.0F, -0.05F, 0.0F, 0.12F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(40, 5).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 2.0F, 3.0F)
				.texOffs(48, 10).addBox(-2.5F, -1.0F, -2.5F, 1.0F, 1.0F, 1.0F)
				.texOffs(48, 10).mirror().addBox(1.5F, -1.0F, -2.5F, 1.0F, 1.0F, 1.0F).mirror(false), PartPose.offset(0.0F, -1.5F, -5.0F));
		head.addOrReplaceChild("horn", CubeListBuilder.create()
				.texOffs(56, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -2.0F, 0.4F, 0.0F, 0.0F));
		head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
				.texOffs(52, 10).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-1.2F, 0.5F, -3.0F, 0.0F, -MANDIBLE_YAW, 0.0F));
		head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
				.texOffs(52, 10).mirror().addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(1.2F, 0.5F, -3.0F, 0.0F, MANDIBLE_YAW, 0.0F));
		CubeListBuilder feeler = CubeListBuilder.create()
				.texOffs(36, 10).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F)
				.texOffs(44, 10).addBox(-0.5F, -1.0F, -4.0F, 1.0F, 1.0F, 1.0F);
		head.addOrReplaceChild("right_feeler", feeler, PartPose.offsetAndRotation(-1.2F, -1.0F, -2.8F, -0.5F, 0.45F, 0.0F));
		head.addOrReplaceChild("left_feeler", feeler, PartPose.offsetAndRotation(1.2F, -1.0F, -2.8F, -0.5F, -0.45F, 0.0F));

		CubeListBuilder rightThigh = CubeListBuilder.create().texOffs(26, 12).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F);
		CubeListBuilder leftThigh = CubeListBuilder.create().texOffs(26, 12).mirror().addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F);
		CubeListBuilder rightShin = CubeListBuilder.create().texOffs(26, 14).addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F);
		CubeListBuilder leftShin = CubeListBuilder.create().texOffs(26, 14).mirror().addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F);
		for (int i = 0; i < 3; i++) {
			PartDefinition right = root.addOrReplaceChild(LEGS[i], rightThigh, PartPose.offset(-2.0F, BODY_Y, HIP_Z[i]));
			right.addOrReplaceChild("shin", rightShin, PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -KNEE_BEND));
			PartDefinition left = root.addOrReplaceChild(LEGS[i + 3], leftThigh, PartPose.offset(2.0F, BODY_Y, HIP_Z[i]));
			left.addOrReplaceChild("shin", leftShin, PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, KNEE_BEND));
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		head.yRot = Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
		float age = state.ageInTicks;
		float pos = state.walkAnimationPos;
		float speed = state.walkAnimationSpeed;
		// The mandibles open and shut now and then; the feelers sway.
		float clack = Math.max(0.0F, Mth.sin(age * 0.35F)) * 0.25F;
		rightMandible.yRot = -MANDIBLE_YAW + clack;
		leftMandible.yRot = MANDIBLE_YAW - clack;
		float sway = Mth.sin(age * 0.09F) * 0.12F;
		rightFeeler.yRot = 0.45F + sway;
		leftFeeler.yRot = -0.45F + sway;
		rightFeeler.xRot = -0.5F + Mth.cos(age * 0.11F) * 0.08F;
		leftFeeler.xRot = -0.5F - Mth.cos(age * 0.11F) * 0.08F;
		// A spider's gait: legs swing in two tripods, front and hind of one side with the middle of the other.
		for (int i = 0; i < 3; i++) {
			float phase = i == 1 ? Mth.PI : 0.0F;
			float swing = Mth.cos(pos * 1.4F + phase) * 0.45F * speed;
			float step = Mth.sin(pos * 1.4F + phase) * 0.45F * speed;
			ModelPart right = legs[i];
			ModelPart left = legs[i + 3];
			right.yRot = -FAN[i] + swing;
			left.yRot = FAN[i] + swing;
			// A leg lifts while it swings forward, and the other side's leg of the pair is down then.
			right.zRot = THIGH_RISE + Math.max(0.0F, step);
			left.zRot = -THIGH_RISE - Math.max(0.0F, -step);
		}
		body.y = BODY_Y + Mth.cos(pos * 2.8F) * 0.12F * speed;
	}
}
