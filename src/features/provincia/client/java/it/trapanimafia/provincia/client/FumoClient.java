package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Picture;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.provincia.pompieri.Fumo;
import it.trapanimafia.provincia.pompieri.InCasa;
import it.trapanimafia.provincia.pompieri.InCasa.Vista;
import it.trapanimafia.world.client.Atmosphere;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * A flat on fire on the screen (phase 26 [VF-20, VF-21, VF-22]): the smoke that shuts in room by room, thinner for who keeps down; the flames where it burns; the glass of the mask with the air that is left; the thermal camera, for who has
 * it in the hand.
 */
public final class FumoClient {
	private static final String K = "trapani_mafia.vvf.casa.";
	private static final SoundEvent RESPIRO = SoundEvent.createVariableRangeEvent(TrapaniIds.id("respiro_maschera"));

	private static Vista vista;
	/** How thick each room is now, on its way to what the server has told. */
	private static float[] fumo = {};
	private static float fuoco;
	/** The room of each column, by its place in the square of the flat, 0 for none. */
	private static byte[] piano = {};
	private static int w, d, tick;
	private static final int[] CALDO = new int[Termocamera.W * Termocamera.H];
	private static Picture schermo;

	private FumoClient() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Vista.TYPE, (v, context) -> context.client().execute(() -> detto(v)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> vista = null));
		ClientTickEvents.END_CLIENT_TICK.register(FumoClient::tick);
		HudElementRegistry.addFirst(TrapaniIds.id("vvf_maschera"), FumoClient::hud);
		Atmosphere.fumo = FumoClient::denso;
	}

	/** For the autotest: how thick the smoke is round the player. */
	public static double intorno(LocalPlayer p) {
		return denso(p.getEyePosition());
	}

	private static void detto(Vista v) {
		if (v.id() == 0) {
			vista = null;
			return;
		}
		if (vista == null || vista.id() != v.id()) {
			fumo = new float[v.fumo().length];
			w = d = 0;
			for (int k = 0; k + 2 < v.celle().length; k += 3) {
				w = Math.max(w, (v.celle()[k] & 0xFF) + 1);
				d = Math.max(d, (v.celle()[k + 1] & 0xFF) + 1);
			}
			piano = new byte[w * d];
			for (int k = 0; k + 2 < v.celle().length; k += 3) {
				piano[(v.celle()[k + 1] & 0xFF) * w + (v.celle()[k] & 0xFF)] = (byte) (v.celle()[k + 2] + 1);
			}
			fuoco = v.fuoco() / 100f;
			for (int k = 0; k < fumo.length; k++) {
				fumo[k] = v.fumo()[k] / 100f;
			}
		}
		vista = v;
	}

	/** The room at a point, -1 out of the flat. */
	private static int stanza(double x, double y, double z) {
		Vista v = vista;
		if (v == null || y < v.suolo() - 0.6 || y > v.soffitto() + 0.3) {
			return -1;
		}
		int cx = (int) Math.floor(x) - v.x0(), cz = (int) Math.floor(z) - v.z0();
		return cx < 0 || cz < 0 || cx >= w || cz >= d ? -1 : piano[cz * w + cx] - 1;
	}

	private static double denso(Vec3 at) {
		int room = stanza(at.x, at.y, at.z);
		return room < 0 || room >= fumo.length ? 0 : Fumo.basso(fumo[room], at.y - vista.suolo() < 1.35);
	}

	// ------------------------------------------------------------------ every tick

	private static void tick(Minecraft mc) {
		Vista v = vista;
		if (v == null || mc.level == null || mc.player == null) {
			return;
		}
		tick++;
		for (int k = 0; k < fumo.length; k++) {
			fumo[k] += (v.fumo()[k] / 100f - fumo[k]) * 0.06f;
		}
		fuoco += (v.fuoco() / 100f - fuoco) * 0.08f;
		LocalPlayer p = mc.player;
		if (p.distanceToSqr(v.fx(), v.suolo(), v.fz()) > 40 * 40 || mc.isPaused()) {
			return;
		}
		boolean inside = stanza(p.getX(), p.getY() + 0.1, p.getZ()) >= 0;
		RandomSource rng = mc.level.getRandom();
		int cells = v.celle().length / 3;
		for (int n = 0; n < (inside ? 5 : 2) && cells > 0; n++) {
			int c = rng.nextInt(cells) * 3, room = v.celle()[c + 2];
			if (rng.nextFloat() < fumo[room]) {
				double y = v.soffitto() - 0.25 - rng.nextDouble() * 1.4 * fumo[room];
				mc.level.addParticle(ParticleTypes.LARGE_SMOKE, v.x0() + (v.celle()[c] & 0xFF) + rng.nextDouble(), y, v.z0() + (v.celle()[c + 1] & 0xFF) + rng.nextDouble(), (rng.nextDouble() - 0.5) * 0.02, -0.004, (rng.nextDouble() - 0.5) * 0.02);
			}
		}
		if (fuoco > 0.03) {
			// on the stove, or on the floor
			double x = v.fx() + 0.5, z = v.fz() + 0.5, y = v.suolo() + (mc.level.getBlockState(new BlockPos(v.fx(), v.suolo(), v.fz())).isAir() ? 0.1 : 0.95);
			for (int n = 0; n < 1 + 4 * fuoco; n++) {
				double ox = (rng.nextDouble() - 0.5) * (0.5 + fuoco), oz = (rng.nextDouble() - 0.5) * (0.5 + fuoco);
				mc.level.addParticle(ParticleTypes.FLAME, x + ox, y + rng.nextDouble() * (0.5 + 0.7 * fuoco), z + oz, 0, 0.02 + 0.03 * fuoco, 0);
			}
			mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.9, z, 0, 0.05, 0);
			if (rng.nextInt(26) == 0) {
				mc.level.addParticle(ParticleTypes.LAVA, x, y + 0.3, z, 0, 0, 0);
			}
		}
		if (v.aria() >= 0 && inside && tick % 64 == 0) {
			p.playSound(RESPIRO, 0.6f, 0.98f + rng.nextFloat() * 0.04f);
		}
		if (tiene(p)) {
			guarda(mc, v);
		}
	}

	private static boolean tiene(LocalPlayer p) {
		var item = PersonaggiFeature.item(Accessorio.TERMOCAMERA);
		return p.getMainHandItem().is(item) || p.getOffhandItem().is(item);
	}

	private static double[] asse(Vector3fc v) {
		return new double[] {v.x(), v.y(), v.z()};
	}

	/** A third of the rows each tick: seven pictures a second. */
	private static void guarda(Minecraft mc, Vista v) {
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		List<Termocamera.Corpo> bodies = new ArrayList<>();
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(18), e -> e != mc.player)) {
			AABB b = e.getBoundingBox();
			bodies.add(new Termocamera.Corpo(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, 0.86));
		}
		if (fuoco > 0.03) {
			double r = 0.35 + 0.35 * fuoco;
			bodies.add(new Termocamera.Corpo(v.fx() + 0.5 - r, v.suolo(), v.fz() + 0.5 - r, v.fx() + 0.5 + r, v.suolo() + 0.9 + fuoco, v.fz() + 0.5 + r, 1.1));
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		Termocamera.guarda(CALDO, tick % 3, 3, new double[] {eye.x, eye.y, eye.z}, asse(camera.forwardVector()), asse(camera.upVector()), asse(camera.leftVector()), new Termocamera.Mondo() {
			@Override
			public boolean pieno(int x, int y, int z) {
				var s = mc.level.getBlockState(at.set(x, y, z));
				return !s.isAir() && !s.canBeReplaced();
			}

			@Override
			public double calore(double x, double y, double z) {
				return FumoClient.calore(v, x, y, z);
			}
		}, bodies);
	}

	/** How warm a point of a wall is: the air of the smoke, the more the higher; near the fire, and over it. */
	private static double calore(Vista v, double x, double y, double z) {
		int room = stanza(x, y, z);
		double smoke = room < 0 || room >= fumo.length ? 0 : fumo[room], up = Math.clamp((y - v.suolo()) / Math.max(1, v.soffitto() - v.suolo()), 0, 1);
		double dx = x - v.fx() - 0.5, dz = z - v.fz() - 0.5, dy = Math.max(0, y - v.suolo() - 1) * 0.5;
		return 0.13 + 0.2 * smoke * up + fuoco * 0.72 * Math.exp(-(dx * dx + dz * dz + dy * dy) / 5.5);
	}

	// ------------------------------------------------------------------ the glass of the mask

	/** What the glass shows: the state of things, for the game and for the previews. */
	record Vetro(boolean dentro, int aria, int piano, int viste, int stanze, int trovate, int persone, boolean termocamera, double battito) {
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Vista v = vista;
		if (v == null || v.aria() < 0 || mc.player == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		boolean inside = stanza(mc.player.getX(), mc.player.getY() + 0.1, mc.player.getZ()) >= 0, thermal = tiene(mc.player);
		if (thermal) {
			if (schermo == null) {
				schermo = new Picture("termocamera", Termocamera.W, Termocamera.H, true);
			}
			schermo.upload(CALDO);
		}
		disegna(Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, pw, ph) -> schermo.draw(g, x, y, pw, ph)), g.guiWidth(), g.guiHeight(),
				new Vetro(inside, v.aria(), v.piano(), v.viste(), v.fumo().length, v.trovate(), v.persone(), thermal, tick));
	}

	static void disegna(Tela t, int w, int h, Vetro v) {
		if (v.termocamera) {
			int pw = Math.min(200, w * 2 / 5), ph = pw * 3 / 4, x = (w - pw) / 2, y = h - ph - 46;
			t.fill(x - 9, y - 9, x + pw + 9, y + ph + 15, 0xFFE0B626);
			t.fill(x - 7, y - 7, x + pw + 7, y + ph + 13, 0xFF1E2024);
			t.figura("termocamera", x, y, pw, ph);
			t.fill(x + pw / 2 - 5, y + ph / 2, x + pw / 2 + 6, y + ph / 2 + 1, 0xA0FFFFFF);
			t.fill(x + pw / 2, y + ph / 2 - 5, x + pw / 2 + 1, y + ph / 2 + 6, 0xA0FFFFFF);
			for (int k = 0; k < pw; k++) { // the scale under it
				t.fill(x + k, y + ph + 4, x + k + 1, y + ph + 9, Termocamera.colore(k / (double) pw));
			}
		}
		if (v.dentro) { // the rubber round the glass
			for (int y = 0; y < h; y += 4) {
				double up = (y + 2 - h * 0.5) / (h * 0.56), wide = Math.sqrt(Math.max(0, 1 - up * up * up * up)) * w * 0.52;
				int edge = (int) Math.max(0, w / 2.0 - wide);
				if (edge > 0) {
					t.fill(0, y, edge, Math.min(h, y + 4), 0xF20C0D0F);
					t.fill(w - edge, y, w, Math.min(h, y + 4), 0xF20C0D0F);
				}
				t.fill(edge, y, edge + 7, Math.min(h, y + 4), 0x700C0D0F);
				t.fill(w - edge - 7, y, w - edge, Math.min(h, y + 4), 0x700C0D0F);
			}
			t.fill(0, 0, w, 5, 0xF20C0D0F);
			t.fill(0, h - 5, w, h, 0xF20C0D0F);
		}
		// the gauge, where one sees it without looking for it
		Component where = v.dentro ? Component.translatable(K + "hud.dentro", v.viste, v.stanze, v.trovate, v.persone) : Component.translatable(K + "hud.fuori", Component.translatable(K + "piano", v.piano));
		int wide = Math.max(182, t.width(where)), x = (w - wide) / 2, y = 12;
		boolean low = v.aria <= 50;
		t.fill(x - 4, y - 4, x + wide + 4, y + 26, 0xC8101418);
		Component air = Component.translatable(K + "hud.aria", v.aria / 60, String.format(java.util.Locale.ROOT, "%02d", v.aria % 60));
		t.text(air, x, y, low && (int) (v.battito / 6) % 2 == 0 ? 0xFFFF6A5A : 0xFFE7EEF4);
		int full = 100, on = Math.clamp((long) full * v.aria / 210, 0, full);
		t.fill(x + 82, y + 1, x + 82 + full, y + 7, 0xFF2A333B);
		t.fill(x + 82, y + 1, x + 82 + on, y + 7, low ? 0xFFE8503F : v.aria <= 105 ? 0xFFF2C744 : 0xFF58C47C);
		t.fill(x + 82 + full * 50 / 210, y, x + 83 + full * 50 / 210, y + 8, 0xFFFF6A5A);
		t.text(where, x, y + 13, 0xFFB9C4CE);
	}
}
