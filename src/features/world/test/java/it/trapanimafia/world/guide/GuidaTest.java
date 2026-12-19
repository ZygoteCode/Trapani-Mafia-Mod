package it.trapanimafia.world.guide;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.Polygon2;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Atlante and the guide of the town (NC-11, NC-96). */
class GuidaTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() {
		city = CityRepository.get();
		assertNotNull(city, "city data");
	}

	private static List<Guida.Found> search(String q) {
		return Guida.search(city, q, -300, 150, "it_it", k -> ModLang.raw(ModLang.ITALIAN, k), 12);
	}

	private static String first(String q) {
		List<Guida.Found> f = search(q);
		return f.isEmpty() ? null : f.getFirst().id();
	}

	/** Every place of the Atlante is where the map has it, and is told in the three languages in a couple of lines. */
	@Test
	void everyPlaceOfTheAtlanteIsOnTheMap() {
		List<Atlante.Meta> all = Atlante.all();
		assertTrue(all.size() >= 50, all.size() + " places");
		Set<String> ids = new HashSet<>();
		List<String> wrong = new ArrayList<>();
		for (Atlante.Meta m : all) {
			assertTrue(ids.add(m.id()), "twice: " + m.id());
			for (String l : List.of("it_it", "en_us", "scn_it")) {
				assertFalse(m.name(l).isBlank(), m.id() + " has no name in " + l);
				int n = m.text(l).length();
				if (n < 60 || n > 235) {
					wrong.add(m.id() + " " + l + ": " + n + " letters");
				}
			}
			assertTrue(m.url().startsWith("https://"), m.id() + " has no source");
			assertTrue(city.data().inRegion(m.x(), m.z()), m.id() + " is off the map");
			if (m.landmark() == Landmark.NONE && m.inData() != null) {
				double d = nearest(m.inData(), m.x(), m.z());
				if (d > 70) {
					wrong.add(m.id() + ": «" + m.inData() + "» is " + (int) d + " m away");
				}
			}
		}
		assertTrue(wrong.isEmpty(), wrong.toString());
	}

	/** How far the nearest thing with a name is. */
	private static double nearest(String name, int x, int z) {
		CityData d = city.data();
		double best = Double.MAX_VALUE;
		for (var p : d.pois()) {
			if (name.equals(d.string(p.name()))) {
				best = Math.min(best, Math.hypot(p.blockX() - x, p.blockZ() - z));
			}
		}
		for (var b : d.buildings()) {
			if (name.equals(d.string(b.name()))) {
				best = Math.min(best, to(b.shape(), x, z));
			}
		}
		for (var a : d.areas()) {
			if (name.equals(d.string(a.name()))) {
				best = Math.min(best, to(a.shape(), x, z));
			}
		}
		for (var r : d.roads()) {
			if (name.equals(d.string(r.name()))) {
				best = Math.min(best, r.line().distance(x * 10, z * 10) / 10);
			}
		}
		return best;
	}

	private static double to(Polygon2 shape, int x, int z) {
		return shape.containsBlock(x, z) ? 0 : shape.distanceToEdge(x * 10, z * 10) / 10;
	}

	@Test
	void findingThingsByName() {
		assertEquals("meta:colombaia", first("colombaia"));
		assertEquals("meta:torre_di_ligny", first("ligny"));
		assertEquals("meta:colombaia", first("Culummara"), "in Sicilian too");
		assertTrue(first("fardella 159").startsWith("civico:Via Giovanbattista Fardella"), first("fardella 159"));
		assertEquals("via:Via Torrearsa", first("torrearsa"));
		assertEquals("quartiere:Raganzili", first("raganzili"));
		// the quarter and the page of the Atlante about it are one answer
		assertEquals("meta:xitta", first("xitta"));
		assertFalse(search("xitta").stream().anyMatch(f -> f.id().equals("quartiere:Xitta")));
		List<Guida.Found> pharmacies = search("farmacia");
		assertTrue(pharmacies.stream().filter(f -> f.poi() == PoiKind.PHARMACY).count() >= 5, "by what they are: " + pharmacies);
		assertTrue(search("qwertyuiop").isEmpty());
		// accents, apostrophes and capitals are forgiven
		assertEquals(first("sant'agostino"), first("SANT AGOSTINO"));
	}

	/** What the favourites remember is found again, at the same place. */
	@Test
	void favouritesAreFoundAgain() {
		int n = 0;
		for (String q : List.of("farmacia", "colombaia", "torrearsa", "garibaldi", "xitta", "museo", "fardella 20", "piazza vittorio", "panificio", "poste")) {
			for (Guida.Found f : search(q)) {
				Guida.Found again = Guida.byId(city, f.id(), "it_it");
				assertNotNull(again, f.id());
				assertEquals(f.x() + "," + f.z(), again.x() + "," + again.z(), f.id());
				assertTrue(f.command().startsWith("trapani vai "), f.command());
				n++;
			}
		}
		assertTrue(n > 40, n + " things found");
	}

	/** One arrives in the street before a door, not inside a house. */
	@Test
	void placesAreReachedFromTheStreet() {
		int inside = 0, all = 0;
		for (Guida.Category c : Guida.Category.values()) {
			for (Guida.Found f : Guida.near(city, c, -300, 150, "it_it", 60)) {
				all++;
				inside += f.meta() == null && it.trapanimafia.world.CityTerrain.built(city.data(), city.index(), f.x(), f.z()) ? 1 : 0;
			}
		}
		System.out.println(all + " places, " + inside + " reached inside a building");
		assertTrue(inside <= all / 12, inside + " of " + all);
	}

	@Test
	void theHoursOfTheTown() {
		long monday = 7, sunday = 13;
		assertTrue(Orari.open(PoiKind.BAR, monday, 7));
		assertFalse(Orari.open(PoiKind.CLOTHES, monday, 14.5), "the controra");
		assertTrue(Orari.open(PoiKind.CLOTHES, monday, 18));
		assertFalse(Orari.open(PoiKind.CLOTHES, sunday, 10));
		assertTrue(Orari.open(PoiKind.PUB, monday, 1), "the night of the day before");
		assertFalse(Orari.open(PoiKind.PUB, monday, 3));
		assertTrue(Orari.open(PoiKind.FOUNTAIN, monday, 3), "a fountain is always there");
		assertEquals(16.5, Orari.next(PoiKind.CLOTHES, monday, 14.5));
		assertEquals("16:30", Orari.clock(16.5));
		for (PoiKind k : PoiKind.values()) {
			for (long d = 0; d < 28; d++) {
				double[] h = Orari.of(k, d);
				for (int i = 1; h != null && i < h.length; i++) {
					assertTrue(h[i] > h[i - 1], k + " on day " + d);
				}
			}
		}
		// at ten in the morning of a Tuesday the town is open, at three in the night nearly nothing is
		int day = Guida.open(city, -300, 150, 8, 10, 600, 400).size(), night = Guida.open(city, -300, 150, 8, 3, 600, 400).size();
		assertTrue(day > 60 && night < day / 4, day + " open in the morning, " + night + " at night");
	}

	@Test
	void theAnswersAreQuick() {
		search("via");
		long t = System.nanoTime();
		for (String q : List.of("v", "vi", "via", "via t", "via to", "farm", "bar", "san")) {
			search(q);
		}
		double ms = (System.nanoTime() - t) / 8e6;
		System.out.printf("a search takes %.1f ms%n", ms);
		assertTrue(ms < 60, ms + " ms");
		assertNotNull(CityPlaces.street(city, "Torrearsa"));
	}
}
