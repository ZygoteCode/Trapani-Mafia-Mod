package it.trapanimafia.civic;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Building;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiscationPlannerTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = ConfiscationPlannerTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	@Test
	void aShopOrWarehouseNearTheHomeIsSeizedNeverAChurchOrAHome() {
		for (String street : List.of("Via Giovanbattista Fardella", "Corso Vittorio Emanuele", "Via Torrearsa")) {
			int[] at = city.streetMidpoint(street);
			assertNotNull(at, street);
			ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), at[0], at[1], Set.of());
			assertNotNull(pick, "a building near " + street);
			assertTrue(Math.hypot(pick.doorX() - at[0], pick.doorZ() - at[1]) <= ConfiscationPlanner.RADIUS);
			assertFalse(pick.label().isBlank(), "an address for the plaque");
			assertEquals(pick, ConfiscationPlanner.pick(city.data(), city.index(), at[0], at[1], Set.of()), "deterministic");
			int bi = -1;
			for (int i = 0; i < city.data().buildings().size(); i++) {
				if (pick.key().startsWith("lot/" + city.data().buildings().get(i).osmRef() + "/")) {
					bi = i;
					break;
				}
			}
			assertTrue(bi >= 0, "the building of the pick");
			assertFalse(ConfiscationPlanner.hasNamedPlace(city.data(), city.index(), bi, city.data().buildings().get(bi)),
					"never a building with a real named business or office: " + pick.label());
			// the chosen building is of a suitable kind
			String osm = pick.key().split("/")[1];
			Building b = city.data().buildings().stream().filter(x -> Long.toString(x.osmRef()).equals(osm)).findFirst().orElseThrow();
			assertTrue(ConfiscationPlanner.suitable(b), "kind " + b.kind());
		}
	}

	@Test
	void takenBuildingsAreNotSeizedTwice() {
		int[] at = city.streetMidpoint("Via Giovanbattista Fardella");
		Set<String> taken = new HashSet<>();
		for (int i = 0; i < 5; i++) {
			ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), at[0], at[1], taken);
			assertNotNull(pick);
			assertTrue(taken.add(pick.key()), "a new building each time");
		}
	}

	@Test
	void theUseFollowsWhatTheNeighbourhoodNeeds() {
		int[] city = {800, 600, 4000, 16000}; // children 6-13, teenagers, over 65, everybody
		assertEquals("centro_anziani", ConfiscationPlanner.useFor(new int[]{10, 8, 140, 300}, city, 0, 0), "an old neighbourhood");
		assertEquals("doposcuola", ConfiscationPlanner.useFor(new int[]{40, 10, 50, 300}, city, 0, 0), "many children");
		assertEquals("centro_giovanile", ConfiscationPlanner.useFor(new int[]{12, 30, 60, 300}, city, 0, 0), "many teenagers");
		assertEquals("antiracket", ConfiscationPlanner.useFor(new int[]{15, 11, 75, 300}, city, 40, 0), "an average street full of shops");
		assertEquals("biblioteca", ConfiscationPlanner.useFor(new int[]{15, 11, 75, 300}, city, 3, 0));
		assertEquals("cooperativa", ConfiscationPlanner.useFor(new int[]{15, 11, 75, 300}, city, 3, 1));
		assertEquals("biblioteca", ConfiscationPlanner.useFor(new int[]{1, 0, 9, 10}, city, 0, 0), "too few people to tell");
	}

	@Test
	void thePhasesFollowTheDays() {
		CivicData.Confiscation c = new CivicData.Confiscation(0, "k", 0, 0, "Via Roma 1", "biblioteca", "a", "", 10, false, false, -1)
				.withProposal("p1", "biblioteca");
		assertEquals(CivicData.Phase.SEIZED, CivicData.Phase.of(c, 10));
		assertEquals(CivicData.Phase.CONFISCATED, CivicData.Phase.of(c, 11));
		assertEquals(CivicData.Phase.WORKS, CivicData.Phase.of(c, 12));
		assertEquals(CivicData.Phase.OPEN, CivicData.Phase.of(c, 13));
		assertEquals(CivicData.Phase.OPEN, CivicData.Phase.of(c.assignedNow(), 10), "assigned at once by the admin command");
		assertEquals(CivicData.Phase.OPEN.ordinal(), c.withSign(CivicData.Phase.OPEN).sign());
	}

	@Test
	void withoutProjectsTheBuildingWaitsThenDecaysUntilALateProjectRestartsTheWorks() {
		CivicData.Confiscation c = new CivicData.Confiscation(0, "k", 0, 0, "Via Roma 1", "biblioteca", "a", "", 10, false, false, -1);
		assertEquals(CivicData.Phase.CONFISCATED, CivicData.Phase.of(c, 12), "no project: the call stays open");
		assertEquals(CivicData.Phase.CONFISCATED, CivicData.Phase.of(c, 14));
		assertEquals(CivicData.Phase.ABANDONED, CivicData.Phase.of(c, 15), "destinato non vuol dire riutilizzato");
		CivicData.Confiscation late = c.withProposal("p1", "doposcuola").restartedOn(20);
		assertEquals(CivicData.Phase.CONFISCATED, CivicData.Phase.of(late, 20), "the call closes the day after the project");
		assertEquals(CivicData.Phase.WORKS, CivicData.Phase.of(late, 21));
		assertEquals(CivicData.Phase.OPEN, CivicData.Phase.of(late, 22));
		assertEquals("doposcuola", late.winner());
	}

	@Test
	void theCallForProjectsChoosesTheMostProposedUse() {
		CivicData.Confiscation c = new CivicData.Confiscation(0, "k", 0, 0, "Via Roma 1", "centro_anziani", "a", "", 10, false, false, -1);
		assertEquals("centro_anziani", c.winner(), "no proposals: the neighbourhood's need");
		CivicData.Confiscation p = c.withProposal("p1", "biblioteca").withProposal("p2", "biblioteca").withProposal("p3", "doposcuola");
		assertEquals("biblioteca", p.winner());
		assertEquals(3, p.proposers().size());
		assertEquals("centro_anziani", c.withProposal("p1", "biblioteca").withProposal("p2", "centro_anziani").winner(), "a tie: the need wins");
		assertEquals("antiracket", c.withProposal("p1", "doposcuola").withProposal("p2", "antiracket").winner(), "a tie without the need: alphabetical");
		assertEquals("biblioteca", p.decidedAs(p.winner()).use());
	}

	@Test
	void theCommitteeGrowsAtIncreasingThresholds() {
		assertEquals(4, Committee.THRESHOLDS[0]);
		assertEquals(10, Committee.nextThreshold(4));
		assertEquals(18, Committee.nextThreshold(10));
		assertEquals(75, Committee.nextThreshold(55));
		assertEquals(100, Committee.nextThreshold(75), "after the last threshold, every 25 purchases");
	}

	@Test
	void usesAndAssociationsRotate() {
		assertNotEquals(ConfiscationPlanner.use(0), ConfiscationPlanner.use(1));
		assertEquals(ConfiscationPlanner.use(0), ConfiscationPlanner.use(ConfiscationPlanner.USES.length));
		for (int n = 0; n < 12; n++) {
			for (String use : java.util.List.of("doposcuola", "biblioteca", "centro_giovanile", "centro_anziani", "antiracket", "cooperativa", "presidio", "palestra", "campetto", "rifugio")) {
				assertTrue(ConfiscationPlanner.nostra(ConfiscationPlanner.association(n, use)), use);
			}
			assertTrue(ConfiscationPlanner.association(n, "biblioteca").contains("Biblioteca") && ConfiscationPlanner.association(n, "doposcuola").contains("Doposcuola"));
			assertFalse(ConfiscationPlanner.association(n, "centro_anziani").contains("Doposcuola"));
		}
	}
}
