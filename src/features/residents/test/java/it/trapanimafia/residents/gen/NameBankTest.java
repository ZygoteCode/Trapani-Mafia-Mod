package it.trapanimafia.residents.gen;

import it.trapanimafia.core.NameDays;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NameBankTest {
	@Test
	void mostFirstNamesOfTheCensusHaveANameDay() {
		Set<String> names = NameBank.firstNames();
		Set<String> without = new TreeSet<>();
		for (String n : names) {
			if (NameDays.cycleDay(n) < 0) {
				without.add(n);
			}
		}
		int with = names.size() - without.size();
		assertTrue(with >= names.size() * 0.6, "first names with a saint's day: " + with + " of " + names.size() + "; without: " + without);
		for (String n : new String[]{"Gaspare", "Vito", "Giuseppe", "Alberto", "Salvatore", "Maria", "Rosalia"}) {
			assertTrue(names.contains(n) && NameDays.cycleDay(n) >= 0, "the name day of " + n);
		}
	}
}
