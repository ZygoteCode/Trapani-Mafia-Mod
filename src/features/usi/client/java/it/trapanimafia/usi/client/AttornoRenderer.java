package it.trapanimafia.usi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Attorno.Bilie;
import it.trapanimafia.usi.Attorno.Carte;
import it.trapanimafia.usi.biliardo.Biliardo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What lies on the tables of the clubs, for whoever stands round them (phase 32 [NC3-113]): the open cards as they are put down, the balls of the billiards as they run, reckoned again here from the same shot. */
final class AttornoRenderer {
	private static final Identifier CARDS = TrapaniIds.id("textures/gui/carte/siciliane.png"), WHITE = TrapaniIds.id("textures/entity/tinta_unita.png");
	/** A card on the table: wide and long, in blocks: larger than a real one, or nobody would tell them apart. */
	private static final float CW = 0.135f, CH = 0.222f;
	private static final int[][] INKS = {{244, 242, 234}, {236, 196, 60}, {196, 44, 40}};

	/** A table of the billiards: how it lies, and the pictures of the last shot. */
	private static final class Panno {
		Bilie now;
		List<double[]> film = List.of();
		List<Integer> giu = List.of();
		long da;
	}

	private static final Map<BlockPos, Carte> TAVOLI = new HashMap<>();
	private static final Map<Long, Panno> PANNI = new HashMap<>();

	private AttornoRenderer() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Carte.TYPE, (c, context) -> context.client().execute(() -> {
			if (c.giocano()) {
				TAVOLI.put(c.tavolo(), c);
			} else {
				TAVOLI.remove(c.tavolo());
			}
		}));
		ClientPlayNetworking.registerGlobalReceiver(Bilie.TYPE, (b, context) -> context.client().execute(() -> bilie(b)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			TAVOLI.clear();
			PANNI.clear();
		}));
		LevelRenderEvents.COLLECT_SUBMITS.register(AttornoRenderer::submit);
		HudElementRegistry.addLast(TrapaniIds.id("usi_attorno"), AttornoRenderer::hud);
	}

	private static void bilie(Bilie b) {
		long key = Math.round(b.x() * 2) << 32 ^ Math.round(b.z() * 2) & 0xFFFFFFFFL;
		if (b.colpi() < 0) {
			PANNI.remove(key);
			return;
		}
		Panno p = new Panno();
		p.now = b;
		p.da = System.currentTimeMillis();
		if (b.colpi() > 0) {
			List<double[]> pictures = new ArrayList<>();
			List<Integer> down = new ArrayList<>();
			int[] n = {0};
			Biliardo.play(b.prima(), (int) b.colpo()[0], b.colpo()[1], b.colpo()[2], (time, balls, pins) -> {
				if (n[0]++ % 4 == 0) {
					pictures.add(balls.clone());
					down.add(pins);
				}
			});
			p.film = pictures;
			p.giu = down;
		}
		PANNI.put(key, p);
	}

	private static void submit(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || TAVOLI.isEmpty() && PANNI.isEmpty()) {
			return;
		}
		Vec3 eye = context.levelState().cameraRenderState.pos;
		PoseStack pose = context.poseStack();
		for (Carte c : TAVOLI.values()) {
			BlockPos at = c.tavolo();
			BlockState state = level.getBlockState(at);
			if (state.isAir() || at.distToCenterSqr(eye) > 26 * 26) {
				continue;
			}
			double top = at.getY() + Math.max(0.4, state.getShape(level, at).max(Direction.Axis.Y)) + 0.006;
			int light = luce(level, at.getX() + 0.5, top + 0.3, at.getZ() + 0.5);
			context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(CARDS), (last, out) -> {
				int n = c.scoperte().length, row = Math.min(5, Math.max(1, n));
				for (int k = 0; k < n; k++) {
					int in = Math.min(row, n - k / 5 * 5);
					double x = at.getX() + 0.5 + (k % 5 - (in - 1) / 2.0) * (CW + 0.012), z = at.getZ() + 0.5 + (n > 5 ? (k / 5 - 0.5) * (CH + 0.014) : 0);
					carta(last, out, c.scoperte()[k], x - eye.x, top + 0.0006 * k - eye.y, z - eye.z, light, (k * 37 % 11 - 5) * 1.4);
				}
				if (c.briscola() >= 0) { // the trump half under the deck
					carta(last, out, c.briscola(), at.getX() + 0.86 - eye.x, top - eye.y, at.getZ() + 0.5 - eye.z, light, 90);
				}
				for (int k = 0; k < (c.mazzo() + 9) / 10; k++) {
					carta(last, out, -1, at.getX() + 0.8 - eye.x, top + 0.004 + 0.004 * k - eye.y, at.getZ() + 0.5 - eye.z, light, 2 * k);
				}
			});
		}
		for (Panno p : PANNI.values()) {
			Bilie b = p.now;
			if (Math.hypot(b.x() - eye.x, b.z() - eye.z) > 26) {
				continue;
			}
			int picture = (int) Math.min(p.film.size() - 1L, (System.currentTimeMillis() - p.da) * 60 / 1000);
			double[] balls = p.film.isEmpty() ? b.prima() : p.film.get(Math.max(0, picture));
			int down = p.film.isEmpty() || picture >= p.film.size() - 1 ? 0 : p.giu.get(Math.max(0, picture)), light = luce(level, b.x(), b.y() + 0.4, b.z());
			context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (last, out) -> {
				for (int k = 0; k < 3; k++) {
					double[] w = panno(b, balls[k * 2], balls[k * 2 + 1]);
					bilia(last, out, w[0] - eye.x, b.y() + Biliardo.R - eye.y, w[1] - eye.z, (float) Biliardo.R, light, INKS[k]);
				}
				for (int k = 0; k < Biliardo.PINS.length; k++) {
					if ((down >> k & 1) == 0) {
						double[] w = panno(b, Biliardo.PINS[k][0], Biliardo.PINS[k][1]);
						birillo(last, out, w[0] - eye.x, b.y() - eye.y, w[1] - eye.z, light, k == 0 ? INKS[2] : INKS[0]);
					}
				}
			});
		}
	}

	private static double[] panno(Bilie b, double x, double z) {
		double u = x - Biliardo.LONG / 2, v = z - Biliardo.WIDE / 2;
		return new double[] {b.x() + u * b.ax() - v * b.az(), b.z() + u * b.az() + v * b.ax()};
	}

	private static int luce(ClientLevel level, double x, double y, double z) {
		BlockPos at = BlockPos.containing(x, y, z);
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
	}

	private static void vertice(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, float u, float v, int light, int[] ink, float ny) {
		out.addVertex(pose, (float) x, (float) y, (float) z).setColor(ink[0], ink[1], ink[2], 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, ny, 0);
	}

	/** A card lying down, face up; -1 for the back of one; turned a little, as a hand puts it. */
	private static void carta(PoseStack.Pose pose, VertexConsumer out, int card, double x, double y, double z, int light, double turn) {
		int column = card < 0 ? 0 : card % 10, row = card < 0 ? 4 : card / 10;
		float u0 = column * 34 / 340f, u1 = (column + 1) * 34 / 340f, v0 = row * 56 / 280f, v1 = (row + 1) * 56 / 280f;
		double a = Math.toRadians(turn), c = Math.cos(a), s = Math.sin(a);
		double[][] at = {{-CW / 2, -CH / 2}, {-CW / 2, CH / 2}, {CW / 2, CH / 2}, {CW / 2, -CH / 2}};
		float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
		int[] ink = {255, 255, 255};
		for (int k = 0; k < 4; k++) {
			vertice(pose, out, x + at[k][0] * c - at[k][1] * s, y, z + at[k][0] * s + at[k][1] * c, uv[k][0], uv[k][1], light, ink, 1);
		}
	}

	/** A ball: eight sides and a cap are enough at that size. */
	private static void bilia(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, float r, int light, int[] ink) {
		int n = 8;
		for (int j = 0; j < 4; j++) {
			double p0 = Math.PI * j / 4 - Math.PI / 2, p1 = p0 + Math.PI / 4;
			float shade = 0.7f + 0.1f * j;
			int[] tone = {(int) (ink[0] * shade), (int) (ink[1] * shade), (int) (ink[2] * shade)};
			for (int k = 0; k < n; k++) {
				double a0 = Math.PI * 2 * k / n, a1 = Math.PI * 2 * (k + 1) / n;
				double[][] q = {{a0, p0}, {a0, p1}, {a1, p1}, {a1, p0}};
				for (double[] v : q) {
					vertice(pose, out, x + r * Math.cos(v[1]) * Math.cos(v[0]), y + r * Math.sin(v[1]), z + r * Math.cos(v[1]) * Math.sin(v[0]), 0.5f, 0.5f, light, tone, 1);
				}
			}
		}
	}

	private static void birillo(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, int light, int[] ink) {
		float r = 0.008f, h = 0.05f;
		for (int k = 0; k < 4; k++) {
			double a0 = Math.PI / 2 * k + Math.PI / 4, a1 = a0 + Math.PI / 2;
			vertice(pose, out, x + r * Math.cos(a0), y, z + r * Math.sin(a0), 0.5f, 0.5f, light, ink, 1);
			vertice(pose, out, x + r * Math.cos(a0), y + h, z + r * Math.sin(a0), 0.5f, 0.5f, light, ink, 1);
			vertice(pose, out, x + r * Math.cos(a1), y + h, z + r * Math.sin(a1), 0.5f, 0.5f, light, ink, 1);
			vertice(pose, out, x + r * Math.cos(a1), y, z + r * Math.sin(a1), 0.5f, 0.5f, light, ink, 1);
		}
	}

	/** The count, for who looks at the table: written small, as with a piece of chalk. */
	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (TAVOLI.isEmpty() || mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden() || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		Carte c = TAVOLI.get(hit.getBlockPos());
		if (c != null) {
			Component line = Component.literal(c.uno() + "  " + c.punti() + " – " + c.altri() + "  " + c.altro());
			int x = (g.guiWidth() - mc.font.width(line)) / 2, y = g.guiHeight() / 2 + 14;
			g.fill(x - 5, y - 3, x + mc.font.width(line) + 5, y + 11, 0xB0202A24);
			g.text(mc.font, line, x, y, 0xFFEDEBDD, false);
		}
	}
}
