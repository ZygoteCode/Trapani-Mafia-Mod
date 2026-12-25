package it.trapanimafia.provincia.prevenzione;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.Sagre;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.world.CityRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the fire brigade stands by because there will be a crowd (phase 26 [VF-37]): the feast of a patron, a fair of the summer, in the city the Misteri, Carnival, the Madonna. A pumper with two of them, from two hours before to when the
 * square is empty. Pure.
 */
public final class Vigilanza {
	/** One: what for, in which town, about where, from when to when in hours of the day. */
	public record Servizio(String che, String comune, int x, int z, double dalle, double alle) {
		public String id() {
			return che + "/" + comune;
		}
	}

	/** A service with its places on the ground: where the truck stands {x, z, yaw}, where the four extinguishers are. */
	public record Sul(Servizio s, double[] mezzo, boolean furgone, List<int[]> estintori) {
	}

	/** How long before it begins they are there. */
	static final double PRIMA = 2;
	/** What is looked over in a round, how many of them. */
	public static final int ESTINTORI = 4;

	private Vigilanza() {
	}

	/** Where the truck stands, by the kerb of the nearest street cars go along, and four corners for the extinguishers. Pure but for the map. */
	public static Sul posto(CityRepository.Loaded data, Servizio s) {
		double[] park = null;
		boolean van = false;
		for (int k = 0; k < 9 && park == null; k++) { // the street of the square, or one round the corner; where a pumper does not go, the van does
			van = k > 0;
			park = Posto.accosto(data, s.x() + (k < 2 ? 0 : (int) (26 * Math.cos(k * 0.9))), s.z() + (k < 2 ? 0 : (int) (26 * Math.sin(k * 0.9))), 110, k % 2 == 0 ? 42 : 28);
		}
		if (park == null) {
			return null;
		}
		List<int[]> four = new ArrayList<>();
		for (int k = 0; k < 160 && four.size() < ESTINTORI; k++) {
			double a = four.size() * Math.PI / 2 + 0.6 + (k % 11) * 0.12, far = 7 + k % 17;
			int x = (int) Math.floor(s.x() + Math.cos(a) * far), z = (int) Math.floor(s.z() + Math.sin(a) * far);
			if (Posto.siSta(data, x, z)) {
				four.add(new int[] {x, z});
			}
		}
		return new Sul(s, park, van, List.copyOf(four));
	}

	/** The services of a day. */
	public static List<Servizio> del(long day) {
		List<Servizio> out = new ArrayList<>();
		int c = CityCalendar.cycleDay(day);
		String city = c == CityCalendar.MISTERI_DAY ? "misteri" : c == CityCalendar.FESTA_DAY ? "madonna" : c == CityCalendar.CARNEVALE_DAY ? "carnevale" : null;
		if (city != null) {
			int[] at = Piazze.centro("trapani");
			out.add(new Servizio(city, "trapani", at[0], at[1], (city.equals("misteri") ? 14 : 17) - PRIMA, 24));
		}
		if (c == CityCalendar.MISTERI_DAY) {
			int[] up = Piazze.centro("erice");
			out.add(new Servizio("misteri", "erice", up[0], up[1], 14.5 - PRIMA, 21));
		}
		for (Rito r : Rito.paesi()) {
			if (r.on(day)) {
				int[] at = Piazze.centro(r.paese.id());
				out.add(new Servizio("patrono", r.paese.id(), at[0], at[1], 17 - PRIMA, 24));
			}
		}
		for (Sagre.Sagra s : Sagre.TUTTE) {
			if (s.on(day) && out.stream().noneMatch(o -> o.comune().equals(s.comune()))) {
				int[] at = Sagre.centro(s.comune());
				out.add(new Servizio("sagra", s.comune(), at[0], at[1], Sagre.APRE - PRIMA, Sagre.CHIUDE + 0.5));
			}
		}
		return List.copyOf(out);
	}
}
