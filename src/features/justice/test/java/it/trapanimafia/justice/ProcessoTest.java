package it.trapanimafia.justice;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The long trial: its days, its rites, the appeal, the penalty of the final sentence. */
class ProcessoTest {
	@Test
	void eighteenDaysNeverOnTheDaysOfTheTown() {
		long start = CityCalendar.CYCLE + 1;
		long last = Long.MIN_VALUE;
		for (Processo.Fase f : Processo.Fase.values()) {
			long day = Processo.when(start, f);
			assertTrue(day >= last, "the steps in order: " + f);
			assertFalse(CityCalendar.solemn(day), "no hearing on a day of the whole town: " + f);
			assertTrue(CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY, "never the afternoon of the Misteri: " + f);
			last = day;
		}
		assertTrue(Processo.when(start, Processo.Fase.SENTENZA) - start >= 17, "the first degree takes its time");
	}

	@Test
	void theRites() {
		Processo.Data base = new Processo.Data(10, 3, 9, 6, 0, true, "", 0, -2, false);
		int bargain = Processo.judge(base.rite("patteggiamento"), 1);
		assertEquals(Math.round(9 * 2.0 / 3.0), bargain, "the plea bargain: a third off, always a conviction");
		int acquittals = 0, convictions = 0;
		for (long seed = 0; seed < 400; seed++) {
			int full = Processo.judge(base.rite("ordinario"), seed);
			if (full < 0) {
				acquittals++;
			} else {
				convictions++;
				assertEquals(9, full, "the full trial: the whole penalty");
			}
		}
		assertTrue(acquittals > 0 && convictions > 0, "a full trial can go either way");
		int moreDefence = 0;
		for (long seed = 0; seed < 400; seed++) {
			moreDefence += Processo.judge(base.rite("ordinario").defended().defended().defended(), seed) < 0 ? 1 : 0;
		}
		assertTrue(moreDefence >= acquittals, "attending the hearings helps");
	}

	@Test
	void theFinalPenaltyAndTheRegister() {
		var cfg = new Processo.TrapaniConfigs(1000, 60);
		assertEquals(Court.Penalty.FINE, Processo.penalty(2, false, cfg).penalty());
		assertEquals(Court.Penalty.COMMUNITY_SERVICE, Processo.penalty(4, false, cfg).penalty());
		assertEquals(Court.Penalty.SUSPENDED, Processo.penalty(8, true, cfg).penalty(), "with a lawyer up to eight is suspended");
		assertEquals(Court.Penalty.DETENTION, Processo.penalty(8, false, cfg).penalty());
		Processo.Data d = new Processo.Data(5, 6, 9, 3, 1, false, "ordinario", 2, 7, true);
		assertEquals(14_000, Processo.damages(d), "damages to the civil parties with the points");
		assertFalse(Processo.assise(d));
		assertTrue(Processo.assise(new Processo.Data(5, 6, 12, 3, 1, false, "ordinario", 2, 7, true)), "the most serious go before the Corte d'Assise");
		var json = Processo.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Processo.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	/** One hearing of the trial in five is put off by two days, with everything that comes after it; the preliminary hearing never is, and it does not go on for ever. */
	@Test
	void someHearingsArePutOff() {
		int off = 0, longest = 0;
		for (long start = 0; start < 1_000; start++) {
			assertEquals(-1, Processo.rinviata(start, Processo.Fase.GUP));
			long now = start;
			int times = 0;
			while (Processo.rinviata(now, Processo.Fase.DIBATTIMENTO_1) >= 0) {
				assertTrue(Processo.rinviata(now, Processo.Fase.DIBATTIMENTO_1) < Processo.MOTIVI_RINVIO);
				now += Processo.GIORNI_RINVIO;
				times++;
			}
			off += times > 0 ? 1 : 0;
			longest = Math.max(longest, times);
		}
		assertTrue(off > 150 && off < 250 && longest <= 6, off + " of a thousand, " + longest + " times at the most");
		Processo.Data d = new Processo.Data(10, 4, 9, 6, 0, true, "ordinario", 1, -2, false), later = d.rinvia(2);
		assertEquals(12, later.start());
		assertEquals(d.step(), later.step());
		assertTrue(Processo.when(later.start(), Processo.Fase.SENTENZA) >= Processo.when(d.start(), Processo.Fase.SENTENZA));
	}
}
