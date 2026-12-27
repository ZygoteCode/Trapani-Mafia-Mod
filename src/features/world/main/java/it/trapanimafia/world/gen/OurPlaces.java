package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.interior.Use;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The places of the game that the map does not have: the clubs where the pensioners play cards, the newsroom of the Gazzetta
 * della Falce, the desk against the racket (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 3.6 and 3.9). Each takes the ground floor
 * nearest to a point among those where the map knows of no business: their names, and that they are there, are ours. The gunsmiths of phase 29 are there only where the module of weapons is on. Pure.
 */
public final class OurPlaces {
	/** @param lot the lot of the building whose ground floor it has, {@code doorX, doorZ} its door */
	public record Place(Trade trade, String name, int building, int lot, int doorX, int doorZ) {
	}

	private record Wish(Trade trade, String name, int x, int z) {
	}

	private static final String CLUB = "Circolo dei Pensionati";
	/** The associations of phase 29 [AR-42]: invented, as everything here. */
	public static final String CACCIATORI = "Alba e Stivali", NATURA = "Zampa Leggera";
	/** Where one has one's papers done, and where one looks for work (phase 32 [AD-13, AD-61]): the first is invented, the second is an office there is in every province, behind a door of ours. */
	public static final String CAF = "CAF Penna e Pazienza", IMPIEGO = "Centro per l'Impiego";
	/** The vet of the quarter (phase 32 [AD-55]): invented. */
	public static final String VETERINARIO = "Ambulatorio Coda Dritta";
	/** Where one studies (phase 32 [AD-29]): there is a university here, by the sea of Casa Santa; which door it is, the course and whoever teaches are of the game. */
	public static final String POLO = "Polo universitario";
	/** Near what they look for a house: the old town, the Giudecca, Via Fardella, the new quarters, Casa Santa, Paceco, Erice. */
	private static final List<Wish> WISHES = List.of(
			new Wish(Trade.NEWSROOM, "Gazzetta della Falce", -150, 50),
			new Wish(Trade.ANTIRACKET, "Sportello Antiracket", 120, 230),
			// the neighbourhood radio of the game (phase 10 [12]), in the new town
			new Wish(Trade.NEWSROOM, "Radio Tramontana", 760, 260),
			// the workshop of the coral maker (phase 11 [20]), in the old town
			new Wish(Trade.CRAFT, "Bottega del Corallo", -330, 140),
			new Wish(Trade.CLUB, CLUB, -420, 150), new Wish(Trade.CLUB, CLUB, 40, 190), new Wish(Trade.CLUB, CLUB, 640, -160),
			new Wish(Trade.CLUB, CLUB, 1500, -560), new Wish(Trade.CLUB, CLUB, 2650, -620), new Wish(Trade.CLUB, CLUB, 3825, 4120),
			new Wish(Trade.CLUB, CLUB, 6530, -2095),
			// the driving school of the game (phase 19 [UL-22]), off Via Fardella; last, so that the places before keep their ground floors
			new Wish(Trade.OFFICE, "Autoscuola Libeccio", 900, -150),
			// the depot of the couriers where a player takes a round (phase 19 [UL-40]), towards the port; last, as above
			new Wish(Trade.OFFICE, "Spedizioni Ponente", 1100, 250),
			// the counter of the Chamber of Commerce (phase 25 [IT-54]), in Corso Italia as the real one; which door is ours; last, as above
			new Wish(Trade.OFFICE, "Camera di Commercio", 60, 292),
			// the gunsmith's of the game (phase 29 [AR-12]), in the new town; last, as above
			new Wish(Trade.ARMERIA, "Armeria Quattro Canneti", 1240, -230),
			// the two associations of who hunts and of who counts (phase 29 [AR-42]): the one in the new town, the other in the old; last, as above
			new Wish(Trade.OFFICE, CACCIATORI, 1640, -330), new Wish(Trade.OFFICE, NATURA, -520, 60),
			// the party shop with the licence for the end of the year (phase 31 [CB-6]), by Via Fardella; last, as above
			new Wish(Trade.FESTA, "Articoli da Festa Mastro Peppe", 700, -90),
			// the two offices with windows of phase 32, in the new town; last, as above
			new Wish(Trade.SPORTELLI, CAF, 1320, 40), new Wish(Trade.SPORTELLI, IMPIEGO, 480, 330),
			// the vet of phase 32, towards the villa; last, as above
			new Wish(Trade.CLINIC, VETERINARIO, 980, 90),
			// the Polo of phase 32, by the street that is called after it; last, as above
			new Wish(Trade.SCHOOL, POLO, 1955, -1790));
	/** Those of the other towns: a square of the province has the ones whose point is in it. */
	private static final List<Wish> PROVINCIA = List.of(new Wish(Trade.ARMERIA, "Armeria del Ginepro", -7400, 24420), new Wish(Trade.ARMERIA, "Armeria Mandorlaia", 39560, 5430),
			new Wish(Trade.FESTA, "Articoli da Festa Donna Ninfa", -7420, 23560), new Wish(Trade.FESTA, "Articoli da Festa Don Vituzzu", 39520, 5010));
	private static final int FAR = 120;

	/** Whether a place is there only with the module of weapons: the gunsmiths, the two associations. */
	private static boolean delModulo(Place p) {
		return p.trade == Trade.ARMERIA || p.name.equals(CACCIATORI) || p.name.equals(NATURA);
	}

	/** @param senza the list without those of the module of weapons, for where it is off */
	private record Known(List<Place> list, List<Place> senza, Map<Long, Place> byLot) {
	}

	private static final Derivato<Known> KEPT = new Derivato<>(OurPlaces::choose);

	private OurPlaces() {
	}

	private static Known known(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	private static Known choose(CityData data, CityIndex index) {
		List<Place> list = new ArrayList<>();
		Map<Long, Place> by = new HashMap<>();
		for (Wish w : data.city() ? WISHES : PROVINCIA) {
			if (!data.inRegion(w.x, w.z)) {
				continue;
			}
			Place p = find(data, index, w, by);
			if (p != null) {
				list.add(p);
				by.put(key(p.building, p.lot), p);
			}
		}
		return new Known(List.copyOf(list), list.stream().filter(p -> !delModulo(p)).toList(), by);
	}

	private static long key(int building, int lot) {
		return (long) building << 20 | lot & 0xFFFFF;
	}

	public static List<Place> all(CityData data, CityIndex index) {
		return it.trapanimafia.core.TrapaniConfig.armi() ? known(data, index).list : known(data, index).senza;
	}

	/** The one on the ground floor of a lot, or null. */
	public static Place at(CityData data, CityIndex index, int building, int lot) {
		Place p = known(data, index).byLot.get(key(building, lot));
		return p != null && delModulo(p) && !it.trapanimafia.core.TrapaniConfig.armi() ? null : p;
	}

	/** Those of the towns, by their name and near what they are looked for, without reading the map: for who asks the way. */
	public static List<Place> armerie() {
		return di(Trade.ARMERIA);
	}

	/** The same for the offices with windows (phase 32). */
	public static List<Place> sportelli() {
		return di(Trade.SPORTELLI);
	}

	/** The same for the party shops (phase 31 [CB-6]). */
	public static List<Place> feste() {
		return di(Trade.FESTA);
	}

	private static List<Place> di(Trade trade) {
		return java.util.stream.Stream.concat(WISHES.stream(), PROVINCIA.stream()).filter(w -> w.trade == trade).map(w -> new Place(w.trade, w.name, -1, -1, w.x, w.z)).toList();
	}

	private static Place find(CityData data, CityIndex index, Wish w, Map<Long, Place> taken) {
		record Candidate(double far, int building, int lot) {
		}
		List<Candidate> near = new ArrayList<>();
		for (int b : index.buildings(w.x - FAR, w.z - FAR, w.x + FAR, w.z + FAR)) {
			Building bd = data.buildings().get(b);
			double ground = bd.lots().isEmpty() ? 0 : bd.shape().areaSquareMetres() / bd.lots().size();
			boolean house = switch (bd.kind()) {
				case GENERIC, RESIDENTIAL, APARTMENTS, HOUSE, TERRACE -> true;
				default -> false;
			};
			if (!house || ground < 70 || ground > 260) {
				continue;
			}
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				double d = l.doorX() == Integer.MIN_VALUE ? FAR : Math.hypot(l.doorX() - w.x, l.doorZ() - w.z);
				if (d < FAR && !taken.containsKey(key(b, li)) && Houses.business(data, index, b, li) == null) {
					near.add(new Candidate(d, b, li));
				}
			}
		}
		near.sort(java.util.Comparator.comparingDouble(Candidate::far));
		// the first where its room comes out large enough: for a billiard table, for some desks; else the largest of those seen
		Place best = null;
		int most = 0;
		for (Candidate c : near.subList(0, Math.min(16, near.size()))) {
			int size = 0;
			for (Interior in : new House(data, index, c.building, li -> li == c.lot ? w.trade : null).lot(c.lot).inside()) {
				for (Space s : in.spaces) {
					size = Math.max(size, s.storey == 0 && s.use == Use.SHOP ? s.size() : 0);
				}
			}
			if (size > most) {
				most = size;
				Lot l = data.buildings().get(c.building).lots().get(c.lot);
				best = new Place(w.trade, w.name, c.building, c.lot, l.doorX(), l.doorZ());
			}
			if (most >= (w.trade == Trade.CLUB ? 40 : 28)) {
				break;
			}
		}
		return best;
	}
}
