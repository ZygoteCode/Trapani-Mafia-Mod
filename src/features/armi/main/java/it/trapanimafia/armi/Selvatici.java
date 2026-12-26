package it.trapanimafia.armi;

import it.trapanimafia.armi.Fauna.Specie;
import it.trapanimafia.armi.Fauna.Vita;
import it.trapanimafia.armi.SelvaticoEntity.Atto;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * Who lives in the country round the players (phase 29 [AR-23]): a flock on an olive tree, rabbits by the lentisk at dawn, a quail one nearly treads on, the kestrel that hangs in the wind, at night the owl along the walls. The country is cut in squares;
 * who is in one follows from the day, the part of the day, the month and what grows there. They look, they listen, they leave: sooner for who walks upright, later for who crouches. Only those near a player exist. They are there with the module off
 * too: they have nothing to do with it. Server thread.
 */
final class Selvatici {
	/** How large a square is; how near a player its animals appear, how far from everybody they go, how near nobody sees them appear; how many at the most. */
	private static final int CELLA = 72, VICINO = 104, LONTANO = 156, NASCE = 30, MASSIMO = 34;

	/** Who is in a square: a species, how many, about where. */
	record Posto(Specie specie, int quanti, int x, int z, long seme) {
	}

	private enum Modo {
		QUIETO, PASSO, VOLO, SCENDE, CORSA, CIELO, CADE, GIACE
	}

	/** How one flies: how fast, how high over the ground, for how long. */
	private record Volo(double passo, double quota, int dura) {
	}

	private static Volo volo(String id) {
		return switch (id) {
			case "colombaccio" -> new Volo(0.86, 17, 220);
			case "quaglia" -> new Volo(0.72, 2.4, 60);
			case "beccaccia" -> new Volo(0.6, 5.5, 90);
			case "coturnice" -> new Volo(0.78, 3.6, 90);
			case "tordo" -> new Volo(0.62, 11, 150);
			case "gazza" -> new Volo(0.48, 9, 130);
			case "merlo" -> new Volo(0.5, 3.4, 60);
			case "upupa" -> new Volo(0.42, 4.5, 80);
			case "cardellino" -> new Volo(0.5, 8, 120);
			case "pettirosso" -> new Volo(0.4, 1.8, 28);
			default -> new Volo(0.4, 12, 160);
		};
	}

	private static double corsa(String id) {
		return switch (id) {
			case "lepre_italica" -> 0.58;
			case "volpe" -> 0.44;
			case "coniglio" -> 0.42;
			case "cinghiale" -> 0.4;
			default -> 0.12;
		};
	}

	private static final class Vivo {
		final SelvaticoEntity e;
		final Gruppo di;
		final int n;
		double x, y, z, vx, vz, vy, tx, tz;
		float yaw;
		Modo modo = Modo.QUIETO;
		Atto atto = Atto.FERMO;
		int fino, da, attesa = -1;
		boolean posato;
		/** Where it is driven to, when it is: it does not stop before. */
		double[] meta;

		Vivo(SelvaticoEntity e, Gruppo g, int n) {
			this.e = e;
			this.di = g;
			this.n = n;
		}
	}

	private static final class Gruppo {
		final Specie s;
		final List<Vivo> chi = new ArrayList<>();
		double cx, cz;
		/** How many times it has been put to flight: every time it lets one less near. */
		int volte, verso;

		Gruppo(Specie s, double x, double z) {
			this.s = s;
			cx = x;
			cz = z;
		}
	}

	private static final List<Gruppo> VIVI = new ArrayList<>();
	private static final Set<Long> FATTE = new HashSet<>();
	private static long parte = Long.MIN_VALUE;

	private Selvatici() {
	}

	static void clear() {
		VIVI.clear();
		FATTE.clear();
		parte = Long.MIN_VALUE;
	}

	// ------------------------------------------------------------------ who is where

	/** The part of a day: 0 the night, 1 the morning, 2 the middle, 3 the evening. */
	static int fascia(double hour) {
		return hour < 5 || hour >= 19.2 ? 0 : hour < 10 ? 1 : hour < 16 ? 2 : 3;
	}

	/** Its middle, by which one knows who is about. */
	private static final double[] ORE = {23, 6.8, 13, 17.4};

	interface Terreno {
		String habitat(int x, int z);
	}

	/** Who is in a square in a part of a day; null for nobody. Pure. */
	static Posto posto(int cx, int cz, long day, int part, int month, Terreno land) {
		long seed = CityHash.mix(CityHash.at(cx, cz, 0x5E1A) * 31L + day * 4 + part);
		SplittableRandom rng = new SplittableRandom(seed);
		if (rng.nextDouble() > (part == 2 ? 0.4 : part == 0 ? 0.42 : 0.66)) {
			return null;
		}
		String here = null;
		int x = 0, z = 0;
		for (int k = 0; k < 7 && here == null; k++) {
			x = cx * CELLA + 6 + rng.nextInt(CELLA - 12);
			z = cz * CELLA + 6 + rng.nextInt(CELLA - 12);
			here = land.habitat(x, z);
		}
		if (here == null) {
			return null;
		}
		List<Specie> who = new ArrayList<>();
		List<Double> weight = new ArrayList<>();
		double all = 0;
		for (Specie s : Fauna.tutte()) {
			if (s.vita() == Vita.ALTROVE || !s.ora(month) || !s.habitat().contains(here) && !(s.habitat().contains("ruderi") && rng.nextInt(4) == 0)) {
				continue;
			}
			double w = s.momento(ORE[part]) * (s.vita() == Vita.CIELO ? 0.45 : s.id().equals("volpe") || s.id().equals("istrice") ? 0.4 : s.id().equals("cinghiale") ? 0.55 : s.id().equals("coturnice") || s.id().equals("lepre_italica") ? 0.6 : 1);
			if (w > 0.08) {
				who.add(s);
				weight.add(w);
				all += w;
			}
		}
		double at = rng.nextDouble() * all;
		for (int k = 0; k < who.size(); k++) {
			at -= weight.get(k);
			if (at <= 0) {
				Specie s = who.get(k);
				return new Posto(s, s.pochi() + rng.nextInt(s.tanti() - s.pochi() + 1), x, z, rng.nextLong());
			}
		}
		return null;
	}

	private static double vicino(List<ServerPlayer> people, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : people) {
			best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		}
		return best;
	}

	/** The top of the ground of a column, or NaN where it has not been read yet; {@code leaves} with the crowns of the trees. */
	static double suolo(ServerLevel city, double x, double z, boolean leaves) {
		int bx = Mth.floor(x), bz = Mth.floor(z);
		LevelChunk chunk = city.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
		return chunk == null ? Double.NaN : chunk.getHeight(leaves ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx & 15, bz & 15) + 1;
	}

	/** Exactly where something stands on a column: half steps and all. */
	static double piede(ServerLevel city, double x, double y, double z) {
		BlockPos at = BlockPos.containing(x, y - 0.5, z);
		BlockState s = city.getBlockState(at);
		var shape = s.getCollisionShape(city, at);
		return shape.isEmpty() ? y : at.getY() + Math.min(1, shape.max(net.minecraft.core.Direction.Axis.Y));
	}

	static boolean asciutto(ServerLevel city, double x, double y, double z) {
		return city.getFluidState(BlockPos.containing(x, y - 0.6, z)).isEmpty() && city.getFluidState(BlockPos.containing(x, y + 0.1, z)).isEmpty();
	}

	static void tick(ServerLevel city, long now) {
		List<ServerPlayer> people = city.players();
		if (now % 10 == 4) {
			long clock = city.getServer().overworld().getOverworldClockTime();
			cerca(city, people, CityCalendar.day(clock), CityCalendar.hour(clock));
		}
		for (int k = VIVI.size() - 1; k >= 0; k--) {
			Gruppo g = VIVI.get(k);
			g.chi.removeIf(v -> v.e.isRemoved());
			if (g.chi.isEmpty()) {
				VIVI.remove(k);
				continue;
			}
			if ((now + k) % 4 == 0) {
				guarda(city, g, people);
			}
			for (Vivo v : List.copyOf(g.chi)) {
				vive(city, v, now, people);
			}
			if (g.verso-- <= 0) {
				g.verso = 240 + city.getRandom().nextInt(520);
				Vivo v = g.chi.getFirst();
				SoundEvent voice = ArmiSuoni.VERSI.get(g.s.id());
				if (voice != null && v.modo != Modo.CADE && v.modo != Modo.GIACE) {
					city.playSound(null, v.x, v.y + 0.3, v.z, voice, SoundSource.NEUTRAL, 0.9f, 0.95f + 0.1f * city.getRandom().nextFloat());
				}
			}
		}
	}

	private static void cerca(ServerLevel city, List<ServerPlayer> people, long day, double hour) {
		for (Gruppo g : VIVI) {
			for (Vivo v : g.chi) {
				if (vicino(people, v.x, v.z) > LONTANO || !TrapaniConfig.get().fauna.enabled) {
					v.e.discard();
				}
			}
		}
		if (!TrapaniConfig.get().fauna.enabled) {
			return;
		}
		int part = fascia(hour);
		long id = day * 4 + part;
		if (id != parte) {
			parte = id;
			FATTE.clear();
		}
		int alive = VIVI.stream().mapToInt(g -> g.chi.size()).sum(), month = Tempo.mese(day), asked = 0;
		for (ServerPlayer p : people) {
			int px = Math.floorDiv(p.getBlockX(), CELLA), pz = Math.floorDiv(p.getBlockZ(), CELLA);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					long key = (long) (px + dx) << 32 | pz + dz & 0xFFFFFFFFL;
					if (alive >= MASSIMO || asked >= 3 || FATTE.contains(key)) {
						continue;
					}
					double mx = ((px + dx) + 0.5) * CELLA, mz = ((pz + dz) + 0.5) * CELLA;
					if (Math.hypot(mx - p.getX(), mz - p.getZ()) > VICINO) {
						continue;
					}
					asked++;
					Posto o = posto(px + dx, pz + dz, day, part, month, Habitat::di);
					if (o == null) {
						FATTE.add(key);
						continue;
					}
					double d = vicino(people, o.x, o.z);
					if (d < NASCE || d > VICINO || Double.isNaN(suolo(city, o.x, o.z, false))) {
						continue; // nobody sees them appear: later, when one has moved on
					}
					FATTE.add(key);
					alive += nasce(city, o);
				}
			}
		}
	}

	/** Puts a group where it lives. @return how many there are */
	static int nasce(ServerLevel city, Posto o) {
		Gruppo g = new Gruppo(o.specie, o.x + 0.5, o.z + 0.5);
		SplittableRandom rng = new SplittableRandom(o.seme);
		for (int n = 0; n < o.quanti; n++) {
			double x = o.x + 0.5 + (n == 0 ? 0 : (rng.nextDouble() - 0.5) * 9), z = o.z + 0.5 + (n == 0 ? 0 : (rng.nextDouble() - 0.5) * 9);
			SelvaticoEntity e = new SelvaticoEntity(ArmiFeature.SELVATICO, city);
			Vivo v = new Vivo(e, g, n);
			if (o.specie.vita() == Vita.ALBERO) { // on the top of the nearest crown, when there is one
				double[] tree = chioma(city, x, z);
				if (tree != null) {
					x = tree[0];
					z = tree[1];
					v.posato = true;
				}
			}
			double y = suolo(city, x, z, v.posato);
			if (Double.isNaN(y) || !asciutto(city, x, y, z)) {
				continue;
			}
			v.x = x;
			v.z = z;
			v.y = piede(city, x, y, z);
			v.yaw = (float) (rng.nextDouble() * 360);
			v.fino = 10 + rng.nextInt(60);
			if (o.specie.vita() == Vita.CIELO) {
				v.modo = Modo.CIELO;
				v.y += o.specie.id().equals("barbagianni") ? 4 : o.specie.id().equals("gheppio") ? 12 : 26;
			}
			e.specie(o.specie);
			e.snapTo(v.x, v.y, v.z, v.yaw, 0);
			if (city.addFreshEntity(e)) {
				g.chi.add(v);
				e.tiene(v.x, v.y, v.z, v.yaw, 360);
			}
		}
		if (!g.chi.isEmpty()) {
			g.verso = 40 + rng.nextInt(300);
			VIVI.add(g);
		}
		return g.chi.size();
	}

	/** The middle of the nearest column with leaves on its top, within a few steps. */
	private static double[] chioma(ServerLevel city, double x, double z) {
		for (int k = 0; k < 40; k++) {
			double a = k * 2.4, r = 0.7 * Math.sqrt(k) * 1.6;
			double tx = Math.floor(x + r * Math.cos(a)) + 0.5, tz = Math.floor(z + r * Math.sin(a)) + 0.5, y = suolo(city, tx, tz, true);
			if (!Double.isNaN(y) && city.getBlockState(BlockPos.containing(tx, y - 0.5, tz)).is(BlockTags.LEAVES)) {
				return new double[] {tx, tz};
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what they do

	/** How near somebody seems to an animal: nearer when they stand up and walk, farther when they crouch or stay still. Pure. */
	static double pare(double far, boolean crouching, boolean still, boolean riding) {
		return far * (crouching ? 2.1 : 1) * (still ? 1.3 : 1) * (riding ? 0.8 : 1);
	}

	private static void guarda(ServerLevel city, Gruppo g, List<ServerPlayer> people) {
		double limit = g.s.fuga() * (1 + 0.3 * Math.min(3, g.volte)), near = Double.MAX_VALUE;
		ServerPlayer who = null;
		for (ServerPlayer p : people) {
			if (p.isSpectator()) {
				continue;
			}
			boolean still = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) < 0.02;
			for (Vivo v : g.chi) {
				double d = pare(Math.sqrt(p.distanceToSqr(v.x, v.y, v.z)), p.isShiftKeyDown(), still, p.isPassenger());
				if (d < near) {
					near = d;
					who = p;
				}
			}
		}
		if (who == null) {
			return;
		}
		if (near < limit) {
			spaventa(city, g, who.getX(), who.getZ());
		} else if (near < limit * 1.6) {
			for (Vivo v : g.chi) {
				if ((v.modo == Modo.QUIETO || v.modo == Modo.PASSO) && v.atto != Atto.ALLERTA) {
					v.modo = Modo.QUIETO;
					v.atto = Atto.ALLERTA;
					v.fino = 30 + v.n * 3;
					v.yaw = verso(who.getX() - v.x, who.getZ() - v.z);
				}
			}
		}
	}

	/** Everybody within earshot leaves: a shot, a horn. */
	static void rumore(ServerLevel city, double x, double z, double reach) {
		for (Gruppo g : VIVI) {
			if (Math.hypot(g.cx - x, g.cz - z) < reach) {
				spaventa(city, g, x, z);
			}
		}
	}

	private static void spaventa(ServerLevel city, Gruppo g, double x, double z) {
		boolean fresh = false;
		if (g.s.vita() == Vita.CIELO) { // it only goes round a little farther off
			double d = Math.max(1, Math.hypot(g.cx - x, g.cz - z));
			g.cx += (g.cx - x) / d * 1.4;
			g.cz += (g.cz - z) / d * 1.4;
			return;
		}
		for (Vivo v : g.chi) {
			if (v.modo != Modo.QUIETO && v.modo != Modo.PASSO || v.attesa >= 0) {
				continue;
			}
			if (g.s.id().equals("riccio") || g.s.id().equals("istrice") && (v.atto != Atto.CHIUSO || v.fino > 8)) { // one makes a ball of itself, the other rattles first
				if (v.atto != Atto.CHIUSO) {
					v.fino = 46;
				}
				v.atto = Atto.CHIUSO;
				v.fino = g.s.id().equals("riccio") ? 120 : v.fino;
				v.modo = Modo.QUIETO;
				continue;
			}
			v.attesa = v.n * 2 + city.getRandom().nextInt(6);
			v.tx = x;
			v.tz = z;
			fresh = true;
		}
		if (fresh) {
			g.volte++;
		}
	}

	/** The yaw of a way. */
	private static float verso(double dx, double dz) {
		return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
	}

	private static void vive(ServerLevel city, Vivo v, long now, List<ServerPlayer> people) {
		var rng = city.getRandom();
		Specie s = v.di.s;
		v.da++;
		if (v.attesa >= 0 && v.attesa-- == 0) {
			scappa(city, v);
		}
		switch (v.modo) {
			case QUIETO -> {
				if (--v.fino <= 0) {
					int what = rng.nextInt(10);
					if (what < 3 && !v.posato) {
						double a = rng.nextDouble() * Math.PI * 2, r = 0.6 + rng.nextDouble() * (s.uccello() ? 2 : 4);
						if (Math.hypot(v.x + r * Math.cos(a) - v.di.cx, v.z + r * Math.sin(a) - v.di.cz) > 9) { // not too far from the others
							a = Math.atan2(v.di.cz - v.z, v.di.cx - v.x);
						}
						v.tx = v.x + r * Math.cos(a);
						v.tz = v.z + r * Math.sin(a);
						v.modo = Modo.PASSO;
						v.atto = Atto.FERMO;
						v.fino = 80;
					} else if (what < 7 && !v.posato) {
						v.atto = Atto.MANGIA;
						v.fino = 40 + rng.nextInt(80);
					} else {
						v.atto = what == 9 ? Atto.ALLERTA : Atto.FERMO;
						v.fino = 24 + rng.nextInt(70);
						v.yaw += (rng.nextFloat() - 0.5f) * 120;
					}
				}
			}
			case PASSO -> {
				double dx = v.tx - v.x, dz = v.tz - v.z, d = Math.hypot(dx, dz), step = s.id().equals("riccio") ? 0.03 : s.uccello() ? 0.055 : 0.07;
				v.yaw = verso(dx, dz);
				if (d < 0.15 || --v.fino <= 0 || !cammina(city, v, v.x + dx / d * step, v.z + dz / d * step, 0.7)) {
					v.modo = Modo.QUIETO;
					v.fino = 4;
				}
			}
			case CORSA -> corre(city, v, rng, people);
			case VOLO, SCENDE -> vola(city, v, rng, people);
			case CIELO -> cielo(city, v, now);
			case CADE -> cade(city, v);
			case GIACE -> {
				if (v.da > 2_400) {
					v.e.discard();
				}
			}
		}
		if (!v.e.isRemoved()) {
			v.e.atto(v.atto);
			v.e.tiene(v.x, v.y, v.z, v.yaw, v.modo == Modo.CORSA || v.modo == Modo.VOLO ? 16 : v.modo == Modo.CIELO ? 5 : 11);
		}
	}

	/** One step on the ground, up or down no more than so much. */
	private static boolean cammina(ServerLevel city, Vivo v, double x, double z, double climb) {
		double y = suolo(city, x, z, false);
		if (Double.isNaN(y)) {
			return false;
		}
		y = piede(city, x, y, z);
		if (Math.abs(y - v.y) > climb + 0.55 || !asciutto(city, x, y, z)) {
			return false;
		}
		v.x = x;
		v.z = z;
		v.y += Math.clamp(y - v.y, -0.34, 0.34);
		return true;
	}

	private static void scappa(ServerLevel city, Vivo v) {
		double a = Math.atan2(v.z - v.tz, v.x - v.tx) + (city.getRandom().nextDouble() - 0.5) * 0.9;
		v.da = 0;
		boolean bird = v.di.s.uccello();
		if (bird) {
			Volo f = volo(v.di.s.id());
			v.modo = Modo.VOLO;
			v.atto = Atto.VOLA;
			v.vx = Math.cos(a) * f.passo;
			v.vz = Math.sin(a) * f.passo;
			v.vy = 0.2;
			v.posato = false;
			if (v.n < 3) {
				boolean small = v.di.s.id().equals("pettirosso") || v.di.s.id().equals("cardellino");
				city.playSound(null, v.x, v.y, v.z, ArmiSuoni.FRULLO, SoundSource.NEUTRAL, small ? 0.25f : 0.9f, small ? 1.6f : 0.9f + 0.2f * city.getRandom().nextFloat());
			}
		} else {
			v.modo = Modo.CORSA;
			v.atto = Atto.CORRE;
			v.vx = Math.cos(a);
			v.vz = Math.sin(a);
			if (v.n < 2) {
				city.playSound(null, v.x, v.y, v.z, ArmiSuoni.FRUSCIO, SoundSource.NEUTRAL, 0.8f, 0.9f + 0.2f * city.getRandom().nextFloat());
			}
		}
	}

	private static void corre(ServerLevel city, Vivo v, net.minecraft.util.RandomSource rng, List<ServerPlayer> people) {
		double pace = corsa(v.di.s.id()), base = v.meta == null ? Math.atan2(v.vz, v.vx) : Math.atan2(v.meta[1] - v.z, v.meta[0] - v.x);
		boolean zigzag = v.di.s.id().equals("coniglio") || v.di.s.id().equals("lepre_italica");
		if (zigzag && v.da % 14 == 9) {
			base += (rng.nextBoolean() ? 1 : -1) * (0.5 + rng.nextDouble() * 0.7);
		}
		boolean went = false;
		for (double turn : new double[] {0, 0.45, -0.45, 0.95, -0.95, 1.5, -1.5}) { // round whatever is in the way
			double a = base + turn;
			if (cammina(city, v, v.x + Math.cos(a) * pace, v.z + Math.sin(a) * pace, 0.9)) {
				v.vx = Math.cos(a);
				v.vz = Math.sin(a);
				v.yaw = verso(v.vx, v.vz);
				went = true;
				break;
			}
		}
		double near = vicino(people, v.x, v.z);
		if (v.meta != null) {
			if (Math.hypot(v.meta[0] - v.x, v.meta[1] - v.z) < 5 || !went && near > 30 || v.da > 900) {
				v.e.discard(); // through, and far away
			}
			return;
		}
		if (!went || v.da > 90 + v.n * 7) {
			if (near > 22 && (v.di.s.id().equals("coniglio") || near > 60)) { // down a hole, or beyond the hedge
				city.sendParticles(ParticleTypes.POOF, v.x, v.y + 0.1, v.z, 3, 0.15, 0.05, 0.15, 0.01);
				v.e.discard();
				return;
			}
			v.modo = Modo.QUIETO;
			v.atto = Atto.ALLERTA;
			v.fino = 40;
			v.di.cx = v.x;
			v.di.cz = v.z;
		}
	}

	private static void vola(ServerLevel city, Vivo v, net.minecraft.util.RandomSource rng, List<ServerPlayer> people) {
		Volo f = volo(v.di.s.id());
		double ahead = suolo(city, v.x + v.vx * 9, v.z + v.vz * 9, true), here = suolo(city, v.x, v.z, true);
		if (Double.isNaN(ahead) || Double.isNaN(here)) {
			v.e.discard(); // beyond what anybody can see
			return;
		}
		if (v.modo == Modo.VOLO) {
			if (v.di.s.id().equals("beccaccia") && v.da % 9 == 4) { // between the trunks
				gira(v, (rng.nextBoolean() ? 1 : -1) * 0.55);
			} else if (v.da % 24 == 12) {
				gira(v, (rng.nextDouble() - 0.5) * 0.3);
			}
			double goal = Math.max(ahead, here) + f.quota + 0.6 * v.n % 3;
			v.vy += (Math.clamp((goal - v.y) * 0.08, -0.22, 0.42) - v.vy) * 0.2;
			v.atto = v.da > 34 && Math.abs(goal - v.y) < 2 && (v.da + v.n * 5) % 46 > 34 ? Atto.PLANA : Atto.VOLA;
			if (v.da > f.dura + v.n * 4) {
				if (vicino(people, v.x, v.z) > 96) {
					v.e.discard();
					return;
				}
				if (scendibile(city, v)) {
					v.modo = Modo.SCENDE;
					v.da = 0;
				}
			}
		} else {
			boolean tree = v.di.s.vita() == Vita.ALBERO;
			double ground = suolo(city, v.x, v.z, tree), left = v.y - ground;
			double slow = Math.clamp(left / 9, 0.18, 1);
			v.vx *= 0.985;
			v.vz *= 0.985;
			v.vy = -Math.max(0.05, 0.3 * slow);
			v.atto = left > 4 ? Atto.PLANA : Atto.VOLA;
			if (left < 0.35 || v.da > 260) {
				if (!asciutto(city, v.x, ground, v.z)) {
					v.modo = Modo.VOLO;
					v.da = 0;
					return;
				}
				v.y = piede(city, v.x, ground, v.z);
				v.posato = tree && city.getBlockState(BlockPos.containing(v.x, v.y - 0.5, v.z)).is(BlockTags.LEAVES);
				v.modo = Modo.QUIETO;
				v.atto = Atto.ALLERTA;
				v.fino = 50;
				if (v.n == 0) {
					v.di.cx = v.x;
					v.di.cz = v.z;
				}
				return;
			}
		}
		v.x += v.vx;
		v.y += v.vy;
		v.z += v.vz;
		v.yaw = verso(v.vx, v.vz);
	}

	private static boolean scendibile(ServerLevel city, Vivo v) {
		return Habitat.di(Mth.floor(v.x + v.vx * 14), Mth.floor(v.z + v.vz * 14)) != null;
	}

	private static void gira(Vivo v, double a) {
		double c = Math.cos(a), s = Math.sin(a), x = v.vx * c - v.vz * s;
		v.vz = v.vx * s + v.vz * c;
		v.vx = x;
	}

	/** Those that are hardly ever on the ground: the buzzard goes round, the kestrel hangs in one place and then in another, the owl follows the walls at the height of a man. */
	private static void cielo(ServerLevel city, Vivo v, long now) {
		String id = v.di.s.id();
		double ground = suolo(city, v.x, v.z, true);
		if (Double.isNaN(ground)) {
			v.e.discard();
			return;
		}
		boolean owl = id.equals("barbagianni"), kestrel = id.equals("gheppio");
		if (kestrel) {
			int turn = (v.da + v.n * 90) % 340;
			if (turn == 1 || v.vx == 0) {
				double a = city.getRandom().nextDouble() * Math.PI * 2, r = 12 + city.getRandom().nextDouble() * 22;
				v.vx = v.di.cx + r * Math.cos(a);
				v.vz = v.di.cz + r * Math.sin(a);
			}
			double dx = v.vx - v.x, dz = v.vz - v.z, d = Math.hypot(dx, dz);
			if (d > 0.5) {
				double step = Math.min(0.34, d * 0.06 + 0.03);
				v.x += dx / d * step;
				v.z += dz / d * step;
				v.yaw = verso(dx, dz);
				v.atto = turn % 40 < 22 ? Atto.VOLA : Atto.PLANA;
			} else {
				v.atto = Atto.SOSPESO;
			}
			v.y += Math.clamp(ground + 11 + Math.sin(now / 37.0) * 0.6 - v.y, -0.12, 0.12);
			return;
		}
		double r = owl ? 20 : 30 + 6 * Math.sin(v.da / 400.0), speed = owl ? 0.2 : 0.3, a = v.da * speed / r + v.n * 2.4;
		double x = v.di.cx + r * Math.cos(a) + (owl ? 10 * Math.cos(a * 2.3) : 0), z = v.di.cz + r * Math.sin(a) * (owl ? 0.6 : 1);
		double dx = x - v.x, dz = z - v.z, d = Math.max(1e-6, Math.hypot(dx, dz)), step = Math.min(d, speed * 1.6);
		v.x += dx / d * step;
		v.z += dz / d * step;
		v.yaw = verso(dx, dz);
		v.y += Math.clamp(ground + (owl ? 3.4 : 26 + 5 * Math.sin(v.da / 300.0)) - v.y, -0.14, 0.14);
		v.atto = owl ? v.da % 60 < 38 ? Atto.VOLA : Atto.PLANA : v.da % 170 < 24 ? Atto.VOLA : Atto.PLANA;
	}

	// ------------------------------------------------------------------ one that has been hit

	/** Which of them an entity is, as far as they are still about; null otherwise. */
	private static Vivo di(SelvaticoEntity e) {
		for (Gruppo g : VIVI) {
			for (Vivo v : g.chi) {
				if (v.e == e) {
					return v;
				}
			}
		}
		return null;
	}

	/** It comes down, soberly: the wings shut, a fall, and it lies in the grass. The others leave. */
	static boolean colpito(ServerLevel city, SelvaticoEntity e) {
		Vivo v = di(e);
		if (v == null || v.modo == Modo.CADE || v.modo == Modo.GIACE) {
			return false;
		}
		v.modo = Modo.CADE;
		v.atto = Atto.CADE;
		v.attesa = -1;
		v.da = 0;
		v.vy = Math.min(0.05, v.vy);
		if (!v.di.s.uccello()) {
			v.vx = v.vz = 0;
		} else {
			v.vx *= 0.5;
			v.vz *= 0.5;
		}
		return true;
	}

	private static void cade(ServerLevel city, Vivo v) {
		double ground = suolo(city, v.x, v.z, false);
		if (Double.isNaN(ground)) {
			v.e.discard();
			return;
		}
		v.vy = Math.max(-0.62, v.vy - 0.045);
		v.vx *= 0.96;
		v.vz *= 0.96;
		v.x += v.vx;
		v.z += v.vz;
		v.y += v.vy;
		if (v.y <= ground + 0.02) {
			v.y = piede(city, v.x, ground, v.z);
			v.modo = Modo.GIACE;
			v.atto = Atto.GIACE;
			v.da = 0;
			city.playSound(null, v.x, v.y, v.z, ArmiSuoni.FRUSCIO, SoundSource.NEUTRAL, 0.4f, 0.8f);
		}
	}

	/** The nearest one may hunt that is on the ground or on a branch within reach of a nose; null for none. */
	static SelvaticoEntity fiuta(double x, double z, double reach) {
		SelvaticoEntity best = null;
		double near = reach;
		for (Gruppo g : VIVI) {
			if (!g.s.stato().siCaccia() || g.s.stato() == Fauna.Stato.SQUADRA) {
				continue;
			}
			for (Vivo v : g.chi) {
				double d = Math.hypot(v.x - x, v.z - z);
				if (d < near && (v.modo == Modo.QUIETO || v.modo == Modo.PASSO) && v.attesa < 0) {
					best = v.e;
					near = d;
				}
			}
		}
		return best;
	}

	/** The nearest that somebody has taken and lies farther than a few steps from them. */
	static SelvaticoEntity aTerra(java.util.UUID of, double px, double pz, double x, double z, double reach) {
		SelvaticoEntity best = null;
		double near = reach;
		for (Gruppo g : VIVI) {
			for (Vivo v : g.chi) {
				double d = Math.hypot(v.x - x, v.z - z);
				if (v.modo == Modo.GIACE && of.equals(v.e.chi()) && d < near && Math.hypot(v.x - px, v.z - pz) > 5 && g.s.stato() != Fauna.Stato.SQUADRA) {
					best = v.e;
					near = d;
				}
			}
		}
		return best;
	}

	/** One that lies is carried somewhere: it does not grow old meanwhile. */
	static void sposta(SelvaticoEntity e, double x, double y, double z, float yaw) {
		Vivo v = di(e);
		if (v != null && v.modo == Modo.GIACE) {
			v.x = x;
			v.y = y;
			v.z = z;
			v.yaw = yaw;
			v.da = 0;
		}
	}

	/** Some of a species are driven from one place to another: they run there whoever is in the way, and go. @return how many there are */
	static int spinge(ServerLevel city, String species, int many, double x, double z, double tx, double tz) {
		int before = VIVI.size(), some = nasce(city, new Posto(Fauna.di(species), many, (int) Math.floor(x), (int) Math.floor(z), city.getRandom().nextLong()));
		if (VIVI.size() > before) {
			for (Vivo v : VIVI.getLast().chi) {
				v.meta = new double[] {tx + (v.n - many / 2.0) * 2.4, tz + (v.n % 2) * 2};
				v.modo = Modo.CORSA;
				v.atto = Atto.CORRE;
				v.vx = tx - x;
				v.vz = tz - z;
				v.da = 0;
			}
			city.playSound(null, x, VIVI.getLast().chi.getFirst().y, z, ArmiSuoni.FRUSCIO, SoundSource.NEUTRAL, 1.4f, 0.7f);
		}
		return some;
	}

	/** Those of a species that lie within a circle are taken away: the drive is over. @return how many there were */
	static int raccoglie(String species, double x, double z, double reach) {
		int n = 0;
		for (Gruppo g : VIVI) {
			for (Vivo v : g.chi) {
				if (g.s.id().equals(species) && (v.modo == Modo.GIACE || v.modo == Modo.CADE) && Math.hypot(v.x - x, v.z - z) < reach) {
					v.e.discard();
					n++;
				}
			}
		}
		return n;
	}

	/** Whether one lies on the ground, for who picks it up. */
	static boolean giace(SelvaticoEntity e) {
		Vivo v = di(e);
		return v != null && v.modo == Modo.GIACE;
	}

	/** How many are about, for the tests and for the performance page. */
	static int quanti() {
		return VIVI.stream().mapToInt(g -> g.chi.size()).sum();
	}
}
