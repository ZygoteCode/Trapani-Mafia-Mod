package it.trapanimafia.residents.sim;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The habitual places of daily life extracted from the real city data: bars, churches, schools,
 * the evening "passeggiata" along the Corso and the sea front, the fishing harbour and the market.
 */
public final class PlaceBook {
	/** A place: block column, the POI or building it comes from, and a display name (may be null). */
	public record Place(int x, int z, long ref, String name) {
		public double distanceSq(int px, int pz) {
			double dx = x - px, dz = z - pz;
			return dx * dx + dz * dz;
		}
	}

	/** Streets where Trapanesi stroll in the evening (names as in OpenStreetMap). */
	private static final Set<String> PASSEGGIATA_STREETS = Set.of(
			"Corso Vittorio Emanuele", "Via Giuseppe Garibaldi", "Via Torrearsa", "Lungomare Dante Alighieri",
			"Viale Regina Elena", "Via Giovanbattista Fardella", "Piazza Vittorio Emanuele", "Viale Regina Margherita",
			"Piazza Garibaldi", "Via Ammiraglio Staiti", "Via Libertà");

	/** Whether a street is one of those where people stroll (phase 32 [AD-45]). */
	public static boolean passeggio(String street) {
		return street != null && PASSEGGIATA_STREETS.contains(street);
	}

	public final List<Place> bars = new ArrayList<>();
	public final List<Place> churches = new ArrayList<>();
	public final List<Place> schools = new ArrayList<>();
	public final List<Place> strollSpots = new ArrayList<>();
	public final List<Place> harbour = new ArrayList<>();
	public final List<Place> markets = new ArrayList<>();
	/** Where one does the shopping, and where one eats out. */
	public final List<Place> shops = new ArrayList<>();
	public final List<Place> restaurants = new ArrayList<>();
	/** The pensioners' clubs and the newsroom, known by their door (OurPlaces). */
	public final List<Place> clubs = new ArrayList<>(), newsrooms = new ArrayList<>();
	public final List<Place> offices = new ArrayList<>();
	public final List<Place> industry = new ArrayList<>();
	public final List<Place> saltPans = new ArrayList<>();
	/** The vineyards, the groves and the ploughed land of the map, where who works the land goes: only in the towns of the province. */
	public final List<Place> fields = new ArrayList<>();

	private static volatile PlaceBook instance;

	public static PlaceBook get() {
		PlaceBook p = instance;
		if (p == null) {
			synchronized (PlaceBook.class) {
				if (instance == null) {
					CityRepository.Loaded city = CityRepository.get();
					instance = city == null ? new PlaceBook() : new PlaceBook(city.data());
					if (city != null) {
						for (var ours : it.trapanimafia.world.gen.OurPlaces.all(city.data(), city.index())) {
							Place place = new Place(ours.doorX(), ours.doorZ(), 0, ours.name());
							switch (ours.trade()) {
								case CLUB -> instance.clubs.add(place);
								case NEWSROOM -> instance.newsrooms.add(place);
								default -> {
								}
							}
						}
					}
				}
				p = instance;
			}
		}
		return p;
	}

	private PlaceBook() {
	}

	public PlaceBook(CityData data) {
		this(data, it.trapanimafia.residents.gen.Luogo.TRAPANI);
	}

	/** The places of a part of a dataset: the city of Trapani, or the towns of a square of the province. */
	public PlaceBook(CityData data, it.trapanimafia.residents.gen.Luogo where) {
		boolean town = where != it.trapanimafia.residents.gen.Luogo.TRAPANI;
		for (Poi p : data.pois()) {
			if (!where.here(p.flags(), p.blockX(), p.blockZ())) {
				continue;
			}
			Place place = new Place(p.blockX(), p.blockZ(), p.osmRef(), data.string(p.name()));
			switch (p.kind()) {
				case BAR, CAFE, ICE_CREAM, PUB, PASTRY -> bars.add(place);
				case PLACE_OF_WORSHIP -> churches.add(place);
				case SCHOOL, KINDERGARTEN, UNIVERSITY -> schools.add(place);
				case MARKETPLACE, FISHMONGER, GREENGROCER -> markets.add(place);
				case OFFICE, TOWNHALL, BANK, POST_OFFICE -> offices.add(place);
				case SUPERMARKET, CONVENIENCE, DELI, BAKERY, BUTCHER, PHARMACY, TOBACCO, HARDWARE, CLOTHES, SHOES, BOOKS, FLORIST, JEWELRY, HAIRDRESSER -> shops.add(place);
				case RESTAURANT, FAST_FOOD -> restaurants.add(place);
				default -> {
				}
			}
		}
		for (Building b : data.buildings()) {
			if (!town && (b.flags() & CityEnums.FLAG_IN_COMUNE) == 0) {
				continue;
			}
			double[] c = b.shape().centroid();
			int x = (int) Math.floor(c[0] / 10), z = (int) Math.floor(c[1] / 10);
			if (town && !where.here(b.flags(), x, z)) {
				continue;
			}
			switch (b.kind()) {
				case INDUSTRIAL, WAREHOUSE -> industry.add(new Place(x, z, b.osmRef(), data.string(b.name())));
				case OFFICE, GOVERNMENT, PUBLIC, CIVIC -> offices.add(new Place(x, z, b.osmRef(), data.string(b.name())));
				default -> {
				}
			}
			if (b.landmark() == CityEnums.Landmark.MERCATO_PESCE) {
				markets.add(new Place(x, z, b.osmRef(), data.string(b.name())));
			}
		}
		for (Road r : data.roads()) {
			String name = data.string(r.name());
			boolean stroll = (name != null && PASSEGGIATA_STREETS.contains(name))
					|| (r.kind() == RoadKind.PEDESTRIAN && r.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE));
			if (town) {
				int mid = r.line().size() / 2, mx = r.line().x(mid) / 10, mz = r.line().z(mid) / 10;
				if (!where.here(r.flags(), mx, mz)) {
					continue;
				}
				// every town has its corso: where the houses stand close, the street with that name, or the one that goes to the square
				stroll = it.trapanimafia.world.gen.Abitato.of(data).town(mx, mz) && (r.kind() == RoadKind.PEDESTRIAN || name != null && r.kind() != RoadKind.RAIL && corso(name));
			}
			if (stroll) {
				sample(r.line(), 25.0, r.osmRef(), name, strollSpots);
			}
			if (r.kind() == RoadKind.PIER && (town || r.hasFlag(CityEnums.FLAG_IN_COMUNE))) {
				sample(r.line(), 12.0, r.osmRef(), name, harbour);
			}
		}
		for (Area a : data.areas()) {
			if (!town && (a.flags() & CityEnums.FLAG_IN_COMUNE) == 0) {
				continue;
			}
			double[] c = a.shape().centroid();
			int x = (int) Math.floor(c[0] / 10), z = (int) Math.floor(c[1] / 10);
			if (town && !where.here(a.flags(), x, z)) {
				continue;
			}
			if (town && (a.kind().grove() || a.kind() == AreaKind.FARMLAND)) {
				if (a.shape().containsBlock(x, z)) {
					fields.add(new Place(x, z, a.osmRef(), null));
				}
				continue;
			}
			if (a.kind() == AreaKind.PEDESTRIAN && a.shape().containsBlock(x, z)) {
				strollSpots.add(new Place(x, z, a.osmRef(), data.string(a.name())));
			} else if (a.kind() == AreaKind.SALT_POND) {
				saltPans.add(new Place(x, z, a.osmRef(), data.string(a.name())));
			} else if (a.kind() == AreaKind.PARK && a.shape().containsBlock(x, z) && (town || (a.flags() & CityEnums.FLAG_IN_COMUNE) != 0)) {
				strollSpots.add(new Place(x, z, a.osmRef(), data.string(a.name())));
			}
		}
	}

	/** Whether a street of a town is one people walk up and down of an evening. */
	private static boolean corso(String name) {
		return name.startsWith("Corso ") || name.startsWith("Piazza ") || name.startsWith("Lungomare ") || name.equals("Via Roma") || name.startsWith("Via Vittorio Emanuele") || name.equals("Via Garibaldi") || name.equals("Via Giuseppe Garibaldi")
				|| name.equals("Via Savoia") || name.equals("Via Nazionale") || name.startsWith("Viale Regina ") || name.startsWith("Via Regina ");
	}

	private static void sample(Polyline2 line, double spacingMetres, long ref, String name, List<Place> out) {
		double carry = spacingMetres / 2;
		for (int s = 1; s < line.size(); s++) {
			double ax = line.x(s - 1) / 10.0, az = line.z(s - 1) / 10.0, bx = line.x(s) / 10.0, bz = line.z(s) / 10.0;
			double len = Math.hypot(bx - ax, bz - az);
			double t = carry;
			while (t <= len) {
				double f = t / len;
				out.add(new Place((int) Math.floor(ax + (bx - ax) * f), (int) Math.floor(az + (bz - az) * f), ref, name));
				t += spacingMetres;
			}
			carry = t - len;
		}
	}

	/** Nearest place of a list, or null when empty. */
	public static Place nearest(List<Place> places, int x, int z) {
		Place best = null;
		double bestD = Double.MAX_VALUE;
		for (Place p : places) {
			double d = p.distanceSq(x, z);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	/** One of the {@code k} nearest places (deterministic given {@code roll}). */
	public static Place nearAmong(List<Place> places, int x, int z, int k, int roll) {
		if (places.isEmpty()) {
			return null;
		}
		List<Place> sorted = new ArrayList<>(places);
		sorted.sort((a, b) -> Double.compare(a.distanceSq(x, z), b.distanceSq(x, z)));
		return sorted.get(Math.floorMod(roll, Math.min(k, sorted.size())));
	}
}
