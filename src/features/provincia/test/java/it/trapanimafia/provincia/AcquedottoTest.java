package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The water of the province over twenty-eight cycles (phase 20 [PV-14]): the reservoir and its seasons, the turns, the tankers, the burst mains. */
class AcquedottoTest {
	@Test
	void theSeasonsOfTheReservoir() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Map<Tempo.Stagione, double[]> level = new TreeMap<>();
		Map<String, int[]> each = new TreeMap<>();
		double low = 1, high = 0;
		int days = 28 * CityCalendar.CYCLE, bursts = 0, stopped = 0;
		for (long day = 1; day < days; day++) {
			s.fino(day);
			double[] v = level.computeIfAbsent(Tempo.stagione(day), k -> new double[2]);
			v[0] += s.acqua.invaso;
			v[1]++;
			low = Math.min(low, s.acqua.invaso);
			high = Math.max(high, s.acqua.invaso);
			stopped += s.acqua.fermo > 0 ? 1 : 0;
			bursts += (int) s.fatti.stream().filter(f -> f.giorno() == s.giorno && f.tipo().equals("acqua_guasto")).count();
			for (Comuni.Profilo c : Comuni.all()) {
				int[] n = each.computeIfAbsent(c.id(), k -> new int[4]);
				n[0] += Acquedotto.aTurni(s, c.id()) ? 1 : 0;
				n[1] += Acquedotto.secco(s, c.id(), day) ? 1 : 0;
				n[2] += Acquedotto.autobotte(s, c.id(), day) ? 1 : 0;
				n[3] += (int) s.paesi.get(c.id()).indice(Problema.ACQUA);
				assertTrue(!Acquedotto.secco(s, c.id(), day) || !Acquedotto.acqua(s, c.id(), day, 10), "a dry day is dry");
				assertTrue(!Acquedotto.autobotte(s, c.id(), day) || Acquedotto.secco(s, c.id(), day), "the tanker comes on a dry day");
			}
		}
		level.forEach((k, v) -> System.out.printf("invaso in %s: %.2f%n", k, v[0] / v[1]));
		System.out.printf("invaso da %.2f a %.2f, dissalatore fermo %d giorni su %d, tubi rotti %d%n", low, high, stopped, days, bursts);
		int turns = 0, dry = 0, tankers = 0;
		for (Map.Entry<String, int[]> e : each.entrySet()) {
			int[] n = e.getValue();
			System.out.printf("  %s: a turni %d giorni, senza acqua %d, autobotte %d, indice medio %d%n", e.getKey(), n[0], n[1], n[2], n[3] / days);
			turns += n[0];
			dry += n[1];
			tankers += n[2];
		}
		double share = turns / 24.0 / days;
		System.out.printf("a turni %.2f del tempo%n", share);
		assertTrue(level.get(Tempo.Stagione.PRIMAVERA)[0] / level.get(Tempo.Stagione.PRIMAVERA)[1] > level.get(Tempo.Stagione.AUTUNNO)[0] / level.get(Tempo.Stagione.AUTUNNO)[1], "fuller after the winter than after the summer");
		assertTrue(low < 0.35 && high > 0.7, "it empties and it fills");
		assertTrue(share > 0.05 && share < 0.35, "by turns some of the time, not always: " + share);
		assertTrue(tankers > 40 && tankers < dry, "the tanker when the turns are not enough");
		assertTrue(bursts > 150 && bursts < 900, bursts + " burst mains");
		assertEquals(0, each.get("trapani")[0], "the city has its own turns");
		assertTrue(Comuni.all().stream().filter(c -> each.get(c.id())[0] > 0).count() > 15, "nearly every town knows them");
	}

	@Test
	void aCallShortensIt() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		long day = 1;
		while (s.acqua.guasti.values().stream().noneMatch(g -> g.fino > s.giorno + 1)) {
			s.fino(day++);
		}
		String where = s.acqua.guasti.entrySet().stream().filter(e -> e.getValue().fino > s.giorno + 1).findFirst().orElseThrow().getKey();
		assertTrue(Acquedotto.segnala(s, where, s.giorno));
		assertFalse(Acquedotto.segnala(s, where, s.giorno), "once is enough");
		s.fino(s.giorno + 1);
		assertFalse(s.acqua.guasti.containsKey(where) && s.acqua.guasti.get(where).segnalato, "mended the day after");
	}
}
