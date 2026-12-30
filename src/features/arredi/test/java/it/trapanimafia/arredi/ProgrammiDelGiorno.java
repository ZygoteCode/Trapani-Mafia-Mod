package it.trapanimafia.arredi;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** How long it takes to tell everybody in town what to do now (phase 33), with the whole mod started: feature by feature, at some hours of a day. After a sleep it is done all at once. */
final class ProgrammiDelGiorno {
	private ProgrammiDelGiorno() {
	}

	static void prova() {
		var census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3600);
		Programme.census(() -> census);
		var people = census.residents();
		for (int round = 0; round < 2; round++) { // the first time the machine is still learning
			for (double hour : new double[] {7.2, 11, 17.5, 21.5}) {
				long clock = Math.round((14 * 24 + hour - 6) * 1000);
				Map<String, Long> t = Programme.tempi(people, clock);
				if (round == 1) {
					List<String> most = t.entrySet().stream().filter(e -> !e.getKey().startsWith("(")).sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(14)
							.map(e -> String.format(Locale.ROOT, "%s %.1f", e.getKey(), e.getValue() / 1e6)).toList();
					System.out.printf(Locale.ROOT, "PROGRAMMI alle %.1f: %d persone in %.0f ms (eventi %.1f, bagnanti %.1f); %s%n", hour, people.size(), t.get("(tutto)") / 1e6, t.get("(eventi)") / 1e6, t.get("(bagnanti)") / 1e6, most);
				}
			}
		}
	}
}
