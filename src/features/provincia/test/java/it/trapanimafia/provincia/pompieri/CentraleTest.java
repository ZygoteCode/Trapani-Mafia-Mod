package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.pompieri.Centrale.Invio;
import it.trapanimafia.provincia.pompieri.Centrale.Mossa;
import it.trapanimafia.provincia.pompieri.Centrale.Stato;
import it.trapanimafia.provincia.pompieri.Centrale.Voce;
import it.trapanimafia.vehicles.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The operations room (phase 26 [VF-40]): no truck in two places, no call without an end, and the server finds the same score as the screen. */
class CentraleTest {
	/** Somebody who answers at once: the nearest station that can go, after a pause for thought. */
	static Centrale bravo(long seed, double pause) {
		Centrale c = new Centrale(seed);
		while (!c.finito()) {
			for (Voce v : c.voci()) {
				if (c.stato(v) != Stato.ATTESA || c.adesso() - v.ora() < pause) {
					continue;
				}
				int best = -1;
				for (int s = 0; s < Centrale.sedi().size(); s++) {
					if (!c.manda(Centrale.sedi().get(s), v.caso()).isEmpty() && (best < 0 || Centrale.minuti(Centrale.sedi().get(s), v) < Centrale.minuti(Centrale.sedi().get(best), v))) {
						best = s;
					}
				}
				if (best >= 0) {
					assertTrue(c.invia(v.id(), best));
				}
			}
			c.passa(0.5);
		}
		return c;
	}

	@Test
	void noTruckIsInTwoPlaces() {
		for (long seed = 0; seed < 60; seed++) {
			Centrale c = bravo(seed, 1);
			assertTrue(c.voci().size() >= 15 && c.voci().size() <= 19);
			for (Sedi.Sede s : Centrale.sedi()) {
				Map<VehicleType, Integer> has = new HashMap<>();
				Flotta.di(s).forEach(m -> has.merge(m.tipo(), 1, Integer::sum));
				List<Invio> out = c.voci().stream().map(c::invio).filter(i -> i != null && i.sede().equals(s.id())).toList();
				for (Invio a : out) {
					Map<VehicleType, Integer> away = new HashMap<>();
					for (Invio b : out) {
						if (b.ora() <= a.ora() && a.ora() < b.rientra()) {
							b.mezzi().forEach(m -> away.merge(m, 1, Integer::sum));
						}
					}
					away.forEach((kind, n) -> assertTrue(n <= has.getOrDefault(kind, 0), s.id() + " " + kind + " " + n));
				}
			}
			for (Voce v : c.voci()) {
				Stato end = c.stato(v);
				assertTrue(end != Stato.FUTURA, "every call comes before the end");
				assertTrue(c.punti(v) >= 0 && c.punti(v) <= 100);
				assertFalse(Comuni.of(v.comune()).isola());
			}
		}
	}

	@Test
	void whoIsQuickDoesBetter() {
		int quick = 0, slow = 0, asleep = 0;
		for (long seed = 100; seed < 140; seed++) {
			quick += bravo(seed, 1).media();
			slow += bravo(seed, 14).media();
			Centrale c = new Centrale(seed);
			c.passa(2_000);
			asleep += c.media();
		}
		System.out.println("  sala operativa: subito " + quick / 40 + ", con calma " + slow / 40 + ", nessuno " + asleep / 40);
		assertTrue(quick / 40 >= SalaOperativa.OTTIMO - 6 && slow < quick - 400 && asleep == 0);
	}

	@Test
	void theServerFindsTheSame() {
		for (long seed = 7; seed < 30; seed++) {
			Centrale c = bravo(seed, 3);
			Centrale again = Centrale.rigioca(seed, c.mosse());
			assertNotNull(again);
			assertEquals(c.media(), again.media(), 1);
			if (c.mosse().size() > 1) {
				List<Mossa> wrong = new ArrayList<>(c.mosse());
				java.util.Collections.reverse(wrong);
				assertNull(Centrale.rigioca(seed, wrong), "not back in time");
				List<Mossa> twice = new ArrayList<>(c.mosse());
				twice.add(twice.getLast());
				assertNull(Centrale.rigioca(seed, twice), "not twice to the same call");
			}
		}
		assertFalse(new Centrale(1).invia(99, 0));
		assertFalse(new Centrale(1).invia(0, 99));
	}
}
