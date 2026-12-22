package it.trapanimafia.residents.sim;

import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Lidi;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The visitors of the towns of the province (phase 20 [PV-18]). */
class VilleggiantiTest {
	/** The middle of August and the beginning of February of the same year. */
	private static final long AGOSTO = java.util.stream.LongStream.range(28 * 5, 28 * 40).filter(d -> it.trapanimafia.core.provincia.Tempo.mese(d) == 8 && Lidi.bathing(d) && it.trapanimafia.core.provincia.Tempo.di(d).pioggia() == 0).findFirst().orElseThrow(),
			FEBBRAIO = 28 * 5 + 1;

	@Test
	void theDayOfTheVisitors() {
		assertTrue(Villeggianti.posti().stream().filter(p -> p.nome().endsWith("/mare")).count() >= 4, "the villages by the sea");
		for (String name : List.of("san_vito_lo_capo", "castelvetrano/mare", "castelvetrano", "favignana", "salemi")) {
			Villeggianti.Posto p = Villeggianti.posti().stream().filter(q -> q.nome().equals(name)).findFirst().orElseThrow();
			CityRepository.Loaded data = CityRepository.at(p.x(), p.z());
			List<Lidi.Stretch> sand = p.mare() ? Lidi.all(data.data(), data.index()) : List.of();
			long t0 = System.nanoTime();
			var summer = Villeggianti.make(p, data, sand, AGOSTO);
			double ms = (System.nanoTime() - t0) / 1e6;
			var winter = Villeggianti.make(p, data, List.of(), FEBBRAIO);
			Map<Activity, Integer> eleven = new TreeMap<>(), nine = new TreeMap<>(), night = new TreeMap<>();
			int homes = 0;
			for (var o : summer) {
				eleven.merge(Visitors.at(o.stops(), 11.5).activity(), 1, Integer::sum);
				nine.merge(Visitors.at(o.stops(), 20.8).activity(), 1, Integer::sum);
				night.merge(Visitors.at(o.stops(), 4).activity(), 1, Integer::sum);
				homes += o.giornata() ? 1 : 0;
				double last = -1;
				for (var s : o.stops()) {
					assertTrue(s.from() >= last - 1e-9, name + ": the day goes forward " + o.stops());
					last = s.from();
				}
			}
			System.out.printf("  %s: %d ad agosto (%d in giornata), %d a febbraio, %.0f ms; alle 11:30 %s, alle 20:50 %s%n", name, summer.size(), homes, winter.size(), ms, eleven, nine);
			assertTrue(summer.size() > 4 * Math.max(1, winter.size()) || name.equals("salemi"), name);
			assertEquals(summer.size(), Folla.di(p.comune(), AGOSTO) * 220 * p.quota() / 10_000, 5, name);
			assertEquals(Map.of(Activity.SLEEP, summer.size()), night, "at night they sleep");
			if (p.mare()) {
				assertTrue(eleven.getOrDefault(Activity.MARE, 0) > summer.size() * 0.6, name + " " + eleven);
			}
			var again = Villeggianti.make(p, data, sand, AGOSTO);
			assertEquals(summer.stream().map(o -> o.who().id()).toList(), again.stream().map(o -> o.who().id()).toList(), "the same ones");
		}
	}
}
