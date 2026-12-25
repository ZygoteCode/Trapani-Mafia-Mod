package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.client.Picture;
import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.provincia.client.Termocamera;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.PianoDrone;
import it.trapanimafia.provincia.fuoco.PianoDrone.Fase;
import it.trapanimafia.provincia.fuoco.PilotaDrone;
import it.trapanimafia.provincia.fuoco.PilotaDrone.Bersaglio;
import it.trapanimafia.provincia.fuoco.PilotaDrone.Quadro;
import it.trapanimafia.provincia.fuoco.PilotaDrone.Voce;
import it.trapanimafia.provincia.fuoco.Volo;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.client.EffettiClient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The remote control of the drone (phase 26 [VF-48]): between the two sticks the picture of the camera ({@link VistaDrone}), over it the battery with the mark of what it takes to come back, the height, the distance, the compass with the
 * fronts and the houses. One flies with the keys one walks with, turns with the mouse or with the arrows, and with the thermal camera keeps a front or a house in the middle until it has been read. The flight goes on here, twenty times a
 * second; the server hears where one is. What it draws goes through a {@link Tela}, so that the preview without the game is the same.
 */
final class DroneScreen extends Screen {
	static final int W = 416, H = 234, VX = 24, VY = 5, VW = VistaDrone.W, VH = VistaDrone.H;
	private static final int CORPO = 0xFF1B1E22, BORDO = 0xFF3A4048, INK = 0xFFE9F0F4, GREY = 0xFF9FB0BC, GREEN = 0xFF63D08A, YELLOW = 0xFFF5C94A, RED = 0xFFF0604E, SHADE = 0x90080B0E;
	private static final String K = "trapani_mafia.drone.";
	private static Picture schermo;

	private PianoDrone d;
	private final Rilievo rilievo;
	private Quadro quadro;
	private double yaw, pitch = 24, mx = W / 2.0, my = VY + VH * 0.35, inclina, gira;
	private boolean avanti, indietro, sinistra, destra, su, giu, frecciaS, frecciaD, frecciaSu, frecciaGiu, frecce;
	private boolean termica, finito, tenuto;
	private int tick, fermo, mirato = -1, collegato;
	private Component detto = Component.empty();
	private long dettoA = Long.MIN_VALUE / 2;
	private final java.util.Set<Integer> chiesti = new java.util.HashSet<>();
	private VistaDrone pronta, lavora = new VistaDrone();
	private CompletableFuture<Void> lavoro;

	private DroneScreen(Quadro q) {
		super(Component.translatable(K + "titolo"));
		quadro = q;
		var level = Minecraft.getInstance().level;
		rilievo = new Rilievo(level == null ? 8 : Tempo.mese(CityCalendar.day(level.getOverworldClockTime())), Util.backgroundExecutor());
		d = new PianoDrone(q.x() + 0.5, q.y(), q.z() + 0.5, rilievo::alto);
		double tx = 0, tz = 0;
		int n = 0;
		for (Bersaglio b : q.bersagli()) {
			if (b.che() == PilotaDrone.FRONTE) {
				tx += b.x();
				tz += b.z();
				n++;
			}
		}
		yaw = n == 0 ? 180 : Math.toDegrees(Math.atan2(-(tx / n - d.x), tz / n - d.z));
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Quadro.TYPE, (q, context) -> context.client().execute(() -> {
			Minecraft mc = context.client();
			if (q.fase() == PilotaDrone.PARTE) {
				mc.gui.setScreen(new DroneScreen(q));
			} else if (mc.gui.screen() instanceof DroneScreen s) {
				s.detto(q);
			}
		}));
	}

	private void detto(Quadro q) {
		for (Bersaglio b : q.bersagli()) { // what has just been read is said
			Bersaglio before = quadro.bersagli().stream().filter(o -> o.che() == b.che() && o.numero() == b.numero()).findFirst().orElse(null);
			if (before != null && before.stato() != b.stato()) {
				if (b.che() == PilotaDrone.FRONTE && b.stato() == PilotaDrone.LETTO) {
					dice(b.casa() < 0 ? t("detto.fronte_solo", b.numero(), b.calore()) : t("detto.fronte", b.numero(), b.calore(), b.casa()));
				} else if (b.che() == PilotaDrone.CASA) {
					dice(t(b.stato() == PilotaDrone.GENTE ? "detto.gente" : "detto.vuota"));
				} else if (b.che() == PilotaDrone.ZONA) {
					dice(t(b.stato() == PilotaDrone.GENTE ? "detto.zona_bosco" : "detto.zona_conigli", t("zona." + b.numero())));
				}
				chiesti.remove(chiave(b));
			}
		}
		quadro = q;
		if (q.fase() == PilotaDrone.FINE && !finito) {
			finito = true;
			dice(t("detto.fine"));
			d.torna();
		}
	}

	private void dice(Component what) {
		detto = what;
		dettoA = tick;
		suono(SoundEvents.NOTE_BLOCK_CHIME, 1.3f);
	}

	private static void suono(Holder<SoundEvent> what, float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(what, pitch, 0.35f));
	}

	private static int chiave(Bersaglio b) {
		return b.che() * 100 + b.numero();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	// ------------------------------------------------------------------ the flight

	@Override
	public void tick() {
		tick++;
		double turn = 0;
		if (frecce) {
			turn = (frecciaD ? 1 : 0) - (frecciaS ? 1 : 0);
			inclina = Math.clamp(inclina + ((frecciaGiu ? 1 : 0) - (frecciaSu ? 1 : 0)) * 2.4, -10, 88);
		} else {
			double off = (mx - VX - VW / 2.0) / (VW / 2.0), part = Math.clamp((Math.abs(off) - 0.14) / 0.86, 0, 1);
			turn = Math.signum(off) * part * Math.sqrt(part);
			inclina = -10 + 98 * Math.clamp((my - VY) / VH, 0, 1);
		}
		gira += (turn * 4.6 - gira) * 0.35;
		yaw = Mth.wrapDegrees(yaw + gira);
		pitch += (inclina - pitch) * 0.22;
		Fase before = d.fase;
		d.passo((avanti ? 1 : 0) - (indietro ? 1 : 0), (destra ? 1 : 0) - (sinistra ? 1 : 0), (su ? 1 : 0) - (giu ? 1 : 0), yaw);
		if (before != d.fase) {
			if (d.fase == Fase.TORNA && !finito) {
				dice(t(d.batteria <= d.serve() + 1 ? "detto.batteria" : "detto.torna"));
			} else if (d.fase == Fase.LIBERO) {
				dice(t("detto.tuo"));
			}
		}
		if (tick % 44 == 1) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BEE_LOOP), 1.7f, 0.1f));
		}
		if (tick % 120 == 0) {
			chiesti.clear(); // what the server has not answered may be asked again
		}
		mira();
		if (tick % 4 == 0 && d.fase != Fase.A_TERRA) {
			manda(PilotaDrone.QUI, (byte) 0, (byte) 0);
		}
		if (d.fase == Fase.A_TERRA) {
			onClose();
			return;
		}
		scatta();
	}

	/** Whether a front or a house is in the middle of the picture, and has been there long enough. */
	private void mira() {
		int best = -1;
		double near = PianoDrone.VEDE + 1;
		List<Bersaglio> all = quadro.bersagli();
		for (int k = 0; k < all.size() && d.fase == Fase.LIBERO; k++) {
			Bersaglio b = all.get(k);
			boolean open = b.che() == PilotaDrone.FRONTE ? b.stato() == PilotaDrone.ARDE : (b.che() == PilotaDrone.CASA || b.che() == PilotaDrone.ZONA) && b.stato() == PilotaDrone.IGNOTA;
			double far = Math.hypot(b.x() - d.x, b.z() - d.z);
			if (open && !chiesti.contains(chiave(b)) && far < near && PianoDrone.inquadra(d.x, d.y, d.z, yaw, pitch, b.x(), b.y() + 1, b.z())) {
				best = k;
				near = far;
			}
		}
		fermo = best < 0 || best != mirato ? 0 : termica ? fermo + 1 : 0;
		mirato = best;
		if (best >= 0 && termica && fermo % 7 == 1) {
			suono(SoundEvents.NOTE_BLOCK_HAT, 1.2f + fermo / 40f);
		}
		if (best >= 0 && fermo >= PianoDrone.FERMO) {
			Bersaglio b = all.get(best);
			chiesti.add(chiave(b));
			fermo = 0;
			manda(PilotaDrone.VISTO, b.che(), b.numero());
		}
	}

	private void manda(byte what, byte kind, byte number) {
		if (ClientPlayNetworking.canSend(Voce.TYPE)) {
			ClientPlayNetworking.send(new Voce(what, kind, number, (float) d.x, (float) d.y, (float) d.z, (float) yaw));
		}
	}

	/** Puts up the picture that is ready, and has the next one made aside. */
	private void scatta() {
		if (lavoro != null && !lavoro.isDone()) {
			return;
		}
		if (lavoro != null && !lavoro.isCompletedExceptionally()) {
			VistaDrone made = lavora;
			lavora = pronta == null ? new VistaDrone() : pronta;
			pronta = made;
			if (schermo == null) {
				schermo = new Picture("drone", VistaDrone.W, VistaDrone.H, false);
			}
			schermo.upload(pronta.px);
		}
		var level = Minecraft.getInstance().level;
		double time = tick, clock = level == null ? 0 : level.getOverworldClockTime();
		Rilievo.Finestra ground = rilievo.intorno(d.x, d.z);
		collegato = ground.pronta() ? collegato + 1 : 0;
		List<FuocoClient.Ardente> fires = FuocoClient.ardenti();
		List<VistaDrone.Cosa> things = cose(quadro.bersagli(), FuocoClient.aerei(clock), time);
		VistaDrone to = lavora;
		to.quieto = EffettiClient.pochi();
		double x = d.x, y = d.y + 0.4, z = d.z, a = yaw, p = pitch;
		boolean warm = termica;
		lavoro = CompletableFuture.runAsync(() -> to.guarda(x, y, z, a, p, ground, (bx, bz) -> {
			for (FuocoClient.Ardente f : fires) {
				int s = f.di(bx, bz);
				if (s != Incendio.SANA) {
					return s;
				}
			}
			return Incendio.SANA;
		}, things, warm ? List.of() : FumoDrone.di(fires.stream().filter(f -> f.vive().length > 0).map(f -> new FumoDrone.Focolaio(f.x0(), f.z0(), f.vive(), f.wx(), f.wz())).toList(), time * 1.4), warm, time), Util.backgroundExecutor());
	}

	/** What stands down there: the command post with its vehicles, who has not left their house, the aircraft at work. */
	static List<VistaDrone.Cosa> cose(List<Bersaglio> all, List<Volo.Punto> aircraft, double time) {
		List<VistaDrone.Cosa> out = new ArrayList<>();
		for (Bersaglio b : all) {
			switch (b.che()) {
				case PilotaDrone.MEZZO -> out.add(new VistaDrone.Cosa(b.x(), b.y(), b.z(), 4.6, 2.6, 0xFFB8261E, 0.62));
				case PilotaDrone.GAZEBO -> out.add(new VistaDrone.Cosa(b.x(), b.y(), b.z(), 4.4, 3, 0xFF2F5FA8, 0.4));
				case PilotaDrone.CASA -> {
					if (b.calore() > 0) { // somebody who walks up and down before the door
						double w = Math.sin(time / 34 + b.numero() * 2) * 1.3;
						out.add(new VistaDrone.Cosa(b.x() + w, b.y(), b.z() + w * 0.4, 0.8, 1.8, 0xFFB08A6A, 0.92));
					}
				}
				case PilotaDrone.ZONA -> {
					for (int k = 0; k < 3 * b.calore(); k++) { // rabbits, that run a little and stop
						double run = time / 26 + k * 2.3 + b.numero(), hop = Math.floor(run) + Math.min(1, run % 1 * 3), a = hop * 2.4 + k;
						double x = b.x() + Math.sin(a) * (5 + k * 3), z = b.z() + Math.cos(a * 0.8) * (4 + k * 3);
						out.add(new VistaDrone.Cosa(x, CityTerrain.standY(Mth.floor(x), Mth.floor(z)), z, 0.7, 0.5, 0xFF8A6E50, 0.86));
					}
				}
				default -> {
				}
			}
		}
		for (Volo.Punto p : aircraft) {
			out.add(new VistaDrone.Cosa(p.x(), p.y(), p.z(), 9, 3, 0xFFE0A11E, 0.7));
			out.add(new VistaDrone.Cosa(p.x(), p.y() + 3.2, p.z(), 13, 0.4, 0xFF3A3E44, 0.5));
		}
		return out;
	}

	// ------------------------------------------------------------------ what is drawn

	/** What the control shows in a moment, for the game and for the previews. {@code mirato} the target in the middle, or -1; {@code fermo} how much of it has been read, 0 to 1; {@code sticks} the four of them, -1 to 1. */
	record Stato(Fase fase, double batteria, double serve, int quota, int lontano, int kmh, double yaw, boolean termica, boolean ostacolo, boolean limite, int mirato, double fermo, List<Segno> segni, Component detto, double[] sticks,
				 boolean collegato, int secondi) {
	}

	/** A front or a house: which one, how it is, which way it is from the middle in degrees, how far; where it is in the picture, or null. */
	record Segno(Bersaglio b, double verso, int lontano, double[] at) {
	}

	private Stato stato() {
		List<Segno> marks = new ArrayList<>();
		for (Bersaglio b : quadro.bersagli()) {
			if (b.che() == PilotaDrone.MEZZO || b.che() == PilotaDrone.GAZEBO) {
				continue;
			}
			double[] at = pronta == null ? null : pronta.punto(b.x(), b.y() + (b.che() == PilotaDrone.CASA ? 5 : 9), b.z());
			boolean in = at != null && at[2] > 3 && at[0] > 4 && at[1] > 14 && at[0] < VW - 4 && at[1] < VH - 14;
			marks.add(new Segno(b, Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(b.x() - d.x), b.z() - d.z)) - yaw), (int) Math.hypot(b.x() - d.x, b.z() - d.z), in ? at : null));
		}
		return new Stato(d.fase, d.batteria / (double) PianoDrone.BATTERIA, d.serve() / (double) PianoDrone.BATTERIA, (int) Math.round(Math.max(0, d.quota())), (int) Math.round(d.lontano()), (int) Math.round(Math.hypot(d.vx, d.vz) * 72), yaw, termica,
				d.ostacolo, d.limite, mirato, fermo / (double) PianoDrone.FERMO, marks, tick - dettoA < 110 ? detto : Component.empty(), new double[] {(destra ? 1 : 0) - (sinistra ? 1 : 0), (avanti ? 1 : 0) - (indietro ? 1 : 0), Math.clamp(gira / 4.6, -1, 1), (su ? 1 : 0) - (giu ? 1 : 0)},
				collegato > 1 && pronta != null, tick / 20);
	}

	static void disegna(Tela g, Stato s) {
		// the control, with its two sticks
		g.fill(0, 0, W, H, CORPO);
		g.fill(2, 0, W - 2, 1, BORDO);
		g.fill(VX - 2, VY - 2, VX + VW + 2, VY + VH + 2, 0xFF0A0C0E);
		stick(g, 12, 120, s.sticks[0], s.sticks[1]);
		stick(g, W - 12, 120, s.sticks[2], s.sticks[3]);
		g.fill(9, 20, 15, 24, s.batteria > s.serve ? GREEN : RED);
		g.fill(W - 15, 20, W - 9, 24, s.termica ? YELLOW : BORDO);
		g.figura("drone", VX, VY, VW, VH);
		for (int k = 0; k < 2; k++) {
			Component keys = t("tasti." + k);
			g.text(keys, (W - g.width(keys)) / 2, VY + VH + 4 + k * 9, GREY);
		}
		if (!s.collegato) {
			Component wait = t("collegamento");
			g.fill(VX, VY, VX + VW, VY + VH, 0xFF11161A);
			g.text(wait, VX + (VW - g.width(wait)) / 2, VY + VH / 2 - 4, INK);
			return;
		}
		segni(g, s);
		mirino(g, s);
		bussola(g, s);
		batteria(g, s);
		// height, distance, pace
		int y = VY + VH / 2 - 16;
		riga(g, t("quota", s.quota), VX + 5, y, INK);
		riga(g, t("lontano", s.lontano), VX + 5, y + 12, s.limite ? RED : INK);
		riga(g, t("velocita", s.kmh), VX + 5, y + 24, INK);
		Component clock = Component.literal(String.format(java.util.Locale.ROOT, "REC %02d:%02d", s.secondi / 60, s.secondi % 60));
		riga(g, clock, VX + 13, VY + 6, INK);
		g.fill(VX + 5, VY + 7, VX + 10, VY + 12, s.secondi % 2 == 0 ? RED : 0xFF5A2A26);
		if (s.termica) {
			for (int k = 0; k < 70; k++) {
				g.fill(VX + VW - 12, VY + VH - 24 - k, VX + VW - 6, VY + VH - 23 - k, Termocamera.colore(k / 70.0));
			}
		}
		Component state = s.limite ? t("limite") : s.ostacolo ? t("ostacolo") : switch (s.fase) {
			case DECOLLA -> t("fase.decolla");
			case TORNA -> t("fase.torna");
			case ATTERRA, A_TERRA -> t("fase.atterra");
			case LIBERO -> Component.empty();
		};
		if (g.width(state) > 2) {
			centro(g, state, VY + 34, s.limite || s.ostacolo ? RED : YELLOW);
		}
		if (g.width(s.detto) > 2) {
			centro(g, s.detto, VY + VH - 15, INK);
		}
	}

	private static void riga(Tela g, Component what, int x, int y, int colour) {
		g.fill(x - 2, y - 2, x + g.width(what) + 1, y + 9, SHADE);
		g.text(what, x, y, colour);
	}

	private static void centro(Tela g, Component what, int y, int colour) {
		riga(g, what, VX + (VW - g.width(what)) / 2, y, colour);
	}

	private static void stick(Tela g, int x, int y, double right, double up) {
		g.fill(x - 9, y - 9, x + 9, y + 9, 0xFF101316);
		g.fill(x - 8, y - 8, x + 8, y + 8, 0xFF2A2F35);
		int cx = x + (int) Math.round(right * 4), cy = y - (int) Math.round(up * 4);
		g.fill(cx - 5, cy - 5, cx + 5, cy + 5, 0xFF0C0E10);
		g.fill(cx - 4, cy - 4, cx + 4, cy + 4, 0xFF6A727B);
		g.fill(cx - 4, cy - 4, cx + 4, cy - 2, 0xFF949DA6);
	}

	/** The battery, and on it the mark of what it takes to be home. */
	private static void batteria(Tela g, Stato s) {
		int x = VX + VW - 78, y = VY + 6, wide = 70, on = (int) Math.round(wide * Math.clamp(s.batteria, 0, 1)), back = (int) Math.round(wide * Math.clamp(s.serve, 0, 1));
		g.fill(x - 3, y - 3, x + wide + 3, y + 21, SHADE);
		g.fill(x, y, x + wide, y + 7, 0xFF2A333B);
		g.fill(x, y, x + on, y + 7, s.batteria <= s.serve ? RED : s.batteria < s.serve * 1.35 ? YELLOW : GREEN);
		g.fill(x + back, y - 2, x + back + 1, y + 9, 0xFFFFFFFF);
		g.text(t("batteria", (int) Math.round(s.batteria * 100)), x, y + 11, INK);
	}

	private static void bussola(Tela g, Stato s) {
		int mid = VX + VW / 2, half = 66, y = VY + 5;
		g.fill(mid - half, y - 2, mid + half, y + 19, SHADE);
		String[] names = {"s", "o", "n", "e"}; // where one looks at 0, 90, 180, 270 degrees
		for (int k = 0; k < 24; k++) {
			double off = Mth.wrapDegrees(k * 15 - s.yaw);
			if (Math.abs(off) > 62) {
				continue;
			}
			int x = mid + (int) Math.round(off);
			if (k % 6 == 0) {
				Component n = t("verso." + names[k / 6]);
				g.text(n, x - g.width(n) / 2, y, INK);
			} else {
				g.fill(x, y + 3, x + 1, y + 6, GREY);
			}
		}
		g.fill(mid - 1, y - 2, mid + 2, y - 1, YELLOW);
		g.fill(mid, y - 1, mid + 1, y, YELLOW);
		for (Segno m : s.segni) {
			boolean front = m.b.che() != PilotaDrone.CASA;
			if (m.b.che() == PilotaDrone.FRONTE && m.b.stato() == PilotaDrone.SPENTO) {
				continue;
			}
			int x = mid + (int) Math.round(Math.clamp(m.verso, -62, 62)), c = colore(m.b);
			g.fill(x - 2, y + 12, x + 3, y + 17, 0xFF0A0C0E);
			if (front) {
				g.fill(x - 1, y + 13, x + 2, y + 16, c);
			} else {
				g.fill(x, y + 13, x + 1, y + 16, c);
			}
		}
	}

	private static int colore(Bersaglio b) {
		if (b.che() == PilotaDrone.ZONA) {
			return b.stato() == PilotaDrone.IGNOTA ? 0xFFFF9A3C : b.stato() == PilotaDrone.GENTE ? GREEN : GREY;
		}
		return b.che() == PilotaDrone.FRONTE ? b.stato() == PilotaDrone.LETTO ? GREEN : 0xFFFF9A3C : b.stato() == PilotaDrone.IGNOTA ? 0xFFFFFFFF : b.stato() == PilotaDrone.GENTE ? YELLOW : GREY;
	}

	/** The names of what is in the picture, none over another. */
	private static void segni(Tela g, Stato s) {
		List<int[]> taken = new ArrayList<>();
		for (Segno m : s.segni) {
			Bersaglio b = m.b;
			if (m.at == null || b.che() == PilotaDrone.CASA && m.lontano > 420) {
				continue;
			}
			int x = VX + (int) m.at[0], y = VY + (int) m.at[1], c = colore(b);
			Component name = b.che() == PilotaDrone.ZONA ? t(b.stato() == PilotaDrone.IGNOTA ? "zona" : b.stato() == PilotaDrone.GENTE ? "zona_bosco" : "zona_niente", t("zona." + b.numero())) : b.che() == PilotaDrone.CASA ? t(b.stato() == PilotaDrone.IGNOTA ? "casa" : b.stato() == PilotaDrone.GENTE ? "casa_gente" : "casa_vuota")
					: b.stato() == PilotaDrone.SPENTO ? t("spento", b.numero()) : b.stato() == PilotaDrone.LETTO ? t("fronte_letto", b.numero(), b.calore()) : t("fronte", b.numero());
			int wide = g.width(name), left = Math.clamp(x - wide / 2, VX + 3, VX + VW - wide - 4), top = Math.clamp(y - 14, VY + 48, VY + VH - 30);
			for (int k = 0; k < taken.size(); k++) {
				int[] o = taken.get(k);
				if (left - 3 < o[1] && left + wide + 3 > o[0] && Math.abs(top - o[2]) < 11) {
					top = o[2] - 11;
					k = -1;
				}
			}
			if (top < VY + 26) {
				continue;
			}
			taken.add(new int[] {left, left + wide, top});
			g.fill(x, top + 9, x + 1, Math.max(top + 9, y), c);
			g.fill(left - 2, top - 1, left + wide + 1, top + 9, SHADE);
			g.text(name, left, top, c);
		}
	}

	/** The middle of the picture: the corners of the frame, and how much of what is in it has been read. */
	private static void mirino(Tela g, Stato s) {
		int x = VX + VW / 2, y = VY + VH / 2, r = 21, c = s.mirato >= 0 ? s.termica ? GREEN : YELLOW : 0xC0FFFFFF;
		for (int a = -1; a <= 1; a += 2) {
			for (int b = -1; b <= 1; b += 2) {
				int cx = x + a * r, cy = y + b * r;
				g.fill(Math.min(cx, cx - a * 7), cy, Math.max(cx, cx - a * 7) + 1, cy + 1, c);
				g.fill(cx, Math.min(cy, cy - b * 7), cx + 1, Math.max(cy, cy - b * 7) + 1, c);
			}
		}
		g.fill(x - 1, y, x + 2, y + 1, c);
		g.fill(x, y - 1, x + 1, y + 2, c);
		if (s.mirato >= 0) {
			int on = (int) Math.round(2 * r * Math.clamp(s.fermo, 0, 1));
			g.fill(x - r, y + r + 4, x + r, y + r + 7, 0xA0101418);
			g.fill(x - r, y + r + 4, x - r + on, y + r + 7, GREEN);
			centro(g, t(s.termica ? "tieni" : "accendi"), y + r + 12, s.termica ? GREEN : YELLOW);
		}
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return Math.max(1, (height - H) / 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		disegna(Tela.gioco(g, font, left(), top(), true, (name, x, y, w, h) -> {
			if (schermo != null) {
				schermo.draw(g, x, y, w, h);
			}
		}), stato());
		super.extractRenderState(g);
	}

	// ------------------------------------------------------------------ keys and mouse

	@Override
	public void mouseMoved(double x, double y) {
		mx = x - left();
		my = y - top();
		frecce = false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		termica = !termica;
		suono(SoundEvents.UI_BUTTON_CLICK, 1.4f);
		return true;
	}

	private boolean tasto(KeyEvent event, boolean on) {
		var o = Minecraft.getInstance().options;
		if (o.keyUp.matches(event)) {
			avanti = on;
		} else if (o.keyDown.matches(event)) {
			indietro = on;
		} else if (o.keyLeft.matches(event)) {
			sinistra = on;
		} else if (o.keyRight.matches(event)) {
			destra = on;
		} else if (o.keyJump.matches(event)) {
			su = on;
		} else if (o.keyShift.matches(event)) {
			giu = on;
		} else if (event.key() >= 262 && event.key() <= 265) { // the arrows: right, left, down, up
			if (on && !frecce) {
				inclina = pitch;
				frecce = true;
			}
			switch (event.key()) {
				case 262 -> frecciaD = on;
				case 263 -> frecciaS = on;
				case 264 -> frecciaGiu = on;
				default -> frecciaSu = on;
			}
		} else {
			return false;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 84) { // T, once for each time it is pressed
			if (!tenuto) {
				tenuto = true;
				termica = !termica;
				suono(SoundEvents.UI_BUTTON_CLICK, 1.4f);
			}
			return true;
		}
		if (event.key() == 82) { // R
			d.torna();
			return true;
		}
		return tasto(event, true) || Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		tenuto &= event.key() != 84;
		return tasto(event, false) || super.keyReleased(event);
	}

	/** Who puts the control down lets it come back by itself. */
	@Override
	public void removed() {
		manda(PilotaDrone.LASCIO, (byte) 0, (byte) 0);
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
