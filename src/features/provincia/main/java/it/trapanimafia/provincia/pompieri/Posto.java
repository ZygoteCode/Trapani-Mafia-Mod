package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Spianate;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.CityFeatures.Tree;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.route.RouteFinder;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Where a call is (phase 26 [VF-3, VF-4]): a tree by a street, a door, a piece of kerb, near who may see it; where the pumper stops, along which streets it comes, along which it goes away. From the map alone, so
 * that it can be looked for aside. Pure.
 *
 * @param x, z     the trunk of the tree, the door, or the place by the kerb
 * @param wx, wz   the way out from it, towards the street (one of the four)
 * @param stop     where the pumper stops: x, z, and the way it looks (hx, hz)
 * @param corsia   how far from the middle of the last street it keeps, so as not to touch the walls
 * @param alto     how high the branch of the cat is, in blocks over the ground: right under the leaves
 * @param cima     how high the house is, from the street to its eaves; 0 where there is none
 * @param arrivo   the streets it comes by, along their middle; {@code via} the name of the street
 * @param casa     the flat that burns behind that door, null for all the other calls
 */
public record Posto(Caso caso, int x, int z, int wx, int wz, double[] stop, double corsia, int alto, int cima, List<double[]> arrivo, List<double[]> partenza, String via, Appartamento casa) {
	/** The narrowest street the pumper goes into, in decimetres; how near and how far from who looks; how far a street may be from the thing: from a door, from a field, across a beach. */
	static final int STRETTA = 42;
	static final double VICINO = 20, LONTANO = 88, STRADA = 13, CAMPO = 21, SPIAGGIA = 48;
	/** How far away the pumper comes from, how far it goes. */
	private static final double GIRO = 190, VIA = 130;

	/** Whether somebody can stand on a column, for who looks for a place in a square. */
	public static boolean siSta(CityRepository.Loaded data, int x, int z) {
		return libero(data, x, z) && it.trapanimafia.world.live.OpenGround.free(data.data(), data.index(), x, z, it.trapanimafia.world.live.OpenGround.Where.PEOPLE);
	}

	/** Where a truck draws up near a place: x, z, yaw, by the kerb of the nearest street, if it is so many decimetres wide; or null. */
	public static double[] accosto(CityRepository.Loaded data, int x, int z, double within, int wide) {
		var hit = via(data, x, z, within);
		double[] park = hit == null || hit.road().widthDm() < wide ? null : RoadWalk.park(hit.road(), hit.x(), hit.z());
		return park == null ? null : new double[] {park[0], park[1], park[2]};
	}

	/** Beside the road nearest to a place, where a board can stand: x, z and the way it looks, towards the road; or null. */
	public static int[] accantoAllaStrada(CityRepository.Loaded data, int x, int z, double within) {
		var hit = via(data, x, z, within);
		if (hit == null) {
			return null;
		}
		double dx = x - hit.x(), dz = z - hit.z(), far = Math.max(1e-6, Math.hypot(dx, dz)), wide = hit.road().widthDm() / 20.0;
		for (double out = wide + 2.2; out < wide + 8; out += 1) {
			for (int side = 1; side >= -1; side -= 2) { // towards the place, or else across the road
				int bx = (int) Math.floor(hit.x() + 0.5 + dx / far * out * side), bz = (int) Math.floor(hit.z() + 0.5 + dz / far * out * side);
				if (libero(data, bx, bz) && via(data, bx, bz, wide + 1.2) == null) {
					int[] w = quattro(-dx * side, -dz * side);
					return new int[] {bx, bz, w[0] > 0 ? 1 : w[0] < 0 ? 3 : w[1] > 0 ? 2 : 0};
				}
			}
		}
		return null;
	}

	/** The unit step to the right of who looks out from it. */
	int px() {
		return -wz;
	}

	int pz() {
		return wx;
	}

	/** The same with the branch as high as this tree has it. */
	public Posto alto(int up) {
		return new Posto(caso, x, z, wx, wz, stop, corsia, up, cima, arrivo, partenza, via, casa);
	}

	/** Looks for one near a point; null where there is none. {@code from} where the station is. */
	public static Posto cerca(CityRepository.Loaded data, Caso caso, double x, double z, int[] from, long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		List<int[]> some = switch (caso.dove) {
			case ALBERO -> alberi(data, x, z);
			case PORTA -> porte(data, x, z, caso == Caso.ASCENSORE ? 13 : caso == Caso.CORNICIONE || caso == Caso.APPARTAMENTO || caso == Caso.CREPA ? 7 : 0, caso == Caso.CREPA);
			case STRADA -> bordi(data, x, z, rng);
			case MOLO -> bordi(data, x, z, rng).stream().filter(t -> mare(data, t[0], t[1])).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
			case CAMPO -> campi(data, x, z, 1, rng);
			case RIVA -> rive(data, x, z, rng);
		};
		for (int k = 0; k < (caso == Caso.APPARTAMENTO ? 40 : caso.dove == Caso.Dove.CAMPO || caso.dove == Caso.Dove.RIVA ? 30 : 14) && !some.isEmpty(); k++) {
			int[] t = some.remove(rng.nextInt(some.size()));
			Posto p = presso(data, caso, t[0], t[1], t[2], from, rng);
			if (p != null) {
				return p;
			}
		}
		return null;
	}

	/** The nearest street cars go along, with a name or without; the name is empty for these. Null when none is so near. */
	public static StreetHit via(CityRepository.Loaded data, double x, double z, double within) {
		StreetHit best = null;
		int r = (int) Math.ceil(within);
		for (int k : data.index().roads((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
			Road road = data.data().roads().get(k);
			if (!RouteFinder.drivable(road)) {
				continue;
			}
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, dx = l.x(s) / 10.0 - ax, dz = l.z(s) / 10.0 - az, len = dx * dx + dz * dz;
				double t = len == 0 ? 0 : Math.clamp(((x - ax) * dx + (z - az) * dz) / len, 0, 1), qx = ax + t * dx, qz = az + t * dz, d = Math.hypot(qx - x, qz - z);
				if (d <= within && (best == null || d < best.distance())) {
					String name = data.data().string(road.name());
					best = new StreetHit(name == null ? "" : name, d, (int) Math.floor(qx), (int) Math.floor(qz), road);
				}
			}
		}
		return best;
	}

	private static boolean giusto(double x, double z, double px, double pz) {
		double far = Math.hypot(px - x, pz - z);
		return far >= VICINO && far <= LONTANO;
	}

	private static List<int[]> alberi(CityRepository.Loaded data, double x, double z) {
		List<int[]> out = new ArrayList<>();
		int r = (int) LONTANO;
		for (int t : data.index().trees((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
			Tree tree = data.data().trees().get(t);
			if (giusto(x, z, tree.blockX(), tree.blockZ())) {
				out.add(new int[] {tree.blockX(), tree.blockZ(), 0, 0});
			}
		}
		return out;
	}

	/** The doors about of the houses at least so high, with how high they are. */
	private static List<int[]> porte(CityRepository.Loaded data, double x, double z, int atLeast, boolean houses) {
		List<int[]> out = new ArrayList<>();
		int r = (int) LONTANO;
		for (int b : data.index().buildings((int) x - r, (int) z - r, (int) x + r, (int) z + r)) {
			Building house = data.data().buildings().get(b);
			if (house.osmRef() == Spianate.CASERMA_MILO) {
				continue; // they are there already
			}
			if (houses && Dissesto.protetto(house.kind())) {
				continue; // never a church, a school, a monument, a place where people are cared for
			}
			for (int k = 0; k < house.lots().size(); k++) {
				Lot lot = house.lots().get(k);
				int high = house.lotHeight(k);
				if (lot.doorX() != Integer.MIN_VALUE && high >= atLeast && giusto(x, z, lot.doorX(), lot.doorZ())) {
					out.add(new int[] {lot.doorX(), lot.doorZ(), high, 0});
				}
			}
		}
		return out;
	}

	private static List<int[]> bordi(CityRepository.Loaded data, double x, double z, SplittableRandom rng) {
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < 24; k++) {
			double a = rng.nextDouble() * Math.PI * 2, far = VICINO + 6 + rng.nextDouble() * (LONTANO - VICINO - 12);
			double px = x + Math.cos(a) * far, pz = z + Math.sin(a) * far;
			StreetHit hit = via(data, px, pz, 24);
			double[] at = hit == null ? null : RoadWalk.park(hit.road(), (int) Math.floor(px), (int) Math.floor(pz));
			if (at != null && giusto(x, z, at[0], at[1])) {
				out.add(new int[] {(int) Math.floor(at[0]), (int) Math.floor(at[1]), 0, 0});
			}
		}
		return out;
	}

	/** Whether the sea is within a hundred steps. */
	private static boolean mare(CityRepository.Loaded data, int x, int z) {
		for (int far = 24; far <= 104; far += 20) {
			for (int k = 0; k < 12; k++) {
				int px = (int) (x + Math.cos(k * Math.PI / 6) * far), pz = (int) (z + Math.sin(k * Math.PI / 6) * far);
				if (data.data().inRegion(px, pz) && !data.data().landMask().isLand(px, pz)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether the ground is earth or grass: a field, a meadow, a garden, or the open country round a town. */
	public static boolean terra(CityRepository.Loaded data, int x, int z) {
		it.trapanimafia.world.city.CityEnums.AreaKind kind = null;
		for (int a : data.index().areas(x, z, x, z)) {
			var area = data.data().areas().get(a);
			if (area.shape().containsBlock(x, z) && (kind == null || area.kind().ordinal() > kind.ordinal())) {
				kind = area.kind();
			}
		}
		return kind == null ? !data.data().city() && !it.trapanimafia.world.gen.Abitato.of(data.data()).town(x, z) : switch (kind) {
			case FARMLAND, MEADOW, GRASS, SCRUB, PARK, GARDEN -> true;
			default -> kind.grove();
		};
	}

	/** Level open ground, not a street, near enough to one: {@code wide} steps free all round. */
	private static List<int[]> campi(CityRepository.Loaded data, double x, double z, int wide, SplittableRandom rng) {
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < 260 && out.size() < 30; k++) {
			double a = rng.nextDouble() * Math.PI * 2, far = VICINO + 4 + rng.nextDouble() * (LONTANO - VICINO - 6);
			int px = (int) (x + Math.cos(a) * far), pz = (int) (z + Math.sin(a) * far);
			StreetHit hit = via(data, px, pz, CAMPO);
			if (hit != null && terra(data, px, pz) && hit.distance() > hit.road().widthDm() / 20.0 + 3 + wide && it.trapanimafia.world.live.OpenGround.level(data.data(), data.index(), px - wide, pz - wide, px + wide + 1, pz + wide + 1, it.trapanimafia.world.live.OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE) {
				out.add(new int[] {px, pz, 0, 0});
			}
		}
		return out;
	}

	/** Whether there is sea at a column, as the map has it. */
	public static boolean mareQui(CityRepository.Loaded data, int x, int z) {
		return data.data().inRegion(x, z) && !data.data().landMask().isLand(x, z);
	}

	/** The shore: ground low over the water, with the water within some steps, and a street behind it. */
	private static List<int[]> rive(CityRepository.Loaded data, double x, double z, SplittableRandom rng) {
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < 500 && out.size() < 30; k++) {
			double a = rng.nextDouble() * Math.PI * 2, far = VICINO + rng.nextDouble() * (LONTANO - VICINO);
			int px = (int) (x + Math.cos(a) * far), pz = (int) (z + Math.sin(a) * far);
			if (!libero(data, px, pz) || CityTerrain.standY(px, pz) > it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y + 4) {
				continue;
			}
			boolean wet = false, near = false;
			for (int n = 0; n < 16; n++) {
				double b = n * Math.PI / 8;
				wet |= mareQui(data, (int) (px + Math.cos(b) * 6), (int) (pz + Math.sin(b) * 6));
				near |= mareQui(data, (int) (px + Math.cos(b) * 2), (int) (pz + Math.sin(b) * 2));
			}
			StreetHit hit = !wet || near ? null : via(data, px, pz, SPIAGGIA);
			if (hit != null && hit.distance() > hit.road().widthDm() / 20.0 + 1.5) {
				out.add(new int[] {px, pz, 0, 0});
			}
		}
		return out;
	}

	/** One of the four ways, the nearest to a direction. */
	static int[] quattro(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? new int[] {dx > 0 ? 1 : -1, 0} : new int[] {0, dz > 0 ? 1 : -1};
	}

	private static Posto presso(CityRepository.Loaded data, Caso caso, int x, int z, int high, int[] from, SplittableRandom rng) {
		int ox = x, oz = z, wx = 0, wz = 0;
		if (caso.dove == Caso.Dove.PORTA) {
			int[] out = CityTerrain.doorSide(data.data(), data.index(), x, z);
			if (out == null) {
				return null;
			}
			wx = out[0] - x;
			wz = out[1] - z;
			ox = out[0];
			oz = out[1];
		}
		StreetHit hit = via(data, ox + 0.5, oz + 0.5, caso.dove == Caso.Dove.CAMPO ? CAMPO : caso.dove == Caso.Dove.RIVA ? SPIAGGIA : STRADA);
		if (hit == null) {
			return null;
		}
		Road road = hit.road();
		if (road.widthDm() < STRETTA) {
			return null;
		}
		double[] park = RoadWalk.park(road, ox, oz);
		if (park == null || Math.abs(CityTerrain.streetY((int) Math.floor(park[0]), (int) Math.floor(park[1])) - CityTerrain.streetY(ox, oz)) > (caso.dove == Caso.Dove.CAMPO ? 3 : caso.dove == Caso.Dove.RIVA ? 4 : 1)) {
			return null;
		}
		if (caso.dove != Caso.Dove.PORTA) {
			// from the tree out to the street; from the kerb back to the pavement
			double sx = -park[4], sz = park[3];
			int[] w = caso.dove.bordo() ? quattro(sx, sz) : quattro(park[0] - x, park[1] - z);
			wx = w[0];
			wz = w[1];
		}
		if ((caso == Caso.GATTO || caso == Caso.SCIAME) && (!libero(data, x + wx, z + wz) || !libero(data, x + 2 * wx, z + 2 * wz))) {
			return null;
		}
		// it stops a little before the thing, so that who works has room; before a door it stops beside it
		boolean reaches = Opera.braccio(caso.mezzi.getFirst()) != null;
		double before = reaches ? 5.5 : caso.dove == Caso.Dove.PORTA && road.widthDm() > 90 ? 1.5 : 8.5;
		double axisX = park[0] + park[4] * scarto(road), axisZ = park[1] - park[3] * scarto(road);
		List<double[]> way = strada(data, axisX, axisZ, from, rng);
		if (way.size() < 2) {
			return null;
		}
		way = accorcia(way, before);
		double[] a = way.get(way.size() - 2), b = way.getLast();
		double hx = b[0] - a[0], hz = b[1] - a[1], n = Math.max(1e-6, Math.hypot(hx, hz));
		hx /= n;
		hz /= n;
		List<double[]> away = new ArrayList<>();
		for (int s = 0; s <= VIA; s += 6) {
			double[] at = RoadWalk.along(road, b[0], b[1], hx, hz, s);
			away.add(new double[] {at[0], at[1]});
		}
		Posto p = new Posto(caso, x, z, wx, wz, new double[] {b[0], b[1], hx, hz}, Math.clamp(road.widthDm() / 20.0 - 1.6, 0.3, 1.6), 2, high, way, away, hit.name(), null);
		for (int k = 0; k < caso.squadra(); k++) { // the crew has room to stand
			int[] at = Scena.squadra(p, k);
			if (!libero(data, at[0], at[1])) {
				return null;
			}
		}
		if (caso.dove == Caso.Dove.CAMPO && !piatto(data, p)) {
			return null;
		}
		if (caso == Caso.MARE && SoccorsoMare.di((qx, qz) -> mareQui(data, qx, qz), x, z, seme(x, z)) == null) {
			return null; // no way out to sea
		}
		if (caso == Caso.FONDALE && RicercaFondo.di(fondo(data), x, z, seme(x, z)) == null) {
			return null; // too shallow, or too deep
		}
		if (caso == Caso.DISPERSO && Ricerca.di(suolo(data), x + 2 * wx, z + 2 * wz, wx, wz, seme(x, z)) == null) {
			return null; // nowhere to get lost
		}
		if (caso == Caso.APPARTAMENTO) { // last, for the house has to be worked out
			Appartamento flat = Appartamento.di(data, x, z, wx, wz, rng);
			if (flat == null) {
				return null;
			}
			p = new Posto(caso, x, z, wx, wz, p.stop, p.corsia, 2, high, way, away, p.via, flat);
		}
		return reaches && !arriva(p) ? null : p;
	}

	/** How deep the sea is at a column as the map has it, in blocks; 0 on land. */
	static RicercaFondo.Fondo fondo(CityRepository.Loaded data) {
		return (x, z) -> mareQui(data, x, z) ? it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y - CityTerrain.fondale(data.data(), x, z, -60) : 0;
	}

	/** The ground as the map has it, for who looks for a trail. */
	static Ricerca.Suolo suolo(CityRepository.Loaded data) {
		return new Ricerca.Suolo() {
			@Override
			public int y(int x, int z) {
				return libero(data, x, z) ? CityTerrain.standY(x, z) : Ricerca.NO;
			}

			@Override
			public boolean fuorimano(int x, int z) {
				return Posto.fuorimano(data, x, z);
			}
		};
	}

	/** On earth, and with no street cars go along within some steps. */
	static boolean fuorimano(CityRepository.Loaded data, int x, int z) {
		return data.data().inRegion(x, z) && terra(data, x, z) && via(data, x, z, 10) == null;
	}

	/** The same trail from the same place. */
	static long seme(int x, int z) {
		return x * 0x9E3779B97F4A7C15L ^ z * 0x5DEECE66DL;
	}

	/** Whether the ground is level under the well, the mud or the net: from its point they go to the right and towards the street, three by three the mud. */
	private static boolean piatto(CityRepository.Loaded data, Posto p) {
		int wide = p.caso == Caso.CAVALLO ? 3 : 2, deep = p.caso == Caso.RICCIO || p.caso == Caso.DISPERSO ? 1 : wide, y = CityTerrain.standY(p.x, p.z);
		for (int i = 0; i < wide; i++) {
			for (int j = 0; j < deep; j++) {
				int cx = p.x + i * p.px() + j * p.wx, cz = p.z + i * p.pz() + j * p.wz;
				if (CityTerrain.standY(cx, cz) != y || !libero(data, cx, cz)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether the ladder or the crane of the first truck gets up there from where it stops. */
	private static boolean arriva(Posto p) {
		double[] stop = Convoglio.sosta(p, 0), to = Scena.mira(p);
		Opera o = Opera.verso(p.caso().mezzi.getFirst(), stop[0], CityTerrain.streetStandY(stop[0], stop[1]), stop[1], (float) stop[2], to[0], to[1], to[2], 0);
		return o.allunga() < 1 && o.alza() < 75.9;
	}

	/** How far from the middle of the street RoadWalk.park has put who parks. */
	private static double scarto(Road road) {
		return Math.max(0, Math.max(2.2, road.widthDm() / 20.0) - 1.4);
	}

	public static boolean libero(CityRepository.Loaded data, int x, int z) {
		return CityTerrain.land(data, x, z) && !CityTerrain.built(data.data(), data.index(), x, z);
	}

	/** The streets from some way off to a point on the middle of a street: from the side of the station if there is a way, else from another. */
	public static List<double[]> strada(CityRepository.Loaded data, double x, double z, int[] from, SplittableRandom rng) {
		double side = Math.atan2(from[1] - z, from[0] - x), near = Math.hypot(from[0] - x, from[1] - z);
		List<double[]> best = List.of();
		for (int k = 0; k < 8; k++) {
			double a = side + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 4, far = Math.min(GIRO, Math.max(90, near));
			int fx = (int) (x + Math.cos(a) * far), fz = (int) (z + Math.sin(a) * far);
			List<double[]> way = new ArrayList<>(RouteFinder.drive(data.data(), data.index(), fx, fz, (int) Math.floor(x), (int) Math.floor(z)));
			if (way.size() < 2) {
				continue;
			}
			arriva(way, x, z);
			double long_ = RouteFinder.length(way);
			if (long_ >= 70 && long_ <= 620) {
				return way;
			}
			if (long_ > 40 && (best.isEmpty() || long_ > RouteFinder.length(best)) && long_ <= 620) {
				best = way;
			}
		}
		return best;
	}

	/** Makes a way that ends at the nearest bend of the map end at the point itself. */
	public static void arriva(List<double[]> way, double x, double z) {
		while (way.size() > 2) {
			double[] a = way.get(way.size() - 2), b = way.getLast();
			double sx = b[0] - a[0], sz = b[1] - a[1], len = sx * sx + sz * sz, t = len < 1e-9 ? 1 : ((x - a[0]) * sx + (z - a[1]) * sz) / len;
			double off = Math.hypot(a[0] + sx * Math.clamp(t, 0, 1) - x, a[1] + sz * Math.clamp(t, 0, 1) - z);
			if (off < 2.5 && t < 1) {
				way.removeLast();
				if (t > 0.02) {
					break;
				}
			} else {
				break;
			}
		}
		way.add(new double[] {x, z});
	}

	/** A way cut so many blocks before its end. */
	public static List<double[]> accorcia(List<double[]> way, double by) {
		List<double[]> out = new ArrayList<>(way);
		double left = by;
		while (out.size() > 2) {
			double[] a = out.get(out.size() - 2), b = out.getLast();
			double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (d > left + 0.5) {
				out.set(out.size() - 1, new double[] {b[0] + (a[0] - b[0]) * left / d, b[1] + (a[1] - b[1]) * left / d});
				return out;
			}
			left -= d;
			out.removeLast();
		}
		return out;
	}
}
