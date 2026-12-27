package it.trapanimafia.silvestro.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.forze.Aeroplanino;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.silvestro.Accensione;
import it.trapanimafia.silvestro.Accensione.Stato;
import it.trapanimafia.silvestro.BottoEntity;
import it.trapanimafia.silvestro.BottoItem;
import it.trapanimafia.silvestro.Catalogo;
import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Forma;
import it.trapanimafia.silvestro.Messaggi;
import it.trapanimafia.silvestro.Preferenze;
import it.trapanimafia.silvestro.Regia;
import it.trapanimafia.silvestro.Regia.Cosa;
import it.trapanimafia.silvestro.Regia.Evento;
import it.trapanimafia.silvestro.SilvestroSuoni;
import it.trapanimafia.silvestro.Udito;
import it.trapanimafia.world.client.EffettiClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * What one sees and hears of it all (phase 31 [CB-7, CB-8, CB-9, CB-10, CB-12]): every screen works it out by itself from {@link Regia}, from the moment a thing was lit. The light is there at once and the noise after it; in a lane it comes back;
 * the smoke goes where the wind goes. Never more than three flashes in a second, whatever goes off.
 */
public final class Fuochi {
	/** Something that goes on for a while: sparks, a wheel, smoke. */
	private static final class Getto {
		private final Prodotto p;
		private final Evento e;
		private final double x, y, z, yaw;
		private int t;

		private Getto(Prodotto p, Evento e, double x, double y, double z, double yaw) {
			this.p = p;
			this.e = e;
			this.x = x;
			this.y = y;
			this.z = z;
			this.yaw = yaw;
		}
	}

	/** One that goes off by itself. */
	private static final class Scena {
		private final Prodotto p;
		private final int seed;
		private final double x, y, z;
		private final long at;
		private final List<Evento> all;
		private int next;

		private Scena(Prodotto p, int seed, double x, double y, double z, long at) {
			this.p = p;
			this.seed = seed;
			this.x = x;
			this.y = y;
			this.z = z;
			this.at = at;
			all = Regia.di(p, seed);
		}
	}

	private record Dopo(long at, Runnable what) {
	}

	private static Preferenze gusti = Preferenze.SOLITE;
	/** Whether the town has chosen a night of lights only: then it does not rumble far away either. */
	private static boolean tranquilla;
	private static long ora, ultimoLampo;
	private static final List<Getto> GETTI = new ArrayList<>();
	private static final List<Scena> SCENE = new ArrayList<>();
	private static final List<Dopo> DOPO = new ArrayList<>();
	/** For each of those on the ground, up to which moment of it one has seen; and what of a thing has been worked out. */
	private static final Map<Integer, Integer> VISTI = new HashMap<>();
	private static final Map<Integer, List<Evento>> COPIONI = new HashMap<>();

	private Fuochi() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Gusti.TYPE, (m, context) -> {
			gusti = m.quali();
			tranquilla = m.tranquilla();
		});
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Parte.TYPE, (m, context) -> m.lanci().forEach(l -> lancia(Catalogo.tutti().get(Math.floorMod(l.cosa(), Catalogo.tutti().size())), l.seme(), l.x(), l.y(), l.z(), l.tra())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> vuota(mc.level));
		ClientTickEvents.END_CLIENT_TICK.register(Fuochi::tick);
	}

	private static void vuota(ClientLevel level) {
		GETTI.clear();
		SCENE.clear();
		DOPO.clear();
		VISTI.clear();
		COPIONI.clear();
		Lumi.vuota(level);
		Volanti.vuota();
		gusti = Preferenze.SOLITE;
		tranquilla = false;
	}

	static boolean tranquilla() {
		return tranquilla;
	}

	/** Few sparks: because one has asked for it here, or in everything. */
	static boolean poche() {
		return gusti.poche() || EffettiClient.pochi();
	}

	static Preferenze gusti() {
		return gusti;
	}

	/** Whether there may be a flash now: when one wants them, and not sooner than a third of a second after the last. */
	static boolean lampo() {
		if (!gusti.lampi() || EffettiClient.pochi() || ora - ultimoLampo < 7) {
			return false;
		}
		ultimoLampo = ora;
		return true;
	}

	/** In so many ticks. */
	static void dopo(int ticks, Runnable what) {
		if (ticks <= 0) {
			what.run();
		} else if (DOPO.size() < 4_000) {
			DOPO.add(new Dopo(ora + ticks, what));
		}
	}

	/** One of the catalogue goes off somewhere, in so many ticks. */
	static void lancia(Prodotto p, int seed, double x, double y, double z, int in) {
		if (SCENE.size() < 90 && !(gusti.soloLuci() && p.vietato() && p.alto() == 0)) {
			SCENE.add(new Scena(p, seed, x, y, z, ora + in));
		}
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		ora++;
		if (!DOPO.isEmpty()) {
			List<Runnable> due = new ArrayList<>();
			DOPO.removeIf(d -> d.at <= ora && due.add(d.what));
			due.forEach(Runnable::run);
		}
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof BottoEntity b) {
				aTerra(mc, b, eye);
			} else if (e instanceof LivingEntity l && l.distanceToSqr(eye) < 48 * 48) {
				inMano(mc, l);
			}
		}
		if (ora % 200 == 0) {
			VISTI.keySet().removeIf(id -> mc.level.getEntity(id) == null);
			COPIONI.keySet().retainAll(VISTI.keySet());
		}
		for (Iterator<Scena> all = SCENE.iterator(); all.hasNext(); ) {
			Scena s = all.next();
			while (s.next < s.all.size() && s.at + s.all.get(s.next).tick() <= ora) {
				Evento e = s.all.get(s.next++);
				succede(mc, s.p, e, s.x, s.y, s.z, 0, s.seed, eye);
			}
			if (s.next >= s.all.size()) {
				all.remove();
			}
		}
		GETTI.removeIf(g -> {
			va(mc, g, eye);
			return ++g.t >= g.e.dura();
		});
		Lumi.tick(mc.level, ora);
	}

	// ------------------------------------------------------------------ on the ground, in the hand

	private static void aTerra(Minecraft mc, BottoEntity b, Vec3 eye) {
		Prodotto p = b.prodotto();
		Stato now = b.stato();
		double far = b.position().distanceTo(eye);
		if (now == Stato.POSATO) {
			if (far < 7 && ora % 5 == 0 && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() == b) {
				cerchio(b, p, 0xF4E9C8);
			}
			return;
		}
		int since = b.da(), fuse = Accensione.miccia(p);
		if (now == Stato.MICCIA) {
			if (VISTI.putIfAbsent(b.getId(), -1) == null) {
				frigge(SilvestroSuoni.MICCIA, b.getX(), b.getY() + 0.4, b.getZ(), Math.max(1, fuse - since), 0.7f);
			}
			if (far < 40) {
				RandomSource r = mc.level.getRandom();
				for (int k = 0; k < 2; k++) {
					Volanti.Scintilla s = Volanti.scintilla(b.getX() + 0.03, b.getY() + cima(p), b.getZ(), r.nextGaussian() * 0.03, 0.03 + r.nextDouble() * 0.05, r.nextGaussian() * 0.03, k == 0 ? 0xFFF0B0 : 0xFFB347);
					if (s != null) {
						s.vita(5 + r.nextInt(5), 0.3f, 0.9f).grande(0.5f);
					}
				}
				if (ora % 4 == 0) {
					cerchio(b, p, since * 3 > fuse * 2 ? 0xE8503A : 0xF4B93E);
				}
			}
			return;
		}
		if (now != Stato.VIA) {
			VISTI.putIfAbsent(b.getId(), Integer.MAX_VALUE);
			return;
		}
		List<Evento> all = COPIONI.computeIfAbsent(b.getId(), id -> Regia.di(p, b.seme()));
		int at = since - fuse, seen = VISTI.getOrDefault(b.getId(), -1);
		if (seen < 0 && at > 10) { // one has come when it was already going: only what is still to come
			seen = at - 1;
		}
		for (Evento e : all) {
			if (e.tick() > seen && e.tick() <= at) {
				succede(mc, p, e, b.getX(), b.getY(), b.getZ(), Math.toRadians(b.getYRot()), b.seme(), eye);
			}
		}
		VISTI.put(b.getId(), Math.max(seen, at));
	}

	/** How high the fuse is on each. */
	private static double cima(Prodotto p) {
		return switch (p.famiglia()) {
			case CANDELA, RAZZO -> 0.95;
			case FONTANA -> 0.45 + 0.05 * p.alto();
			case GIRANDOLA -> 0.7;
			case BATTERIA -> 0.4;
			default -> 0.36;
		};
	}

	/** The distance on the label, drawn on the ground. */
	private static void cerchio(BottoEntity b, Prodotto p, int rgb) {
		double r = p.categoria() == Catalogo.Categoria.F1 ? Math.min(2, p.distanza()) : p.distanza();
		int many = (int) Math.max(12, r * 6);
		for (int k = 0; k < many; k++) {
			double a = (k + ora % 8 / 8.0) * Math.PI * 2 / many;
			Volanti.Scintilla s = Volanti.scintilla(b.getX() + r * Math.cos(a), b.getY() + 0.08, b.getZ() + r * Math.sin(a), 0, 0, 0, rgb);
			if (s != null) {
				s.vita(7, 0, 1).grande(0.55f);
			}
		}
	}

	/** Whether what somebody holds is alight, and since when; less than nothing when it is not. */
	private static int acceso(ItemStack stack, ClientLevel level) {
		Long lit = stack.getItem() instanceof BottoItem ? stack.get(SilvestroClient.acceso()) : null;
		return lit == null ? -1 : (int) Math.clamp(level.getGameTime() - lit, 0, 100_000);
	}

	private static void inMano(Minecraft mc, LivingEntity who) {
		for (boolean main : new boolean[] {true, false}) {
			ItemStack stack = main ? who.getMainHandItem() : who.getOffhandItem();
			if (stack.is(PersonaggiFeature.item(Accessorio.STELLINA))) { // somebody of the town: one after the other, with a breath in between
				Prodotto star = Catalogo.di("stellina_corso");
				punta(mc, who, main, star, (int) Math.floorMod(mc.level.getGameTime() + who.getId() * 137L, Regia.dura(star) + 50L));
				continue;
			}
			int since = acceso(stack, mc.level);
			if (since < 0) {
				continue;
			}
			Prodotto p = ((BottoItem) stack.getItem()).prodotto();
			punta(mc, who, main, p, since - Accensione.miccia(p));
		}
	}

	/** At the end of a stick somebody holds; {@code at} ticks from when it began. */
	static void punta(Minecraft mc, LivingEntity who, boolean main, Prodotto p, int at) {
		int long_ = Math.max(1, Regia.dura(p));
		if (at < 0 || at >= long_) {
			return;
		}
		boolean own = who == mc.player && mc.options.getCameraType().isFirstPerson();
		double side = main ? 1 : -1, yaw = Math.toRadians(own ? who.getYRot() : who.yBodyRot), size = who.getScale();
		double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double x, y, z;
		if (own) {
			Vec3 look = who.getLookAngle();
			x = who.getX() + look.x * 0.85 + rx * 0.34 * side;
			y = who.getEyeY() + look.y * 0.85 + 0.12;
			z = who.getZ() + look.z * 0.85 + rz * 0.34 * side;
		} else {
			x = who.getX() + (fx * 0.72 + rx * 0.36 * side) * size;
			y = who.getY() + 1.32 * size;
			z = who.getZ() + (fz * 0.72 + rz * 0.36 * side) * size;
		}
		Evento e = null;
		for (Evento one : Regia.di(p, 0)) {
			if (one.cosa() == Cosa.GETTO && one.tick() <= at && at < one.tick() + one.dura()) {
				e = one;
			}
		}
		if (e != null) {
			scintille(mc, p, e, x, y, z, own ? 0.7 : 1);
			if (p.fumo() > 0 && at % 14 == 0) {
				fumo(mc, x, y + 0.1, z, e.colore(), 0.35f, 50, 0.25);
			}
			Lumi.accendi(mc.level, BlockPos.containing(who.getX(), who.getY() + 1.2, who.getZ()), p.luce(), ora + 4, who.distanceTo(mc.player));
		}
		if (at % 38 == 0) {
			suona(SilvestroSuoni.SFRIGOLIO, SoundSource.PLAYERS, x, y, z, 0.35f * gusti.forte(false, EffettiClient.pochi()), 0.95f + 0.1f * mc.level.getRandom().nextFloat());
		}
	}

	// ------------------------------------------------------------------ what happens

	private static void succede(Minecraft mc, Prodotto p, Evento e, double bx, double by, double bz, double yaw, int seed, Vec3 eye) {
		double x = bx + e.x(), y = by + e.y(), z = bz + e.z(), far = Math.sqrt(eye.distanceToSqr(x, y, z));
		RandomSource r = mc.level.getRandom();
		float quiet = gusti.forte(false, EffettiClient.pochi());
		switch (e.cosa()) {
			case GETTO, GIRO, FUMO, LUME, PALLA -> {
				if (GETTI.size() < 160 && far < (e.cosa() == Cosa.PALLA ? 260 : 90)) {
					GETTI.add(new Getto(p, e, bx, by, bz, yaw));
				}
			}
			case BOTTO -> {
				if (gusti.soloLuci() && p.vietato() && p.alto() == 0) {
					return;
				}
				botto(x, y, z, (int) Math.round(e.forza()));
				if (p.alto() < 4 && far < 90 && p.famiglia() != Famiglia.CORIANDOLI) { // on the ground: a handful of sparks, and the paper
					int many = (int) (Volanti.parte() * (poche() ? 5 : 8 + 6 * e.forza()));
					for (int k = 0; k < many; k++) {
						Volanti.Scintilla s = Volanti.scintilla(x, y, z, r.nextGaussian() * 0.12, r.nextDouble() * 0.26, r.nextGaussian() * 0.12, k % 3 == 0 ? 0xFFFFFF : e.colore());
						if (s != null) {
							s.vita(5 + r.nextInt(7), 0.8f, 0.86f).sfuma(0xE8803A).grande(0.8f);
						}
					}
					Volanti.bagliore(x, y + 0.1, z, 0xFFF2CC, 0.4f + 0.3f * (float) e.forza(), 3, 0.6f);
				}
			}
			case TONFO -> {
				suona(SilvestroSuoni.TONFO, SoundSource.AMBIENT, x, y, z, 0.8f * (float) e.forza() * quiet, 0.92f + r.nextFloat() * 0.16f);
				if (far < 60) {
					Volanti.bagliore(x, y + 0.1, z, 0xFFE2A0, 0.7f, 3, 0.55f);
					fumo(mc, x, y, z, 0xE6E4DE, 0.5f, 26, 0.4);
				}
			}
			case LAMPO -> {
				if (lampo() && far < 90) {
					Volanti.bagliore(x, y + 0.4, z, 0xFFFFFF, 1.5f + 0.35f * (float) e.forza(), 3, 0.5f);
					Lumi.accendi(mc.level, BlockPos.containing(x, y + 1, z), (int) e.forza(), ora + e.dura(), far);
				}
			}
			case FIORE -> {
				Forma shape = p.alto() < 4 ? Forma.SFERA : Forma.di(p, seed, e.tick());
				Fiori.apre(shape, x, y, z, e.forza(), e.colore(), p.colori().get(Math.floorMod(e.tick(), p.colori().size())), r.nextLong(), 1);
				if (shape == Forma.CREPITA) {
					Vec3 at = new Vec3(x, y, z);
					dopo(12, () -> suona(SilvestroSuoni.CREPITIO, SoundSource.AMBIENT, at.x, at.y, at.z, 0.8f * quiet, 1));
				}
			}
			case SIBILO -> suona(SilvestroSuoni.SIBILO, SoundSource.AMBIENT, x, y, z, (float) e.forza() * quiet, 0.94f + r.nextFloat() * 0.12f);
			case SFRIGOLIO -> frigge(p.famiglia() == Famiglia.FONTANA && p.alto() > 1 ? SilvestroSuoni.GETTO : SilvestroSuoni.SFRIGOLIO, x, y, z, e.dura(), (float) e.forza());
			case CORIANDOLI -> {
				int many = (int) Math.ceil(Volanti.parte() * (poche() ? 5 : 9 + 2 * e.forza()));
				for (int k = 0; k < many && far < 70; k++) {
					double up = 0.24 + 0.075 * e.forza() * (0.5 + r.nextDouble() * 0.6), a = r.nextDouble() * Math.PI * 2, out = r.nextDouble() * (0.1 + 0.03 * e.forza());
					Volanti.coriandolo(x, y, z, Math.cos(a) * out, up, Math.sin(a) * out, e.colore());
				}
				if (e.colore() == p.colori().getFirst()) {
					suona(SilvestroSuoni.CARTA, SoundSource.PLAYERS, x, y, z, 0.8f * quiet, 0.95f + r.nextFloat() * 0.1f);
				}
			}
		}
	}

	/** What goes on, a tick of it. */
	private static void va(Minecraft mc, Getto g, Vec3 eye) {
		Evento e = g.e;
		Prodotto p = g.p;
		RandomSource r = mc.level.getRandom();
		double x = g.x + e.x(), y = g.y + e.y(), z = g.z + e.z(), far = Math.sqrt(eye.distanceToSqr(x, y, z));
		switch (e.cosa()) {
			case GETTO -> {
				if (far < 80) {
					scintille(mc, p, e, x, y + (p.famiglia() == Famiglia.FONTANA ? cima(p) - 0.2 : 0), z, 1);
					Lumi.accendi(mc.level, BlockPos.containing(x, y + 1.2, z), p.luce(), ora + 5, far);
				}
			}
			case GIRO -> {
				if (far < 80) {
					double turn = g.t * (0.5 + Math.min(0.45, g.t * 0.02)), size = e.forza();
					boolean up = p.famiglia() == Famiglia.GIRANDOLA;
					double rx = Math.cos(g.yaw), rz = Math.sin(g.yaw);
					double hub = up ? g.y + 0.75 : g.y + 0.22;
					for (int k = 0; k < (poche() ? 1 : 2) * (up ? 2 : 1); k++) {
						double a = turn + k * Math.PI * 2 / (up ? 4 : 2) + r.nextDouble() * 0.25, c = Math.cos(a), s = Math.sin(a), ray = up ? 0.38 : 0.2, v = (0.16 + r.nextDouble() * 0.1) * (0.6 + size * 0.6);
						Volanti.Scintilla one = up ? Volanti.scintilla(g.x + rx * c * ray, hub + s * ray, g.z + rz * c * ray, -rx * s * v, c * v, -rz * s * v, r.nextInt(4) == 0 ? 0xFFFFFF : e.colore())
								: Volanti.scintilla(g.x + c * ray, hub, g.z + s * ray, -s * v, 0.02 + r.nextDouble() * 0.05, c * v, r.nextInt(4) == 0 ? 0xFFFFFF : e.colore());
						if (one != null) {
							one.vita(9 + r.nextInt(9), 0.5f, 0.92f).sfuma(0xE8803A).grande(0.8f).cade();
						}
					}
					Lumi.accendi(mc.level, BlockPos.containing(g.x, g.y + 1.2, g.z), p.luce(), ora + 5, far);
				}
			}
			case LUME -> {
				double q = Math.min(1, g.t / 26.0), px = g.x + e.x() * q * e.forza(), pz = g.z + e.z() * q * e.forza();
				if (far < 40 && g.t % 2 == 0) {
					Volanti.bagliore(px, g.y + 0.12, pz, e.colore(), 0.16f + 0.03f * r.nextFloat(), 4, 0.8f);
				}
				if (far < 40 && g.t % 7 == 0) {
					Volanti.Scintilla one = Volanti.scintilla(px, g.y + 0.15, pz, 0, 0.03, 0, e.colore());
					if (one != null) {
						one.vita(10, 0, 0.9f).grande(0.5f);
					}
				}
			}
			case PALLA -> {
				double q = (g.t + 1.0) / Math.max(1, e.dura()), high = e.forza() * (1 - (1 - q) * (1 - q)), sway = p.famiglia() == Famiglia.MOSCONE ? 0.5 : 0;
				double px = g.x + e.x() * q + Math.cos(g.t * 0.7) * sway, py = g.y + 0.4 + high, pz = g.z + e.z() * q + Math.sin(g.t * 0.7) * sway;
				for (int k = 0; k < (poche() ? 1 : 3); k++) {
					Volanti.Scintilla one = Volanti.scintilla(px + r.nextGaussian() * 0.05, py, pz + r.nextGaussian() * 0.05, r.nextGaussian() * 0.012, -0.03, r.nextGaussian() * 0.012, k == 0 ? 0xFFFFFF : e.colore());
					if (one != null) {
						one.vita(7 + r.nextInt(8), 0.25f, 0.92f).sfuma(e.colore()).grande(k == 0 ? 1.3f : 0.8f);
					}
				}
				Volanti.bagliore(px, py, pz, e.colore(), 0.4f, 2, 0.6f);
			}
			case FUMO -> {
				boolean own = p.famiglia() == Famiglia.FUMO;
				if (far < 80 && (own || g.t % Math.max(3, 12 / (int) Math.max(1, e.forza())) == 0)) {
					fumo(mc, x + r.nextGaussian() * 0.08, y + (own ? 0.35 : 0.2), z + r.nextGaussian() * 0.08, e.colore(), own ? 1.1f + r.nextFloat() * 0.8f : 0.6f + 0.2f * (float) e.forza(), own ? 90 : 60, own ? 0.7 : 0.4);
				}
			}
			default -> {
			}
		}
	}

	/** The sparks of what wells up, of what fries, of what rains. */
	private static void scintille(Minecraft mc, Prodotto p, Evento e, double x, double y, double z, double size) {
		RandomSource r = mc.level.getRandom();
		double share = Volanti.parte() * (poche() ? 0.4 : 1);
		switch (p.famiglia()) {
			case STELLINA -> {
				for (int k = 0; k < Math.max(1, 5 * share); k++) {
					double a = r.nextDouble() * Math.PI * 2, b = Math.acos(2 * r.nextDouble() - 1), v = (0.05 + r.nextDouble() * 0.11) * size;
					Volanti.Scintilla s = Volanti.scintilla(x, y, z, Math.cos(a) * Math.sin(b) * v, Math.cos(b) * v, Math.sin(a) * Math.sin(b) * v, r.nextInt(3) == 0 ? 0xFFFFFF : e.colore());
					if (s != null) {
						s.vita(4 + r.nextInt(6), 0.35f, 0.84f).sfuma(0xFFB347).grande((float) (0.55 * size));
					}
				}
				Volanti.bagliore(x, y, z, e.colore(), (float) (0.34 * size), 2, 0.55f);
			}
			case BENGALA -> {
				Volanti.bagliore(x, y, z, e.colore(), (float) ((0.6 + 0.14 * Math.sin(ora * 0.9)) * size), 3, 0.7f);
				Volanti.bagliore(x, y, z, 0xFFFFFF, (float) (0.2 * size), 2, 0.8f);
				for (int k = 0; k < Math.max(1, 2 * share); k++) {
					Volanti.Scintilla s = Volanti.scintilla(x, y, z, r.nextGaussian() * 0.02, 0.02 + r.nextDouble() * 0.04, r.nextGaussian() * 0.02, e.colore());
					if (s != null) {
						s.vita(6 + r.nextInt(8), -0.1f, 0.9f).grande((float) (0.6 * size));
					}
				}
			}
			case PIOGGIA -> {
				for (int k = 0; k < Math.max(1, 5 * share); k++) {
					Volanti.Scintilla s = Volanti.scintilla(x + r.nextGaussian() * 0.03, y, z + r.nextGaussian() * 0.03, r.nextGaussian() * 0.035, r.nextDouble() * 0.05, r.nextGaussian() * 0.035, r.nextInt(3) == 0 ? 0xFFFFFF : e.colore());
					if (s != null) {
						s.vita(16 + r.nextInt(12), 0.55f, 0.95f).sfuma(0xE8803A).grande((float) (0.6 * size)).cade();
					}
				}
				Volanti.bagliore(x, y, z, e.colore(), (float) (0.4 * size), 2, 0.5f);
			}
			default -> { // up it goes, as high as it says
				double v = Math.sqrt(2 * 0.036 * Math.max(0.6, e.forza())) * 1.08;
				for (int k = 0; k < Math.max(1, (3 + e.forza() * 1.6) * share); k++) {
					double lift = v * (0.72 + r.nextDouble() * 0.32), out = 0.035 + 0.012 * e.forza();
					Volanti.Scintilla s = Volanti.scintilla(x + r.nextGaussian() * 0.02, y, z + r.nextGaussian() * 0.02, r.nextGaussian() * out, lift, r.nextGaussian() * out, r.nextInt(4) == 0 ? 0xFFFFFF : e.colore());
					if (s != null) {
						s.vita(16 + (int) (6 * e.forza()) + r.nextInt(10), 0.9f, 0.985f).sfuma(0xE8803A).grande(0.75f).cade();
					}
				}
				Volanti.bagliore(x, y + 0.15, z, e.colore(), 0.6f, 2, 0.5f);
			}
		}
	}

	/** A puff, that goes with the wind of the day: the maestrale takes it away, with the scirocco it stays. */
	static void fumo(Minecraft mc, double x, double y, double z, int rgb, float size, int ticks, double up) {
		CityWeather.Wind wind = CityWeather.of(CityCalendar.day(mc.level.getOverworldClockTime()));
		double[] w = Aeroplanino.verso(wind);
		double take = wind == CityWeather.Wind.MAESTRALE ? 0.07 : wind == CityWeather.Wind.SCIROCCO ? 0.012 : 0.02;
		RandomSource r = mc.level.getRandom();
		int life = (int) (ticks * (wind == CityWeather.Wind.MAESTRALE ? 0.6 : wind == CityWeather.Wind.SCIROCCO ? 2.2 : 1.3) * (0.8 + 0.4 * r.nextDouble()));
		Volanti.fumo(x, y, z, w[0] * take + r.nextGaussian() * 0.008, up * 0.05 * (0.7 + 0.6 * r.nextDouble()), w[1] * take + r.nextGaussian() * 0.008, rgb, size, life);
	}

	// ------------------------------------------------------------------ what one hears

	/** Whether whoever plays is under a roof. */
	static boolean coperto(Minecraft mc) {
		return mc.player != null && !mc.level.canSeeSky(BlockPos.containing(mc.gameRenderer.mainCamera().position()));
	}

	/** In how many of eight ways there is a wall near: more than five is a lane, and there a bang comes back. */
	private static int muri(Minecraft mc) {
		LocalPlayer p = mc.player;
		int walls = 0;
		BlockPos at = p.blockPosition().above();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			for (int k = 1; k <= 7; k++) {
				if (!mc.level.getBlockState(at.relative(d, k)).getCollisionShape(mc.level, at.relative(d, k)).isEmpty()) {
					walls += k <= 4 ? 2 : 1;
					break;
				}
			}
		}
		return walls;
	}

	/** A bang somewhere, as it gets here. */
	static void botto(double x, double y, double z, int loud) {
		Minecraft mc = Minecraft.getInstance();
		float own = gusti.forte(true, EffettiClient.pochi());
		Vec3 ear = mc.gameRenderer.mainCamera().position();
		double dx = x - ear.x, dy = y - ear.y, dz = z - ear.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
		Udito.Sentito s = own <= 0 ? null : Udito.di(loud, far, coperto(mc));
		if (s == null) {
			return;
		}
		double reach = s.sordo() && far > Udito.DA ? Udito.DA / far : 1;
		float pitch = 0.94f + mc.level.getRandom().nextFloat() * 0.12f;
		boolean lane = !s.sordo() && loud > 1 && muri(mc) > 5;
		dopo(s.dopo(), () -> {
			suona(s.sordo() ? SilvestroSuoni.LONTANO : SilvestroSuoni.BOTTO[Math.clamp(loud, 1, 5)], SoundSource.AMBIENT, ear.x + dx * reach, ear.y + dy * reach, ear.z + dz * reach, s.forte() * own, s.sordo() ? pitch * (1.24f - 0.08f * loud) : pitch);
			if (lane) {
				dopo(4, () -> suona(SilvestroSuoni.LONTANO, SoundSource.AMBIENT, ear.x - dx * 0.4, ear.y + 6, ear.z - dz * 0.4, 0.45f * s.forte() * own, 1.3f));
			}
		});
	}

	static void suona(SoundEvent what, SoundSource source, double x, double y, double z, float volume, float pitch) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && volume > 0.01f) {
			mc.level.playLocalSound(x, y, z, what, source, volume, pitch, false);
		}
	}

	private static void frigge(SoundEvent what, double x, double y, double z, int ticks, float volume) {
		Minecraft mc = Minecraft.getInstance();
		float loud = volume * gusti.forte(false, EffettiClient.pochi());
		if (loud > 0.01f && mc.player != null && mc.player.distanceToSqr(x, y, z) < 40 * 40) {
			mc.getSoundManager().play(new Frigge(what, x, y, z, ticks, loud));
		}
	}
}
