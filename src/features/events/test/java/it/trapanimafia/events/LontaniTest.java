package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Lontani;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.Giardini;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The children who live far away: in how many houses, when they come home, what goes into their parcel. */
class LontaniTest {
	private static Census census;

	@BeforeAll
	static void people() {
		census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		Programme.census(() -> census);
	}

	@Test
	void bothParentsHaveTheSameChild() {
		Map<Integer, Lontani.Figlio> by = new HashMap<>();
		int parents = 0;
		for (Resident r : census.residents()) {
			Lontani.Figlio f = Lontani.of(r);
			parents += r.identity().age() >= 50 && r.identity().age() <= 79 ? 1 : 0;
			if (f != null) {
				Lontani.Figlio other = by.put(r.home().household(), f);
				assertTrue(other == null || other.name().equals(f.name()) && other.city().equals(f.city()) && other.job().equals(f.job()), r.fullName() + ": " + f + ", " + other);
				assertTrue(f.age() < r.identity().age() - 17, r.identity().age() + " and " + f.age());
				assertNotNull(ModLang.raw(ModLang.ITALIAN, "trapani_mafia.lontano.lavoro." + f.job()), f.job());
			}
		}
		System.out.println("case con un figlio lontano: " + by.size() + ", genitori dell'età giusta " + parents);
		assertTrue(by.size() > 80 && by.size() < parents * 0.5, "houses with a child far away: " + by.size());
	}

	@Test
	void theyComeHomeInAugust() {
		long august = CityCalendar.CYCLE + CityCalendar.FESTA_DAY, november = CityCalendar.CYCLE + 23;
		long home = Visitors.of(august).stream().filter(r -> Visitors.kind(r.id()) == Visitors.Kind.RETURNING).count();
		for (Resident r : Visitors.of(august)) {
			if (Visitors.kind(r.id()) == Visitors.Kind.RETURNING) {
				Resident parent = Visitors.parent(r.id());
				assertNotNull(parent, r.fullName());
				assertEquals(parent.home().doorX(), r.home().doorX());
				assertEquals(Lontani.of(parent).name(), r.identity().firstName());
			}
		}
		assertTrue(home >= 30, "at home for the Madonna: " + home);
		assertEquals(0, Visitors.of(november).stream().filter(r -> Visitors.kind(r.id()) == Visitors.Kind.RETURNING).count());
		for (Resident r : census.residents()) {
			int days = 0, comes = 0, goes = 0;
			for (long d = CityCalendar.CYCLE + 8; d < CityCalendar.CYCLE + 24; d++) {
				days += Lontani.home(r, d) ? 1 : 0;
				comes += Lontani.arrives(r, d) ? 1 : 0;
				goes += Lontani.leaves(r, d) ? 1 : 0;
			}
			assertTrue(comes == goes && comes <= 1 && days <= 5, r.fullName() + ": " + days + " days, " + comes + ", " + goes);
		}
	}

	@Test
	void threeThingsForTheParcel() {
		HashSet<String> all = new HashSet<>();
		for (int h = 0; h < 200; h++) {
			List<String> goods = Lontani.parcel(h, 40 + h % 7);
			assertEquals(3, new HashSet<>(goods).size(), goods.toString());
			all.addAll(goods);
		}
		assertEquals(Lontani.GOODS.size(), all.size());
	}

	@Test
	void theWoodOfTheHundredChildren() {
		assertEquals(Quartiere.FONTANELLE_SUD, Quartiere.at(Giardini.WOOD_X, Giardini.WOOD_Z));
		assertEquals(Giardini.WOOD, Giardini.near(Giardini.WOOD_X - 2, Giardini.WOOD_Z - 2, Giardini.WOOD_X + 50, Giardini.WOOD_Z + 45, 0).size());
	}
}
