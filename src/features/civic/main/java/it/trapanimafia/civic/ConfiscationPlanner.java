package it.trapanimafia.civic;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;

import java.util.List;
import java.util.Set;

/**
 * Which building the State confiscates from a (fictional) organisation after one of its members is convicted: a
 * warehouse, shop or office near the member's home, with a street door, not a landmark, not a church, not a school
 * and not already taken. Never a building with a real named business or office in it (OpenStreetMap names show on
 * its signs and in the location panel): a real business must never look like the asset of an organisation. The city
 * then gives it a social use (law 109/1996 on the social reuse of confiscated assets). Pure function of the dataset,
 * unit-tested.
 */
public final class ConfiscationPlanner {
	/** How far from the convicted member's home a building can be chosen, in blocks. */
	public static final int RADIUS = 260;

	/** How large the ground floor must be, in square metres: the town has to make something of it. */
	private static final double ROOMY = 75;

	/** The chosen lot: stable key, its street door and its address. */
	public record Pick(String key, int doorX, int doorZ, String label) {
	}

	/** Social uses given to confiscated buildings in the game (as in many real reuses). */
	public static final String[] USES = {"doposcuola", "biblioteca", "centro_giovanile", "antiracket", "cooperativa"};

	/** Fictional associations that receive the buildings. */
	static final String[] ASSOCIATIONS = {"Associazione «Cortile Aperto»", "Cooperativa sociale «Saline Pulite»",
			"Associazione «Strade di Luce»", "Doposcuola «I Picciriddi»", "Biblioteca popolare «Pagine di Mare»",
			"Associazione «Vela Bianca»"};
	static final String PRESIDIO = "presidio", COMUNE = "Comune di Trapani";

	private ConfiscationPlanner() {
	}

	static boolean suitable(Building b) {
		BuildingKind k = b.kind();
		boolean kind = k == BuildingKind.COMMERCIAL || k == BuildingKind.RETAIL || k == BuildingKind.OFFICE || k == BuildingKind.WAREHOUSE
				|| k == BuildingKind.INDUSTRIAL || k == BuildingKind.GARAGE || k == BuildingKind.GENERIC;
		// a room where some people can meet, not a garage for one car
		return kind && b.landmark() == Landmark.NONE && !b.lots().isEmpty() && b.shape().areaSquareMetres() / b.lots().size() >= ROOMY;
	}

	/** The door of any building nearest to (x, z) within {@code max} blocks (the shop of a point of interest), or null. */
	public static int[] nearestDoor(CityData data, CityIndex index, int x, int z, int max) {
		int[] best = null;
		double bestD = max;
		for (int bi : index.buildings(x - max, z - max, x + max, z + max)) {
			Building b = data.buildings().get(bi);
			for (Lot l : b.lots()) {
				if (l.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				double d = Math.hypot(l.doorX() - x, l.doorZ() - z);
				if (d <= bestD) {
					bestD = d;
					best = new int[]{l.doorX(), l.doorZ()};
				}
			}
		}
		return best;
	}

	/** The nearest suitable lot to (x, z) whose key is not in {@code taken}, or null. */
	public static Pick pick(CityData data, CityIndex index, int x, int z, Set<String> taken) {
		Pick best = null;
		double bestD = Double.MAX_VALUE;
		for (int bi : index.buildings(x - RADIUS, z - RADIUS, x + RADIUS, z + RADIUS)) {
			Building b = data.buildings().get(bi);
			if (!suitable(b) || hasNamedPlace(data, index, bi, b) || it.trapanimafia.world.gen.monument.Monument.ofBuilding(data, bi) != null) {
				continue;
			}
			for (int li = 0; li < b.lots().size(); li++) {
				Lot l = b.lots().get(li);
				if (l.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				String key = "lot/" + b.osmRef() + "/" + li;
				if (taken.contains(key)) {
					continue;
				}
				double d = Math.hypot(l.doorX() - x, l.doorZ() - z);
				if (d > RADIUS || d >= bestD) {
					continue;
				}
				String street = data.string(l.street() >= 0 ? l.street() : b.street());
				String number = data.string(l.houseNumber() >= 0 ? l.houseNumber() : b.houseNumber());
				if (street == null) {
					continue; // a building nobody could find: the address goes on the plaque and in the news
				}
				bestD = d;
				best = new Pick(key, l.doorX(), l.doorZ(), street + (number == null || number.isEmpty() ? "" : " " + number));
			}
		}
		return best;
	}

	/** True when a point of interest with a name (a shop, an office, a bar...) belongs to the building. */
	static boolean hasNamedPlace(CityData data, CityIndex index, int bi, Building b) {
		int x0 = (int) Math.floor(b.shape().minX / 10.0) - 1, z0 = (int) Math.floor(b.shape().minZ / 10.0) - 1;
		int x1 = (int) Math.ceil(b.shape().maxX / 10.0) + 1, z1 = (int) Math.ceil(b.shape().maxZ / 10.0) + 1;
		for (int pi : index.pois(x0, z0, x1, z1)) {
			var p = data.pois().get(pi);
			if (p.building() == bi && p.name() >= 0 && data.string(p.name()) != null && !data.string(p.name()).isBlank()) {
				return true;
			}
		}
		return false;
	}

	/** The social use of the n-th confiscation in the city. */
	/**
	 * The use that serves the neighbourhood best, as the Comune's call for projects would choose: the age group that is
	 * most over-represented around the building compared with the whole city (children: after-school club, teenagers:
	 * youth centre, the elderly: day centre), else an anti-racket office where shops are many, else a library or a
	 * cooperative. {@code local} and {@code city}: children 6-13, teenagers 14-19, people over 65 and everybody.
	 */
	/** How far, in blocks, a quarter must be from the nearest police station for a confiscated building there to become a post of the municipal police. */
	static final double POLICE_FAR = 900;

	/** Whether a building should become a post of the municipal police: far from every station and among enough people (200 blocks round) to serve. */
	static boolean farFromPolice(double nearestStation, int people) {
		return nearestStation >= POLICE_FAR && people >= 40;
	}

	static String useFor(int[] local, int[] city, int shops, int n) {
		String[] uses = {"doposcuola", "centro_giovanile", "centro_anziani"};
		double best = 1.15;
		String pick = null;
		if (local[3] >= 20 && city[3] > 0) {
			for (int g = 0; g < 3; g++) {
				if (city[g] == 0) {
					continue;
				}
				double ratio = ((double) local[g] / local[3]) / ((double) city[g] / city[3]);
				if (ratio > best) {
					best = ratio;
					pick = uses[g];
				}
			}
		}
		if (pick != null) {
			return pick;
		}
		if (shops >= 15) {
			return "antiracket";
		}
		return n % 2 == 0 ? "biblioteca" : "cooperativa";
	}

	/** Shops, bars and other businesses (the people an anti-racket office would serve). */
	static boolean business(it.trapanimafia.world.city.CityEnums.PoiKind k) {
		return switch (k) {
			case BAR, CAFE, RESTAURANT, FAST_FOOD, ICE_CREAM, PUB, BAKERY, PASTRY, FISHMONGER, BUTCHER, GREENGROCER, SUPERMARKET,
					CONVENIENCE, TOBACCO, CLOTHES, SHOES, HAIRDRESSER, BEAUTY, HARDWARE, ELECTRONICS, BOOKS, NEWSAGENT, JEWELRY,
					FURNITURE, FLORIST, GIFT, OPTICIAN, WINE, DELI, SHOP_OTHER -> true;
			default -> false;
		};
	}

	public static String use(int n) {
		return USES[Math.floorMod(n, USES.length)];
	}

	/** Who receives the n-th confiscated building for a use: a library is not given to an after-school club, and the post of the municipal police is the Comune's own. */
	public static String association(int n, String use) {
		return switch (use) {
			case "doposcuola" -> ASSOCIATIONS[3];
			case "biblioteca" -> ASSOCIATIONS[4];
			case "cooperativa" -> ASSOCIATIONS[1];
			case PRESIDIO -> COMUNE;
			default -> ASSOCIATIONS[new int[] {0, 2, 5}[Math.floorMod(n, 3)]];
		};
	}

	/** Whether it is one of those of the game, and not somebody who has come with a project of their own. */
	static boolean nostra(String association) {
		return COMUNE.equals(association) || List.of(ASSOCIATIONS).contains(association);
	}
}
