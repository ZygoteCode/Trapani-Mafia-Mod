package it.trapanimafia.events.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Cerimonie;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Messe;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The town as the years go by: it stays about as large, as old and as busy as it was, everybody has a birthday, and the families are families. */
class AnagrafeTest {
	private static double share(Census c, Predicate<Resident> which) {
		long all = c.residents().stream().filter(r -> r.alive).count();
		return 100.0 * c.residents().stream().filter(r -> r.alive).filter(which).count() / all;
	}

	private static String portrait(Census c) {
		return String.format("%d vivi, sotto i 18 %.1f%%, 18-39 %.1f%%, 40-64 %.1f%%, oltre 65 %.1f%%, oltre 85 %.1f%%, occupati fra 19 e 64 %.1f%%, sposati %.1f%%", Anagrafe.vivi(c), share(c, r -> r.identity().age() < 18),
				share(c, r -> r.identity().age() >= 18 && r.identity().age() < 40), share(c, r -> r.identity().age() >= 40 && r.identity().age() < 65), share(c, r -> r.identity().age() >= 65),
				share(c, r -> r.identity().age() >= 85), 100 * share(c, r -> r.identity().age() >= 19 && r.identity().age() < 65 && r.profession().works()) / share(c, r -> r.identity().age() >= 19 && r.identity().age() < 65),
				share(c, r -> r.family().spouse() != null && c.get(r.family().spouse()) != null && c.get(r.family().spouse()).alive));
	}

	@Test
	void everybodyHasABirthday() {
		int[] on = new int[CityCalendar.CYCLE];
		Census c = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3600);
		for (Resident r : c.residents()) {
			on[Eta.giorno(r.id())]++;
		}
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			assertTrue(on[d] > c.size() / 28 * 0.6 && on[d] < c.size() / 28 * 1.5, "giorno " + d + ": " + on[d]);
		}
		assertTrue(Eta.mortalita(true, 49) == 0 && Eta.mortalita(false, 80) > Eta.mortalita(true, 80) && Eta.mortalita(false, 110) <= 1);
	}

	@Test
	void theYearsGoBy() {
		Census c = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 3600);
		int start = Anagrafe.vivi(c);
		int working = (int) c.residents().stream().filter(r -> r.profession().works()).count();
		System.out.println("all'inizio: " + portrait(c) + String.format(", %.1f lutti attesi al ciclo", Anagrafe.attesi(c) * CityCalendar.CYCLE));
		List<Resident.Work> posti = new ArrayList<>();
		int births = 0, deaths = 0, weddings = 0, pensions = 0, hired = 0, birthdays = 0, quanti = start;
		int years = 25;
		Set<UUID> dead = new HashSet<>();
		for (long day = 0; day < CityCalendar.CYCLE * (long) years; day++) {
			List<UUID[]> nozze = new ArrayList<>();
			for (Cerimonie.Festa f : Cerimonie.di(c, CityRepository.get(), day - 1)) {
				if (f.che().tipo() == Messe.Tipo.MATRIMONIO) {
					nozze.add(new UUID[] {f.festeggiati().get(0), f.festeggiati().get(1)});
				}
			}
			Anagrafe.Giornata g = Anagrafe.passa(c, day, nozze, posti, Set.of(), quanti);
			births += g.nati().size();
			deaths += g.mancati().size();
			weddings += g.sposi().size();
			pensions += g.pensionati().size();
			hired += g.assunti().size();
			birthdays += g.compleanni().size();
			for (Resident r : g.mancati()) {
				assertTrue(r.identity().age() >= 50 && dead.add(r.id()), "nobody dies twice, or young");
			}
			for (Resident r : g.nati()) {
				assertTrue(Eta.compie(r.id(), day), "born on their birthday");
				assertEquals(0, r.identity().age());
				assertEquals(2, r.family().parents().size());
			}
			for (Resident[] two : g.sposi()) {
				assertEquals(two[0].home(), two[1].home());
				assertEquals(two[1].id(), two[0].family().spouse());
			}
			if ((day + 1) % (CityCalendar.CYCLE * 5) == 0) {
				System.out.println("dopo " + (day + 1) / CityCalendar.CYCLE + " anni: " + portrait(c) + ", posti che aspettano " + posti.size());
			}
		}
		System.out.printf("in %d anni: %d compleanni, %d nati, %d mancati, %d nozze, %d pensioni, %d assunti, %d nel registro%n", years, birthdays, births, deaths, weddings, pensions, hired, c.size());
		int now = Anagrafe.vivi(c);
		assertTrue(Math.abs(now - start) < start * 0.08, start + " and then " + now);
		assertTrue(share(c, r -> r.identity().age() < 18) > 9 && share(c, r -> r.identity().age() >= 65) < 40, portrait(c));
		int after = (int) c.residents().stream().filter(r -> r.alive && r.profession().works()).count();
		assertTrue(after > working * 0.8, "at work: " + working + " and then " + after);
		for (Resident r : c.residents()) {
			if (!r.alive) {
				continue;
			}
			int age = r.identity().age();
			boolean role = c.roles().containsValue(r.id());
			assertTrue(role || age < 6 == (r.profession() == Profession.BAMBINO), r.fullName() + " " + age + " " + r.profession());
			assertFalse(!role && age < 18 && r.profession().works(), "no child works: " + r.fullName() + " " + age);
			assertFalse(!role && age >= 76 && r.profession().works(), "nobody works for ever: " + r.fullName() + " " + age + " " + r.profession());
			assertTrue(r.identity().scale() > 0.4f && r.identity().scale() < 1.1f);
			if (r.family().spouse() != null) {
				assertNotNull(c.get(r.family().spouse()));
			}
		}
	}
}
