package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.arredi.StatuaEntity;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws the statues and the fountains of the squares from their free faces ({@code meshes/<name>.json}), turned as their block is. */
public final class StatuaRenderer implements BlockEntityRenderer<StatuaEntity, StatuaRenderer.State> {
	/** A statue: its faces and what they are painted with. */
	private record Figura(ModelPart root, RenderType paint) {
	}

	/** What a frame needs of one. */
	public static final class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		Figura figure;
		/** The foot of it from the lower corner of its block, and how it is turned; not a number: as its block is. */
		float x, y, z, degrees;
		org.joml.Matrix4f moved;
	}

	/** Read aside the first time one is looked at: a statue has thousands of faces. */
	private final Map<String, java.util.concurrent.CompletableFuture<Figura>> known = new HashMap<>();

	public StatuaRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StatuaEntity entity, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(entity, state, partial, camera, crumbling);
		String name = BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getPath();
		state.figure = known.computeIfAbsent(name, n -> {
			var resources = Minecraft.getInstance().getResourceManager();
			return java.util.concurrent.CompletableFuture.supplyAsync(() -> new Figura(MeshParts.carica(resources, TrapaniIds.id(n)), RenderTypes.entityCutout(TrapaniIds.id("textures/entity/statue/" + n + ".png"))),
					net.minecraft.util.Util.backgroundExecutor());
		}).getNow(null);
		state.moved = Spostati.di(entity.getLevel(), entity.getBlockPos(), entity.getBlockState());
		state.facing = entity.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
		state.degrees = Float.isNaN(entity.gradi()) ? 180 - state.facing.toYRot() : entity.gradi();
		state.x = entity.dx();
		state.y = entity.dy();
		state.z = entity.dz();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.figure == null || state.figure.root == null) {
			return;
		}
		pose.pushPose();
		if (state.moved != null) {
			pose.mulPose(state.moved);
		}
		pose.translate(state.x, state.y, state.z);
		pose.rotate(Axis.YP.rotationDegrees(state.degrees));
		// the parts of a model hang down from a block and a half, with their west on the east
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		collector.submitModelPart(state.figure.root, pose, state.figure.paint, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		pose.popPose();
	}

	/** Its feet may be out of sight and its head not. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 160;
	}
}
