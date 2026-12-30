package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Preparativi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.Predicate;

/**
 * The others who are out (phase 29 [AR-25]): on the mornings that are open, here and there in the country somebody waits by a wall with their gun open on their arm. One hears them more than one sees them: from two valleys away, deep and dull,
 * more often when the sun comes up. They keep to the distances, and what they take is nobody's business. Server thread; who is where is pure.
 */
final class Altri {
	/** The country is cut in squares this large: in each somebody, or nobody. */
	static final int CELLA = 300;
	/** How near one sees them. */
	private static final double VEDE = 84;

	/** Somebody's place for a morning. */
	record Posta(int x, int z, int quanti, int verso, long seme) {
	}

	interface Terreno {
		boolean buono(int x, int z);
	}

	private static final Posta NESSUNO = new Posta(0, 0, 0, 0, 0);
	/** A square of the country on a day. */
	private record Cella(int x, int z, long day) {
	}

	private static final Map<Cella, Posta> TROVATE = new java.util.concurrent.ConcurrentHashMap<>();
	private static long giorno = Long.MIN_VALUE;

	private Altri() {
	}

	static void clear() {
		TROVATE.clear();
		giorno = Long.MIN_VALUE;
	}

	/** Who is in a square on a day; null for nobody. More of them on a Sunday. Pure. */
	static Posta posta(int cx, int cz, long day, Terreno land) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(CityHash.at(cx, cz, 0x29A1) ^ day * 0x9E3779B9L));
		if (rng.nextDouble() > (CityCalendar.weekday(day) >= 5 ? 0.45 : 0.24)) {
			return null;
		}
		for (int k = 0; k < 8; k++) {
			int x = cx * CELLA + 24 + rng.nextInt(CELLA - 48), z = cz * CELLA + 24 + rng.nextInt(CELLA - 48);
			if (land.buono(x, z)) {
				return new Posta(x, z, rng.nextInt(3) == 0 ? 2 : 1, rng.nextInt(4), rng.nextLong());
			}
		}
		return null;
	}

	/** How many times somebody lets go in a second: none, one, or both barrels. {@code dawn} hours since the sun is up, {@code dusk} until it goes down. Pure. */
	static int spara(long seed, long second, double dawn, double dusk) {
		int every = dawn < -0.6 || dusk < 0 ? 0 : dawn < 1.6 ? 32 : dawn < 4.6 ? 95 : dusk < 2 ? 110 : 0;
		if (every == 0) {
			return 0;
		}
		long h = CityHash.mix(seed ^ second * 0x5DEECE66DL);
		return Math.floorMod(h, (long) every) != 0 ? 0 : Math.floorMod(h >>> 24, 5L) < 2 ? 2 : 1;
	}

	private static boolean libera(int x, int z) {
		return Habitat.di(x, z) != null && Zone.di(x, z).libera();
	}

	static Predicate<Resident> anni(int from, int to) {
		return r -> Custodi.ADULTI.test(r) && !r.identity().female() && r.identity().age() >= from && r.identity().age() <= to;
	}

	/** Whether the map of a whole square is in memory. */
	static boolean letta(int x, int z, int side) {
		return CityRepository.ready(x, z) != null && CityRepository.ready(x + side, z) != null && CityRepository.ready(x, z + side) != null && CityRepository.ready(x + side, z + side) != null;
	}

	/** How many of them wait within so many blocks of a point. */
	static int vicini(double x, double z, double reach) {
		return TROVATE.values().stream().filter(o -> o.quanti > 0 && Math.hypot(o.x - x, o.z - z) < reach).mapToInt(Posta::quanti).sum();
	}

	/** The nearest of those one knows of, no nearer than so much; null when there is none. */
	static int[] vicino(double x, double z, double least) {
		return TROVATE.values().stream().filter(o -> o.quanti > 0 && Math.hypot(o.x - x, o.z - z) > least).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.x - x, o.z - z))).map(o -> new int[] {o.x, o.z}).orElse(null);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!Parte.CACCIA.acceso() || Calendario.giornata(day, Caccia.sospesa.test(day)) != Calendario.Perche.SI || hour < Calendario.alba(day) - 1 || hour > Calendario.tramonto(day)) {
			return;
		}
		if (day != giorno) {
			giorno = day;
			TROVATE.clear();
		}
		int asked = 0;
		long second = city.getGameTime() / 20;
		java.util.Set<Long> seen = new java.util.HashSet<>();
		for (ServerPlayer p : city.players()) {
			int px = Math.floorDiv(p.getBlockX(), CELLA), pz = Math.floorDiv(p.getBlockZ(), CELLA);
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					int cx = px + dx, cz = pz + dz;
					long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
					if (!seen.add(key)) {
						continue;
					}
					Cella cell = new Cella(cx, cz, day);
					Posta o = TROVATE.get(cell);
					if (o == null && !letta(cx * CELLA, cz * CELLA, CELLA)) {
						continue; // the map of that square is not in memory: nobody waits for it
					}
					if (o == null) {
						if (asked++ > 0) {
							continue; // one a second: the map is slow to say
						}
						o = Preparativi.aparte(TROVATE, cell, k -> {
							Posta found = posta(k.x, k.z, k.day, Altri::libera);
							return found == null ? NESSUNO : found;
						});
					}
					if (o != null && o.quanti > 0) {
						vive(city, o, cx, cz, second, day, hour);
					}
				}
			}
		}
	}

	private static void vive(ServerLevel city, Posta o, int cx, int cz, long second, long day, double hour) {
		double y = CityTerrain.standY(o.x, o.z), near = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			near = Math.min(near, Math.hypot(p.getX() - o.x, p.getZ() - o.z));
		}
		int shots = near < 45 ? 0 : spara(o.seme, second, hour - Calendario.alba(day), Calendario.tramonto(day) - hour); // with somebody that near one opens it, and says good morning
		for (int k = 0; k < shots; k++) {
			Vec3 at = new Vec3(o.x + 0.5, y + 1.5, o.z + 0.5);
			it.trapanimafia.core.TrapaniScheduler.later(1 + k * 9, s -> Rumore.sparo(city, at, Catalogo.arma("fucile_caccia"), Luogo.CACCIA));
			if (k == 0) {
				Selvatici.rumore(city, o.x, o.z, 70);
			}
		}
		if (near < VEDE) {
			for (int k = 0; k < o.quanti; k++) {
				int x = o.x + (k == 0 ? 0 : o.verso % 2 == 0 ? 3 : 1), z = o.z + (k == 0 ? 0 : o.verso % 2 == 0 ? 1 : 3);
				Custodi.tiene(city, "campagna/" + cx + "_" + cz + "_" + k, 14_000, anni(26, 78), x, CityTerrain.standY(x, z), z, (o.verso + k) % 4, Abito.CACCIATORE, k == 0 ? Accessorio.COPPOLA : Accessorio.BERRETTO_LANA, Accessorio.DOPPIETTA_APERTA, null);
			}
		}
	}
}
