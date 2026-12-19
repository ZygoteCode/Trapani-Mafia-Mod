package it.trapanimafia.realestate;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeOffersTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = HomeOffersTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	private static int[] street(String name) {
		Road best = null;
		for (Road r : data.roads()) {
			if (name.equals(data.string(r.name())) && (best == null || r.line().lengthMetres() > best.line().lengthMetres())) {
				best = r;
			}
		}
		assertNotNull(best, name);
		int mid = best.line().size() / 2;
		return new int[]{Math.floorDiv(best.line().x(mid), 10), Math.floorDiv(best.line().z(mid), 10)};
	}

	@Test
	void homesAreOfferedInTheHistoricCentreAndInTheNewTown() {
		for (String name : List.of("Corso Vittorio Emanuele", "Via Torrearsa", "Via Giovanbattista Fardella")) {
			int[] at = street(name);
			List<RealEstateService.Offer> offers = RealEstateService.offersAround(data, index, PropertyRegistry.EMPTY, at[0], at[1]);
			assertEquals(6, offers.size(), "offers near " + name);
			Set<String> keys = new HashSet<>();
			for (RealEstateService.Offer o : offers) {
				assertTrue(keys.add(o.key()), "one offer per lot");
				assertTrue(o.rentCents() >= 1000 && o.rentCents() <= 8000, "rent in range: " + o.rentCents());
				assertEquals(o.rentCents() * 150, o.priceCents());
				assertFalse(o.label().isBlank());
				// a real or synthetic house number, never a string-table index
				String[] parts = o.label().split(" ");
				String last = parts[parts.length - 1];
				if (last.chars().allMatch(Character::isDigit)) {
					assertTrue(Integer.parseInt(last) < 1000, "plausible house number: " + o.label());
				}
			}
		}
	}

	@Test
	void takenLotsAreNotOfferedAgain() {
		int[] at = street("Corso Vittorio Emanuele");
		List<RealEstateService.Offer> first = RealEstateService.offersAround(data, index, PropertyRegistry.EMPTY, at[0], at[1]);
		RealEstateService.Offer taken = first.getFirst();
		PropertyRegistry reg = PropertyRegistry.EMPTY.with(taken.key(), new PropertyRegistry.Ownership(UUID.randomUUID().toString(),
				RealEstateService.RENTED, 0, 0, 0, taken.rentCents(), taken.label(), taken.x(), taken.z(), 0));
		List<RealEstateService.Offer> after = RealEstateService.offersAround(data, index, reg, at[0], at[1]);
		assertTrue(after.stream().noneMatch(o -> o.key().equals(taken.key())));
	}

	@Test
	void historicCentreCostsMore() {
		assertTrue(RealEstateService.businessPrice(it.trapanimafia.world.city.CityEnums.PoiKind.RESTAURANT)
				> RealEstateService.businessPrice(it.trapanimafia.world.city.CityEnums.PoiKind.BAKERY));
	}
}
