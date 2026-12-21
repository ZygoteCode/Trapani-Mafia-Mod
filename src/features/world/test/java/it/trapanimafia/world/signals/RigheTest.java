package it.trapanimafia.world.signals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Viali;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The paint of the streets (ST-06) and the avenues of two carriageways (Viali): Via Fardella as in its photographs. */
class RigheTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() {
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		data = city.data();
		index = city.index();
	}

	/** How far a point is from the piece of line in a column, as its model draws it. */
	private static double distance(Righe.Piece p, double x, double z) {
		double[] w = Righe.way(p.alongX(), p.angle());
		double off = (2 * p.place() - 7) / 16.0, a = Math.toRadians(p.angle() * 7.5), half = 0.5 / Math.max(Math.cos(a), Math.sin(a));
		double dx = x - p.x() - 0.5 - w[2] * off, dz = z - p.z() - 0.5 - w[3] * off, t = Math.clamp(dx * w[0] + dz * w[1], -half, half);
		return Math.hypot(dx - w[0] * t, dz - w[1] * t);
	}

	/** The line of the stalls of Via Fardella, turned six degrees from the blocks, is one straight line. */
	@Test
	void theLinesAreStraightWhateverTheStreet() {
		int points = 0, off = 0;
		double worst = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road road = data.roads().get(r);
			if (road.name() < 0 || !data.string(road.name()).equals("Via Giovanbattista Fardella") || !Viali.of(data).carriageway(r)) {
				continue;
			}
			Polyline2 l = road.line();
			double ax = l.x(0) / 10.0, az = l.z(0) / 10.0, ux = l.x(1) / 10.0 - ax, uz = l.z(1) / 10.0 - az, len = Math.hypot(ux, uz);
			ux /= len;
			uz /= len;
			double at = road.widthDm() / 20.0 - Righe.PARKING;
			Collection<Righe.Piece> pieces = Righe.in(data, index, (int) Math.min(ax, ax + ux * len) - 6, (int) Math.min(az, az + uz * len) - 6, (int) Math.max(ax, ax + ux * len) + 6, (int) Math.max(az, az + uz * len) + 6);
			List<Righe.Piece> blue = pieces.stream().filter(p -> p.paint() == Righe.Paint.BLUE).toList();
			for (double t = 2; t < len - 2; t += 0.5) {
				double x = ax + ux * t - uz * at, z = az + uz * t + ux * at;
				double d = blue.stream().filter(p -> Math.abs(p.x() - x) < 2 && Math.abs(p.z() - z) < 2).mapToDouble(p -> distance(p, x, z)).min().orElse(9);
				if (d < 1) { // not where another street comes in
					points++;
					worst = Math.max(worst, d);
					off += d > 0.1 ? 1 : 0;
				}
			}
		}
		System.out.printf("strisce blu di Via Fardella: %d punti, il più lontano dalla riga %.2f, oltre 10 cm %d%n", points, worst, off);
		assertTrue(points > 600, "points of the line: " + points);
		assertTrue(off < points * 0.03, "off the line: " + off + " of " + points);
	}

	/** The cycle lane of the traffic plan (phase 19 [UL-46]): along both carriageways, in one piece between a street and the next, clear of the stalls and of the cars. */
	@Test
	void theCycleLaneOfTheAvenue() {
		int blocks = 0, covered = 0, bikes = 0, wrong = 0, streets = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			if (!Righe.cycleLane(data, r)) {
				continue;
			}
			streets++;
			Road road = data.roads().get(r);
			Polyline2 l = road.line();
			double across = Righe.cyclePath(data, r);
			assertTrue(road.widthDm() / 20.0 - Righe.PARKING - across - Righe.CYCLE_WIDE / 2 > 0.2, "room for a door that opens");
			Righe.cycle = true;
			double cars = Righe.lane(data, r);
			Righe.cycle = false;
			assertTrue(cars + 0.95 < across - Righe.CYCLE_WIDE / 2, "the cars keep out of it: " + cars + " and " + across);
			assertTrue(cars - 0.95 > -road.widthDm() / 20.0, "and off the reservation");
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				ux /= len;
				uz /= len;
				int x0 = (int) Math.min(ax, ax + ux * len) - 6, z0 = (int) Math.min(az, az + uz * len) - 6, x1 = (int) Math.max(ax, ax + ux * len) + 6, z1 = (int) Math.max(az, az + uz * len) + 6;
				List<Righe.Piece> red = Righe.in(data, index, x0, z0, x1, z1, true).stream().filter(p -> p.paint() == Righe.Paint.CYCLE || p.paint() == Righe.Paint.BIKE || p.paint() == Righe.Paint.BIKE_BACK).toList();
				assertEquals(0, Righe.in(data, index, x0, z0, x1, z1, false).stream().filter(p -> p.paint().ordinal() >= Righe.Paint.CYCLE.ordinal()).count(), "none without the plan");
				for (double t = 1; t < len - 1; t += 1) {
					double x = ax + ux * t - uz * across, z = az + uz * t + ux * across;
					blocks++;
					covered += red.stream().anyMatch(p -> Math.abs(p.x() - x) < 2 && Math.abs(p.z() - z) < 2 && distance(p, x, z) < 0.12) ? 1 : 0;
				}
				for (Righe.Piece p : red) {
					// those of the other carriageway go the other way
					double px = p.x() + 0.5 - ax, pz = p.z() + 0.5 - az, along = px * ux + pz * uz;
					if (p.paint() != Righe.Paint.CYCLE && along > 0 && along < len && Math.abs(-px * uz + pz * ux - across) < 1) {
						bikes++;
						double[] w = Righe.way(p.alongX(), p.angle());
						wrong += (w[0] * ux + w[1] * uz > 0) == (p.paint() == Righe.Paint.BIKE) ? 0 : 1;
					}
				}
			}
		}
		System.out.printf("pista ciclabile di Via Fardella: %d tratti, %d metri su %d, %d biciclette%n", streets, covered, blocks, bikes);
		assertTrue(streets >= 6 && blocks > 2000, "both carriageways: " + streets + " stretches, " + blocks + " m");
		assertTrue(covered > blocks * 0.6, "painted but for the crossings: " + covered + " of " + blocks);
		assertTrue(bikes > blocks / 60, "bicycles: " + bikes);
		assertEquals(0, wrong, "every bicycle upright for who rides");
	}

	@Test
	void everyCrossingHasItsStripes() {
		int with = 0, stripes = 0, all = 0;
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			int x = (int) Math.floor(c.x()), z = (int) Math.floor(c.z());
			long n = Righe.in(data, index, x - 8, z - 8, x + 8, z + 8).stream().filter(p -> p.paint() == Righe.Paint.STRIPE).count();
			all++;
			with += n >= 8 ? 1 : 0;
			stripes += n;
		}
		System.out.println("strisce pedonali: " + with + " di " + all + " dipinte, " + stripes / Math.max(1, with) + " pezzi l'una");
		assertTrue(with > all * 0.6, "crossings with their stripes (on the setts there are none): " + with + " of " + all);
	}

	/** Via Fardella: two carriageways nine metres wide, four metres of reservation, the beds in the middle of it. */
	@Test
	void theAvenuesHaveTheirReservation() {
		Viali avenues = Viali.of(data);
		double length = 0;
		int beds = 0, narrow = 0;
		for (int r : avenues.carriageways()) {
			Road road = data.roads().get(r);
			if (!data.string(road.name()).equals("Via Giovanbattista Fardella")) {
				continue;
			}
			length += road.line().lengthMetres();
			assertTrue(road.widthDm() >= 88 && road.widthDm() <= 100, "a carriageway of " + road.widthDm() / 10.0 + " m");
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				for (double t = 2; t < len; t += 6) {
					// the reservation is on the left of those who drive
					double half = road.widthDm() / 20.0 + 2, x = ax + ux / len * t + uz / len * half, z = az + uz / len * t - ux / len * half;
					Viali.Place p = avenues.at((int) Math.floor(x), (int) Math.floor(z));
					beds += p != null && p.bed() ? 1 : 0;
					narrow += p != null && (p.half() < 1.5 || p.half() > 3.2) ? 1 : 0;
				}
			}
		}
		System.out.printf("Via Fardella: %.0f m di carreggiate, %d punti nell'aiuola, %d dove è stretta o larga%n", length, beds, narrow);
		assertTrue(length > 2500 && beds > 300 && narrow < beds / 5, length + " m, beds " + beds + ", narrow " + narrow);
	}

	/** The car parks have their stalls: whole within the park, none over another, along lanes wide enough to come out of them. */
	@Test
	void theCarParksHaveTheirStalls() {
		int all = 0;
		List<Parcheggi.Lot> lots = Parcheggi.of(data, index);
		for (Parcheggi.Lot lot : lots) {
			all += lot.stalls().size();
			List<Parcheggi.Stall> stalls = lot.stalls();
			for (int i = 0; i < stalls.size(); i++) {
				Parcheggi.Stall s = stalls.get(i);
				assertTrue(data.areas().get(lot.area()).shape().contains(s.x() * 10, s.z() * 10));
				for (int j = i + 1; j < stalls.size(); j++) {
					Parcheggi.Stall o = stalls.get(j);
					double along = Math.abs((o.x() - s.x()) * s.ux() + (o.z() - s.z()) * s.uz()), across = Math.abs(-(o.x() - s.x()) * s.uz() + (o.z() - s.z()) * s.ux());
					assertTrue(along > Parcheggi.DEEP - 0.01 || across > Parcheggi.WIDE - 0.01, "two stalls in one place, at " + s.x() + ", " + s.z());
				}
			}
		}
		double hectares = 0;
		for (Parcheggi.Lot lot : lots) {
			hectares += data.areas().get(lot.area()).shape().areaSquareMetres() / 10_000;
		}
		System.out.printf("parcheggi: %d con %d stalli su %.1f ettari, uno ogni %.0f metri quadri%n", lots.size(), all, hectares, hectares * 10_000 / all);
		assertTrue(lots.size() > 90 && all > 3000, lots.size() + " car parks, " + all + " stalls");
		Parcheggi.Lot large = lots.stream().max(java.util.Comparator.comparingInt(l -> l.stalls().size())).orElseThrow();
		Parcheggi.Stall s = large.stalls().get(large.stalls().size() / 2);
		int x = (int) s.x(), z = (int) s.z();
		assertTrue(Righe.in(data, index, x - 8, z - 8, x + 8, z + 8).stream().filter(p -> p.paint() == Righe.Paint.WHITE).count() > 20, "the lines of the stalls");
	}

	/** Where a bus stops the street has its yellow box, and nothing else is painted in it. */
	@Test
	void theBusStopsHaveTheirBox() {
		int with = 0, all = 0;
		for (BusStops.Zone s : BusStops.zones(data, index)) {
			double cx = s.x() + s.ux() * BusStops.Zone.LONG / 2 + s.nx() * 1.3, cz = s.z() + s.uz() * BusStops.Zone.LONG / 2 + s.nz() * 1.3;
			Collection<Righe.Piece> near = Righe.in(data, index, (int) cx - 12, (int) cz - 12, (int) cx + 12, (int) cz + 12);
			all++;
			with += near.stream().filter(p -> p.paint() == Righe.Paint.YELLOW && s.holds(p.x() + 0.5, p.z() + 0.5, 0.8)).count() >= 12 ? 1 : 0;
			for (Righe.Piece p : near) {
				assertTrue(p.paint() == Righe.Paint.YELLOW || p.paint() == Righe.Paint.STRIPE || p.paint() == Righe.Paint.RED_STRIPE || !s.holds(p.x() + 0.5, p.z() + 0.5, -0.6), "a " + p.paint() + " line where the bus stops, at " + p.x() + ", " + p.z());
			}
		}
		System.out.println("fermate con il riquadro giallo: " + with + " di " + all);
		assertTrue(with > all / 2, with + " of " + all);
	}

	/** Every state of the paint has its model, and the angle of the model is the one of the plan. */
	@Test
	void theModelsAreThoseOfThePlan() throws Exception {
		Path assets = Path.of("src/features/world/main/resources/assets/trapani_mafia");
		List<String> missing = new ArrayList<>();
		for (String name : new String[] {"riga_bianca", "riga_blu", "riga_gialla", "striscia_bianca"}) {
			JsonObject variants = JsonParser.parseString(Files.readString(assets.resolve("blockstates/" + name + ".json"))).getAsJsonObject().getAsJsonObject("variants");
			assertEquals(2 * 12 * 8, variants.size(), name);
			for (var v : variants.entrySet()) {
				String ref = v.getValue().getAsJsonObject().get("model").getAsString();
				if (!Files.exists(assets.resolve("models/" + ref.substring(ref.indexOf(':') + 1) + ".json"))) {
					missing.add(ref);
				}
			}
		}
		assertTrue(missing.isEmpty(), "models: " + missing);
		JsonObject e = JsonParser.parseString(Files.readString(assets.resolve("models/block/segnaletica/riga_2_5.json"))).getAsJsonObject().getAsJsonArray("elements").get(0).getAsJsonObject();
		assertEquals(15, e.getAsJsonObject("rotation").get("angle").getAsDouble(), 1e-9);
		assertEquals(8 + 2 * 5 - 7 - 1, e.getAsJsonArray("from").get(0).getAsDouble(), 1e-9);
	}
}
