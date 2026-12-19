package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.arredi.PaleMulinoEntity;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The wheel of a mill of the salt pans (E-69, art/blockbench/arredi/ruota_mulino.bbmodel): six arms with their lattices, two
 * of them with the canvas set, tied tip to tip by the ropes. Drawn as far as the mill itself, across the whole salina, and
 * also when the shaft is out of the picture, for the sails reach seven blocks from it.
 */
public final class PaleMulinoRenderer implements BlockEntityRenderer<PaleMulinoEntity, PaleMulinoRenderer.State> {
	private static final Identifier TEXTURE = TrapaniIds.id("textures/entity/pale_mulino.png");
	private static final int DISTANCE = 512;
	/** How far the wheel turns before the middle of its block, in pixels: in front of the shaft, clear of the foot of the tower. */
	private static final float FRONT = 13;

	/** What a frame needs of a wheel. */
	public static final class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		double angle;
	}

	private final ModelPart wheel;

	public PaleMulinoRenderer(BlockEntityRendererProvider.Context context) {
		wheel = wheel().bakeRoot();
	}

	/** The wheel of the Blockbench project, its shaft at the origin; the arms hang down, the way the textures of a model lie. */
	static LayerDefinition wheel() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("mozzo", CubeListBuilder.create().texOffs(208, 0).addBox(-5, -5, -3, 10, 10, 6), PartPose.ZERO);
		for (int k = 0; k < 6; k++) {
			float turn = (float) Math.toRadians(60 * k);
			root.addOrReplaceChild("pala_" + k, CubeListBuilder.create().texOffs(176, 0).addBox(-1.5f, -116, -1.5f, 3, 116, 3)
					.texOffs(k % 3 == 0 ? 88 : 0, 0).addBox(-22, -114, -1.6f, 44, 92, 0), PartPose.rotation(0, 0, turn));
			PartDefinition rope = root.addOrReplaceChild("corda_" + k, CubeListBuilder.create(), PartPose.rotation(0, 0, turn + (float) Math.PI / 6));
			rope.addOrReplaceChild("fune_" + k, CubeListBuilder.create().texOffs(192, 0).addBox(-0.5f, -57, -0.5f, 1, 114, 1),
					PartPose.offsetAndRotation(0, -98.7f, 0, 0, 0, (float) Math.PI / 2));
		}
		return LayerDefinition.create(mesh, 256, 128);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PaleMulinoEntity mill, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(mill, state, partial, camera, crumbling);
		state.facing = mill.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
		state.angle = mill.angle(partial);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		// the wheel looks north, like its shaft drawn in Blockbench
		pose.translate(0.5, 0.5, 0.5);
		pose.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot() - 180));
		pose.translate(0, 0, -FRONT / 16);
		pose.rotate(Axis.ZP.rotationDegrees((float) state.angle));
		collector.submitModelPart(wheel, pose, RenderTypes.entityCutout(TEXTURE), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return DISTANCE;
	}
}
