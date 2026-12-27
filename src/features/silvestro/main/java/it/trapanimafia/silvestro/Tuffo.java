package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The first swim of the year (phase 31): on the first of January, at Tre Fontane, they run into the sea all together. It is really done there: the tenth time was in 2026, with some hundred and fifty people. Who organises it is not said, and
 * the hour is ours. Whoever plays may run in with them. Server thread, but for where the water begins.
 */
final class Tuffo {
	private static final String T = "trapani_mafia.silvestro.tuffo.";
	/** The village; from when they gather, when they run, when they are out again. */
	static final int X = 17_893, Z = 49_709, QUANTI = 12;
	static final double RITROVO = 11, VIA = 11.7, FINE = 12.4;
	private static final Oggi FATTO = new Oggi("tuffo");
	/** Where the sand ends, and which way the sea is; known once it has been looked for. */
	private static int[] riva;
	private static long contato = Long.MIN_VALUE;

	private Tuffo() {
	}

	static void clear() {
		riva = null;
		contato = Long.MIN_VALUE;
	}

	static void register() {
		Custodi.veduta("tuffo", 80, 16);
		Agenda.register((p, from, to, out) -> {
			for (long d = from; d <= to; d++) {
				if (Mattino.giorno(d)) {
					out.accept(new Agenda.Impegno(d, VIA, Agenda.Tipo.FESTA, Component.translatable(T + "agenda")));
				}
			}
		});
	}

	/** The last column of land nearest a point, and the way to the water: x, z, dx, dz; null where the sea is farther than half a kilometre. Pure on the map. */
	static int[] cerca(CityRepository.Loaded l, int px, int pz) {
		for (int r = 1; r < 520; r += 2) {
			for (int k = 0; k < 64; k++) {
				double a = k * Math.PI / 32;
				int x = px + (int) Math.round(Math.cos(a) * r), z = pz + (int) Math.round(Math.sin(a) * r);
				if (l.data().landMask().isLand(x, z)) {
					continue;
				}
				// the open sea, not a ditch: ten more steps the same way are water too
				int dx = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (int) Math.signum(Math.cos(a)) : 0, dz = dx == 0 ? (int) Math.signum(Math.sin(a)) : 0;
				boolean open = true;
				for (int n = 1; n <= 24 && open; n++) {
					open = !l.data().landMask().isLand(x + dx * n, z + dz * n);
				}
				if (!open) {
					continue;
				}
				while (!l.data().landMask().isLand(x, z) && Math.abs(x - px) + Math.abs(z - pz) < 1_200) { // back to the sand
					x -= dx;
					z -= dz;
				}
				return new int[] {x, z, dx, dz};
			}
		}
		return null;
	}

	/** Where the k-th of them is at an hour: before the start on the sand, in two rows; afterwards up to the waist, and splashing about. Pure. */
	static int[] posto(int[] shore, int k, double hour) {
		int along = (k % 6) * 2 - 5, back = k < 6 ? 4 : 6;
		int out = hour < VIA ? -back : hour < FINE - 0.12 ? 1 + k * 5 % 3 : -3 - k % 3;
		return new int[] {shore[0] + shore[2] * out + (shore[2] == 0 ? along : 0), shore[1] + shore[3] * out + (shore[3] == 0 ? along : 0)};
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!Mattino.giorno(day) || hour < RITROVO || hour >= FINE || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - X, p.getZ() - Z) < 700)) {
			return;
		}
		CityRepository.Loaded l = CityRepository.ready(X, Z);
		if (l == null) {
			return;
		}
		riva = riva == null ? cerca(l, X, Z) : riva;
		if (riva == null) {
			return;
		}
		int sea = it.trapanimafia.armi.Largo.verso(riva[2], riva[3]);
		boolean in = hour >= VIA && hour < FINE - 0.12;
		for (int k = 0; k < QUANTI; k++) {
			int[] q = posto(riva, k, hour);
			boolean wet = !l.data().landMask().isLand(q[0], q[1]);
			double y = wet ? Math.max(CityTerrain.fondale(l.data(), q[0], q[1], city.getMinY()) + 1, TrapaniGrid.SEA_SURFACE_Y - 1) : CityTerrain.standY(q[0], q[1]);
			boolean woman = k % 2 == 0;
			CittadinoEntity e = Custodi.tiene(city, "tuffo/" + k, 9_000, r -> Custodi.ADULTI.test(r) && r.identity().female() == woman, q[0], y, q[1], in ? sea + 2 & 3 : sea, woman ? Abito.MARE_DONNA : Abito.MARE_UOMO, null, null,
					in ? k % 3 == 0 ? Gesto.APPLAUDE : Gesto.SVENTOLA : k % 3 == 0 ? Gesto.GINNASTICA : k % 3 == 1 ? Gesto.BRACCIA_CONSERTE : Gesto.CHIACCHIERA);
			if (e != null && city.getGameTime() / 20 % 7 == k % 7 && k < 5) {
				Mezzanotte.dice(e, "tuffo." + (in ? "dentro." : "prima.") + k % 3);
			}
			if (wet && in && city.getGameTime() % 40 < 20) {
				city.sendParticles(ParticleTypes.SPLASH, q[0] + 0.5, TrapaniGrid.SEA_SURFACE_Y + 0.1, q[1] + 0.5, 12, 0.6, 0.1, 0.6, 0.12);
			}
		}
		if (hour >= VIA && contato != day) { // three, two, one
			contato = day;
			city.playSound(null, new net.minecraft.core.BlockPos(riva[0], TrapaniGrid.SEA_SURFACE_Y + 1, riva[1]), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.NEUTRAL, 1.6f, 0.8f);
			for (ServerPlayer p : city.players()) {
				if (Math.hypot(p.getX() - riva[0], p.getZ() - riva[1]) < 60) {
					p.sendSystemMessage(Component.translatable(T + "via").withStyle(ChatFormatting.GOLD));
				}
			}
		}
		if (!in) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (p.isInWater() && Math.hypot(p.getX() - riva[0], p.getZ() - riva[1]) < 34 && FATTO.getOrDefault(p.getUUID(), -1L) != Diario.anno(day)) {
				FATTO.put(p.getUUID(), Diario.anno(day));
				Annali.stima(p, 1);
				p.sendSystemMessage(Component.translatable(T + "fatto").withStyle(ChatFormatting.AQUA));
			}
		}
	}
}
