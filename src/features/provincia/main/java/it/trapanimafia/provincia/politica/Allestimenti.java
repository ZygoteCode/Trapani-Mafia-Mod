package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What an election puts in the squares of a town (phase 24 [PE-7, PE-11, PE-12, PE-27]): the boards with the same space for every list, the table for the signatures, the platform in the evenings of the
 * campaign; and, always, the notice board by the town hall. Pure but for the map.
 */
public final class Allestimenti {
	static final double FIRME_DA = 16.5, FIRME_A = 20.5, PALCO_DA = 18, PALCO_A = 21;

	private Allestimenti() {
	}

	private static final Map<String, List<int[]>> LUOGHI = new ConcurrentHashMap<>();

	/**
	 * Six places of a town where people go by, well apart from one another: before a school, a market, a church, a bus station. Fewer in a small town. Null while its map is not there.
	 */
	public static List<int[]> luoghi(Comuni.Profilo c) {
		List<int[]> known = LUOGHI.get(c.id());
		if (known != null) {
			return known;
		}
		int[] mid = Piazze.centro(c.id());
		CityRepository.Loaded data = CityRepository.ready(mid[0], mid[1]);
		if (data == null) {
			return null;
		}
		List<Poi> all = new ArrayList<>(Luoghi.vicini(data, mid[0], mid[1], 2_600, k -> k == PoiKind.SCHOOL || k == PoiKind.MARKETPLACE || k == PoiKind.PLACE_OF_WORSHIP || k == PoiKind.BUS_STATION || k == PoiKind.SPORTS_CENTRE || k == PoiKind.PHARMACY));
		all.removeIf(p -> {
			Comuni.Profilo of = Comuni.at(p.blockX(), p.blockZ());
			return of == null || !of.id().equals(c.id());
		});
		all.sort(Comparator.comparingLong(p -> CityHash.mix(p.osmRef() * 7 + 24)));
		List<int[]> out = new ArrayList<>();
		for (double apart = 420; apart > 25 && out.size() < Corsa.TABELLONI; apart *= 0.6) {
			for (Poi p : all) {
				int[] at = Luoghi.davanti(p, p.blockX(), p.blockZ());
				double far = apart;
				if (out.size() < Corsa.TABELLONI && out.stream().allMatch(o -> Math.hypot(o[0] - at[0], o[1] - at[1]) >= far)) {
					out.add(at);
				}
			}
		}
		if (out.isEmpty()) {
			out.add(mid);
		}
		LUOGHI.put(c.id(), List.copyOf(out));
		return LUOGHI.get(c.id());
	}

	private static final Map<String, int[]> PIAZZE = new ConcurrentHashMap<>(), SEGGI = new ConcurrentHashMap<>();

	/** The most open ground there is within some minutes of the town hall: where a town stops to listen. It takes half a second to find: on the thread of the game it is null until it is known. */
	public static int[] piazza(Comuni.Profilo c, int[] hall) {
		return it.trapanimafia.world.Preparativi.aparte(PIAZZE, c.id(), k -> {
			CityRepository.Loaded data = CityRepository.at(hall[0], hall[1]);
			int[] best = hall;
			double most = data == null ? 0 : aperto(data, hall[0], hall[1]) * 1.15;
			for (int x = hall[0] - 600; data != null && x <= hall[0] + 600; x += 24) {
				for (int z = hall[1] - 600; z <= hall[1] + 600; z += 24) {
					double far = Math.hypot(x - hall[0], z - hall[1]), open = far > 600 ? 0 : aperto(data, x, z) - far / 60;
					if (open > most) {
						most = open;
						best = new int[] {x, z};
					}
				}
			}
			return best;
		});
	}

	/** How much of what is round a place is a square, a pavement, a street without cars. */
	private static int aperto(CityRepository.Loaded data, int x, int z) {
		int n = 0;
		for (int dx = -12; dx <= 12; dx += 4) {
			for (int dz = -12; dz <= 12; dz += 4) {
				n += OpenGround.free(data.data(), data.index(), x + dx, z + dz, OpenGround.Where.PEOPLE) ? 1 : 0;
			}
		}
		return n;
	}

	static String nome(Comuni.Profilo c, String what) {
		return SetUps.FAR + "politica/" + c.id() + "/" + what;
	}

	/** @param hall before the door of the town hall, or null while the map is not there: then the answer is null too, «not known yet» */
	public static List<SetUps.SetUp> di(StatoProvincia s, Comuni.Profilo c, long day, int[] hall) {
		List<int[]> places = hall == null ? null : luoghi(c);
		if (places == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		int[] square = piazza(c, hall);
		if (square == null) {
			return null;
		}
		double[] door = {hall[0] + 0.5, hall[1] + 0.5}, open = {square[0] + 0.5, square[1] + 0.5};
		out.add(FestaPaese.vicino(nome(c, "albo"), "albo_pretorio", door, 3, 34, 0));
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Fase f = Fase.di(p, c, day);
		if (f == Fase.DEPOSITO && !p.corse.isEmpty()) {
			out.add(FestaPaese.vicino(nome(c, "firme"), "banchetto_firme", open, 6, 60, FIRME_DA, FIRME_A));
		}
		if (f == Fase.CAMPAGNA || f == Fase.SILENZIO || f == Fase.VOTO) {
			for (int n = 0; n < places.size(); n++) {
				out.add(FestaPaese.vicino(nome(c, "tabellone/" + n), "tabellone_elettorale", new double[] {places.get(n)[0] + 0.5, places.get(n)[1] + 0.5}, 4, 60, 0));
			}
		}
		if (f == Fase.CAMPAGNA) {
			out.add(palco(nome(c, "palco"), open));
		}
		seggio(out, c, p, day, hall, open);
		quartieri(out, c, p, day, hall, places, open);
		return out;
	}

	/** What the life of the quarters puts out: the circle of chairs on a Tuesday, the box of a Saturday, the thing that has been chosen, the tables of a dinner, the posters where they should not be. */
	private static void quartieri(List<SetUps.SetUp> out, Comuni.Profilo c, StatoProvincia.Paese p, long day, int[] hall, List<int[]> places, double[] open) {
		if (CityCalendar.weekday(day) == Comitato.GIORNO && !CityCalendar.quiet(day)) {
			for (int n = 0; n < Math.min(places.size(), Vicinato.comitati(c)); n++) {
				out.add(FestaPaese.vicino(nome(c, "comitato/" + n), Allestimenti::cerchio, new double[] {places.get(n)[0] + 0.5, places.get(n)[1] + 0.5}, 6, 70, Comitato.DALLE - 0.6, Comitato.ALLE + 0.2));
			}
		}
		if (Partecipato.oggi(day)) {
			out.add(FestaPaese.vicino(nome(c, "urna_piazza"), "urna_quartiere", open, 4, 60, Partecipato.DALLE - 0.3, Partecipato.ALLE + 0.2));
		}
		Partecipato.Cosa there = p.partecipato.posata(day);
		if (there != null) {
			out.add(FestaPaese.vicino(nome(c, "partecipato"), there.pezzo, open, 9, 80, 0));
		}
		int ribbon = inaugura(c, day, places.size());
		if (ribbon >= 0) {
			out.add(FestaPaese.vicino(nome(c, "nastro"), "nastro_inaugurale", new double[] {places.get(ribbon)[0] + 0.5, places.get(ribbon)[1] + 0.5}, 5, 70, NASTRO_DA - 0.4, NASTRO_A));
		}
		Fase f = Fase.di(p, c, day);
		if (f == Fase.CAMPAGNA && p.corse.stream().anyMatch(k -> k.cena == day)) {
			out.add(FestaPaese.vicino(nome(c, "cena"), Allestimenti::tavolata, open, 8, 90, CENA_DA - 0.6, CENA_A + 0.3));
		}
		if (f == Fase.CAMPAGNA || f == Fase.SILENZIO) { // in every campaign somebody thinks that the walls are theirs
			for (int n = 0; n < Math.min(2, places.size()); n++) {
				int[] at = places.get((int) Math.floorMod(CityHash.mix(day * 7 + n), (long) places.size()));
				out.add(FestaPaese.vicino(nome(c, "abusivo/" + day % 7 + "/" + n), "pannello_abusivo", new double[] {at[0] + 0.5, at[1] + 0.5}, 9 + n * 3, 70, 0));
			}
		}
	}

	/** The hours of a ribbon that is cut. */
	static final double NASTRO_DA = 16.5, NASTRO_A = 18.75;

	/** At which place of a town something is opened today, or -1: a bench, a lamp, a car park for four cars; once in four working days, never in the days one keeps quiet before a vote. */
	public static int inaugura(Comuni.Profilo c, long day, int places) {
		long h = CityHash.mix(c.istat().hashCode() * 23L + day);
		return places == 0 || CityCalendar.weekday(day) > 4 || CityCalendar.quiet(day) || CityCalendar.solemn(day) || Elezioni.prossima(c, day) - day <= Elezioni.CAMPAGNA || Math.floorMod(h, 4L) != 0 ? -1 : (int) Math.floorMod(h >>> 9, (long) places);
	}

	/** The hours of a dinner of the street. */
	static final double CENA_DA = 19.75, CENA_A = 22.5;

	/** Six chairs in a circle, a little table in the middle. */
	private static Pieces cerchio(int x, int y, int z, int way) {
		Pieces p = new Pieces();
		p.add("tavolo_fiori", x, y, z, way);
		int[][] seats = {{0, -2, 2}, {2, -1, 3}, {2, 1, 3}, {0, 2, 0}, {-2, 1, 1}, {-2, -1, 1}};
		for (int[] s : seats) {
			p.add("sedia_moderna", x + s[0], y, z + s[1], s[2]);
		}
		return p;
	}

	/** Three long tables with their benches, and the flags over them. */
	private static Pieces tavolata(int x, int y, int z, int way) {
		Pieces p = new Pieces();
		int rx = way == 0 ? -1 : way == 2 ? 1 : 0, rz = way == 1 ? -1 : way == 3 ? 1 : 0, bx = way == 1 ? -1 : way == 3 ? 1 : 0, bz = way == 0 ? 1 : way == 2 ? -1 : 0;
		for (int n = -1; n <= 1; n++) {
			int tx = x + rx * n * 4, tz = z + rz * n * 4;
			p.add("tavolata_sagra", tx, y, tz, way);
			p.add("panca_sagra", tx - bx, y, tz - bz, way);
			p.add("panca_sagra", tx + bx, y, tz + bz, way);
		}
		return p;
	}

	/** The school where one votes: the nearest to the town hall; the town hall itself where the map has none. */
	public static int[] scuola(Comuni.Profilo c, int[] hall) {
		return SEGGI.computeIfAbsent(c.id(), k -> Luoghi.vicini(hall[0], hall[1], 2_600, q -> q == PoiKind.SCHOOL).stream().min(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - hall[0], p.blockZ() - hall[1])))
				.map(p -> Luoghi.davanti(p, hall[0], hall[1])).orElse(hall));
	}

	/** The day of the vote: two booths and the table with the box before the school; at night the board with the numbers in the square, and until noon of the day after. */
	private static void seggio(List<SetUps.SetUp> out, Comuni.Profilo c, StatoProvincia.Paese p, long day, int[] hall, double[] open) {
		if (VotoEsterno.oggi(day)) { // the same school for the votes that come from outside
			int[] s = scuola(c, hall);
			double[] at = {s[0] + 0.5, s[1] + 0.5};
			out.add(FestaPaese.vicino(nome(c, "urna"), "urna_elettorale", at, 3, 120, Municipio.SEGGI_DA - 0.5, Municipio.SEGGI_A + 0.4));
			for (int n = 0; n < 2; n++) {
				out.add(FestaPaese.vicino(nome(c, "cabina/" + n), "cabina_elettorale", at, 5 + n, 120, Municipio.SEGGI_DA - 0.5, Municipio.SEGGI_A + 0.4));
			}
		} else if (Fase.di(p, c, day) == Fase.VOTO) {
			int[] s = scuola(c, hall);
			double[] at = {s[0] + 0.5, s[1] + 0.5};
			out.add(FestaPaese.vicino(nome(c, "urna"), "urna_elettorale", at, 3, 120, Municipio.SEGGI_DA - 0.5, Municipio.SEGGI_A + 0.4));
			for (int n = 0; n < 2; n++) {
				out.add(FestaPaese.vicino(nome(c, "cabina/" + n), "cabina_elettorale", at, 5 + n, 120, Municipio.SEGGI_DA - 0.5, Municipio.SEGGI_A + 0.4));
			}
			out.add(FestaPaese.vicino(nome(c, "spoglio"), "tabellone_spoglio", open, 5, 60, Spoglio.DALLE - 0.5, 24));
		} else if (p.voto == day - 1 || p.voto == day - 1 - Elezioni.BALLOTTAGGIO) {
			out.add(FestaPaese.vicino(nome(c, "spoglio"), "tabellone_spoglio", open, 5, 60, 0, 12));
		}
	}

	/** A small platform: nine boards, the lectern at the front, a lamp on each side. */
	public static SetUps.SetUp palco(String id, double[] at) {
		return FestaPaese.vicino(id, (x, y, z, way) -> {
			int rx = way == 0 ? -1 : way == 2 ? 1 : 0, rz = way == 1 ? -1 : way == 3 ? 1 : 0, bx = way == 1 ? -1 : way == 3 ? 1 : 0, bz = way == 0 ? 1 : way == 2 ? -1 : 0;
			Pieces p = new Pieces();
			for (int side = -1; side <= 1; side++) {
				for (int back = 0; back < 3; back++) {
					p.add("palco_pedana", x + rx * side + bx * back, y, z + rz * side + bz * back, way);
				}
			}
			p.add("leggio_comizio", x, y + 1, z, way);
			return p;
		}, at, 6, 90, PALCO_DA - 0.8, PALCO_A + 0.4);
	}
}
