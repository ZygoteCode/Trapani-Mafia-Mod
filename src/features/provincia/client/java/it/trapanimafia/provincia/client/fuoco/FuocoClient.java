package it.trapanimafia.provincia.client.fuoco;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.fuoco.Fuochi;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.Volo;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fires on the screen (phase 20 [PV-15], phase 26 [VF-6, VF-14]): the flames on the cells that burn, the column of smoke that leans with the wind and is seen from kilometres
 * away, the embers and the crackle for who is near, the helicopter and the plane that come and go with their water ({@link Volo}), and the ground left black ({@link Bruciato}).
 */
public final class FuocoClient {
	private static final Identifier FLAMES = TrapaniIds.id("textures/entity/fuoco/fiamme.png"), SMOKE = TrapaniIds.id("textures/entity/fuoco/fumo.png");
	private static final SoundEvent CRACKLE = sound("fuoco_crepitio"), HELICOPTER = sound("elicottero_aib"), PLANE = sound("anfibio_aib"), WATER = sound("lancio_acqua");
	/** How far the flames are drawn; how far the smoke is seen; how many puffs a column has, how many ticks one lives. */
	private static final double FLAMES_FAR = 150, SMOKE_FAR = 9_000;
	private static final int PUFFS = 230, LIFE = 460, MOST = 420;

	/** A fire as the server told it. */
	private static final class Fuoco {
		int x0, z0, accese;
		float hx, hz, wx, wz;
		boolean arde;
		byte[] cells;
		/** The cells that burn, their numbers. */
		int[] vive = {};
	}

	/** What a frame knows of an aircraft: the time its blades turn by, whether the bucket is full. */
	private record Giro(double time, boolean full) {
	}

	private static final Map<Integer, Fuoco> FUOCHI = new HashMap<>();
	private static final List<Volo> VOLI = new ArrayList<>();
	private static EntityModelSet baked;
	private static Corpo<Giro> helicopter, plane;
	private static int drawn;

	private FuocoClient() {
	}

	private static SoundEvent sound(String name) {
		return SoundEvent.createVariableRangeEvent(TrapaniIds.id(name));
	}

	private static ModelLayerLocation layer(String name) {
		return new ModelLayerLocation(TrapaniIds.id("aib_" + name), "main");
	}

	/** A fire that burns, for who looks at it from the drone: the arrays are never written again, so they may be read aside. */
	record Ardente(int x0, int z0, byte[] cells, int[] vive, double wx, double wz) {
		int di(int x, int z) {
			int c = Math.floorDiv(x - x0, Incendio.CELL), r = Math.floorDiv(z - z0, Incendio.CELL);
			return c < 0 || r < 0 || c >= Incendio.SIDE || r >= Incendio.SIDE ? Incendio.SANA : cells[r * Incendio.SIDE + c];
		}
	}

	static List<Ardente> ardenti() {
		List<Ardente> out = new ArrayList<>();
		for (Fuoco f : FUOCHI.values()) {
			if (f.cells != null) {
				out.add(new Ardente(f.x0, f.z0, f.cells, f.vive, f.wx, f.wz));
			}
		}
		return out;
	}

	/** The aircraft that are in the air now. */
	static List<Volo.Punto> aerei(double clock) {
		return VOLI.stream().map(v -> v.at(clock)).filter(java.util.Objects::nonNull).toList();
	}

	/** For the autotest: how many flames were drawn in the last frame. */
	public static int drawn() {
		return drawn;
	}

	public static void register() {
		Bruciato.register();
		ModelLayerRegistry.registerModelLayer(layer("elicottero"), AibMesh::elicottero);
		ModelLayerRegistry.registerModelLayer(layer("anfibio"), AibMesh::anfibio);
		ClientPlayNetworking.registerGlobalReceiver(Fuochi.Vista.TYPE, (v, context) -> context.client().execute(() -> detto(context.client(), v)));
		ClientPlayNetworking.registerGlobalReceiver(Fuochi.InVolo.TYPE, (v, context) -> context.client().execute(() -> VOLI.add(v.volo())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			FUOCHI.clear();
			VOLI.clear();
			Bruciato.clear();
		}));
		LevelRenderEvents.COLLECT_SUBMITS.register(FuocoClient::submit);
		ClientTickEvents.END_CLIENT_TICK.register(FuocoClient::tick);
		DroneScreen.register();
	}

	private static void detto(Minecraft mc, Fuochi.Vista v) {
		if (mc.level == null) {
			return;
		}
		if (v.day() < 0) {
			if (v.id() == 0) {
				List.copyOf(FUOCHI.keySet()).forEach(id -> Bruciato.detto(mc.level, id, 0, 0, 0, null));
				FUOCHI.clear();
			} else if (FUOCHI.remove(v.id()) != null) {
				Bruciato.detto(mc.level, v.id(), 0, 0, 0, null);
			}
			return;
		}
		Fuoco f = FUOCHI.computeIfAbsent(v.id(), k -> new Fuoco());
		f.x0 = v.x0();
		f.z0 = v.z0();
		f.accese = v.accese();
		f.hx = v.hx();
		f.hz = v.hz();
		f.wx = v.wx();
		f.wz = v.wz();
		f.arde = v.arde();
		if (v.celle().length > 0) {
			f.cells = Incendio.leggi(v.celle());
			int n = 0;
			int[] live = new int[f.cells.length];
			for (int i = 0; i < f.cells.length; i++) {
				if (f.cells[i] == Incendio.ACCESA) {
					live[n++] = i;
				}
			}
			f.vive = java.util.Arrays.copyOf(live, n);
			Bruciato.detto(mc.level, v.id(), f.x0, f.z0, v.day(), f.cells);
		}
	}

	// ------------------------------------------------------------------ drawing

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		drawn = 0;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL || FUOCHI.isEmpty() && VOLI.isEmpty()) {
			return;
		}
		double time = level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), clock = level.getOverworldClockTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 eye = context.levelState().cameraRenderState.pos;
		double near = mc.options.getEffectiveRenderDistance() * 16 * 0.8;
		int light = LightCoordsUtil.pack(0, 15);
		for (Fuoco f : FUOCHI.values()) {
			if (!f.arde) {
				continue;
			}
			if (Math.hypot(f.hx - eye.x, f.hz - eye.z) < FLAMES_FAR + Incendio.EXTENT && f.vive.length > 0) {
				context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.entityTranslucentEmissive(FLAMES), (pose, out) -> flames(level, f, pose, out, eye, time));
			}
			if (Math.hypot(f.hx - eye.x, f.hz - eye.z) < SMOKE_FAR) {
				context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.entityTranslucent(SMOKE), (pose, out) -> smoke(level, f, pose, out, eye, time, near, light));
			}
		}
		for (Volo v : VOLI) {
			Volo.Punto p = v.at(clock);
			if (p != null) {
				aircraft(context, mc, v, p, eye, near, time, light);
			}
			double fall = clock - v.start() - v.alLancio();
			if (fall >= 0 && fall < 34) {
				context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.entityTranslucent(SMOKE), (pose, out) -> water(v, fall, pose, out, eye, near, light));
			}
		}
	}

	/** The tongues of fire: two or three on every cell that burns, turned to who looks, each with its own beat. */
	private static void flames(ClientLevel level, Fuoco f, PoseStack.Pose pose, VertexConsumer out, Vec3 eye, double time) {
		int n = 0;
		for (int i : f.vive) {
			double cx = f.x0 + i % Incendio.SIDE * Incendio.CELL, cz = f.z0 + i / Incendio.SIDE * Incendio.CELL;
			double far = Math.hypot(cx + 2 - eye.x, cz + 2 - eye.z);
			if (far > FLAMES_FAR || n > MOST) {
				continue;
			}
			for (int k = 0; k < (far < 60 ? 3 : 2); k++) {
				int h = CityHash.at((int) cx, (int) cz, 0xF1A + k);
				double x = cx + (h & 63) / 16.0, z = cz + (h >> 6 & 63) / 16.0, y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
				double high = 1.1 + (h >> 12 & 31) / 31.0 * 2.1, wide = high * 0.36, dx = x - eye.x, dz = z - eye.z, d = Math.max(0.01, Math.hypot(dx, dz)), rx = -dz / d * wide, rz = dx / d * wide;
				int frame = Math.floorMod((int) (time / 2.4) + h, 8);
				float u0 = frame / 8f, u1 = (frame + 1) / 8f;
				// it leans with the wind
				double lx = f.wx * high * 0.45, lz = f.wz * high * 0.45;
				vertex(pose, out, x - rx - eye.x, y - eye.y, z - rz - eye.z, u0, 1, 255, 255, 255, 235, LightCoordsUtil.FULL_BRIGHT);
				vertex(pose, out, x + rx - eye.x, y - eye.y, z + rz - eye.z, u1, 1, 255, 255, 255, 235, LightCoordsUtil.FULL_BRIGHT);
				vertex(pose, out, x + rx + lx - eye.x, y + high - eye.y, z + rz + lz - eye.z, u1, 0, 255, 255, 255, 235, LightCoordsUtil.FULL_BRIGHT);
				vertex(pose, out, x - rx + lx - eye.x, y + high - eye.y, z - rz + lz - eye.z, u0, 0, 255, 255, 255, 235, LightCoordsUtil.FULL_BRIGHT);
				n++;
			}
		}
		drawn += n;
	}

	/** The column of smoke: puffs that come off the cells that burn, grow, pale and go with the wind; brought nearer and made smaller when they are beyond what is drawn. */
	private static void smoke(ClientLevel level, Fuoco f, PoseStack.Pose pose, VertexConsumer out, Vec3 eye, double time, double near, int light) {
		double strong = Math.clamp(f.accese / 170.0, 0.12, 1);
		int ground = it.trapanimafia.world.CityTerrain.terrainY((int) f.hx, (int) f.hz);
		for (int k = 0; k < PUFFS; k++) {
			double age = Math.floorMod((long) (time * 16) + k * (LIFE * 16L / PUFFS), LIFE * 16L) / (LIFE * 16.0);
			long turn = (long) Math.floor((time * 16 + k * (LIFE * 16.0 / PUFFS)) / (LIFE * 16));
			int h = CityHash.at(k, (int) turn, 0x5A0);
			double bx = f.hx, bz = f.hz;
			if (f.vive.length > 0) {
				int cell = f.vive[(int) ((long) (h & 0xFFFF) % Math.min(14, f.vive.length) * f.vive.length / Math.min(14, f.vive.length))]; // from a dozen places, so that it is a column and not a mist
				bx = f.x0 + (cell % Incendio.SIDE + 0.5) * Incendio.CELL;
				bz = f.z0 + (cell / Incendio.SIDE + 0.5) * Incendio.CELL;
			}
			double up = Math.pow(age, 0.8) * (50 + 190 * strong), lean = up * 0.95 * age + 6 * age;
			double x = bx + f.wx * lean + Math.sin(age * 9 + k) * (2 + 9 * age), y = ground + 2 + up, z = bz + f.wz * lean + Math.cos(age * 8 + k) * (2 + 9 * age);
			double size = (9 + age * (34 + 66 * strong)) * (0.8 + (h >> 8 & 15) / 30.0);
			double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), small = far > near ? near / far : 1;
			double a = Math.min(1, age * 10) * Math.pow(1 - age, 1.1) * (0.36 + 0.3 * strong) * Math.clamp((SMOKE_FAR - far) / 4_000, 0, 1);
			if (a < 0.02) {
				continue;
			}
			int grey = (int) (70 + 105 * age + (h >> 14 & 15));
			puff(pose, out, dx * small, dy * small, dz * small, size * small, (h >> 4 & 3) / 4f, grey, (int) (grey * 0.96), (int) (grey * 0.9), (int) (255 * a), light);
		}
	}

	/** The water that falls: a white cloud that opens and comes down, a long one behind the plane. */
	private static void water(Volo v, double fall, PoseStack.Pose pose, VertexConsumer out, Vec3 eye, double near, int light) {
		int n = v.plane() ? 26 : 12;
		double down = Math.min(1, fall / 24), high = v.plane() ? 28 : 11;
		for (int k = 0; k < n; k++) {
			int h = CityHash.at(k, v.incendio() * 31 + (int) v.start(), 0x3A7);
			double along = v.plane() ? (k / (double) n - 0.5) * 80 : ((h & 15) - 7.5) * 0.5, side = ((h >> 4 & 15) - 7.5) * (v.plane() ? 0.5 : 0.45) * (0.4 + down);
			double begun = v.plane() ? Math.clamp((fall - (k / (double) n) * 14) / 22, 0, 1) : down;
			if (begun <= 0 || begun >= 1) {
				continue;
			}
			double x = v.x() + v.toX() * along - v.toZ() * side, z = v.z() + v.toZ() * along + v.toX() * side, y = v.y() + high * (1 - begun * begun) + 1;
			double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), small = far > near ? near / far : 1;
			puff(pose, out, dx * small, dy * small, dz * small, (3 + 5 * begun) * small, (h >> 8 & 3) / 4f, 226, 238, 248, (int) (235 * (1 - begun * 0.75)), light);
		}
	}

	/** A puff turned to the eye. */
	private static void puff(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, double size, float u, int r, int g, int b, int alpha, int light) {
		Vec3 to = new Vec3(x, y, z).normalize(), right = to.cross(new Vec3(0, 1, 0)), across = (right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize()).scale(size / 2), up = across.cross(to).normalize().scale(size / 2);
		vertex(pose, out, x - across.x - up.x, y - across.y - up.y, z - across.z - up.z, u, 1, r, g, b, alpha, light);
		vertex(pose, out, x + across.x - up.x, y + across.y - up.y, z + across.z - up.z, u + 0.25f, 1, r, g, b, alpha, light);
		vertex(pose, out, x + across.x + up.x, y + across.y + up.y, z + across.z + up.z, u + 0.25f, 0, r, g, b, alpha, light);
		vertex(pose, out, x - across.x + up.x, y - across.y + up.y, z - across.z + up.z, u, 0, r, g, b, alpha, light);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, float u, float v, int r, int g, int b, int alpha, int light) {
		out.addVertex(pose, (float) x, (float) y, (float) z).setColor(r, g, b, Math.clamp(alpha, 0, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
	}

	private static void aircraft(LevelSubmitContext context, Minecraft mc, Volo v, Volo.Punto p, Vec3 eye, double near, double time, int light) {
		if (mc.getEntityModels() != baked) {
			baked = mc.getEntityModels();
			helicopter = new Corpo<>(mc, layer("elicottero"), "elicottero", root -> {
				ModelPart body = root.getChild("body"), rotor = body.getChild("rotore"), tail = body.getChild("rotore_coda"), rope = body.getChild("cavo");
				return g -> {
					rotor.yRot = (float) (g.time * 1.7);
					tail.xRot = (float) (g.time * 2.6);
					// the bucket lags behind, and swings when it is empty
					rope.xRot = (float) Math.toRadians(g.full ? 9 : 14 + 6 * Math.sin(g.time * 0.16));
				};
			}, null, TrapaniIds.id("textures/entity/fuoco/elicottero.png"), TrapaniIds.id("textures/entity/fuoco/elicottero.png"));
			plane = new Corpo<>(mc, layer("anfibio"), "anfibio", root -> {
				ModelPart body = root.getChild("body"), right = body.getChild("elica_destro"), left = body.getChild("elica_sinistro");
				return g -> {
					right.zRot = (float) (g.time * 2.1);
					left.zRot = (float) (g.time * 2.1 + 0.6);
				};
			}, null, TrapaniIds.id("textures/entity/fuoco/anfibio.png"));
		}
		double dx = p.x() - eye.x, dy = p.y() - eye.y, dz = p.z() - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), small = Math.min(1, near / far);
		Corpo<Giro> body = v.plane() ? plane : helicopter;
		Giro turn = new Giro(time, p.carico());
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(dx * small, dy * small, dz * small);
		pose.rotateDegrees(Axis.YP, 180 - p.yaw());
		pose.rotateDegrees(Axis.XP, p.pitch());
		pose.rotateDegrees(Axis.ZP, -p.bank());
		float scale = (float) (2 * small * (1 + Math.min(0.5, far / 5_000)));
		pose.scale(-scale, -scale, scale);
		pose.translate(0, -1.5, 0);
		body.disegna(turn, v.militare() ? 1 : 0, pose, context.submitNodeCollector(), light, 1);
		body.luci(turn, pose, context.submitNodeCollector(), 1);
		pose.popPose();
	}

	// ------------------------------------------------------------------ near it

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || mc.isPaused() || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		long clock = level.getOverworldClockTime();
		if (level.getGameTime() % 40 == 0) {
			Bruciato.giorno(level, CityCalendar.day(clock));
		}
		RandomSource random = level.getRandom();
		Vec3 me = mc.player.position();
		for (Fuoco f : FUOCHI.values()) {
			if (!f.arde || f.vive.length == 0 || Math.hypot(f.hx - me.x, f.hz - me.z) > Incendio.EXTENT) {
				continue;
			}
			double least = 60;
			int nearest = -1;
			for (int k = 0; k < 40; k++) {
				int cell = f.vive[random.nextInt(f.vive.length)];
				double x = f.x0 + (cell % Incendio.SIDE + random.nextDouble()) * Incendio.CELL, z = f.z0 + (cell / Incendio.SIDE + random.nextDouble()) * Incendio.CELL, far = Math.hypot(x - me.x, z - me.z);
				if (far > 52) {
					continue;
				}
				if (far < least) {
					least = far;
					nearest = cell;
				}
				double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
				if (k < 10) {
					level.addParticle(k % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, x, y + random.nextDouble() * 1.4, z, f.wx * 0.05, 0.05 + random.nextDouble() * 0.06, f.wz * 0.05);
				} else if (k == 10 && random.nextInt(4) == 0) {
					level.addParticle(ParticleTypes.LAVA, x, y + 0.5, z, 0, 0, 0); // a spark that jumps
				} else if (k == 11) {
					level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 1, z, f.wx * 0.06, 0.07, f.wz * 0.06);
				}
			}
			if (nearest >= 0 && level.getGameTime() % 44 == 0) {
				double x = f.x0 + (nearest % Incendio.SIDE + 0.5) * Incendio.CELL, z = f.z0 + (nearest / Incendio.SIDE + 0.5) * Incendio.CELL;
				level.playLocalSound(x, me.y, z, CRACKLE, SoundSource.AMBIENT, (float) Math.clamp(1.5 - least / 50, 0.25, 1.3), 0.9f + random.nextFloat() * 0.2f, false);
			}
			// the ashes that come down for who is under the smoke
			double down = (me.x - f.hx) * f.wx + (me.z - f.hz) * f.wz;
			if (down > 0) {
				for (int k = 0; k < 3; k++) {
					level.addParticle(ParticleTypes.WHITE_ASH, me.x + random.nextDouble() * 20 - 10, me.y + 3 + random.nextDouble() * 6, me.z + random.nextDouble() * 20 - 10, f.wx * 0.1, -0.02, f.wz * 0.1);
				}
			}
		}
		VOLI.removeIf(v -> clock > v.start() + v.lungo() + 60 || clock < v.start() - 400);
		for (Volo v : VOLI) {
			Volo.Punto p = v.at(clock);
			if (p == null) {
				continue;
			}
			double far = me.distanceTo(new Vec3(p.x(), p.y(), p.z()));
			if (far < 900 && level.getGameTime() % (v.plane() ? 30 : 16) == 0) {
				Vec3 from = me.add(new Vec3(p.x() - me.x, p.y() - me.y, p.z() - me.z).scale(Math.min(1, 14 / Math.max(1, far))));
				level.playLocalSound(from.x, from.y, from.z, v.plane() ? PLANE : HELICOPTER, SoundSource.AMBIENT, (float) Math.pow(1 - far / 900, 1.5) * 1.2f, 1f, false);
			}
			if (clock - v.start() == v.alLancio() && Math.hypot(v.x() - me.x, v.z() - me.z) < 160) {
				level.playLocalSound(v.x(), v.y() + 6, v.z(), WATER, SoundSource.AMBIENT, 1.4f, 1f, false);
			}
		}
	}
}
