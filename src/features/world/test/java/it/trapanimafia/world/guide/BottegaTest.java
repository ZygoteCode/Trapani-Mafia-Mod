package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Bottega.Giorno;
import it.trapanimafia.world.guide.Bottega.Motivo;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hours of the shops, one by one (phase 22). */
class BottegaTest {
	@Test
	void everyDayOfEveryShopMakesSense() {
		Map<Motivo, Integer> why = new EnumMap<>(Motivo.class);
		int days = 0;
		for (PoiKind k : PoiKind.values()) {
			for (long ref = 1; ref < 60; ref++) {
				for (long d = 28; d < 56; d++) {
					Giorno g = Bottega.di(k, ref * 7_919L, d, false);
					assertEquals(Orari.of(k, d) == null, g.ore() == null, k.name());
					for (int n = 0; g.ore() != null && n + 1 < g.ore().length; n++) {
						assertTrue(g.ore()[n] < g.ore()[n + 1] && g.ore()[n] >= 0 && g.ore()[n + 1] <= 27, k + " " + g.scritto());
					}
					if (Orari.of(k, d) != null && Orari.of(k, d).length > 0) {
						why.merge(g.motivo(), 1, Integer::sum);
						days++;
					}
				}
			}
		}
		System.out.println("  botteghe: " + why + " su " + days);
		assertTrue(why.get(Motivo.NESSUNO) > days * 85 / 100);
		assertTrue(why.get(Motivo.LUTTO) < days / 100);
	}

	/** In summer the town belongs to who comes, in winter to who lives there (phase 32 [AD-24]). */
	@Test
	void theTownOfSummerAndThatOfWinter() {
		int shut = 0, winter = 0, sundays = 0, open = 0;
		for (long d = 28; d < 56; d++) {
			int m = Tempo.mese(d);
			assertEquals(DailyEvents.bathing(d), Orari.of(PoiKind.BEACH_RESORT, d).length > 0, "the cabins, day " + d);
			for (long ref = 1; ref < 200; ref++) {
				Giorno g = Bottega.di(PoiKind.GIFT, ref * 7_919L, d, false);
				if (m <= 3 || m == 11) {
					winter++;
					shut += g.motivo() == Motivo.STAGIONE ? 1 : 0;
				} else {
					assertTrue(g.motivo() != Motivo.STAGIONE, "shut for the winter in month " + m);
				}
				if (CityCalendar.weekday(d) == 6 && Bottega.estate(d)) {
					sundays++;
					open += g.ore().length > 0 && g.ore()[g.ore().length - 1] >= 22 ? 1 : 0;
				}
			}
		}
		assertTrue(shut > winter * 35 / 100 && shut < winter * 55 / 100, "shut in winter: " + shut + " of " + winter);
		assertTrue(sundays > 0 && open > sundays * 9 / 10, "open on a summer Sunday: " + open + " of " + sundays);
	}

	@Test
	void theSiestaAndTheNight() {
		int open = 0, night = 0, all = 300;
		for (long ref = 1; ref <= all; ref++) {
			open += Bottega.aperta(PoiKind.CLOTHES, ref * 31, 29, 14.5) ? 1 : 0;
			night += Bottega.aperta(PoiKind.CLOTHES, ref * 31, 29, 23) ? 1 : 0;
		}
		assertTrue(open > all / 9 && open < all / 4, "one in six does not shut at midday: " + open);
		assertEquals(0, night);
		int august = 0;
		long d = 28;
		while (Tempo.mese(d) != 8) {
			d++;
		}
		for (long ref = 1; ref <= all; ref++) {
			august += Bottega.chiusa(PoiKind.CLOTHES, ref * 31, d + 1) ? 1 : 0;
		}
		assertTrue(august > all / 5 && august < all * 2 / 5, "at the seaside in August: " + august);
		Set<String> kinds = new HashSet<>();
		for (long ref = 1; ref < 40; ref++) {
			kinds.add(Bottega.di(PoiKind.BAR, ref * 31, 29).scritto());
		}
		assertTrue(kinds.size() > 8, "each does as it likes: " + kinds.size());
	}

	@Test
	void theShutterAndTheClockAgree() {
		for (PoiKind k : List.of(PoiKind.BAR, PoiKind.CLOTHES, PoiKind.BAKERY, PoiKind.ICE_CREAM, PoiKind.RESTAURANT)) {
			for (long ref = 1; ref < 30; ref++) {
				for (long d = 28; d < 56; d++) {
					for (double h = 0; h < 24; h += 0.25) {
						double next = Bottega.prossima(k, ref, d, h);
						if (next > h && Bottega.di(k, ref, d - 1).ore().length > 0 && h > 3) {
							boolean now = Bottega.aperta(k, ref, d, h);
							assertTrue(now == Bottega.aperta(k, ref, d, next - 0.01), "nothing changes before");
						}
					}
				}
			}
		}
	}

	@Test
	void thePharmaciesTakeTurns() {
		List<Long> all = List.of(5L, 7L, 9L, 12L);
		Map<Long, Integer> turns = new java.util.HashMap<>();
		for (long d = 0; d < 7 * 12; d++) {
			turns.merge(Bottega.turno(all, d), 1, Integer::sum);
			assertEquals(Bottega.turno(all, d), Bottega.turno(all, Math.floorDiv(d, 7L) * 7));
		}
		assertEquals(4, turns.size());
		assertTrue(turns.values().stream().allMatch(n -> n == 21), "the same for each: " + turns);
		if (CityRepository.get() != null) {
			for (PoiKind k : new PoiKind[] {PoiKind.CLOTHES, PoiKind.SHOES, PoiKind.PHARMACY}) {
				System.out.println("  dove " + k + ": " + CityRepository.get().data().pois().stream().filter(p -> p.kind() == k).limit(12).map(p -> p.blockX() + "," + p.blockZ()).toList());
			}
			var one = Bottega.farmaciaDiTurno(30);
			assertNotNull(one);
			assertTrue(Bottega.aperta(PoiKind.PHARMACY, one.osmRef(), 30, 3) && Bottega.aperta(PoiKind.PHARMACY, one.osmRef(), 34, 23), "all night, feasts too");
			System.out.println("  di turno: " + one.blockX() + "," + one.blockZ() + "; ciclo di " + CityCalendar.CYCLE);
		}
	}
}
