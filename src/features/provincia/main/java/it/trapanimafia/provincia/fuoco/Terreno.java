package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.Campagna;

import java.util.SplittableRandom;

/** The ground a fire runs on (phase 20 [PV-15]): what grows in each of its cells, how high it is, and where in a comune one can begin. Reads the maps: aside, never in a tick. */
public final class Terreno {
	/** The fields that have been mown for the summer (phase 26 [VF-34]): a fire goes round them. */
	private static volatile java.util.List<it.trapanimafia.world.city.Polygon2> puliti = java.util.List.of();

	private Terreno() {
	}

	public static void puliti(java.util.List<it.trapanimafia.world.city.Polygon2> fields) {
		puliti = java.util.List.copyOf(fields);
	}

	static boolean pulito(int x, int z) {
		for (it.trapanimafia.world.city.Polygon2 f : puliti) {
			if (f.containsBlock(x, z)) {
				return true;
			}
		}
		return false;
	}

	/** Whether the wheat of a day stands ripe, or has just been cut: June and July. */
	static boolean messi(long day) {
		int m = Tempo.mese(day);
		return m == 6 || m == 7;
	}

	/** A fire that begins at a point on a day. Null when there is nothing to burn there, or no map. */
	public static Incendio prepara(int id, String comune, int x, int z, long day, long seed) {
		return prepara(id, comune, x, z, day, seed, 1);
	}

	/** The same; {@code forte} how much longer than an ordinary one it lasts. */
	public static Incendio prepara(int id, String comune, int x, int z, long day, long seed, double forte) {
		int x0 = Math.floorDiv(x - Incendio.EXTENT / 2, Incendio.CELL) * Incendio.CELL, z0 = Math.floorDiv(z - Incendio.EXTENT / 2, Incendio.CELL) * Incendio.CELL;
		CityRepository.Loaded data = CityRepository.at(x, z);
		if (data == null) {
			return null;
		}
		boolean ripe = messi(day);
		byte[] fuel = new byte[Incendio.SIDE * Incendio.SIDE];
		short[] high = new short[fuel.length];
		for (int i = 0; i < fuel.length; i++) {
			int cx = x0 + i % Incendio.SIDE * Incendio.CELL, cz = z0 + i / Incendio.SIDE * Incendio.CELL;
			int a = pulito(cx + 2, cz + 2) ? 0 : Campagna.fuel(data.data(), data.index(), cx + 1, cz + 1, ripe), b = a == 0 ? 0 : Campagna.fuel(data.data(), data.index(), cx + 3, cz + 3, ripe);
			fuel[i] = (byte) (a == 0 || b == 0 ? 0 : (a + b) / 2);
			high[i] = (short) CityTerrain.terrainY(cx + 2, cz + 2);
		}
		double[] wind = Rischio.vento(day);
		double dry = 0.62 + Rischio.di(day) / 160.0 + (CityWeather.of(day) == CityWeather.Wind.SCIROCCO ? 0.12 : 0);
		return new Incendio(id, comune, x0, z0, fuel, high, wind[0], wind[1], dry, seed, forte);
	}

	/** Where in a comune a fire can begin: open country with enough to burn round it, two hundred metres from any house. {x, z}, or null. */
	public static int[] luogo(Comuni.Profilo c, SplittableRandom rng, double nearX, double nearZ, double within) {
		var town = Mappa.get().confini(c.istat());
		double reach = Math.sqrt(c.kmq()) * 600;
		for (int k = 0; k < 260; k++) {
			boolean near = within > 0;
			double a = rng.nextDouble() * Math.PI * 2, d = Math.sqrt(rng.nextDouble()) * (near ? within : reach);
			int x = (int) ((near ? nearX : town.x()) + Math.cos(a) * d), z = (int) ((near ? nearZ : town.z()) + Math.sin(a) * d);
			Comuni.Profilo there = Comuni.at(x, z);
			if (there != c) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.at(x, z);
			if (data == null || Campagna.fuel(data.data(), data.index(), x, z, false) < 55 || data.index().buildings(x - 90, z - 90, x + 90, z + 90).length > 0) {
				continue;
			}
			int good = 0;
			for (int j = 0; j < 24; j++) {
				double b = j * 0.7854, r = 14 + 12 * (j / 8);
				good += Campagna.fuel(data.data(), data.index(), (int) (x + Math.cos(b) * r), (int) (z + Math.sin(b) * r), false) >= 55 ? 1 : 0;
			}
			if (good >= 16) {
				return new int[] {x, z};
			}
		}
		return null;
	}
}
