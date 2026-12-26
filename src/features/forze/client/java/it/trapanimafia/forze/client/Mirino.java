package it.trapanimafia.forze.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.ForzeFeature;
import it.trapanimafia.forze.FucileScuola;
import it.trapanimafia.forze.Inseguimento;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.Stazione;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.client.PuntaTorre;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What one sees who aims (phase 28 [FA-23, FA-47]): through the training piece the view goes round with the breath, wide at first, small after a second, wide again when one waits too long; on the tracked one a ring where the tube points
 * and the marks for how far a thing is. What is hit is for the server to say: here one only looks.
 */
public final class Mirino {
	/** What the sight of the tracked one shows: for the game and for the previews. {@code far} is how many blocks away what one looks at is, 0 when it is nothing. */
	record Quadro(double[] anello, double[][] tacche, int[] numeri, int far, boolean pronto) {
	}

	private static final int SCOSSA = 9;
	private static int guardando, scossa;
	private static double prima = -1, dato, datoSu;
	private static boolean cannone, pronto;
	private static int lontano;
	private static Mira.Tenuto tenuto = Mira.Tenuto.NIENTE;

	private Mirino() {
	}

	/** How much nearer things are through the glass of the turret: what one sees from top to bottom, of what one would see without. */
	public static final float VICINO = 0.34f;
	/** The same at the station, where one has to see where a thing goes. */
	public static final float CIELO = 0.62f;

	/** Whether somebody aims from the turret: only who plays here. */
	public static boolean inTorretta(Player p) {
		return cannone && p instanceof LocalPlayer && p.getVehicle() instanceof VehicleEntity;
	}

	/** Whether somebody looks through the training piece: only who plays here, the others are seen from outside. */
	public static boolean guarda(Player p) {
		return p instanceof LocalPlayer && p.isUsingItem() && p.getUseItem().is(ForzeFeature.FUCILE_SCUOLA);
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Mira.Vista.TYPE, (s, context) -> {
			cannone = s.accesa();
			pronto = s.pronta();
			if (context.player().getVehicle() instanceof VehicleEntity v) {
				v.miraChiGuida = cannone; // the eyes go up into the turret, here as on the server
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Mira.Tenuto.TYPE, (s, context) -> tenuto = s);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			cannone = pronto = false;
			tenuto = Mira.Tenuto.NIENTE;
		});
		ClientTickEvents.END_CLIENT_TICK.register(Mirino::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> respira(Minecraft.getInstance()));
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			if (!cannone || !(player.getVehicle() instanceof VehicleEntity)) {
				return false;
			}
			if (clicks > 0) {
				ClientPlayNetworking.send(Mira.Spara.ORA);
			}
			return true;
		});
		HudElementRegistry.addFirst(TrapaniIds.id("forze_mirino"), Mirino::hud);
	}

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.isPaused()) {
			return;
		}
		if (guarda(mc.player)) {
			guardando++;
		} else if (guardando > 0) {
			if (guardando >= FucileScuola.RESPIRO && mc.player.getMainHandItem().is(ForzeFeature.FUCILE_SCUOLA)) {
				scossa = SCOSSA;
			}
			guardando = 0;
			prima = -1;
			dato = datoSu = 0;
		}
		if (scossa > 0) {
			// up at once, and down again little by little
			mc.player.setXRot(Math.clamp(mc.player.getXRot() + (scossa == SCOSSA ? -1.5f : 1.5f / (SCOSSA - 1)), -90f, 90f));
			scossa--;
		}
		if (cannone && mc.player.tickCount % 4 == 0) {
			Vec3 eye = mc.player.getEyePosition(), to = eye.add(mc.player.getLookAngle().scale(110));
			HitResult hit = mc.level.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
			lontano = hit.getType() == HitResult.Type.MISS ? 0 : (int) Math.round(Math.hypot(hit.getLocation().x - eye.x, hit.getLocation().z - eye.z));
		}
	}

	/** Every picture: the view is turned by as much as the breath has moved since the one before. */
	private static void respira(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || guardando == 0 || mc.isPaused() || !guarda(p)) {
			return;
		}
		double now = (guardando - 1 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
		double[] at = Mira.respiro(now, p.getUUID().getLeastSignificantBits() + p.tickCount - guardando, TrapaniConfig.get().accessibility.reduceEffects);
		if (prima >= 0) {
			p.setYRot(p.getYRot() + (float) (at[0] - dato));
			p.setXRot(Math.clamp(p.getXRot() + (float) (at[1] - datoSu), -90f, 90f));
		}
		prima = now;
		dato = at[0];
		datoSu = at[1];
	}

	// ------------------------------------------------------------------ what is drawn

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() && !cannone) {
			return;
		}
		Tela t = Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		});
		if (guarda(mc.player)) {
			respiro(t, g.guiWidth(), g.guiHeight(), Mira.fermezza(guardando / 20.0));
		}
		if (mc.player.getVehicle() instanceof Stazione it) {
			float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			var camera = mc.gameRenderer.mainCamera();
			double fov = Math.toRadians(camera.getFov());
			double[] way = it.punta(partial).verso(it.getYRot());
			Vec3 eye = camera.position();
			double[] at = Mira.schermo(new double[] {it.getX() + way[0] * 60, it.getY() + Inseguimento.ASSE + way[1] * 60, it.getZ() + way[2] * 60}, eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, g.guiWidth(), g.guiHeight());
			anello(t, g.guiWidth(), g.guiHeight(), at, Math.tan(Math.toRadians(Inseguimento.ANELLO)) / Math.tan(fov / 2) * g.guiHeight() / 2, tenuto);
		}
		if (cannone && mc.player.getVehicle() instanceof VehicleEntity v) {
			disegna(t, g.guiWidth(), g.guiHeight(), quadro(mc, v, g.guiWidth(), g.guiHeight(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
		}
	}

	/** Whether somebody sits at the station: only who plays here. */
	public static boolean allaStazione(Player p) {
		return p instanceof LocalPlayer && p.getVehicle() instanceof Stazione;
	}

	/** The ring of the station: where its tubes point, as wide as what counts; green while the thing is in it; under it how much of the turn one has kept it. */
	static void anello(Tela t, int w, int h, double[] at, double wide, Mira.Tenuto how) {
		if (at != null) {
			int ink = how.dentro() ? 0xFF7FC48A : 0xFFF2C14E, n = 28;
			for (int k = 0; k < n; k++) {
				double a = 2 * Math.PI * k / n;
				int x = (int) Math.round(at[0] + Math.cos(a) * wide), y = (int) Math.round(at[1] + Math.sin(a) * wide);
				t.fill(x, y, x + 2, y + 2, 0x90101410);
				t.fill(x - 1, y - 1, x + 1, y + 1, ink);
			}
			int x = (int) Math.round(at[0]), y = (int) Math.round(at[1]);
			t.fill(x, y, x + 1, y + 1, ink);
		}
		if (how.resta() >= 0) {
			int y = h - 74, half = 60;
			t.fill(w / 2 - half - 1, y - 1, w / 2 + half + 1, y + 5, 0x90101418);
			t.fill(w / 2 - half, y, w / 2 - half + 2 * half * Math.clamp(how.cento(), 0, 100) / 100, y + 4, how.cento() >= Inseguimento.BENE ? 0xFF7FC48A : how.cento() >= Inseguimento.COSI ? 0xFFE0C56A : 0xFFD98A6A);
			for (int mark : new int[] {Inseguimento.COSI, Inseguimento.BENE}) {
				t.fill(w / 2 - half + 2 * half * mark / 100, y - 2, w / 2 - half + 2 * half * mark / 100 + 1, y + 6, 0xFFE8F2D8);
			}
			Component left = Component.translatable("trapani_mafia.forze.tiro.resta", (how.resta() + 19) / 20);
			t.text(left, w / 2 - t.width(left) / 2, y - 12, 0xFFE8F2D8);
		}
	}

	/** How steady one is: a short line under the middle, long and green when it is the moment. */
	static void respiro(Tela t, int w, int h, double steady) {
		int half = 8 + (int) Math.round(26 * steady), y = h / 2 + 62;
		t.fill(w / 2 - 36, y - 1, w / 2 + 36, y + 3, 0x66101418);
		t.fill(w / 2 - half, y, w / 2 + half, y + 2, steady > 0.75 ? 0xFF7FC48A : steady > 0.4 ? 0xFFE0C56A : 0xFFD98A6A);
	}

	/** Where the ring and the marks go: what the tube points at from its mouth, seen from the eyes. */
	private static Quadro quadro(Minecraft mc, VehicleEntity v, int w, int h, float partial) {
		var camera = mc.gameRenderer.mainCamera();
		double fov = Math.toRadians(camera.getFov());
		Vec3 eye = camera.position(), at = v.getPosition(partial);
		double[] mouth = PuntaTorre.di(v, partial).bocca(at.x, at.y, at.z, v.getViewYRot(partial));
		double[][] marks = new double[Mira.TACCHE.length][];
		for (int k = 0; k < marks.length; k++) {
			marks[k] = Mira.schermo(Mira.dove(mouth, Mira.TACCHE[k]), eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, w, h);
		}
		return new Quadro(Mira.schermo(Mira.dritto(mouth, 60), eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, w, h), marks, Mira.TACCHE, lontano, pronto);
	}

	static void disegna(Tela t, int w, int h, Quadro q) {
		int ink = q.pronto ? 0xFFE8F2D8 : 0xFFB8B8AC, dark = 0x90101410;
		if (q.anello != null) {
			int x = (int) Math.round(q.anello[0]), y = (int) Math.round(q.anello[1]);
			for (int[] r : new int[][] {{-7, -7, -3, -6}, {3, -7, 7, -6}, {-7, 6, -3, 7}, {3, 6, 7, 7}, {-7, -7, -6, -3}, {6, -7, 7, -3}, {-7, 3, -6, 7}, {6, 3, 7, 7}}) {
				t.fill(x + r[0] + 1, y + r[1] + 1, x + r[2] + 1, y + r[3] + 1, dark);
				t.fill(x + r[0], y + r[1], x + r[2], y + r[3], ink);
			}
		}
		for (int k = 0; k < q.tacche.length; k++) {
			if (q.tacche[k] == null) {
				continue;
			}
			int x = (int) Math.round(q.tacche[k][0]), y = (int) Math.round(q.tacche[k][1]), half = 11 - 2 * k;
			t.fill(x - half + 1, y + 1, x + half + 1, y + 2, dark);
			t.fill(x - half, y, x + half, y + 1, ink);
			Component far = Component.literal(String.valueOf(q.numeri[k]));
			t.text(far, k % 2 == 0 ? x + half + 4 : x - half - 3 - t.width(far), y - 4, ink); // one on the right, one on the left: they stay apart
		}
		if (q.far > 0) {
			Component s = Component.translatable("trapani_mafia.forze.tiro.distanza", q.far);
			t.fill(w / 2 - 18, h / 2 - 48, w / 2 + 18, h / 2 - 36, dark);
			t.text(s, w / 2 - t.width(s) / 2, h / 2 - 46, 0xFFF2C14E);
		}
	}
}
