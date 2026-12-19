package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.arredi.QuadranteEntity;
import it.trapanimafia.arredi.QuadranteTime;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The hands of the dials of the monuments (TF-19) at the time of the world, and the face of the moon in the hole of the
 * Lunario. Drawn from the middle part of the dial, before its face; seen from as far as the end of the Corso.
 */
public final class QuadranteRenderer implements BlockEntityRenderer<QuadranteEntity, QuadranteRenderer.State> {
	private static final Identifier TEXTURE = TrapaniIds.id("textures/entity/lancette.png");
	/** Metres from which the hands are still drawn. */
	private static final int DISTANCE = 192;

	/** What a frame needs of a dial. */
	public static final class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		QuadranteTime kind = QuadranteTime.ORE;
		double hand, minutes;
		int phase;
		boolean small;
	}

	private final ModelPart hours, minutes, date, sun, moonHand;
	private final ModelPart[] moons = new ModelPart[8];

	public QuadranteRenderer(BlockEntityRendererProvider.Context context) {
		ModelPart root = hands().bakeRoot();
		hours = root.getChild("ore");
		minutes = root.getChild("minuti");
		date = root.getChild("data");
		sun = root.getChild("sole");
		moonHand = root.getChild("eta");
		for (int k = 0; k < moons.length; k++) {
			moons[k] = root.getChild("luna_" + k);
		}
	}

	/** The hands point up, their axis at the origin, in pixels; the moons are eight faces of eight pixels. */
	private static LayerDefinition hands() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition ore = root.addOrReplaceChild("ore", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -3, 0, 2, 12, 0.5f), PartPose.ZERO);
		ore.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(6, 0).addBox(-1.5f, -1.5f, -0.05f, 3, 3, 0.6f),
				PartPose.offsetAndRotation(0, 9.2f, 0, 0, 0, (float) Math.PI / 4));
		root.addOrReplaceChild("minuti", CubeListBuilder.create().texOffs(0, 0).addBox(-0.6f, -4, 0, 1.2f, 20, 0.4f), PartPose.ZERO);
		PartDefinition data = root.addOrReplaceChild("data", CubeListBuilder.create().texOffs(0, 0).addBox(-0.7f, -4, 0, 1.4f, 19, 0.5f), PartPose.ZERO);
		data.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(6, 0).addBox(-1.3f, -1.3f, -0.05f, 2.6f, 2.6f, 0.6f),
				PartPose.offsetAndRotation(0, 14, 0, 0, 0, (float) Math.PI / 4));
		PartDefinition sole = root.addOrReplaceChild("sole", CubeListBuilder.create().texOffs(16, 0).addBox(-0.8f, -2, 0, 1.6f, 13, 0.5f), PartPose.ZERO);
		sole.addOrReplaceChild("disco", CubeListBuilder.create().texOffs(16, 0).addBox(-2, -2, -0.1f, 4, 4, 0.7f), PartPose.offset(0, 12.5f, 0));
		sole.addOrReplaceChild("raggi", CubeListBuilder.create().texOffs(16, 6).addBox(-2, -2, -0.05f, 4, 4, 0.6f),
				PartPose.offsetAndRotation(0, 12.5f, 0, 0, 0, (float) Math.PI / 4));
		root.addOrReplaceChild("eta", CubeListBuilder.create().texOffs(0, 0).addBox(-0.6f, 7.6f, 0, 1.2f, 8.4f, 0.4f), PartPose.ZERO);
		for (int k = 0; k < 8; k++) {
			root.addOrReplaceChild("luna_" + k, CubeListBuilder.create().texOffs((k % 4) * 8, 16 + (k / 4) * 8).addBox(-4, -4, 0, 8, 8, 0), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(QuadranteEntity dial, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(dial, state, partial, camera, crumbling);
		double time = dial.getLevel() == null ? 6000 : dial.getLevel().getOverworldClockTime() + partial;
		state.facing = dial.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
		state.kind = dial.kind();
		state.small = dial.getBlockState().getBlock() instanceof it.trapanimafia.arredi.QuadranteBlock block && block.small();
		state.hand = state.kind.hand(time);
		state.minutes = state.kind.minuteHand(time);
		state.phase = QuadranteTime.phase(time);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		RenderType type = RenderTypes.entityCutout(TEXTURE);
		pose.pushPose();
		// the model looks north, like its block drawn in Blockbench
		pose.translate(0.5, 0.5, 0.5);
		pose.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot() - 180));
		switch (state.kind) {
			case ORE -> {
				if (state.small) {
					// the middle of the four parts, and the hands of a smaller dial
					pose.translate(0.5, 0.5, 3.2 / 16 - 0.5);
					pose.scale(0.68f, 0.68f, 0.68f);
					hand(pose, collector, type, state, hours, state.hand, 8);
					hand(pose, collector, type, state, minutes, state.minutes, 7.3);
					pose.popPose();
					return;
				}
				hand(pose, collector, type, state, hours, state.hand, 12.2);
				hand(pose, collector, type, state, minutes, state.minutes, 11.6);
			}
			case DATA -> hand(pose, collector, type, state, date, state.hand, 12);
			case SOLE -> hand(pose, collector, type, state, sun, state.hand, 12.9);
			case LUNA -> {
				hand(pose, collector, type, state, moonHand, state.hand, 13);
				pose.pushPose();
				pose.translate(0, 0, 13.5 / 16 - 0.5);
				pose.rotate(Axis.ZP.rotationDegrees(180)); // the drawings of a model part hang upside down
				pose.scale(1.5f, 1.5f, 1);
				submit(pose, collector, type, state, moons[state.phase]);
				pose.popPose();
			}
		}
		pose.popPose();
	}

	/** A hand turned clockwise as seen from the street, {@code z} pixels from the front of the block. */
	private static void hand(PoseStack pose, SubmitNodeCollector collector, RenderType type, State state, ModelPart part, double angle, double z) {
		pose.pushPose();
		pose.translate(0, 0, z / 16 - 0.5);
		pose.rotate(Axis.ZP.rotationDegrees((float) angle));
		submit(pose, collector, type, state, part);
		pose.popPose();
	}

	private static void submit(PoseStack pose, SubmitNodeCollector collector, RenderType type, State state, ModelPart part) {
		collector.submitModelPart(part, pose, type, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
	}

	@Override
	public int getViewDistance() {
		return DISTANCE;
	}
}
