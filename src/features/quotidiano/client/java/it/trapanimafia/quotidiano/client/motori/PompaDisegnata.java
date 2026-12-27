package it.trapanimafia.quotidiano.client.motori;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.motori.AllaPompa;
import it.trapanimafia.quotidiano.motori.AllaPompa.Tubo;
import it.trapanimafia.quotidiano.motori.Giro;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * A filling up as one sees it (phase 32 [NC3-123]): the hose that hangs from the pump to the hand or to the tank, the cap that is off, the nozzle in its place, the figures that run on the little window of the pump. All of it drawn by the screen from
 * what the vehicle says ({@link AllaPompa.Tubo}); nothing of it is a thing of the world.
 */
public final class PompaDisegnata {
	private static final Identifier WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	private static final double LONTANO = 40;
	/** The hook on the side of the pump, in pixels of its model that looks north: {right of the middle, up}. */
	private static final double GANCIO = 6.4 / 16, ALTO = 14.6 / 16;
	private static final int GOMMA = 0x1C1D21, IMPUGNATURA = 0xB8322A, FERRO = 0x9A9FA6, BUIO = 0x0C0C10, AMBRA = 0xFFFFC04A;

	private PompaDisegnata() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(PompaDisegnata::submit);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || level.dimension() != TrapaniWorld.LEVEL) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Entity e : level.entitiesForRendering()) {
			if (e instanceof VehicleEntity v && v.distanceToSqr(eye) < LONTANO * LONTANO) {
				Tubo t = AllaPompa.tubo(v);
				if (t != null) {
					disegna(mc, level, context.poseStack(), context.submitNodeCollector(), eye, v, t, partial);
				}
			}
		}
	}

	private static void disegna(Minecraft mc, ClientLevel level, PoseStack pose, SubmitNodeCollector nodes, Vec3 eye, VehicleEntity v, Tubo t, float partial) {
		BlockState pump = level.getBlockState(t.pompa());
		Direction looks = pump.hasProperty(HorizontalDirectionalBlock.FACING) ? pump.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
		numeri(mc, pose, nodes, eye, t, looks);
		// the side of the tank, on the map
		Vec3 at = v.getPosition(partial);
		double yaw = Math.toRadians(v.getYRot(partial)), sin = Math.sin(yaw), cos = Math.cos(yaw);
		double[] c = Giro.tappo(v.kind());
		double cx = at.x + c[0] * cos - c[2] * sin, cy = at.y + c[1], cz = at.z + c[0] * sin + c[2] * cos;
		// away from the sheet metal: to the side the cap is on, or straight up on a scooter
		double side = Math.signum(c[0]), ox = cos * side, oz = sin * side, oy = side == 0 ? 1 : 0;
		int light = luce(level, cx + ox * 0.4, cy + 0.3, cz + oz * 0.4);
		if (t.tappo()) {
			double fx = -sin, fz = cos;
			nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
				if (oy == 0) { // the hole, and its little door open towards the tail
					quadro(last, out, new double[] {cx + ox * 0.012 - eye.x, cy - eye.y, cz + oz * 0.012 - eye.z}, new double[] {fx * 0.085, 0, fz * 0.085}, new double[] {0, 0.085, 0}, new double[] {ox, 0, oz}, BUIO, light);
					asta(last, out, eye, new double[] {cx - fx * 0.1, cy - 0.08, cz - fz * 0.1}, new double[] {cx - fx * 0.1 + ox * 0.17, cy - 0.08, cz - fz * 0.1 + oz * 0.17}, 0.012, FERRO, light);
					asta(last, out, eye, new double[] {cx - fx * 0.1, cy + 0.08, cz - fz * 0.1}, new double[] {cx - fx * 0.1 + ox * 0.17, cy + 0.08, cz - fz * 0.1 + oz * 0.17}, 0.012, FERRO, light);
					asta(last, out, eye, new double[] {cx - fx * 0.1 + ox * 0.17, cy - 0.08, cz - fz * 0.1 + oz * 0.17}, new double[] {cx - fx * 0.1 + ox * 0.17, cy + 0.08, cz - fz * 0.1 + oz * 0.17}, 0.012, FERRO, light);
				} else {
					quadro(last, out, new double[] {cx - eye.x, cy + 0.012 - eye.y, cz - eye.z}, new double[] {0.06, 0, 0}, new double[] {0, 0, 0.06}, new double[] {0, 1, 0}, BUIO, light);
				}
			});
		}
		if (t.chi() == AllaPompa.APPESA) {
			return;
		}
		double[] right = switch (looks) {
			case EAST -> new double[] {0, GANCIO};
			case SOUTH -> new double[] {-GANCIO, 0};
			case WEST -> new double[] {0, -GANCIO};
			default -> new double[] {GANCIO, 0};
		};
		double[] from = {t.pompa().getX() + 0.5 + right[0], t.pompa().getY() + ALTO, t.pompa().getZ() + 0.5 + right[1]}, to;
		if (t.chi() == AllaPompa.DENTRO) {
			double[] hand = {cx + ox * 0.3, cy + 0.08 + oy * 0.3, cz + oz * 0.3};
			nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
				asta(last, out, eye, new double[] {cx, cy, cz}, new double[] {cx + ox * 0.14, cy + 0.03 + oy * 0.14, cz + oz * 0.14}, 0.022, FERRO, light);
				asta(last, out, eye, new double[] {cx + ox * 0.14, cy + 0.03 + oy * 0.14, cz + oz * 0.14}, hand, 0.05, IMPUGNATURA, light);
			});
			to = hand;
		} else {
			Entity who = level.getEntity(t.chi());
			if (who == null) {
				return;
			}
			Vec3 p = who.getPosition(partial);
			double body = Math.toRadians(who instanceof LivingEntity l ? l.yBodyRotO + (l.yBodyRot - l.yBodyRotO) * partial : who.getYRot(partial)), fx = -Math.sin(body), fz = Math.cos(body);
			to = new double[] {p.x + fx * 0.42 - fz * 0.34, p.y + 0.92, p.z + fz * 0.42 + fx * 0.34};
		}
		double far = Math.sqrt(sq(to[0] - from[0]) + sq(to[1] - from[1]) + sq(to[2] - from[2])), sag = Math.clamp(1.05 - far * 0.14, 0.12, 0.8);
		int dim = luce(level, (from[0] + to[0]) / 2, Math.max(from[1], to[1]), (from[2] + to[2]) / 2);
		double[][] line = new double[15][];
		for (int k = 0; k < line.length; k++) {
			double s = k / (line.length - 1.0), x = from[0] + (to[0] - from[0]) * s, z = from[2] + (to[2] - from[2]) * s;
			line[k] = new double[] {x, Math.max(CityTerrain.surfaceY(level, x, z) + 0.035, from[1] + (to[1] - from[1]) * s - sag * 4 * s * (1 - s)), z};
		}
		nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
			for (int k = 1; k < line.length; k++) {
				asta(last, out, eye, line[k - 1], line[k], 0.028, GOMMA, dim);
			}
		});
	}

	/** The litres and the money, on both faces of the pump. */
	private static void numeri(Minecraft mc, PoseStack pose, SubmitNodeCollector nodes, Vec3 eye, Tubo t, Direction looks) {
		FormattedCharSequence[] lines = {Component.literal(String.format(Locale.ITALY, "%.2f €", t.centesimi() / 100.0)).getVisualOrderText(), Component.literal(String.format(Locale.ITALY, "%.2f l", t.litri())).getVisualOrderText()};
		pose.pushPose();
		pose.translate(t.pompa().getX() + 0.5 - eye.x, t.pompa().getY() + 21.0 / 16 - eye.y, t.pompa().getZ() + 0.5 - eye.z);
		pose.rotate(Axis.YP.rotationDegrees(-looks.toYRot() - 180));
		pose.translate(0, 0, 4.5 / 16 - 0.5);
		pose.rotate(Axis.YP.rotationDegrees(180));
		pose.scale(0.0118f, -0.0118f, 0.0118f);
		for (int k = 0; k < 2; k++) {
			nodes.submitText(pose, -mc.font.width(lines[k]) / 2f, -10 + 11 * k, lines[k], false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, AMBRA, 0, 0);
		}
		pose.popPose();
	}

	private static double sq(double v) {
		return v * v;
	}

	/** A square rod from a point to another, on the map. */
	private static void asta(PoseStack.Pose pose, VertexConsumer out, Vec3 eye, double[] a, double[] b, double r, int rgb, int light) {
		double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-6) {
			return;
		}
		dx /= len;
		dy /= len;
		dz /= len;
		// two directions across it
		double ux = Math.abs(dy) > 0.95 ? 1 : -dz, uy = 0, uz = Math.abs(dy) > 0.95 ? 0 : dx, un = Math.hypot(ux, uz);
		ux /= un;
		uz /= un;
		double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
		double mx = (a[0] + b[0]) / 2 - eye.x, my = (a[1] + b[1]) / 2 - eye.y, mz = (a[2] + b[2]) / 2 - eye.z, half = len / 2 + r * 0.5;
		double[] along = {dx * half, dy * half, dz * half};
		for (int s = -1; s <= 1; s += 2) {
			quadro(pose, out, new double[] {mx + ux * r * s, my + uy * r * s, mz + uz * r * s}, along, new double[] {vx * r, vy * r, vz * r}, new double[] {ux * s, uy * s, uz * s}, rgb, light);
			quadro(pose, out, new double[] {mx + vx * r * s, my + vy * r * s, mz + vz * r * s}, along, new double[] {ux * r, uy * r, uz * r}, new double[] {vx * s, vy * s, vz * s}, rgb, light);
		}
	}

	/** A face from its middle, its two halves and the side it looks to; whichever way round they are told. */
	private static void quadro(PoseStack.Pose pose, VertexConsumer out, double[] m, double[] u, double[] v, double[] n, int rgb, int light) {
		double cx = u[1] * v[2] - u[2] * v[1], cy = u[2] * v[0] - u[0] * v[2], cz = u[0] * v[1] - u[1] * v[0];
		boolean front = cx * n[0] + cy * n[1] + cz * n[2] > 0;
		int[][] corners = front ? new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}} : new int[][] {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};
		for (int[] k : corners) {
			out.addVertex(pose, (float) (m[0] + u[0] * k[0] + v[0] * k[1]), (float) (m[1] + u[1] * k[0] + v[1] * k[1]), (float) (m[2] + u[2] * k[0] + v[2] * k[1])).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).setUv(0.5f, 0.5f)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, (float) n[0], (float) n[1], (float) n[2]);
		}
	}

	private static int luce(ClientLevel level, double x, double y, double z) {
		BlockPos at = BlockPos.containing(x, y, z);
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
	}
}
