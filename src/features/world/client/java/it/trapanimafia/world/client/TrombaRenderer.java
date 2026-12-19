package it.trapanimafia.world.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.Trombe;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * The waterspout at sea (phase 11 [27]): a funnel of grey water that hangs from a low dark cloud down to the sea, thin at its foot and wide under the cloud, bending
 * with the wind and turning on itself, a skirt of spray where it touches the water. Drawn by the client from the clock alone ({@link Trombe}), seen from the walls
 * and from far away: beyond what is drawn it is brought nearer and made smaller, like the ships.
 */
final class TrombaRenderer {
	private static final Identifier SKIN = TrapaniIds.id("textures/entity/tromba.png");
	private static final int RINGS = 30, SIDES = 14;
	private static final double HIGH = 96;

	private TrombaRenderer() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(TrombaRenderer::submit);
		ClientTickEvents.END_CLIENT_TICK.register(TrombaRenderer::spray);
	}

	private static Trombe.Tromba now(ClientLevel level) {
		long clock = level.getOverworldClockTime();
		Trombe.Tromba t = Trombe.of(CityCalendar.day(clock));
		return t != null && t.on(CityCalendar.hour(clock)) ? t : null;
	}

	/** The axis of the funnel at a height: it bends with the drift and wanders a little as it turns. */
	private static double[] axis(Trombe.Tromba t, double hour, double f, double turn) {
		double[] foot = t.at(hour);
		double lean = Math.signum(t.vx()) * f * f * 18;
		return new double[] {foot[0] + lean + Math.sin(turn * 0.7 + f * 5) * 2.4 * f, foot[1] + lean * 0.4 + Math.cos(turn * 0.6 + f * 4) * 2 * f};
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Trombe.Tromba t = now(level);
		if (t == null) {
			return;
		}
		long clock = level.getOverworldClockTime();
		double hour = CityCalendar.hour(clock) + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false) / 1000.0;
		double grown = t.grown(hour), turn = (level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * 0.18;
		Vec3 eye = context.levelState().cameraRenderState.pos;
		double near = mc.options.getEffectiveRenderDistance() * 16 * 0.92;
		double sea = TrapaniGrid.SEA_SURFACE_Y + 0.4;
		int light = LightCoordsUtil.pack(0, 15);
		PoseStack pose = context.poseStack();
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityTranslucent(SKIN), (last, out) -> {
			// it forms from the cloud down: while it grows only the top part is there
			int from = (int) Math.floor(RINGS * (1 - Math.min(1, grown * 1.25)));
			for (int k = Math.max(0, from); k < RINGS; k++) {
				double f0 = (double) k / RINGS, f1 = (double) (k + 1) / RINGS;
				double[] a = axis(t, hour, f0, turn), b = axis(t, hour, f1, turn);
				double r0 = radius(f0, grown), r1 = radius(f1, grown);
				int alpha0 = (int) (180 * Math.min(1, grown * 1.4) * (0.55 + 0.45 * f0)), alpha1 = (int) (180 * Math.min(1, grown * 1.4) * (0.55 + 0.45 * f1));
				for (int s = 0; s < SIDES; s++) {
					double u0 = (double) s / SIDES, u1 = (double) (s + 1) / SIDES, w0 = u0 * Math.PI * 2 + turn * (1.6 - f0), w1 = u1 * Math.PI * 2 + turn * (1.6 - f0);
					double w2 = u0 * Math.PI * 2 + turn * (1.6 - f1), w3 = u1 * Math.PI * 2 + turn * (1.6 - f1);
					Vec3 p0 = view(eye, a[0] + Math.cos(w0) * r0, sea + f0 * HIGH, a[1] + Math.sin(w0) * r0, near);
					Vec3 p1 = view(eye, a[0] + Math.cos(w1) * r0, sea + f0 * HIGH, a[1] + Math.sin(w1) * r0, near);
					Vec3 p2 = view(eye, b[0] + Math.cos(w3) * r1, sea + f1 * HIGH, b[1] + Math.sin(w3) * r1, near);
					Vec3 p3 = view(eye, b[0] + Math.cos(w2) * r1, sea + f1 * HIGH, b[1] + Math.sin(w2) * r1, near);
					vertex(last, out, p0, (float) u0, (float) (1 - f0), alpha0, light);
					vertex(last, out, p1, (float) u1, (float) (1 - f0), alpha0, light);
					vertex(last, out, p2, (float) u1, (float) (1 - f1), alpha1, light);
					vertex(last, out, p3, (float) u0, (float) (1 - f1), alpha1, light);
				}
			}
			// the low dark cloud it hangs from
			double[] top = axis(t, hour, 1, turn);
			int cloud = (int) (150 * Math.min(1, grown * 2));
			for (int s = 0; s < 20; s++) {
				double w0 = s * Math.PI / 10, w1 = (s + 1) * Math.PI / 10;
				for (int ring = 0; ring < 3; ring++) {
					double ra = 12 + ring * 14, rb = 26 + ring * 14, y = sea + HIGH + 2 + ring * 2;
					Vec3 q0 = view(eye, top[0] + Math.cos(w0) * ra, y, top[1] + Math.sin(w0) * ra, near);
					Vec3 q1 = view(eye, top[0] + Math.cos(w1) * ra, y, top[1] + Math.sin(w1) * ra, near);
					Vec3 q2 = view(eye, top[0] + Math.cos(w1) * rb, y + 3, top[1] + Math.sin(w1) * rb, near);
					Vec3 q3 = view(eye, top[0] + Math.cos(w0) * rb, y + 3, top[1] + Math.sin(w0) * rb, near);
					int a0 = (int) (cloud * (1 - ring * 0.3));
					vertex(last, out, q0, 0.1f, 0.1f, a0, light);
					vertex(last, out, q1, 0.3f, 0.1f, a0, light);
					vertex(last, out, q2, 0.3f, 0.3f, (int) (a0 * 0.6), light);
					vertex(last, out, q3, 0.1f, 0.3f, (int) (a0 * 0.6), light);
				}
			}
		});
	}

	/** Thin at the foot, wide under the cloud; thinner as it breaks. */
	private static double radius(double f, double grown) {
		return (1.4 + 11 * Math.pow(f, 2.4)) * (0.5 + 0.5 * grown);
	}

	/** A point seen from the eye, brought nearer and made smaller when it is beyond what is drawn. */
	private static Vec3 view(Vec3 eye, double x, double y, double z, double near) {
		double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), k = far > near ? near / far : 1;
		return new Vec3(dx * k, dy * k, dz * k);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, float u, float v, int alpha, int light) {
		out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(255, 255, 255, Math.clamp(alpha, 0, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light).setNormal(0, 1, 0);
	}

	/** The spray where it touches the sea, for who is near enough to see it. */
	private static void spray(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || mc.isPaused() || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Trombe.Tromba t = now(level);
		if (t == null) {
			return;
		}
		double hour = CityCalendar.hour(level.getOverworldClockTime());
		double[] foot = t.at(hour);
		if (Math.hypot(foot[0] - mc.player.getX(), foot[1] - mc.player.getZ()) > 120 || t.grown(hour) < 0.6) {
			return;
		}
		var random = level.getRandom();
		double sea = TrapaniGrid.SEA_SURFACE_Y + 1;
		for (int k = 0; k < 6; k++) {
			double a = random.nextDouble() * Math.PI * 2, r = 2 + random.nextDouble() * 4;
			level.addParticle(k % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, foot[0] + Math.cos(a) * r, sea + random.nextDouble() * 2, foot[1] + Math.sin(a) * r,
					-Math.sin(a) * 0.4, 0.3 + random.nextDouble() * 0.3, Math.cos(a) * 0.4);
		}
	}
}
