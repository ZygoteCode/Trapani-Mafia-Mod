package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Lucidita.Esito;
import it.trapanimafia.ombre.Catalogo.Sostanza;
import it.trapanimafia.ombre.Serata.No;
import it.trapanimafia.ombre.Serata.Offerte;
import it.trapanimafia.ombre.Stato.Fase;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ten thousand lives of three years of the town (phase 30 [DD-46]), with the rules of the game and nothing else: whoever never says yes, whoever does now and then, whoever does more and more, whoever stops with somebody's help, whoever falls
 * again. Nobody who says yes is ever better off, in money, in work, in who loves them, in strength, in time; whoever asks for help is always better off than whoever does not. Written to build/pagine/simulatore.json, for tools/preview_equilibrio.py.
 */
class SimulatoreTest {
	private static final int VITE = 2_000, GIORNI = 84;
	private static final long GIORNO = 24_000, ORA = 1_000;

	enum Vita {
		MAI, OGNI_TANTO, SEMPRE_DI_PIU, CHIEDE_AIUTO, RICADE
	}

	/** What one is left with at the end of a day: euros, trust of those at home, strength out of a hundred, hours lost since the beginning, whether one has a job. */
	private record Fine(double soldi, double affetto, double forze, double ore, double lavoro) {
	}

	private static double[][] vita(Vita how, long seed) {
		SplittableRandom r = new SplittableRandom(seed);
		UUID id = new UUID(seed * 0x9E3779B97F4A7C15L, seed * 0x2545F4914F6CDD1DL);
		Stato s = Stato.MAI;
		Offerte o = Offerte.NESSUNA;
		Conti c = Conti.NIENTE;
		Richiami w = Richiami.NESSUNO;
		Pensieri t = Pensieri.NESSUNO;
		double money = 12_000, love = 60, lost = 0;
		int falls = 0;
		double[][] out = new double[GIORNI][];
		for (int k = 0; k < GIORNI; k++) {
			long day = 28 + k, noon = day * GIORNO + 6 * ORA;
			boolean helped = how == Vita.CHIEDE_AIUTO && k >= 30 || how == Vita.RICADE && k >= 30;
			s = s.passa(noon, day, helped);
			if (helped && k % 3 == 0) {
				s = s.aiuta(18, 2);
			}
			// the morning: what is missing, who has paid for one
			if (c.mattina(day)) {
				long had = (long) Math.min(money, c.cents());
				money -= had;
				c = c.trovato(had, "a", day);
			}
			if (c.scrive(day) > 0) {
				if (c.debito() < money) {
					money -= c.debito();
					c = c.restituito();
				} else {
					love -= c.scrive(day) == 2 ? 6 : 1;
					c = c.chiesto();
				}
			}
			// the shift: eleven euros, from Monday to Saturday
			boolean bad = s.fase(noon) != Fase.NIENTE || s.bisogno() >= Stato.ASTINENZA - 15 && r.nextInt(3) > 0;
			if (w.fuori()) {
				if (w.mancano(Math.max(0, s.giorniPuliti(day))) == 0) {
					w = w.torna();
				}
			} else if (CityCalendar.weekday(day) != 6 && !w.aCasa(day)) {
				if (bad) {
					w = w.sbaglia(day);
					if (w.esito(day) == Esito.VIA) {
						w = w.perde("mestiere:barista:9", day);
					} else if (w.esito(day) == Esito.RICHIAMO) {
						money += 550;
					}
				} else {
					money += 1_100;
				}
			}
			money -= 420; // one eats
			money = Math.max(0, money);
			// those at home
			int days = Pensieri.daQuanto(s.quando(), day);
			if (t.tocca(days, day)) {
				t = t.avanti(day);
				love -= 5;
			} else if (days == 0 && t.passo() > 0) {
				t = t.respira();
				love += 4;
			}
			love = Math.clamp(love + (days == 0 ? 0.35 : -0.5) + (helped ? 0.3 : 0), 0, 100);
			// the evening
			boolean wanted = Serata.cercato(o, s, day);
			if (Serata.ora(day, 23, wanted) && Serata.tocca(id, day, Serata.quanto(o, s, day)) || (how == Vita.SEMPRE_DI_PIU || how == Vita.CHIEDE_AIUTO || how == Vita.RICADE) && k == 3 || how == Vita.OGNI_TANTO && k == 9) {
				o = o.offre("a", day);
				boolean yes = switch (how) {
					case MAI -> false;
					case OGNI_TANTO -> r.nextInt(3) == 0 || k == 9;
					case SEMPRE_DI_PIU -> true;
					case CHIEDE_AIUTO -> k < 30;
					case RICADE -> k < 30 || falls < 2 && k > 44 && r.nextInt(3) == 0;
				};
				if (yes) {
					falls += k >= 30 ? 1 : 0;
					Sostanza what = Catalogo.tutte().get(r.nextInt(6));
					long night = day * GIORNO + 17 * ORA;
					s = s.usa(what, night, day);
					o = o.dettoSi();
					c = c.domani(day + 1, Conti.manca(s.volte(), seed ^ day));
					lost += 1.5 + Effetto.lungo(what) / (double) ORA; // the evening, and what it takes to be oneself again
				} else {
					o = o.dettoNo(No.values()[r.nextInt(3)]);
					s = s.rifiuta();
					love += 0.2;
				}
			}
			lost += s.bisogno() >= Stato.ASTINENZA ? 3 : 0;
			out[k] = new double[] {money / 100, love, s.forze() * (1 - s.bisogno() / 250), lost, w.fuori() ? 0 : 100};
		}
		return out;
	}

	@Test
	void nobodyWhoSaysYesIsBetterOff() throws Exception {
		Map<Vita, double[][]> mean = new EnumMap<>(Vita.class);
		for (Vita v : Vita.values()) {
			double[][] sum = new double[GIORNI][5];
			for (int k = 0; k < VITE; k++) {
				double[][] one = vita(v, 90_000L + k * 7919L);
				for (int d = 0; d < GIORNI; d++) {
					for (int m = 0; m < 5; m++) {
						sum[d][m] += one[d][m] / VITE;
					}
				}
			}
			mean.put(v, sum);
		}
		StringBuilder b = new StringBuilder("{");
		mean.forEach((v, days) -> {
			b.append(b.length() > 1 ? ",\n" : "").append("\"").append(v.name().toLowerCase(java.util.Locale.ROOT)).append("\": [");
			for (int d = 0; d < GIORNI; d++) {
				b.append(d > 0 ? "," : "").append(java.util.Arrays.toString(java.util.Arrays.stream(days[d]).map(x -> Math.round(x * 100) / 100.0).toArray()));
			}
			b.append("]");
		});
		Files.createDirectories(Path.of("build/pagine"));
		Files.writeString(Path.of("build/pagine/simulatore.json"), b.append("}\n").toString());
		String[] what = {"money", "affection", "strength", "time", "work"};
		double[] never = mean.get(Vita.MAI)[GIORNI - 1];
		for (Vita v : Vita.values()) {
			double[] end = mean.get(v)[GIORNI - 1];
			System.out.println(v + " " + java.util.Arrays.toString(java.util.Arrays.stream(end).map(x -> Math.round(x * 10) / 10.0).toArray()));
			if (v != Vita.MAI) {
				for (int m = 0; m < 5; m++) {
					assertTrue(m == 3 ? end[m] > never[m] : end[m] <= never[m] + (m == 4 || m == 2 ? 1e-9 : -0.5), v + " is better off in " + what[m] + ": " + end[m] + " " + never[m]);
				}
			}
		}
		double[] on = mean.get(Vita.SEMPRE_DI_PIU)[GIORNI - 1];
		for (Vita v : List.of(Vita.CHIEDE_AIUTO, Vita.RICADE)) {
			double[] end = mean.get(v)[GIORNI - 1];
			for (int m = 0; m < 5; m++) {
				assertTrue(m == 3 ? end[m] < on[m] : end[m] > on[m], v + " is worse off than who does not ask, in " + what[m]);
			}
		}
		double[] helped = mean.get(Vita.CHIEDE_AIUTO)[GIORNI - 1], again = mean.get(Vita.RICADE)[GIORNI - 1];
		assertTrue(again[1] > on[1] + 5 && again[1] <= helped[1], "whoever falls again is still nearer to the others than whoever never asked");
	}
}
