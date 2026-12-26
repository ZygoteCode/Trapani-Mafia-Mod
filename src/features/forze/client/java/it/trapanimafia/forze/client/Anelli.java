package it.trapanimafia.forze.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.trapanimafia.client.mesh.Corpo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.CacciaEntity;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.Porte;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws what one has to go through (phase 28 [FA-45, FA-49]): the rings over the sea, the pairs of buoys in the harbour, the target flown from the ground; only for who is flying or sailing, on their own screen. The one that comes next is
 * orange and breathes, the two after it are pale.
 */
final class Anelli {
	/** A flat piece of something, in the world, and its colour. */
	record Pezzo(double[][] punti, int colore) {
	}

	private static final Identifier WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	private static final ModelLayerLocation VUOTO = new ModelLayerLocation(TrapaniIds.id("bersaglio_vuoto"), "main");
	static final int PROSSIMA = 0xF2952C, POI = 0xE8EEF0;
	private static final int LATI = 24;
	/** How the flight goes, as the server says it. */
	static Mira.Rotta rotta = Mira.Rotta.NIENTE;
	private static Corpo<Double> target;
	private static EntityModelSet baked;

	private Anelli() {
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(VUOTO, () -> LayerDefinition.create(new MeshDefinition(), 16, 16));
		LevelRenderEvents.COLLECT_SUBMITS.register(Anelli::submit);
	}

	/** The pieces of a gate; {@code beat} from 0 to 1, how much the next one has opened. Pure. */
	static List<Pezzo> pezzi(Porta p, int colour, double beat) {
		List<Pezzo> out = new ArrayList<>();
		double a = Math.toRadians(p.yaw()), rx = -Math.cos(a), rz = -Math.sin(a);
		if (p.acqua()) { // two buoys, a little flag on each
			for (int s = -1; s <= 1; s += 2) {
				double x = p.x() + rx * p.raggio() * s, z = p.z() + rz * p.raggio() * s, y = p.y() - 0.4, w = 0.55;
				double[][] ring = {{x - w, z - w}, {x + w, z - w}, {x + w, z + w}, {x - w, z + w}};
				for (int k = 0; k < 4; k++) {
					double[] c = ring[k], d = ring[(k + 1) % 4];
					out.add(new Pezzo(new double[][] {{c[0], y, c[1]}, {d[0], y, d[1]}, {d[0], y + 0.8, d[1]}, {c[0], y + 0.8, c[1]}}, colour));
					double t = 0.3;
					out.add(new Pezzo(new double[][] {{c[0], y + 0.8, c[1]}, {d[0], y + 0.8, d[1]}, {x + (d[0] - x) * t, y + 2.1, z + (d[1] - z) * t}, {x + (c[0] - x) * t, y + 2.1, z + (c[1] - z) * t}}, k % 2 == 0 ? colour : 0xF4F1E6));
				}
				double top = y + 2.1, far = 1.1 + 0.3 * beat;
				out.add(new Pezzo(new double[][] {{x, top, z}, {x, top + 1.4, z}, {x + rx * far * s, top + 1.1, z + rz * far * s}, {x + rx * far * s, top + 0.5, z + rz * far * s}}, s < 0 ? 0x2E8B4F : 0xC2392E));
			}
			return out;
		}
		double r0 = p.raggio() - 0.35 - 0.5 * beat, r1 = p.raggio() + 0.75, thick = 0.5, nx = -Math.sin(a), nz = Math.cos(a);
		for (int k = 0; k < LATI; k++) {
			double t0 = 2 * Math.PI * k / LATI, t1 = 2 * Math.PI * (k + 1) / LATI;
			int c = k % 4 < 2 ? colour : colour == PROSSIMA ? 0xF7C46A : colour;
			double[][] in = {punto(p, rx, rz, r0, t0), punto(p, rx, rz, r0, t1)}, ex = {punto(p, rx, rz, r1, t0), punto(p, rx, rz, r1, t1)};
			for (int s = -1; s <= 1; s += 2) { // the two faces of the band
				double dx = nx * thick * s, dz = nz * thick * s;
				out.add(new Pezzo(new double[][] {{in[0][0] + dx, in[0][1], in[0][2] + dz}, {in[1][0] + dx, in[1][1], in[1][2] + dz}, {ex[1][0] + dx, ex[1][1], ex[1][2] + dz}, {ex[0][0] + dx, ex[0][1], ex[0][2] + dz}}, c));
			}
			for (double[][] e : new double[][][] {in, ex}) { // and its edges, inside and outside
				out.add(new Pezzo(new double[][] {{e[0][0] - nx * thick, e[0][1], e[0][2] - nz * thick}, {e[1][0] - nx * thick, e[1][1], e[1][2] - nz * thick}, {e[1][0] + nx * thick, e[1][1], e[1][2] + nz * thick}, {e[0][0] + nx * thick, e[0][1], e[0][2] + nz * thick}}, c));
			}
		}
		return out;
	}

	private static double[] punto(Porta p, double rx, double rz, double r, double t) {
		return new double[] {p.x() + rx * r * Math.cos(t), p.y() + r * Math.sin(t), p.z() + rz * r * Math.cos(t)};
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (rotta.niente() || mc.level == null || mc.player == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		double time = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), near = mc.options.getEffectiveRenderDistance() * 16 * 0.7;
		PoseStack pose = context.poseStack();
		if (rotta.tenuti() < 0) {
			List<Porta> all = Porte.di(rotta.percorso()).porte();
			for (int k = rotta.porta(); k < Math.min(all.size(), rotta.porta() + 3); k++) {
				Porta p = all.get(k);
				double dx = p.x() - eye.x, dy = p.y() - eye.y, dz = p.z() - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), small = Math.min(1, near / Math.max(1, far));
				List<Pezzo> parts = pezzi(p, k == rotta.porta() ? PROSSIMA : POI, k == rotta.porta() ? 0.5 + 0.5 * Math.sin(time * 0.16) : 0);
				context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
					for (Pezzo f : parts) {
						faccia(last, out, f, eye, small);
					}
				});
			}
			return;
		}
		if (mc.getEntityModels() != baked) {
			baked = mc.getEntityModels();
			target = new Corpo<>(mc, VUOTO, "aeromodello", Anelli::moto, null, TrapaniIds.id("textures/entity/mezzi/aeromodello_0.png"), TrapaniIds.id("textures/entity/mezzi/aeromodello_1.png"));
		}
		double[] at = Porte.bersaglio(time - rotta.da()), then = Porte.bersaglio(time - rotta.da() + 8);
		double dx = at[0] - eye.x, dy = at[1] - eye.y, dz = at[2] - eye.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz), small = Math.min(1, near / Math.max(1, far));
		float scale = (float) (3.4 * small);
		pose.pushPose();
		pose.translate(dx * small, dy * small, dz * small);
		pose.rotateDegrees(Axis.YP, (float) (180 - at[3]));
		pose.rotateDegrees(Axis.ZP, (float) -Math.clamp((then[3] - at[3]) * 6, -50, 50));
		pose.scale(-scale, -scale, scale);
		pose.translate(0, -1.5, 0);
		target.disegna(time % 100_000, 1, pose, context.submitNodeCollector(), LightCoordsUtil.pack(0, 15), 1);
		pose.popPose();
	}

	private static it.trapanimafia.client.mesh.Mezzo.Moto<Double> moto(ModelPart root) {
		ModelPart b = root.hasChild("body") ? root.getChild("body") : root, prop = b.hasChild("elica") ? b.getChild("elica") : null;
		return time -> {
			if (prop != null) {
				prop.zRot = (float) (time * 1.9 % (Math.PI * 2));
			}
		};
	}

	private static void faccia(PoseStack.Pose pose, VertexConsumer out, Pezzo f, Vec3 eye, double small) {
		double[] a = f.punti[0], b = f.punti[1], c = f.punti[3];
		double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
		double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, len = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz)), side = nx * (a[0] - eye.x) + ny * (a[1] - eye.y) + nz * (a[2] - eye.z) > 0 ? -1 : 1;
		for (int i = 0; i < 4; i++) {
			double[] p = f.punti[side > 0 ? i : 3 - i];
			out.addVertex(pose, (float) ((p[0] - eye.x) * small), (float) ((p[1] - eye.y) * small), (float) ((p[2] - eye.z) * small)).setColor(f.colore >> 16 & 255, f.colore >> 8 & 255, f.colore & 255, 255).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.pack(15, 15)).setNormal(pose, (float) (nx / len * side), (float) (ny / len * side), (float) (nz / len * side));
		}
	}

	/** Whether somebody sits in the jet: only who plays here. */
	static CacciaEntity mio(Minecraft mc) {
		return mc.player != null && mc.player.getVehicle() instanceof CacciaEntity jet ? jet : null;
	}
}
