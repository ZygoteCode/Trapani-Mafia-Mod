package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Acrobazia;
import it.trapanimafia.forze.Aeroplanino;
import it.trapanimafia.forze.GiornataAria;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.cielo.AereiRenderer;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.cielo.Volo.Aereo;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws the seven of the day of the air ({@link Acrobazia}) and the smoke they leave (phase 28 [FA-38]). Nothing carries them, neither an entity nor a particle: where each was at every moment is known, so the smoke is drawn from where they
 * have been, growing and fading as it gets old, a little farther down the wind.
 */
final class Pattuglia {
	private static final Identifier SMOKE = TrapaniIds.id("textures/entity/scia_fumo.png");
	/** A mark of the smoke every so many ticks, and how long it lasts. */
	private static final int PASSO = 5, DURA = 480;
	private static final double SEA = TrapaniGrid.SEA_SURFACE_Y + 0.9, LONTANO = 2_200;
	private static Corpo<Unit> body;
	private static EntityModelSet baked;
	private static final double[] LAST = new double[Acrobazia.AEREI], BEFORE = new double[Acrobazia.AEREI];
	private static int drawn, zitta;

	private Pattuglia() {
	}

	/** How many aeroplanes and how many pieces of smoke were drawn in the last frame (for the autotest). */
	static int drawn() {
		return drawn;
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(Pattuglia::submit);
		ClientTickEvents.END_CLIENT_TICK.register(Pattuglia::tick);
	}

	/** A place of the figures in the world. */
	private static Vec3 mondo(Acrobazia.Punto p) {
		double[] at = GiornataAria.mondo(p.u(), p.v());
		return new Vec3(at[0], SEA + p.h(), at[1]);
	}

	/** One of the three ways of the figures, in the world. */
	private static Vector3f via(double[] d) {
		double[] o = GiornataAria.mondo(0, 0), at = GiornataAria.mondo(d[0], d[2]);
		return new Vector3f((float) (at[0] - o[0]), (float) d[1], (float) (at[1] - o[1])).normalize();
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		double clock = level.getOverworldClockTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), t = GiornataAria.istante(clock);
		Vec3 eye = context.levelState().cameraRenderState.pos;
		double[] middle = GiornataAria.mondo(0, 270);
		if (t < 0 || t > Acrobazia.durata() + DURA || Math.hypot(eye.x - middle[0], eye.z - middle[1]) > LONTANO) {
			return;
		}
		if (mc.getEntityModels() != baked) {
			baked = mc.getEntityModels();
			body = AereiRenderer.corpo(mc, Aereo.CACCIA);
		}
		double near = mc.options.getEffectiveRenderDistance() * 16 * 0.72;
		double[] wind = Aeroplanino.verso(CityWeather.of(CityCalendar.day((long) clock)));
		PoseStack pose = context.poseStack();
		for (int k = 0; k < Acrobazia.AEREI; k++) {
			int plane = k;
			context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityTranslucent(SMOKE), (last, out) -> scia(last, out, plane, t, eye, near, wind));
			double seen = Acrobazia.visibile(k, t);
			double[][] way = seen < 0.02 ? null : Acrobazia.assetto(k, t);
			if (way == null) {
				continue;
			}
			drawn++;
			Vec3 to = mondo(Acrobazia.punto(k, t)).subtract(eye);
			double far = to.length(), small = Math.min(1, near / far);
			Vector3f forward = via(way[0]), up = via(way[1]), right = new Vector3f(forward).cross(up).normalize();
			up = new Vector3f(right).cross(forward).normalize();
			pose.pushPose();
			pose.translate(to.x * small, to.y * small, to.z * small);
			// the model looks towards its north, with its back up
			pose.rotate(new Quaternionf().setFromNormalized(new Matrix3f(right, up, new Vector3f(forward).negate())));
			float scale = (float) (Aereo.CACCIA.scale * small * 1.15);
			pose.scale(-scale, -scale, scale);
			pose.translate(0, -1.5, 0);
			body.disegna(Unit.INSTANCE, 1, pose, context.submitNodeCollector(), LightCoordsUtil.pack(0, 15), (float) seen);
			body.luci(Unit.INSTANCE, pose, context.submitNodeCollector(), (float) seen);
			pose.popPose();
		}
	}

	/** The smoke of one of them: a ribbon that always looks at who looks at it. */
	private static void scia(PoseStack.Pose pose, VertexConsumer out, int k, double t, Vec3 eye, double near, double[] wind) {
		double newest = Math.floor(t / PASSO) * PASSO;
		Vec3 before = null, sideBefore = null;
		int colourBefore = -1;
		double wideBefore = 0, oldBefore = 0;
		for (int n = -1; n * PASSO < DURA; n++) {
			double at = n < 0 ? t : newest - n * PASSO, age = t - at;
			if (at < 0) {
				break;
			}
			int colour = Acrobazia.fumo(k, at);
			Acrobazia.Punto p = colour < 0 ? null : Acrobazia.punto(k, at);
			if (p == null) {
				before = null;
				continue;
			}
			// it begins behind the tail, spreads, sinks a little, goes with the wind
			Vec3 here = mondo(p).add(wind[0] * age * 0.045, -age * 0.006, wind[1] * age * 0.045);
			double wide = 1.0 + 6.5 * (1 - Math.exp(-age / 260));
			if (before != null) {
				Vec3 along = here.subtract(before), look = here.subtract(eye);
				Vec3 side = along.cross(look);
				side = side.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : side.normalize();
				if (sideBefore == null) {
					sideBefore = side;
				}
				if (Acrobazia.figura(at) == Acrobazia.figura(at + PASSO) && here.distanceToSqr(before) < 120 * 120) {
					pezzo(pose, out, before, sideBefore, wideBefore, oldBefore, colourBefore, here, side, wide, age, colour, eye, near);
				}
				sideBefore = side;
			} else {
				sideBefore = null;
			}
			before = here;
			wideBefore = wide;
			oldBefore = age;
			colourBefore = colour;
		}
	}

	private static void pezzo(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 sa, double wa, double oa, int ca, Vec3 b, Vec3 sb, double wb, double ob, int cb, Vec3 eye, double near) {
		drawn++;
		float ua = (float) (oa / 40 % 1), ub = ua + PASSO / 40f;
		punto(pose, out, a.add(sa.scale(wa)), eye, near, ca, oa, ua, 0);
		punto(pose, out, a.subtract(sa.scale(wa)), eye, near, ca, oa, ua, 1);
		punto(pose, out, b.subtract(sb.scale(wb)), eye, near, cb, ob, ub, 1);
		punto(pose, out, b.add(sb.scale(wb)), eye, near, cb, ob, ub, 0);
	}

	private static void punto(PoseStack.Pose pose, VertexConsumer out, Vec3 p, Vec3 eye, double near, int colour, double age, float u, float v) {
		Vec3 to = p.subtract(eye);
		double small = Math.min(1, near / Math.max(1, to.length()));
		int alpha = (int) (225 * Math.pow(Math.clamp(1 - age / DURA, 0, 1), 1.15) * Math.clamp(age / 3 + 0.25, 0, 1));
		out.addVertex(pose, (float) (to.x * small), (float) (to.y * small), (float) (to.z * small)).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.pack(0, 15)).setNormal(pose, 0, 1, 0);
	}

	// ------------------------------------------------------------------ what one hears

	private static final SoundEvent PASSA = SoundEvent.createVariableRangeEvent(TrapaniIds.id("pattuglia_passa"));

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL || mc.isPaused()) {
			return;
		}
		double t = GiornataAria.istante(mc.level.getOverworldClockTime());
		if (t < 0 || t > Acrobazia.durata()) {
			return;
		}
		zitta--;
		Vec3 ear = mc.player.position();
		for (int k = 0; k < Acrobazia.AEREI; k++) {
			Acrobazia.Punto p = Acrobazia.punto(k, t);
			double far = p == null ? 9_999 : mondo(p).distanceTo(ear);
			// when it has just been at its nearest
			if (far < 1_100 && LAST[k] < BEFORE[k] && far > LAST[k] && zitta <= 0) {
				zitta = 34;
				Vec3 to = mondo(p).subtract(ear), from = ear.add(to.scale(Math.min(1, 24 / far)));
				mc.level.playLocalSound(from.x, from.y, from.z, PASSA, SoundSource.AMBIENT, (float) Math.clamp(1.5 * Math.pow(1 - far / 1_150, 1.3), 0.06, 1.3), 0.92f + 0.03f * k, false);
			}
			BEFORE[k] = LAST[k];
			LAST[k] = far;
		}
	}
}
