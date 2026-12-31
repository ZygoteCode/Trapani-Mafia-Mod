package it.trapanimafia.residents.sim;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Bottega;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A place that is open has somebody behind the counter, at any hour of any day: one relieves the other, and nobody goes to the market while it is their turn. */
class TurniTest {
	/** A Wednesday, a Saturday, a Sunday; and a day later in the year. */
	private static final long[] DAYS = {2, 5, 6, 16};
	private static final List<Census> TOWNS = new ArrayList<>();

	@BeforeAll
	static void people() {
		for (long seed : new long[] {42, 7}) {
			TOWNS.add(CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), seed, 2000));
		}
	}

	@AfterAll
	static void giveBack() {
		Programme.census(it.trapanimafia.residents.ResidentsFeature::census);
	}

	private static long clock(long day, double hour) {
		return day * 24_000 + Math.round((hour - 6) * 1000);
	}

	/** Whether somebody of a trade is there by the hours of the place: a shop, an office; not a police station or a harbour, that never shut and have shifts of their own. */
	private static boolean byItsHours(Profession trade, double all) {
		return switch (trade.schedule()) {
			case SHOP, SHOP_EARLY, RESTAURANT, BAKERY, MARKET -> true;
			case OFFICE, SCHOOL -> all < 20;
			default -> false;
		};
	}

	@Test
	void whoIsOpenHasSomebody() {
		Map<PoiKind, int[]> table = new EnumMap<>(PoiKind.class);
		List<String> nobody = new ArrayList<>();
		for (Census town : TOWNS) {
			Map<Long, List<Resident>> staff = town.residents().stream().filter(r -> r.alive && r.work().poiRef() != 0).collect(Collectors.groupingBy(r -> r.work().poiRef()));
			for (Poi p : CityRepository.get().data().pois()) {
				Profession trade = Profession.forPoi(p.kind());
				List<Resident> who = staff.getOrDefault(p.osmRef(), List.of()).stream().filter(r -> r.profession() == trade).toList();
				if (trade == null || who.isEmpty()) {
					continue;
				}
				for (long day : DAYS) {
					double[] open = Bottega.di(p.kind(), p.osmRef(), day).ore();
					double all = 0;
					for (int k = 0; open != null && k + 1 < open.length; k += 2) {
						all += open[k + 1] - open[k];
					}
					if (open == null || !byItsHours(trade, all)) {
						continue;
					}
					for (double hour = 0.05; hour < 24; hour += 0.5) {
						if (!Bottega.aperta(p.kind(), p.osmRef(), day, hour)) {
							continue;
						}
						long clock = clock(day, hour);
						int[] t = table.computeIfAbsent(p.kind(), k -> new int[2]);
						t[0]++;
						if (who.stream().noneMatch(r -> RoutinePlanner.activity(r, clock) == Activity.WORK)) {
							t[1]++;
							boolean clerks = trade.schedule() == Profession.Schedule.OFFICE || trade.schedule() == Profession.Schedule.SCHOOL;
							if (clerks ? hour >= 7.5 : who.size() > 1 || all < 20) { // at dawn the petrol pump does by itself; who is alone in a hotel sleeps
								nobody.add(p.kind() + " " + p.osmRef() + ", day " + day + " at " + hour + ", staff " + who.size() + ", open " + java.util.Arrays.toString(open));
							}
						}
					}
				}
			}
		}
		table.forEach((k, t) -> System.out.printf("aperto senza nessuno: %s %d%% di %d mezz'ore%n", k, Math.round(100.0 * t[1] / t[0]), t[0]));
		assertTrue(table.getOrDefault(PoiKind.BAR, new int[2])[0] > 1000, "bars looked at");
		assertEquals(List.of(), nobody.stream().limit(12).toList(), nobody.size() + " half hours of an open place with nobody in it");
	}

	/** The hours of each of those who work in a place, out of those it is open. */
	@Test
	void oneRelievesTheOther() {
		double[] bar = {6, 22}, shop = {8.5, 13, 16.5, 20}, tobacco = {6.5, 13, 15.5, 20}, pub = {18, 26}, always = {0, 24};
		assertArrayEquals(new double[] {5.75, 14}, Turni.turno(Profession.Schedule.SHOP_EARLY, bar, 0, 3, 2), 1e-9);
		assertArrayEquals(new double[] {13.75, 22}, Turni.turno(Profession.Schedule.SHOP_EARLY, bar, 1, 3, 2), 1e-9);
		assertArrayEquals(new double[] {5.75, 22}, Turni.turno(Profession.Schedule.SHOP_EARLY, bar, 0, 1, 2), 1e-9);
		assertArrayEquals(new double[] {17.75, 26}, Turni.turno(Profession.Schedule.SHOP_EARLY, pub, 1, 2, 2), 1e-9);
		assertArrayEquals(new double[] {8.25, 13, 16.25, 20}, Turni.turno(Profession.Schedule.SHOP, shop, 1, 2, 2), 1e-9);
		assertArrayEquals(new double[] {6.25, 13}, Turni.turno(Profession.Schedule.SHOP, tobacco, 0, 2, 2), 1e-9);
		assertArrayEquals(new double[] {15.25, 20}, Turni.turno(Profession.Schedule.SHOP, tobacco, 1, 2, 2), 1e-9);
		assertArrayEquals(new double[] {22, 30}, Turni.turno(Profession.Schedule.SHOP, always, 2, 3, 2), 1e-9);
		assertArrayEquals(new double[] {5.5, 13}, Turni.turno(Profession.Schedule.MARKET, new double[] {7, 13, 16, 20.5}, 0, 2, 2), 1e-9);
		assertArrayEquals(new double[] {15.75, 20.5}, Turni.turno(Profession.Schedule.MARKET, new double[] {7, 13, 16, 20.5}, 1, 2, 2), 1e-9);
		// a Sunday each, and nobody on a day of rest
		double[] sunday = {7, 13};
		assertEquals(1, java.util.stream.IntStream.range(0, 2).filter(k -> Turni.turno(Profession.Schedule.SHOP, sunday, k, 2, 6).length > 0).count());
		assertEquals(1, java.util.stream.IntStream.range(0, 2).filter(k -> Turni.turno(Profession.Schedule.SHOP, sunday, k, 2, 13).length > 0).count());
		assertEquals(0, Turni.turno(Profession.Schedule.SHOP, new double[0], 0, 2, 2).length);
	}

	@Test
	void nobodyGoesShoppingWhileItIsTheirTurn() {
		int free = 0;
		for (Census town : TOWNS) {
			Programme.census(() -> town);
			for (Resident r : town.residents()) {
				if (!r.alive || r.profession() != Profession.BARISTA) {
					continue;
				}
				for (long day = 0; day < 28; day++) {
					for (double hour = 7; it.trapanimafia.world.live.Fairs.MARKET.on(day) && hour < 13; hour += 0.5) {
						Programme.Duty duty = Programme.of(r, clock(day, hour));
						if (duty != null && duty.activity() == Activity.MARKET) {
							free++;
							assertTrue(!Turni.alBanco(r, day, hour), r.fullName() + " at the market on day " + day + " at " + hour + ", and the bar is open");
						}
					}
				}
			}
		}
		assertTrue(free > 0, "somebody who works in the afternoon does the shopping in the morning");
	}
}
