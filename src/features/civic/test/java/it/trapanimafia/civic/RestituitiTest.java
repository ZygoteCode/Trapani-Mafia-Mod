package it.trapanimafia.civic;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Restituiti;
import it.trapanimafia.world.signals.Premises;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rooms of a property given back to the town: they change, and nothing else does; whoever has to be there has a place. */
class RestituitiTest {
	private static CityRepository.Loaded city;
	/** What each use cannot do without. */
	private static final Map<Trade, List<String>> NEEDS = Map.of(Trade.DOPOSCUOLA, List.of("tavolo_bianco", "banco_scuola", "lavagna_scuola"), Trade.BIBLIOTECA, List.of("libreria_castagno"), Trade.GIOVANI, List.of("divano_verde", "televisore", "tavolo_bianco"),
			Trade.ANZIANI, List.of("tavolo_carte"), Trade.COOPERATIVA, List.of("scaffale_alimentari", "cassa_bar"), Trade.ANTIRACKET, List.of("manifesto_comitato"), Trade.RAGAZZI, List.of("bersaglio_paglia", "linea_gialla", "rastrelliera_archi", "regole_arco", "tavolo_bianco"));

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = RestituitiTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	private static List<ConfiscationPlanner.Pick> picks() {
		List<ConfiscationPlanner.Pick> out = new ArrayList<>();
		Set<String> taken = new HashSet<>();
		for (int x = -700; x <= 2300; x += 330) {
			for (int z = -900; z <= 400; z += 330) {
				ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), x, z, taken);
				if (pick != null && taken.add(pick.key())) {
					out.add(pick);
				}
			}
		}
		return out;
	}

	@Test
	void thePeopleOfTheNeighbourhoodComeInTheirHours() {
		var census = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2000);
		int n = 0;
		for (String use : List.of("doposcuola", "biblioteca", "centro_giovanile", "centro_anziani", "antiracket", "cooperativa", "presidio", "palestra", "campetto", "laboratorio_arco")) {
			assertNotNull(CasaComune.trade(use), use + " has no rooms of its own");
			int staff = 0, guests = 0;
			for (ConfiscationPlanner.Pick pick : picks()) {
				int[] people = CasaComune.count(census, new CivicData.Confiscation(n++, pick.key(), pick.doorX(), pick.doorZ(), pick.label(), use, "a", "", 10, true, true, 3));
				staff += people[0];
				guests += people[1];
			}
			System.out.printf("%s: in media %.1f ci lavorano, %.1f ci vanno%n", use, staff / (double) picks().size(), guests / (double) picks().size());
			assertTrue(staff >= picks().size() * 2, use + ": nobody looks after it");
			assertTrue(guests >= picks().size(), use + ": nobody goes there");
		}
		assertTrue(CasaComune.open("doposcuola", 8, 17) && !CasaComune.open("doposcuola", 8, 11), "the homework is done in the afternoon");
		assertFalse(CasaComune.open("doposcuola", 13, 17), "not on a Sunday");
		assertTrue(CasaComune.open("centro_anziani", 13, 10), "the old play cards on a Sunday too");
	}

	@Test
	void theRoomsChangeAndHaveAPlaceForEverybody() {
		List<ConfiscationPlanner.Pick> picks = picks();
		assertTrue(picks.size() > 20, "only " + picks.size() + " properties");
		for (Trade trade : NEEDS.keySet()) {
			int furnished = 0, manned = 0;
			List<Integer> seats = new ArrayList<>(), cells = new ArrayList<>();
			Map<String, Integer> missing = new TreeMap<>();
			Map<Integer, String> largest = new TreeMap<>(java.util.Comparator.reverseOrder());
			for (ConfiscationPlanner.Pick pick : picks) {
				Restituiti.Bene bene = Restituiti.of(city.data(), city.index(), pick.doorX(), pick.doorZ(), trade);
				assertNotNull(bene, pick.label());
				Restituiti.Piano plan = Restituiti.plan(city.data(), city.index(), bene);
				assertEquals(plan, Restituiti.plan(city.data(), city.index(), bene), "the same every time");
				Set<String> there = new HashSet<>();
				Set<Long> once = new HashSet<>();
				for (Restituiti.Cella c : plan.cells()) {
					assertTrue(once.add(((long) c.x() << 40) ^ ((long) (c.z() & 0xFFFFF) << 16) ^ c.y()), "a cell twice");
					assertFalse(c.before() == null && c.after() == null);
					if (c.after() != null && c.after().startsWith("trapani_mafia:")) {
						there.add(c.after().replaceAll("^trapani_mafia:|\\[.*$", ""));
					}
				}
				Premises.Place people = plan.people();
				cells.add(plan.cells().size());
				seats.add(people.guests().size());
				manned += people.posts().isEmpty() ? 0 : 1;
				boolean all = true;
				for (String piece : NEEDS.get(trade)) {
					if (!there.contains(piece)) {
						missing.merge(piece, 1, Integer::sum);
						all = false;
					}
				}
				furnished += all ? 1 : 0;
				if (all) {
					largest.putIfAbsent(people.guests().size(), pick.doorX() + "," + pick.doorZ() + " " + pick.label());
				}
			}
			seats.sort(null);
			cells.sort(null);
			System.out.printf("%s: arredati del tutto %d di %d, con chi ci lavora %d, posti %d-%d-%d, blocchi %d-%d-%d, manca %s%n", trade, furnished, picks.size(), manned, seats.getFirst(), seats.get(seats.size() / 2), seats.getLast(),
					cells.getFirst(), cells.get(cells.size() / 2), cells.getLast(), missing);
			System.out.println("    i più grandi: " + largest.entrySet().stream().limit(4).toList());
			assertTrue(manned >= picks.size() * 0.9, trade + ": somebody in " + manned + " of " + picks.size());
			assertTrue(furnished >= picks.size() * 0.6, trade + ": only " + furnished + " of " + picks.size() + " are what they should be, missing " + missing);
		}
	}
}
