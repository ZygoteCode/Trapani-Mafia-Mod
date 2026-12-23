package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Messe.Tipo;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weddings and the rest, with the people of the census (phase 23). */
class CerimonieTest {
	@Test
	void theFeastsOfAYear() {
		CityRepository.Loaded city = CityRepository.get();
		Census people = CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2500);
		int weddings = 0, all = 0;
		StringBuilder first = new StringBuilder();
		for (long d = 28; d < 56; d++) {
			Set<UUID> busy = new HashSet<>();
			for (Cerimonie.Festa f : Cerimonie.di(people, city, d)) {
				all++;
				for (UUID id : f.festeggiati()) {
					assertTrue(busy.add(id), "nobody is in two churches");
					assertFalse(f.invitati().contains(id));
				}
				assertTrue(f.invitati().size() >= 8, "somebody comes");
				if (f.che().tipo() == Tipo.MATRIMONIO) {
					weddings++;
					Resident bride = people.get(f.festeggiati().get(0)), groom = people.get(f.festeggiati().get(1));
					assertTrue(bride.identity().age() >= 23 && groom.identity().age() >= 23 && bride.family().spouse() == null && groom.family().spouse() == null);
					assertFalse(bride.family().isRelative(groom.id()));
					Set<Long> places = new HashSet<>();
					f.festeggiati().forEach(id -> places.add((long) Cerimonie.posto(f, id, true)[0] << 32 | Cerimonie.posto(f, id, true)[1] & 0xFFFFFFFFL));
					assertEquals(2, places.size(), "one beside the other");
				}
				if (first.length() < 700) {
					first.append(d).append(' ').append(CityCalendar.weekday(d)).append(' ').append(f.che()).append(" ").append(f.chiesa().nome()).append(" ").append(f.chiesa().sagrato()[0]).append(",").append(f.chiesa().sagrato()[1]).append(" verso ")
							.append(f.chiesa().verso()).append("; ");
				}
			}
		}
		System.out.println("  cerimonie in un ciclo: " + all + ", matrimoni " + weddings + "; " + first);
		assertTrue(weddings >= 6 && all >= 20);
	}
}
