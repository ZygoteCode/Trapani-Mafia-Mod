package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Trade;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What hangs on the fronts of a lot to be read from the street (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 4.4): the board of its
 * shop with the name that OpenStreetMap has, as long as the wall allows; the sign that stands out beside the door; the brass plate of a
 * notary, the marble of an office; the number of the house and the bells of a block of flats; at the corners of the blocks the name of
 * each street, as one finds them walking.
 * <p>
 * Looks for free wall on the sheets of the fronts ({@link Facades}), so nothing covers a window or a balcony. Pure: the generator puts
 * it up, the life of the town lights the boards in the evening.
 */
public final class Insegne {
	public enum Kind {
		BOARD, FLAG, PLATE, PLAQUE, STREET, NUMBER, BELL,
		/** What stands at the door, on the ground: a dwarf palm in its pot, a mat. */
		STEP
	}

	/**
	 * One piece, in the cell before the wall.
	 *
	 * @param y     over the level of the lot, 1 for the first block
	 * @param words what is written on it, null where nothing is or where the words are in another cell of the same piece
	 * @param ink   the colour of the words, 0 for that of the piece
	 * @param font  their typeface, empty for that of the piece
	 */
	public record Hung(Kind kind, int x, int y, int z, String state, List<String> words, int ink, String font) {
	}

	private static final String MOD = "trapani_mafia:";
	/** The longest board, in blocks. */
	private static final int LONGEST = 7;
	/** How wide a letter of each typeface is, to its size (assets/trapani_mafia/font). */
	private static final double NARROW = 0.4, WIDE = 0.68, SCRIPT = 0.46, ROAD = 0.5;

	private final CityData data;
	private final CityIndex index;
	private final Building building;
	private final int number, lot;
	private final House house;
	private final House.Part part;
	private final List<Hung> out = new ArrayList<>();

	private Insegne(CityData data, CityIndex index, int b, int lot, House house) {
		this.data = data;
		this.index = index;
		this.number = b;
		this.building = data.buildings().get(b);
		this.lot = lot;
		this.house = house;
		this.part = house.lot(lot);
	}

	/** What hangs on the fronts of a lot, in the order in which it found its place. */
	static List<Hung> of(CityData data, CityIndex index, int b, int li, House house) {
		Building building = data.buildings().get(b);
		if (building.lots().isEmpty() || Facades.grammar(building.kind()) && switch (building.kind()) {
			case SHED, KIOSK, GARAGE, SERVICE -> true;
			default -> false;
		}) {
			return List.of();
		}
		Insegne in = new Insegne(data, index, b, li, house);
		for (Front f : house.fronts.all) {
			if (f.lot == li && !f.yard) {
				in.front(f, in.part.sheets().get(f));
			}
		}
		return List.copyOf(in.out);
	}

	// ------------------------------------------------------------------ the wall

	/** One front with what is already on it. */
	private record Wall(House house, Front front, Facades.Sheet sheet, Set<Integer> taken) {
		/** Whether a piece can hang before a column, {@code y} blocks up: nothing is there, and the wall behind is wall. */
		boolean free(int c, int y) {
			return c >= 0 && c < front.length() && y >= 1 && y <= sheet.top && y < sheet.out[c].length && sheet.out[c][y] == null && !taken.contains(c * 64 + y) && solid(c, y)
					&& !house.taken(front, front.x(c) + dx(), y, front.z(c) + dz());
		}

		/** Openings are pieces with a state of their own; what the wall is made of has none. */
		boolean solid(int c, int y) {
			String s = sheet.wall[c][y];
			return s == null || s.indexOf('[') < 0 && !s.equals(Facades.AIR);
		}

		boolean door(int c) {
			String s = sheet.wall[c][1];
			return s != null && (s.contains("porta_") || s.contains("portone_"));
		}

		boolean shopWindow(int c) {
			String s = sheet.wall[c][1];
			return s != null && s.contains("vetrina_strada_");
		}

		int dx() {
			return front.side.dx;
		}

		int dz() {
			return front.side.dz;
		}
	}

	private void hang(Wall w, Kind kind, int c, int y, String piece, String more, List<String> words, int ink, String font) {
		w.taken.add(c * 64 + y);
		out.add(new Hung(kind, w.front.x(c) + w.dx(), y, w.front.z(c) + w.dz(), MOD + piece + "[facing=" + w.front.side.id + more + "]", words, ink, font));
	}

	private int pick(int salt, int of) {
		return (int) Math.floorMod(CityHash.mix(building.osmRef() * 131 + lot * 7919L + salt), of);
	}

	// ------------------------------------------------------------------ a front

	private void front(Front f, Facades.Sheet sheet) {
		Wall w = new Wall(house, f, sheet, new HashSet<>());
		Lot l = building.lots().get(lot);
		if (f.door >= 0) {
			int lo = f.door, hi = f.door; // the door of a palazzo is two columns wide
			while (lo > 0 && w.door(lo - 1) && sheet.wall[lo][1].contains("portone_")) {
				lo--;
			}
			while (hi < f.length() - 1 && w.door(hi + 1) && sheet.wall[hi][1].contains("portone_")) {
				hi++;
			}
			OurPlaces.Place ours = OurPlaces.at(data, index, number, lot);
			Poi poi = ours == null ? Houses.business(data, index, number, lot) : null;
			if (ours != null) {
				board(w, ours.name(), ours.trade() == Trade.CLUB ? PoiKind.PUB : PoiKind.OFFICE);
			} else if (poi != null) {
				business(w, poi, lo, hi);
			}
			number(w, l, lo, hi);
			Epoch epoch = building.lotEpoch(lot);
			if (poi == null && ours == null && (epoch == Epoch.VILLAGE || epoch == Epoch.ERICE || epoch == Epoch.MEDIEVAL) && pick(7, 5) == 0 && sheet.out[f.door][1] == null) {
				hang(w, Kind.STEP, f.door, 1, "zerbino", "", null, 0, "");
			}
			bells(w, f.door, lo, hi, ours != null || poi != null);
		} else if (f.length() >= 3) {
			bells(w, -1, 0, 0, false);
		}
		corners(w);
		maiolica(w);
	}

	/** The first of some columns where a piece can hang at one of some heights. */
	private static int[] place(Wall w, int[] columns, int... heights) {
		for (int y : heights) {
			for (int c : columns) {
				if (w.free(c, y) && !w.front.bare(c)) {
					return new int[] {c, y};
				}
			}
		}
		return null;
	}

	/** The columns beside a door, the nearest first; on the right of whoever comes in before the left. */
	private static int[] beside(Wall w, int lo, int hi) {
		boolean up = w.front.side.right > 0;
		return up ? new int[] {hi + 1, lo - 1, hi + 2, lo - 2} : new int[] {lo - 1, hi + 1, lo - 2, hi + 2};
	}

	// ------------------------------------------------------------------ the shops

	private void business(Wall w, Poi poi, int lo, int hi) {
		PoiKind kind = poi.kind();
		String name = poi.name() < 0 ? null : data.string(poi.name());
		name = name == null || name.isBlank() ? SignWords.plain(kind) : name.trim();
		if (name == null) {
			return;
		}
		switch (kind) {
			case DOCTORS, DENTIST, LAWYER, NOTARY -> {
				int[] at = place(w, beside(w, lo, hi), 2, 3);
				if (at != null) {
					hang(w, Kind.PLATE, at[0], at[1], "targa_ottone", "", SignWords.fit(name, 7, 4.4, WIDE), 0, "");
				}
			}
			case TOWNHALL, COURTHOUSE, POLICE, FIRE_STATION, SCHOOL, UNIVERSITY, LIBRARY, MUSEUM, HOSPITAL, CLINIC, PRISON -> {
				// the name of the place, then the offices it houses (the Tribunale and the Procura in the Palazzo di Giustizia), a plaque each
				List<String> plaques = new ArrayList<>();
				plaques.add(name);
				plaques.addAll(SignWords.offices(poi.osmRef()));
				for (String words : plaques) {
					int[] at = place(w, beside(w, lo, hi), 2, 3);
					if (at == null) {
						at = place(w, new int[] {w.front.door}, 3, 4);
					}
					if (at == null) {
						break;
					}
					hang(w, Kind.PLAQUE, at[0], at[1], "targa_monumento", "", SignWords.fit(words, 12, 6.4, WIDE), 0, "");
				}
			}
			default -> {
				board(w, name, kind);
				flag(w, kind, name, lo, hi);
				if (kind == PoiKind.HOTEL || kind == PoiKind.GUEST_HOUSE && pick(6, 2) == 0 || (kind == PoiKind.RESTAURANT || kind == PoiKind.CAFE || kind == PoiKind.BAR) && pick(6, 3) == 0) {
					palms(w, lo, hi);
				}
			}
		}
	}

	/**
	 * Where the board goes: {first column, last, height}. A row over the windows and the door if the wall is free there, else over the
	 * door alone, else the nearest free wall; null where a whole front has none.
	 */
	private static int[] stretch(Wall w, int first, int last) {
		int[] best = null;
		double most = 0;
		int d = w.front.door;
		for (int y : new int[] {4, 3, 5}) {
			for (int a = Math.max(0, first - 1); a <= last + 1; a++) {
				if (!w.free(a, y)) {
					continue;
				}
				int z = a;
				while (z < last + 1 && w.free(z + 1, y) && w.front.level(z + 1, a)) {
					z++;
				}
				int from = a, to = z;
				a = z;
				while (to - from + 1 > LONGEST) {
					if (d - from > to - d) {
						from++;
					} else {
						to--;
					}
				}
				int away = d < from ? from - d : d > to ? d - to : 0;
				double worth = to - from + 1 - 0.8 * away - (y == 4 ? 0 : y == 3 ? 0.6 : 1.5) + 4;
				if (worth > most) {
					most = worth;
					best = new int[] {from, to, y};
				}
			}
		}
		return best;
	}

	private static final String[] OLD = {"verde", "noce", "bordeaux", "azzurra"}, NEW = {"bianca", "rossa", "blu", "bianca", "verde", "nera", "gialla", "bianca"};
	private static final int[] INKS = {0xFFB3262A, 0xFF1F4B8E, 0xFF2C6B43, 0xFF26262B};

	/** The board with the name of the shop, its paint and its letters after the trade and the quarter. */
	private void board(Wall w, String name, PoiKind kind) {
		int first = w.front.door, last = w.front.door;
		for (int c = 0; c < w.front.length(); c++) {
			if (w.shopWindow(c)) {
				first = Math.min(first, c);
				last = Math.max(last, c);
			}
		}
		int[] run = stretch(w, first, last);
		if (run == null) {
			return;
		}
		int y = run[2];
		boolean oldTown = building.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE) || data.city() && House.onTheMountain(CityTerrain.lotY(data, index, number, lot));
		boolean food = SignWords.group(kind) == SignWords.Group.FOOD;
		boolean modern = switch (kind) {
			case PHARMACY, BANK, POST_OFFICE, SUPERMARKET, ELECTRONICS, TOBACCO, CINEMA, GYM -> true;
			default -> false;
		};
		String piece, font;
		int ink = 0;
		double letter;
		if (oldTown && !modern && pick(1, 10) < 8) {
			piece = "insegna_legno_" + OLD[pick(2, OLD.length)];
			font = food ? "corsivo" : pick(3, 3) == 0 ? "corsivo" : "lapide";
			letter = font.equals("lapide") ? WIDE : SCRIPT;
		} else {
			String paint = switch (kind) {
				case PHARMACY, OPTICIAN -> "verde";
				case BANK, TOBACCO -> "blu";
				case POST_OFFICE -> "gialla";
				case SUPERMARKET, CONVENIENCE, BUTCHER -> "rossa";
				case FISHMONGER -> "blu";
				default -> NEW[pick(2, NEW.length)];
			};
			piece = "insegna_luminosa_" + paint;
			font = food && pick(3, 5) < 2 ? "corsivo" : "insegna";
			letter = font.equals("insegna") ? NARROW : SCRIPT;
			ink = paint.equals("bianca") ? INKS[pick(4, INKS.length)] : paint.equals("gialla") ? kind == PoiKind.POST_OFFICE || pick(4, 2) == 0 ? 0xFF1F3A78 : 0xFF26262B : 0;
		}
		int wide = run[1] - run[0] + 1;
		double high = piece.startsWith("insegna_legno") ? 6 : 7.4;
		List<String> words = SignWords.fit(name, 16 * wide - 1, high, letter);
		// the western end of a board that faces north keeps the words of the whole; it turns with the board
		boolean up = w.front.side == Side.NORTH || w.front.side == Side.EAST;
		int west = up ? run[0] : run[1], east = up ? run[1] : run[0];
		for (int c = run[0]; c <= run[1]; c++) {
			hang(w, Kind.BOARD, c, y, piece, ",est=" + (c == east) + ",lit=false,ovest=" + (c == west), c == west ? words : null, ink, font);
		}
	}

	/** The sign that stands out from the wall, where the trade has one. */
	private void flag(Wall w, PoiKind kind, String name, int lo, int hi) {
		String low = name.toLowerCase(Locale.ROOT);
		String figure = switch (kind) {
			case BAR, CAFE, PUB -> "bar";
			case ICE_CREAM -> "gelateria";
			case PASTRY -> "pasticceria";
			case BAKERY -> "panificio";
			case FISHMONGER -> "pescheria";
			case BUTCHER -> "macelleria";
			case RESTAURANT -> low.contains("pizz") ? "pizzeria" : "trattoria";
			case FAST_FOOD -> low.contains("pizz") ? "pizzeria" : null;
			case HOTEL, GUEST_HOUSE -> "albergo";
			case HAIRDRESSER -> "parrucchiere";
			case OPTICIAN -> "ottica";
			case BOOKS -> "libreria";
			case HARDWARE -> "ferramenta";
			case FLORIST -> "fiori";
			case TOBACCO -> "tabacchi";
			case PHARMACY -> "";
			default -> null;
		};
		// the cross and the T tell where a pharmacy and a tobacconist are, everywhere; the others have one sometimes
		if (figure == null || kind != PoiKind.PHARMACY && kind != PoiKind.TOBACCO && pick(5, 3) == 0) {
			return;
		}
		int[] at = place(w, beside(w, lo, hi), 3, 4);
		if (at != null) {
			hang(w, Kind.FLAG, at[0], at[1], figure.isEmpty() ? "croce_farmacia" : "insegna_bandiera_" + figure, figure.isEmpty() ? "" : ",lit=false", null, 0, "");
		}
	}

	/** A dwarf palm in its pot on each side of a door (E-11), two blocks high. */
	private void palms(Wall w, int lo, int hi) {
		for (int c : new int[] {lo - 1, hi + 1}) {
			if (c >= 0 && c < w.front.length() && w.front.level(c, w.front.door) && w.sheet.out[c][1] == null && w.sheet.out[c][2] == null && !w.taken.contains(c * 64 + 1) && !w.taken.contains(c * 64 + 2)
					&& w.solid(c, 1)) {
				hang(w, Kind.STEP, c, 1, "palma_vaso", ",part=0", null, 0, "");
				hang(w, Kind.STEP, c, 2, "palma_vaso", ",part=1", null, 0, "");
			}
		}
	}

	// ------------------------------------------------------------------ the houses

	private void number(Wall w, Lot l, int lo, int hi) {
		String text = l.houseNumber() < 0 ? null : data.string(l.houseNumber());
		int n = SignWords.number(text);
		int[] at = n <= 0 ? null : place(w, beside(w, lo, hi), 2, 3);
		if (at == null && n > 0) {
			at = place(w, new int[] {w.front.door}, 3, 4);
		}
		if (at != null) {
			hang(w, Kind.NUMBER, at[0], at[1], "targa_civico", ",centinaia=" + n / 100 + ",decine=" + (n < 10 ? 10 : n / 10 % 10) + ",unita=" + n % 10, null, 0, "");
		}
	}

	/** The bells of a block of flats: at its door, or at the one of the dwellings where a shop has the other. */
	private void bells(Wall w, int door, int lo, int hi, boolean trade) {
		if (building.lotLevels(lot) < 3 || !Interior.flats(part.inside()[0].plot, Houses.trade(data, index, number, lot))) {
			return;
		}
		int a = lo, z = hi;
		if (trade || door < 0) {
			a = -1;
			for (int c = 0; c < w.front.length(); c++) {
				if (c != door && w.door(c) && w.sheet.wall[c][1].contains("porta_")) {
					a = z = c;
				}
			}
			if (a < 0) {
				return;
			}
		}
		int[] at = place(w, beside(w, a, z), 2);
		if (at != null) {
			hang(w, Kind.BELL, at[0], at[1], "citofono", "", null, 0, "");
		}
	}

	// ------------------------------------------------------------------ the streets

	/** The name of the street at each corner of the block where another street begins. */
	private void corners(Wall w) {
		Front f = w.front;
		int n = f.length();
		if (n < 3) {
			return;
		}
		boolean alongX = f.side.alongX();
		for (int end = 0; end < 2; end++) {
			int c = end == 0 ? 0 : n - 1, step = end == 0 ? -1 : 1;
			int nx = f.x(c) + (alongX ? step : 0), nz = f.z(c) + (alongX ? 0 : step);
			if (CityTerrain.built(data, index, nx, nz) || CityTerrain.built(data, index, nx + w.dx(), nz + w.dz()) || CityTerrain.built(data, index, nx - w.dx(), nz - w.dz())) {
				continue; // the block goes on
			}
			double x = f.x(c) + 0.5 + 1.5 * w.dx(), z = f.z(c) + 0.5 + 1.5 * w.dz();
			int mine = street(x, z, 11, w.dx(), w.dz(), -1), other = mine < 0 ? -1 : street(nx + 0.5, nz + 0.5, 12, 0, 0, mine);
			String name = mine < 0 || other < 0 ? null : data.string(mine);
			if (name == null || name.isBlank()) {
				continue;
			}
			int[] at = place(w, new int[] {c, c - step}, 4, 3, 5);
			if (at == null && w.free(c, 4)) {
				at = new int[] {c, 4}; // on the very corner, where the wall ends
			}
			if (at != null) {
				boolean tiles = kasbah(f.x(c), f.z(c));
				hang(w, Kind.STREET, at[0], at[1], tiles ? "targa_maiolica" : "targa_via", "", SignWords.street(name, tiles ? 8.6 : 10.2, tiles ? 4.0 : 4.2, WIDE), 0, "");
			}
		}
	}

	private static final String[] MAIOLICHE = {"pesce", "barca", "palma", "sole", "melograno"};

	/** The alleys between the harbour canal of Mazara and Porta Palermo, the old Arab quarter: their names, and pictures too, are on painted tiles. About where it is, not its true border. */
	private static boolean kasbah(int x, int z) {
		return x >= 5090 && x <= 5392 && z >= 40_360 && z <= 40_740;
	}

	/** A picture of painted tiles on a wall of the old quarter of Mazara, one front in five, like a painting nobody has taken in. */
	private void maiolica(Wall w) {
		int n = w.front.length();
		if (n < 4 || !kasbah(w.front.x(0), w.front.z(0)) || pick(0x3A10 + w.front.side.ordinal(), 5) != 0) {
			return;
		}
		int first = 1 + pick(0x3A11, n - 2);
		int[] at = place(w, new int[] {first, (first + 2) % n, (first + 4) % n}, 3, 2);
		if (at != null) {
			hang(w, Kind.PLAQUE, at[0], at[1], "quadro_maiolica_" + MAIOLICHE[pick(0x3A12 + w.front.side.ordinal(), MAIOLICHE.length)], "", null, 0, "");
		}
	}

	/**
	 * The name of the street nearest to a point, as an index of the strings, or -1.
	 *
	 * @param dx   with {@code dz}, the side the wall looks at: the street runs along it, and not towards it; 0, 0 for any street
	 * @param save a name that does not count
	 */
	private int street(double x, double z, double within, int dx, int dz, int save) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), r = (int) Math.ceil(within);
		int best = -1;
		double least = within;
		for (int ri : index.roads(bx - r, bz - r, bx + r, bz + r)) {
			Road road = data.roads().get(ri);
			if (road.name() < 0 || road.name() == save || road.layer() != 0 || road.line().size() < 2) {
				continue;
			}
			Polyline2 l = road.line();
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, ux = l.x(i) / 10.0 - ax, uz = l.z(i) / 10.0 - az, len = Math.hypot(ux, uz);
				if (len < 0.1 || (dx != 0 || dz != 0) && Math.abs(ux * dx + uz * dz) / len > 0.6) {
					continue;
				}
				double t = Math.clamp(((x - ax) * ux + (z - az) * uz) / (len * len), 0.0, 1.0);
				double d = Math.hypot(ax + t * ux - x, az + t * uz - z);
				if (d < least) {
					least = d;
					best = road.name();
				}
			}
		}
		return best;
	}
}
