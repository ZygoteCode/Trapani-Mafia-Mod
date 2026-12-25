package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.world.CityRepository;

import java.util.SplittableRandom;

/** Where the calls of a shift are: in the streets round the station (phase 26 [VF-3]). To be asked aside: it may have to read the map. Pure. */
final class TurnoRicerca {
	/** How far from its station a call is, in blocks. */
	private static final double DA = 220, A = 780;

	private TurnoRicerca() {
	}

	/** A place for a call some way from a station: one of what may happen on a day of that weather. Pure. */
	static Posto cerca(Sedi.Sede s, long day, long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		double[] weights = Uscite.pesi(Tempo.di(day), 30_000);
		boolean coast = it.trapanimafia.core.provincia.Comuni.of(s.comune()).costa();
		weights[Caso.GABBIANO.ordinal()] *= coast ? 1 : 0;
		weights[Caso.MARE.ordinal()] *= Uscite.mare(coast, Tempo.mese(day));
		weights[Caso.FONDALE.ordinal()] *= coast ? 1 : 0;
		for (Caso c : Caso.values()) { // the ladder and the crane have their own drivers; to a flat on fire the ladder comes by itself, behind the pumper
			weights[c.ordinal()] *= c == Caso.APPARTAMENTO ? 1.6 : Opera.braccio(c.mezzi.getFirst()) == null ? 1 : 0;
		}
		for (int n = 0; n < 16; n++) {
			double a = rng.nextDouble() * Math.PI * 2, far = DA + rng.nextDouble() * (A - DA);
			int x = (int) (s.x() + Math.cos(a) * far), z = (int) (s.z() + Math.sin(a) * far);
			CityRepository.Loaded data = CityRepository.over(x - 100, z - 100, x + 100, z + 100);
			if (data == null || Posto.via(data, x, z, 80) == null) {
				continue;
			}
			double pick = rng.nextDouble() * java.util.Arrays.stream(weights).sum();
			int c = 0;
			while (c < weights.length - 1 && pick >= weights[c]) {
				pick -= weights[c++];
			}
			Posto p = Posto.cerca(data, Caso.values()[c], x, z, new int[] {s.x(), s.z()}, rng.nextLong());
			p = p != null ? p : Posto.cerca(data, Caso.AUTO, x, z, new int[] {s.x(), s.z()}, rng.nextLong());
			if (p != null) {
				return p;
			}
		}
		return null;
	}
}
