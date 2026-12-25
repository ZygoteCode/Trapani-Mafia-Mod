package it.trapanimafia.provincia.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.Kite;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Draws who rides the kite on the lagoon on the days of maestrale ({@link Kite}), from the clock alone; from afar the sails are seen over the salt pans. */
final class KiteRenderer {
	private static final Identifier WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	private static final double FAR = 700;

	private KiteRenderer() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(KiteRenderer::submit);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		if (Math.hypot(eye.x - Kite.X, eye.z - Kite.Z) > FAR) {
			return;
		}
		long clock = level.getOverworldClockTime();
		if (!Kite.fuori(CityCalendar.day(clock), CityCalendar.hour(clock))) {
			return;
		}
		double seconds = (level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
		double near = mc.options.getEffectiveRenderDistance() * 16 * 0.92;
		int light = LightCoordsUtil.pack(0, 15);
		List<Kite.Faccia> all = new ArrayList<>();
		for (int k = 0; k < Kite.QUANTI; k++) {
			all.addAll(Kite.disegno(k, seconds));
		}
		PoseStack pose = context.poseStack();
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
			for (Kite.Faccia f : all) {
				double[] n = f.normale();
				double dx = f.punti()[0][0] - eye.x, dy = f.punti()[0][1] - eye.y, dz = f.punti()[0][2] - eye.z;
				double side = n[0] * dx + n[1] * dy + n[2] * dz > 0 ? -1 : 1; // both sides are seen, each lit as it should
				for (int i = 0; i < 4; i++) {
					double[] p = f.punti()[side > 0 ? i : 3 - i];
					vertex(last, out, p, eye, near, f.colore(), n, side, light);
				}
			}
		});
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, double[] p, Vec3 eye, double near, int colour, double[] n, double side, int light) {
		double dx = p[0] - eye.x, dy = p[1] - eye.y, dz = p[2] - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), k = far > near ? near / far : 1;
		out.addVertex(pose, (float) (dx * k), (float) (dy * k), (float) (dz * k)).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, 255).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light).setNormal(pose, (float) (n[0] * side), (float) (n[1] * side), (float) (n[2] * side));
	}
}
