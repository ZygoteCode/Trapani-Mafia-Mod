package it.trapanimafia.world.client.treno;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.treno.Ferrovia;
import it.trapanimafia.world.live.treno.LineaMilo;
import it.trapanimafia.world.live.treno.TreniMilo;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tracks of the two lines on which trains run (phase 20 [PV-8]): rails and sleepers three metres at a time (tools/mezzi_aria.py), along the line itself and not along the blocks, so that they
 * bend and climb as the train does. Only round about who looks.
 */
public final class BinariRenderer {
	private static final double PEZZO = 3, VISTA = 112, VICINO = 26;
	private static final int CELLA = 48;

	/** One piece: its middle, on the top of the ballast, and how it lies. */
	private record Pezzo(double x, double y, double z, float yaw, float pitch) {
	}

	private static Map<Long, List<Pezzo>> pieces;
	private static Corpo<Unit> track;
	private static Object baked;

	private BinariRenderer() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(BinariRenderer::submit);
	}

	private interface Linea {
		double[] at(double s);

		double y(double s);
	}

	private static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	private static java.util.concurrent.CompletableFuture<Map<Long, List<Pezzo>>> coming;

	/** Lays both lines, once. */
	private static Map<Long, List<Pezzo>> posa() {
		Map<Long, List<Pezzo>> out = new HashMap<>();
		posa(out, 0, Ferrovia.LENGTH, new Linea() {
			@Override
			public double[] at(double s) {
				return Ferrovia.at(s);
			}

			@Override
			public double y(double s) {
				return Ferrovia.railY(s);
			}
		});
		posa(out, LineaMilo.DA, LineaMilo.A, new Linea() {
			@Override
			public double[] at(double s) {
				return LineaMilo.at(s);
			}

			@Override
			public double y(double s) {
				return TreniMilo.rotaia(s);
			}
		});
		return out;
	}

	private static void posa(Map<Long, List<Pezzo>> out, double from, double to, Linea line) {
		for (double s = from + PEZZO / 2; s < to; s += PEZZO) {
			double[] a = line.at(s - PEZZO / 2), b = line.at(s + PEZZO / 2);
			double ya = line.y(s - PEZZO / 2) - TreniMilo.ROTAIA + 1, yb = line.y(s + PEZZO / 2) - TreniMilo.ROTAIA + 1, dx = b[0] - a[0], dz = b[1] - a[1], x = (a[0] + b[0]) / 2, z = (a[1] + b[1]) / 2;
			out.computeIfAbsent(key(Math.floorDiv((int) Math.floor(x), CELLA), Math.floorDiv((int) Math.floor(z), CELLA)), k -> new ArrayList<>())
					.add(new Pezzo(x, (ya + yb) / 2, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(yb - ya, Math.hypot(dx, dz)))));
		}
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		if (pieces == null) { // laid aside: eighteen thousand of them, over half the province
			if (coming == null) {
				coming = java.util.concurrent.CompletableFuture.supplyAsync(BinariRenderer::posa, net.minecraft.util.Util.backgroundExecutor());
			}
			if (!coming.isDone()) {
				return;
			}
			pieces = coming.join();
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		int far = (int) Math.ceil(Math.min(VISTA, mc.options.getEffectiveRenderDistance() * 16) / CELLA), cx = Math.floorDiv((int) Math.floor(camera.pos.x), CELLA), cz = Math.floorDiv((int) Math.floor(camera.pos.z), CELLA);
		for (int gz = cz - far; gz <= cz + far; gz++) {
			for (int gx = cx - far; gx <= cx + far; gx++) {
				List<Pezzo> here = pieces.get(key(gx, gz));
				if (here != null) {
					disegna(mc, level, context, camera, here);
				}
			}
		}
	}

	private static void disegna(Minecraft mc, ClientLevel level, LevelSubmitContext context, CameraRenderState camera, List<Pezzo> here) {
		if (baked != mc.getEntityModels()) {
			baked = mc.getEntityModels();
			track = new Corpo<>(MeshParts.carica(mc.getResourceManager(), TrapaniIds.id("binario")), () -> new ModelPart(List.of(), Map.of()), "binario", Corpo.fermo(), null,
					TrapaniIds.id("textures/entity/mezzi/binario_0.png"));
		}
		PoseStack pose = context.poseStack();
		for (Pezzo p : here) {
			double dx = p.x - camera.pos.x, dy = p.y - camera.pos.y, dz = p.z - camera.pos.z, d2 = dx * dx + dz * dz;
			if (d2 > VISTA * VISTA || !camera.cullFrustum.isVisible(new AABB(p.x - 2, p.y - 0.5, p.z - 2, p.x + 2, p.y + 0.6, p.z + 2))) {
				continue;
			}
			BlockPos at = BlockPos.containing(p.x, p.y + 0.6, p.z);
			if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
				continue; // the ground it lies on has not come yet
			}
			int light = d2 < VICINO * VICINO * 4 ? LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at)) : LightCoordsUtil.pack(0, 15);
			pose.pushPose();
			pose.translate(dx, dy, dz);
			pose.rotateDegrees(Axis.YP, 180 - p.yaw);
			pose.rotateDegrees(Axis.XP, p.pitch);
			pose.scale(-1, -1, 1);
			pose.translate(0, -1.5, 0);
			track.disegna(Unit.INSTANCE, 0, pose, context.submitNodeCollector(), light, 1);
			pose.popPose();
		}
	}
}
