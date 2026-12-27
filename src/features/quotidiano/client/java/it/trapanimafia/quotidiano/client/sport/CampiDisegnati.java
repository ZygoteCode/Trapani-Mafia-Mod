package it.trapanimafia.quotidiano.client.sport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.sport.Campi;
import it.trapanimafia.quotidiano.sport.Campo;
import it.trapanimafia.quotidiano.sport.Disegno;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Palla;
import it.trapanimafia.quotidiano.sport.Sport;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The real pitches as one sees them (phase 32 [NC3-101, NC3-102]): the lines on the ground, whichever way the pitch lies, the hoops, the nets, the goals, the glass; the balls that fly over them, reckoned here from how they left; the ring that
 * says where the next one comes down, and when. No block and no body: every screen draws them by itself from the same data.
 */
public final class CampiDisegnati {
	/** Something that stands on a pitch, on the map: the turn about the upright, in degrees. */
	private record Fermo(String cosa, double x, double y, double z, float giro, float scala, int luce) {
	}

	/** One that has been laid out: its lines as faces of four corners, what stands there, and when to look again at the light and at the ground. */
	private static final class Steso {
		Campo campo;
		float[][] righe;
		List<Fermo> pezzi;
		int luce;
		long rifare;
	}

	private static final Identifier WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	private static final double RIGHE = 96, PEZZI = 128;
	/** How high over the ground the paint is, not to fight with it. */
	private static final double ALTE = 0.018;
	private static final Map<String, Steso> STESI = new HashMap<>();
	private static long spiagge;
	private static final Map<String, ItemStackRenderState> MODELLI = new HashMap<>();
	/** The balls by pitch and number. */
	private static final Map<String, Map<Integer, Palla>> PALLE = new HashMap<>();

	private CampiDisegnati() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(CampiDisegnati::submit);
	}

	static void palla(Palla p) {
		if (p.modo() == Modo.VIA) {
			Map<Integer, Palla> had = PALLE.get(p.campo());
			if (had != null) {
				had.remove(p.numero());
			}
		} else {
			PALLE.computeIfAbsent(p.campo(), k -> new HashMap<>()).put(p.numero(), p);
		}
	}

	static void via(String pitch) {
		PALLE.remove(pitch);
	}

	static void clear() {
		STESI.clear();
		MODELLI.clear();
		PALLE.clear();
	}

	private static double[] ora(Minecraft mc, ClientLevel level) {
		return new double[] {level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)};
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		PoseStack pose = context.poseStack();
		SubmitNodeCollector nodes = context.submitNodeCollector();
		if (level.getGameTime() >= spiagge) { // the nets on the sand, when somebody has put them up
			spiagge = level.getGameTime() + 60;
			for (var rete : it.trapanimafia.world.live.Lidi.reti(eye.x, eye.z, PEZZI)) {
				if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(rete.bx(), rete.y(), rete.bz())).getBlock()).getPath().equals("rete_volley")) {
					Campi.nostro(Campi.lido(rete));
				} else {
					Campi.toglie("lido/" + rete.id());
				}
			}
		}
		for (Campi.Voce v : Campi.vicini(eye.x, eye.z, PEZZI)) {
			Steso s = steso(level, v);
			if (s == null) {
				continue;
			}
			double far = Math.hypot(eye.x - v.x(), eye.z - v.z());
			if (far < RIGHE && s.righe.length > 0) {
				float[][] lines = s.righe;
				int light = s.luce;
				nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
					for (float[] q : lines) {
						faccia(last, out, q, v.x() - eye.x, -eye.y, v.z() - eye.z, light, 236, 236, 226, 255);
					}
				});
			}
			for (Fermo f : s.pezzi) {
				modello(mc, pose, nodes, f.cosa, f.x - eye.x, f.y - eye.y, f.z - eye.z, f.giro, 0, f.scala, f.luce);
			}
		}
		double[] now = ora(mc, level);
		for (Map<Integer, Palla> all : List.copyOf(PALLE.values())) {
			for (Palla p : List.copyOf(all.values())) {
				palla(mc, level, pose, nodes, eye, p, now[0], (float) now[1]);
			}
		}
		GiocoClient.cerchio(mc, level, pose, nodes, eye, now[0]);
	}

	/** Lays a pitch out once, and every ten seconds again: the light changes. */
	private static Steso steso(ClientLevel level, Campi.Voce v) {
		Steso s = STESI.get(v.id());
		long now = level.getGameTime();
		if (s != null && now < s.rifare) {
			return s.campo == null ? null : s;
		}
		int bx = (int) Math.floor(v.x()), bz = (int) Math.floor(v.z());
		if (!level.getChunkSource().hasChunk(bx >> 4, bz >> 4)) {
			return s == null || s.campo == null ? null : s;
		}
		s = new Steso();
		s.rifare = now + 200;
		STESI.put(v.id(), s);
		Campo c = Campi.campo(v);
		if (c == null) {
			return null;
		}
		s.campo = c;
		s.luce = luce(level, v.x(), c.y() + 1, v.z());
		List<float[]> lines = new ArrayList<>();
		for (Disegno.Riga r : Disegno.righe(v.sport(), c.mezzo(), c.largo())) {
			riga(level, c, r, v, lines);
		}
		s.righe = lines.toArray(new float[0][]);
		List<Fermo> things = new ArrayList<>();
		for (Disegno.Pezzo p : Disegno.pezzi(v.sport(), c.mezzo(), c.largo(), v.id().startsWith("lido/"))) {
			double[] at = c.mondo(p.u(), p.v());
			double a = Math.toRadians(p.verso()), dx = Math.cos(a) * c.ax() - Math.sin(a) * c.az(), dz = Math.cos(a) * c.az() + Math.sin(a) * c.ax();
			double y = CityTerrain.surfaceY(level, at[0], at[1]) + p.alto();
			things.add(new Fermo(p.cosa(), at[0], y, at[1], (float) Math.toDegrees(Math.atan2(-dx, -dz)), (float) p.scala(), luce(level, at[0], y + 1, at[1])));
		}
		s.pezzi = things;
		return s;
	}

	private static int luce(ClientLevel level, double x, double y, double z) {
		BlockPos at = BlockPos.containing(x, y, z);
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
	}

	/** A line in pieces no longer than a block, each as high as the ground under it: four corners, from the middle of the pitch. */
	private static void riga(ClientLevel level, Campo c, Disegno.Riga r, Campi.Voce v, List<float[]> out) {
		double[] a = c.mondo(r.u0(), r.v0()), b = c.mondo(r.u1(), r.v1());
		double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz);
		if (len < 0.01) {
			return;
		}
		double nx = -dz / len * r.larga() / 2, nz = dx / len * r.larga() / 2;
		int n = (int) Math.max(1, Math.ceil(len / 0.8));
		for (int k = 0; k < n; k++) {
			double t0 = (double) k / n, t1 = (k + 1.0) / n, mx = a[0] + dx * (t0 + t1) / 2, mz = a[1] + dz * (t0 + t1) / 2;
			float y = (float) (CityTerrain.surfaceY(level, mx, mz) + ALTE);
			double x0 = a[0] + dx * t0 - v.x(), z0 = a[1] + dz * t0 - v.z(), x1 = a[0] + dx * t1 - v.x(), z1 = a[1] + dz * t1 - v.z();
			out.add(new float[] {(float) (x0 - nx), y, (float) (z0 - nz), (float) (x0 + nx), y, (float) (z0 + nz), (float) (x1 + nx), y, (float) (z1 + nz), (float) (x1 - nx), y, (float) (z1 - nz)});
		}
	}

	/** Four corners that look up, whichever way round they are told. */
	static void faccia(PoseStack.Pose pose, VertexConsumer out, float[] q, double ox, double oy, double oz, int light, int r, int g, int b, int a) {
		double ux = q[3] - q[0], uz = q[5] - q[2], vx = q[9] - q[0], vz = q[11] - q[2];
		boolean up = uz * vx - ux * vz > 0;
		for (int i = 0; i < 4; i++) {
			int k = (up ? i : 3 - i) * 3;
			out.addVertex(pose, (float) (q[k] + ox), (float) (q[k + 1] + oy), (float) (q[k + 2] + oz)).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
		}
	}

	/** One of the models, standing on a point: turned about the upright, then rolled. */
	static void modello(Minecraft mc, PoseStack pose, SubmitNodeCollector nodes, String name, double x, double y, double z, float turn, float roll, float size, int light) {
		ItemStackRenderState state = MODELLI.computeIfAbsent(name, k -> {
			ItemStackRenderState made = new ItemStackRenderState();
			ItemStack stack = new ItemStack(Items.STICK);
			stack.set(DataComponents.ITEM_MODEL, TrapaniIds.id(k));
			mc.getItemModelResolver().updateForTopItem(made, stack, ItemDisplayContext.NONE, mc.level, null, 0);
			return made;
		});
		pose.pushPose();
		pose.translate(x, y, z);
		pose.rotateDegrees(Axis.YP, turn);
		if (roll != 0) {
			pose.rotateDegrees(Axis.XP, roll);
		}
		pose.scale(size, size, size);
		if (roll == 0) {
			pose.translate(0, 0.5f, 0); // a model is drawn about its middle, and these stand on their foot
		}
		state.submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	/** Where a ball is at this moment: along its flight, or with who has it. */
	static double[] dove(ClientLevel level, Palla p, double now, float partial) {
		if (p.modo() == Modo.VOLO || p.modo() == Modo.FERMA) {
			double[] at = p.volo().a(p.modo() == Modo.FERMA ? p.volo().da() : now);
			double ground = CityTerrain.surfaceY(level, at[0], at[2]) + 0.1;
			return new double[] {at[0], Math.max(at[1], ground), at[2]};
		}
		Entity who = level.getEntity(p.chi());
		if (who == null) {
			return null;
		}
		Vec3 at = who.getPosition(partial);
		double yaw = Math.toRadians(who instanceof LivingEntity l ? l.yBodyRotO + (l.yBodyRot - l.yBodyRotO) * partial : who.getYRot(partial)), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		if (p.modo() == Modo.PIEDE) {
			return new double[] {at.x + fx * 0.55, at.y + 0.13, at.z + fz * 0.55};
		}
		if (p.modo() == Modo.IN_ALTO) {
			return new double[] {at.x + fx * 0.28, at.y + 1.95, at.z + fz * 0.28};
		}
		double beat = now / 9 - Math.floor(now / 9), high = 0.13 + 0.86 * (1 - (2 * beat - 1) * (2 * beat - 1)); // on the ground when the server says it sounds
		return new double[] {at.x + fx * 0.42 - fz * 0.4, at.y + high, at.z + fz * 0.42 + fx * 0.4};
	}

	private static void palla(Minecraft mc, ClientLevel level, PoseStack pose, SubmitNodeCollector nodes, Vec3 eye, Palla p, double now, float partial) {
		double[] at = dove(level, p, now, partial);
		if (at == null || Math.hypot(at[0] - eye.x, at[2] - eye.z) > PEZZI) {
			return;
		}
		boolean basket = p.cosa().endsWith("pallone"), flies = p.modo() == Modo.VOLO;
		float turn = flies ? (float) Math.toDegrees(Math.atan2(p.volo().vx(), p.volo().vz())) : 0, roll = p.modo() == Modo.FERMA ? 0.01f : (float) (now * (flies ? 21 : 14) % 360) + 0.01f;
		modello(mc, pose, nodes, basket ? "pallone" : p.cosa(), at[0] - eye.x, at[1] - eye.y, at[2] - eye.z, turn, roll, basket ? 0.36f : 1, luce(level, at[0], at[1] + 0.3, at[2]));
		// its shadow, that tells how high it is
		double ground = CityTerrain.surfaceY(level, at[0], at[2]) + ALTE + 0.004, high = Math.clamp((at[1] - ground) / 7, 0, 1);
		float r = (float) (0.13 + 0.12 * high);
		int light = luce(level, at[0], ground + 0.5, at[2]), dark = (int) (120 * (1 - high)) + 40;
		float y = (float) ground;
		nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(WHITE), (last, out) -> {
			for (int k = 0; k < 4; k++) { // eight sides, two at a time
				double a = Math.PI / 4 * k * 2;
				out(last, out, at, y, r, a, light, dark, eye);
			}
		});
	}

	private static void out(PoseStack.Pose last, VertexConsumer out, double[] at, float y, float r, double a, int light, int dark, Vec3 eye) {
		float[] q = {0, y, 0, (float) (r * Math.cos(a)), y, (float) (r * Math.sin(a)), (float) (r * Math.cos(a + Math.PI / 4)), y, (float) (r * Math.sin(a + Math.PI / 4)), (float) (r * Math.cos(a + Math.PI / 2)), y, (float) (r * Math.sin(a + Math.PI / 2))};
		faccia(last, out, q, at[0] - eye.x, -eye.y, at[2] - eye.z, light, 12, 12, 16, dark);
	}

	/** Whether there is a hoop near enough to a point: for who has a ball in the hand. */
	static boolean canestro(double x, double z) {
		return Campi.vicini(x, z, 26).stream().anyMatch(v -> v.sport() == Sport.BASKET);
	}
}
