package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Carriera.Grado;
import it.trapanimafia.provincia.pompieri.Carriera.Passo;
import it.trapanimafia.provincia.pompieri.PaginaCarriera.Davanti;
import it.trapanimafia.provincia.pompieri.Percorso.Fatto;
import it.trapanimafia.provincia.pompieri.Percorso.Tappa;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The career of a fireman (phase 26 [VF-38, VF-42]): the course at the tower, the competition, the crews, the ranks, the reports, the papers. */
class CarrieraTest {
	/** Somebody who runs it: where they are, and what they have been told on the way. */
	private static final class Corridore {
		final Percorso p = new Percorso();
		final List<Fatto> detto = new ArrayList<>();
		/** Blocks a tick at a run. */
		final double passo;
		double x = Percorso.VIA[0] + 0.5, y = Percorso.SUOLO, z = Percorso.VIA[1] + 0.5;

		Corridore(double passo) {
			this.passo = passo;
		}

		void fermo(int ticks) {
			for (int k = 0; k < ticks; k++) {
				dice(p.passo(x, y, z));
			}
		}

		void dice(Fatto f) {
			if (f != Fatto.NIENTE) {
				detto.add(f);
			}
		}

		/** To a point, at a part of the full speed; the slowness of a load is that of the game. */
		void va(double tx, double ty, double tz, double part) {
			double v = passo * part * (p.carico() ? p.tappa() == Tappa.MANICHINO ? 0.7 : 0.85 : 1);
			while (Math.hypot(Math.hypot(tx - x, tz - z), ty - y) > v) {
				double n = Math.hypot(Math.hypot(tx - x, tz - z), ty - y);
				x += (tx - x) / n * v;
				y += (ty - y) / n * v;
				z += (tz - z) / n * v;
				dice(p.passo(x, y, z));
			}
			x = tx;
			y = ty;
			z = tz;
			dice(p.passo(x, y, z));
		}

		void sacchi(int think) {
			for (int k = 0; k < Percorso.QUANTI; k++) {
				va(Percorso.SACCHI[0] - 0.6, Percorso.SUOLO, Percorso.SACCHI[1] + 0.5, 1);
				fermo(think);
				assertTrue(p.prende(Tappa.SACCHI));
				va(Percorso.POSA[0] + 0.9, Percorso.SUOLO, Percorso.POSA[1] + 0.9, 1);
			}
		}

		void muro() {
			va(5691.5, Percorso.SUOLO, Percorso.MURO + 1.6, 1);
			va(5691.5, Percorso.SUOLO + 1, Percorso.MURO + 0.7, 0.6);
			va(5691.5, Percorso.SUOLO + 1, Percorso.MURO + 0.2, 0.6);
			va(5692, Percorso.SUOLO, Percorso.MURO - 0.8, 1);
		}

		void trave() {
			va(Percorso.TRAVE + 0.5, Percorso.SUOLO + 0.5625, Percorso.TRAVE_DA + 0.8, 0.6);
			va(Percorso.TRAVE + 0.6, Percorso.SUOLO + 0.5625, Percorso.TRAVE_A + 0.4, 0.65);
		}

		void torre(int think) {
			va(5691.6, Percorso.SUOLO, Percorso.MANICHINO[1] + 1.4, 1);
			fermo(think);
			assertTrue(p.prende(Tappa.MANICHINO));
			va(5692.5, Percorso.SUOLO, 842.5, 1);
			va(5692.5, Percorso.SUOLO, 837, 1);
			va(Percorso.SCALA[0] + 0.5, Percorso.SUOLO, Percorso.SCALA[1] + 0.8, 1);
			double climb = 0.1175 / passo; // a ladder is climbed at the pace of the game, whoever climbs it
			va(Percorso.SCALA[0] + 0.5, Percorso.CIMA, Percorso.SCALA[1] + 0.5, climb);
			va(Percorso.CAMPANA[0] - 1.5, Percorso.CIMA, Percorso.CAMPANA[1] + 1.2, 1);
			fermo(think);
		}
	}

	@Test
	void theCourseIsRun() {
		StringBuilder times = new StringBuilder();
		double best = 0;
		for (double[] who : new double[][] {{0.28, 4}, {0.24, 10}, {0.216, 18}}) {
			Corridore c = new Corridore(who[0]);
			int think = (int) who[1];
			c.fermo(think);
			c.sacchi(think);
			c.muro();
			c.trave();
			assertFalse(c.p.suona(), "not from the ground");
			c.torre(think);
			assertTrue(c.p.suona());
			assertEquals(List.of(Fatto.POSATO, Fatto.SACCHI_FATTI, Fatto.SCAVALCATO, Fatto.SULLA_TRAVE, Fatto.TRAVE_FATTA, Fatto.IN_SALVO, Fatto.IN_CIMA), c.detto);
			times.append(String.format(java.util.Locale.ROOT, " %.1f", c.p.secondi()));
			best = best == 0 ? c.p.secondi() : best;
			assertTrue(c.p.secondi() < Carriera.regole().limite(), "even at an easy pace one is within the limit: " + c.p.secondi());
			assertTrue(c.p.secondi() < Carriera.regole().gradi().get(Grado.CAPO_SQUADRA).percorso(), "" + c.p.secondi());
		}
		assertTrue(best > 18 && best < 29, "nobody does it in ten seconds: " + best);
		System.out.println("  percorso: di corsa, svelto, con calma" + times);
	}

	/** Who goes round the wall, or puts a foot down, is told, and goes back. */
	@Test
	void nobodySkipsAnything() {
		Corridore c = new Corridore(0.28);
		assertFalse(c.p.prende(Tappa.MANICHINO), "the dummy is not the first thing");
		c.va(5694.6, Percorso.SUOLO, 850, 1);
		assertEquals(List.of(Fatto.GIRATO), c.detto, "past the wall without the bags");
		assertEquals(Tappa.SACCHI, c.p.tappa());
		c.sacchi(3);
		c.detto.clear();
		c.va(5694.6, Percorso.SUOLO, 850, 1); // beside the wall
		assertTrue(c.detto.contains(Fatto.GIRATO) && !c.detto.contains(Fatto.SCAVALCATO), c.detto.toString());
		assertEquals(Tappa.MURO, c.p.tappa());
		c.va(5694.6, Percorso.SUOLO, 858.5, 1);
		c.muro();
		assertEquals(Tappa.TRAVE, c.p.tappa());
		c.detto.clear();
		c.va(Percorso.TRAVE + 0.5, Percorso.SUOLO + 0.5625, Percorso.TRAVE_DA + 0.8, 0.6);
		c.va(Percorso.TRAVE + 0.5, Percorso.SUOLO + 0.5625, Percorso.TRAVE_DA - 1.5, 0.6);
		c.va(Percorso.TRAVE + 1.6, Percorso.SUOLO, Percorso.TRAVE_DA - 1.6, 0.6);
		assertEquals(List.of(Fatto.SULLA_TRAVE, Fatto.CADUTO), c.detto);
		c.va(Percorso.TRAVE + 0.5, Percorso.SUOLO + 0.5625, Percorso.TRAVE_A + 0.4, 0.6); // up again half way: it does not count
		assertEquals(Tappa.TRAVE, c.p.tappa());
		c.va(Percorso.TRAVE + 1.6, Percorso.SUOLO, Percorso.TRAVE_DA + 1.9, 1);
		c.trave();
		assertEquals(Tappa.MANICHINO, c.p.tappa());
		for (Tappa t : Tappa.values()) {
			PagineScritte.testo(PaginaCarriera.t("percorso.meta." + t.name().toLowerCase(java.util.Locale.ROOT)));
		}
		for (Fatto f : Fatto.values()) {
			if (f != Fatto.NIENTE) {
				PagineScritte.testo(PaginaCarriera.t("percorso.fatto." + f.name().toLowerCase(java.util.Locale.ROOT)));
			}
		}
	}

	private static boolean vuoto(String s) {
		return s == null || s.equals(Column.AIR);
	}

	/** Every piece of the course and the way from one to the next are on free ground, the ladder goes up to the bell. */
	@Test
	void theCourtOfMilo() {
		CityRepository.Loaded data = CityRepository.over(5640, 780, 5760, 890);
		Monument house = Monument.all(data.data()).stream().filter(m -> m.name().equals("caserma_milo")).findFirst().orElseThrow();
		Column c = new Column();
		List<int[]> free = new ArrayList<>(List.of(Percorso.VIA, Percorso.ISTRUTTORE, Percorso.SACCHI, Percorso.POSA, Percorso.MANICHINO, new int[] {Percorso.MANICHINO[0] + 1, Percorso.MANICHINO[1]}, Percorso.SALVO, new int[] {5693, 836}));
		for (int x = Percorso.MURO_DA; x <= Percorso.MURO_A; x++) {
			free.add(new int[] {x, Percorso.MURO});
		}
		for (int z = 842; z <= 870; z++) {
			for (int x = 5690; x <= 5694; x++) {
				free.add(new int[] {x, z});
			}
		}
		for (int z = 832; z <= 840; z++) {
			free.add(new int[] {5692, z});
		}
		for (int x = 5700; x <= 5712; x++) { // the three fires, and who stands before them
			for (int z = 867; z <= 870; z++) {
				free.add(new int[] {x, z});
			}
		}
		for (int[] at : free) {
			house.plan(at[0], at[1], c);
			assertTrue(vuoto(c.get(1)) && vuoto(c.get(2)), at[0] + "," + at[1] + ": " + c.get(1) + " " + c.get(2));
		}
		house.plan(5692, 841, c);
		assertTrue(c.get(1).contains("porta_") && c.get(2).contains("porta_"), "the door to the tower: " + c.get(1));
		house.plan(Percorso.SCALA[0], Percorso.SCALA[1], c);
		for (int y = 1; y <= Percorso.CIMA - Percorso.SUOLO; y++) {
			assertTrue(c.get(y).contains("ladder"), y + ": " + c.get(y));
		}
		house.plan(Percorso.CAMPANA[0], Percorso.CAMPANA[1], c);
		assertTrue(c.solid(Percorso.CIMA - Percorso.SUOLO) && vuoto(c.get(Percorso.CIMA - Percorso.SUOLO + 1)) && vuoto(c.get(Percorso.CIMA - Percorso.SUOLO + 2)), "the floor of the bell");
		for (VitaCaserma.Chi o : VitaCaserma.aula()) {
			house.plan(o.x(), o.z(), c);
			assertTrue(c.get(1) != null && c.get(1).contains("sedia"), o + ": " + c.get(1));
		}
		assertEquals(8, VitaCaserma.aula().stream().map(o -> o.x() + "," + o.z()).distinct().count());
	}

	/** Goes through the competition, with so many chances out of a hundred of knowing an answer. */
	private static Carriera concorre(String who, long day, int knows, int seconds, SplittableRandom rng) {
		Carriera c = Carriera.NIENTE.iscrive(day);
		assertFalse(c.pronto(day), "the test is not on the day one applies");
		day++;
		Set<Integer> asked = new HashSet<>();
		while (c.passo() == Passo.SCRITTO) {
			int q = Concorso.quiz(who, c.dal(), c.risposte());
			assertTrue(asked.add(q), "twice the same question");
			c = c.risponde(rng.nextInt(100) < knows, day);
		}
		if (c.passo() == Passo.FUORI) {
			return c;
		}
		c = c.corre(seconds * 10, day);
		if (c.passo() == Passo.PROVA) {
			return c;
		}
		day++;
		Set<Integer> talk = new HashSet<>();
		while (c.passo() == Passo.COLLOQUIO) {
			int q = Concorso.colloquio(who, c.dal(), c.lezioni());
			assertTrue(talk.add(q));
			c = c.parla(Concorso.vale(q, 1 + rng.nextInt(3)), day);
		}
		assertEquals(Passo.GRADUATORIA, c.passo());
		int points = c.punti(9, true), place = Concorso.posto(Carriera.bando(day + 1), Carriera.regole().candidati(), points);
		return c.classifica(place, points, day + 1);
	}

	@Test
	void theCompetition() {
		SplittableRandom rng = new SplittableRandom(26);
		StringBuilder said = new StringBuilder();
		double[][] kinds = {{95, 30}, {80, 42}, {60, 57}};
		double[] in = new double[3];
		for (int k = 0; k < kinds.length; k++) {
			int won = 0, good = 0, out = 0, weeks = 0;
			for (int n = 0; n < 400; n++) {
				long day = 28L * n + 5;
				assertTrue(Carriera.aperto(day));
				Carriera c = concorre("p" + n, day, (int) kinds[k][0], (int) kinds[k][1], rng);
				switch (c.passo()) {
					case CORSO -> won++;
					case IDONEO -> {
						good++;
						weeks += Carriera.settimane(c.posto());
						assertTrue(c.chiamato(c.dal() + 7L * Carriera.settimane(c.posto())) && !c.chiamato(c.dal()));
					}
					default -> out++;
				}
			}
			in[k] = won / 400.0;
			said.append(String.format(java.util.Locale.ROOT, "; chi sa %.0f%% e corre in %.0f s: vince %d%%, idoneo %d%% (in media %.1f settimane), fuori %d%%", kinds[k][0], kinds[k][1], won / 4, good / 4, good == 0 ? 0.0 : weeks / (double) good, out / 4));
		}
		System.out.println("  concorso" + said);
		assertTrue(in[0] > 0.6 && in[0] > in[1] && in[1] > in[2], in[0] + " " + in[1] + " " + in[2]);
		assertTrue(in[2] < 0.2, "" + in[2]);
		// twice a cycle it comes out, and one never waits longer than three weeks
		int open = 0;
		for (long day = 0; day < 28; day++) {
			open += Carriera.aperto(day) ? 1 : 0;
			assertTrue(Carriera.prossimo(day) <= 14);
		}
		assertEquals(2 * Carriera.regole().aperto(), open);
		// who lets the days go by is out of it
		Carriera c = Carriera.NIENTE.iscrive(5);
		assertFalse(c.decaduto(6 + Carriera.regole().perProva()));
		assertTrue(c.decaduto(7 + Carriera.regole().perProva()));
		assertFalse(Carriera.regole().verificato(), "nobody has checked these figures");
	}

	/** From the first lesson to the inspector: how many days it takes who never misses a shift. */
	@Test
	void theCourseAndTheRanks() {
		Carriera c = Carriera.NIENTE.iscrive(5).classifica(3, 82, 12);
		assertEquals(Passo.CORSO, c.passo());
		long day = 13;
		while (c.passo() == Passo.CORSO) {
			assertTrue(c.pronto(day), "day " + day);
			int before = c.lezioni();
			c = switch (c.lezione()) {
				case TEORIA -> c.inClasse(true, day).inClasse(false, day).inClasse(true, day);
				default -> c.impara(day);
			};
			assertEquals(before + 1, c.lezioni());
			assertFalse(c.pronto(day), "one lesson a day");
			day++;
		}
		assertTrue(c.inServizio() && c.grado() == Grado.VIGILE && c.lettera() >= 'A' && c.lettera() <= 'D');
		assertEquals(0, new Carriera(Passo.CORSO, 13, 0, 0, 0, 0, 3, 0, 12, Grado.VIGILE, 0, 0, 0, 0, 0).inClasse(false, 13).inClasse(false, 13).inClasse(true, 13).lezioni(), "one right answer in three is not enough");
		long began = day;
		StringBuilder said = new StringBuilder();
		long paid = 0;
		int nights = 0, days = 0;
		while (c.grado() != Grado.ISPETTORE && day < began + 300) {
			if (c.turno(day) != 0) {
				days += c.turno(day) == 1 ? 1 : 0;
				nights += c.turno(day) == 2 ? 1 : 0;
				for (int k = 0; k < 3; k++) {
					c = c.intervenuto();
					c = c.grado().capo() ? c.scrive(k < 2) : c;
				}
				paid += c.paga();
				c = c.smonta().corre(390, day);
			}
			List<String> missing = c.manca();
			if (missing != null && missing.isEmpty()) {
				if (c.grado().dopo().esame()) {
					Grado was = c.grado();
					for (int k = 0; k < Carriera.INTERNO; k++) {
						c = c.esaminato(k != 2, day);
					}
					assertNotEquals(was, c.grado(), "five right out of six are enough");
				} else {
					c = c.promuove(day);
				}
				said.append(' ').append(c.grado().id()).append(" dopo ").append(day - began).append(" giorni e ").append(c.turni()).append(" turni,");
			}
			day++;
		}
		System.out.println("  gradi:" + said + " paga media per turno " + paid / 100 / Math.max(1, days + nights) + " euro");
		assertEquals(Grado.ISPETTORE, c.grado());
		assertNull(c.manca(), "above it there is nothing");
		assertTrue(Math.abs(days - nights) <= 1, days + " " + nights);
		assertTrue(day - began >= 28 && day - began < 84, "" + (day - began));
		long last = 0;
		for (Grado g : Grado.values()) { // a rank is always paid more than the one before, and never madly
			long pay = Carriera.regole().gradi().get(g).paga();
			assertTrue(pay > last && pay < 20_000, g + " " + pay);
			last = pay;
		}
		Carriera late = new Carriera(Passo.SERVIZIO, 0, 0, 0, 500, 0, 0, 4, 0, Grado.ESPERTO, 0, 9, 30, 0, 0).esaminato(false, 9).esaminato(false, 9).esaminato(true, 9).esaminato(true, 9).esaminato(true, 9).esaminato(true, 9);
		assertTrue(late.grado() == Grado.ESPERTO && late.risposte() == 0 && late.ultima() == 9, "four right out of six are not enough: again tomorrow");
	}

	/** On every day one crew has the day and another the night, each of the four in its turn. */
	@Test
	void theFourCrews() {
		for (long day = 0; day < 56; day++) {
			int by = 0, night = 0;
			for (int k = 0; k < 4; k++) {
				Carriera c = new Carriera(Passo.SERVIZIO, 0, 0, 0, 0, 0, 0, 4, 0, Grado.VIGILE, k, 0, 0, 0, 0);
				by += c.turno(day) == 1 ? 1 : 0;
				night += c.turno(day) == 2 ? 1 : 0;
				assertTrue(c.prossimoTurno(day) - day <= 2);
				if (c.turno(day) == 2) {
					assertEquals(0, c.turno(day + 1), "after a night one sleeps");
				}
			}
			assertEquals(1, by);
			assertEquals(1, night);
		}
	}

	@Test
	void reportsAndPapers() {
		for (Caso c : Caso.values()) {
			for (long seed = 0; seed < 40; seed++) {
				for (Rapporto.Domanda d : Rapporto.Domanda.values()) {
					List<String> all = Rapporto.risposte(c, seed, d);
					assertEquals(Rapporto.RISPOSTE, Set.copyOf(all).size(), c + " " + d);
					int right = 0;
					for (int k = 0; k < all.size(); k++) {
						right += Rapporto.bene(c, seed, d, k) ? 1 : 0;
						PagineScritte.testo(PaginaCarriera.t("rapporto." + d.id() + "." + all.get(k)));
					}
					assertEquals(1, right, c + " " + d);
				}
			}
		}
		int fine = 0, n = 0;
		Map<Istruttoria.Punto, Integer> wrong = new java.util.TreeMap<>();
		for (long day = 0; day < 400; day++) {
			Istruttoria p = Istruttoria.di(day, 7);
			Set<Istruttoria.Punto> bad = p.irregolari();
			n++;
			fine += bad.isEmpty() ? 1 : 0;
			bad.forEach(b -> wrong.merge(b, 1, Integer::sum));
			assertTrue(p.uscite() >= 1 && p.estintori() >= 1 && p.persone() > 0, p.toString());
			assertTrue(p.giusta(bad));
			Set<Istruttoria.Punto> other = EnumSet.copyOf(bad.isEmpty() ? EnumSet.of(Istruttoria.Punto.USCITE) : EnumSet.complementOf(EnumSet.copyOf(bad)).isEmpty() ? EnumSet.of(Istruttoria.Punto.USCITE) : EnumSet.complementOf(EnumSet.copyOf(bad)));
			assertFalse(p.giusta(other));
			PagineScritte.testo(PaginaCarriera.t("pratica.luogo." + p.luogo().id()));
		}
		System.out.println("  pratiche: in regola " + fine + " su " + n + ", irregolarità " + wrong);
		assertTrue(fine > n / 5 && fine < n / 2, "" + fine);
		assertEquals(Istruttoria.Punto.values().length, wrong.size());
	}

	private static PaginaCarriera.Quadro quadro(long day, double hour, String no) {
		return new PaginaCarriera.Quadro("prova", day, hour, true, false, no, List.of(Map.entry("Alex", 288), Map.entry("Baldo V.", 294), Map.entry("Rosalba G.", 317), Map.entry("Nicola P.", 368)));
	}

	/** Every sheet, at every step, before everybody: all the words are there. */
	@Test
	void everySheetHasItsWords() throws java.io.IOException {
		for (int k = 0; k < Concorso.quanteQuiz(); k++) {
			parole("quiz." + k, false);
		}
		for (int k = 0; k < Concorso.quanteCapo(); k++) {
			parole("capo." + k, false);
		}
		for (int k = 0; k < Concorso.quanteColloquio(); k++) {
			parole("colloquio." + k, true);
		}
		Carriera in = new Carriera(Passo.SERVIZIO, 0, 0, 0, 351, 0, 3, 4, 20, Grado.CAPO_SQUADRA, 1, 9, 27, 6, 0);
		Map<String, it.trapanimafia.realestate.compra.Pagina> all = new LinkedHashMap<>();
		List<Carriera> steps = new ArrayList<>(List.of(Carriera.NIENTE, Carriera.NIENTE.iscrive(5), new Carriera(Passo.FUORI, 6, 10, 5, 0, 0, 0, 0, 6, Grado.VIGILE, 0, 0, 0, 0, 0), new Carriera(Passo.PROVA, 6, 10, 9, 662, 0, 0, 0, 6, Grado.VIGILE, 0, 0, 0, 0, 0),
				new Carriera(Passo.COLLOQUIO, 6, 10, 9, 351, 0, 0, 0, 6, Grado.VIGILE, 0, 0, 0, 0, 0), new Carriera(Passo.GRADUATORIA, 8, 10, 9, 351, 5, 0, 0, 7, Grado.VIGILE, 0, 0, 0, 0, 0), new Carriera(Passo.IDONEO, 9, 0, 0, 351, 70, 21, 0, 8, Grado.VIGILE, 0, 0, 0, 0, 0)));
		for (int k = 0; k < 4; k++) {
			steps.add(new Carriera(Passo.CORSO, 9 + k, 0, 0, 0, 84, 3, k, 8 + k, Grado.VIGILE, 0, 0, 0, 0, 0));
		}
		for (Grado g : Grado.values()) {
			steps.add(new Carriera(Passo.SERVIZIO, 0, 0, 0, 351, 0, 3, 4, 8, g, 2, 22, 60, 25, 3));
			steps.add(new Carriera(Passo.SERVIZIO, 0, 0, 0, 0, 0, 3, 4, 8, g, 0, 1, 2, 0, 0));
		}
		for (Carriera c : steps) {
			for (Davanti who : Davanti.values()) {
				for (long day : new long[] {5, 9, 12, 14, 33}) {
					for (String no : new String[] {null, "riposo", "ora", "gia", "patente", "corso"}) {
						PaginaCarriera.di(c, who, quadro(day, 10, no)).voci().forEach(v -> {
							PagineScritte.testo(v.testo());
							PagineScritte.testo(v.valore());
						});
					}
				}
			}
		}
		all.put("bando", PaginaCarriera.di(Carriera.NIENTE, Davanti.BACHECA, quadro(5, 10, null)));
		all.put("scritto", PaginaCarriera.di(Carriera.NIENTE.iscrive(5), Davanti.ESAMINATORE, quadro(6, 10, null)));
		all.put("colloquio", PaginaCarriera.di(new Carriera(Passo.COLLOQUIO, 7, 10, 9, 351, 0, 0, 0, 6, Grado.VIGILE, 0, 0, 0, 0, 0), Davanti.COMANDANTE, quadro(8, 10, null)));
		all.put("graduatoria", PaginaCarriera.graduatoria(5, Concorso.posto(5, 58, 85), "Alex", 85));
		all.put("servizio", PaginaCarriera.di(in, Davanti.BACHECA, quadro(37, 9, null)));
		all.put("rapporto", PaginaCarriera.rapporto(Caso.CORNICIONE, 5, 1, 1));
		all.put("pratica", PaginaCarriera.pratica(Istruttoria.di(16, 7), EnumSet.of(Istruttoria.Punto.INGOMBRO), null));
		all.put("istruttore", PaginaCarriera.di(new Carriera(Passo.CORSO, 14, 0, 0, 0, 84, 3, 1, 13, Grado.VIGILE, 0, 0, 0, 0, 0), Davanti.ISTRUTTORE, quadro(14, 10, null)));
		all.put("fuoco", PaginaCarriera.fuoco(0, false));
		all.put("congedo", PaginaCarriera.congedo(in));
		all.put("rapporto_bene", PaginaCarriera.rapporto(Caso.GAS, 5, 3, 3));
		all.put("rapporto_male", PaginaCarriera.rapporto(Caso.GAS, 5, 3, 1));
		all.put("pratica_male", PaginaCarriera.pratica(Istruttoria.di(16, 7), Set.of(), false));
		all.put("pratica_bene", PaginaCarriera.pratica(Istruttoria.di(16, 7), Set.of(), true));
		all.put("graduatoria_fuori", PaginaCarriera.graduatoria(5, Concorso.posto(5, 58, 63.5), "Alex", 63.5));
		PagineScritte.scrive("vvf_carriera", all);
		for (String key : new String[] {"sms.iscritto", "sms.decaduto", "sms.scorrimento", "sms.interno_male", "lezione.fatta", "lezione.ripeti", "percorso.ancora", "percorso.chi", "colloquio.fine", "giuramento.fatto", "fuoco.via", "fuoco.aspetta", "fuoco.no.olio", "fuoco.no.elettrico", "fuoco.no.legno",
				"fuoco.si.olio", "fuoco.si.elettrico", "fuoco.si.legno", "classe.giusto", "classe.sbagliato", "opzione.esaminatore", "opzione.istruttore", "opzione.comandante", "meta.esaminatore", "meta.istruttore", "meta.comandante", "percorso.occupato", "percorso.pronti", "percorso.linea",
				"percorso.meta", "percorso.istruttore", "percorso.carico", "percorso.dopo", "percorso.campana", "percorso.campana_presto", "percorso.record", "percorso.volo", "percorso.lasciato", "percorso.adesso.sacchi", "percorso.adesso.sacchi.carico", "percorso.adesso.muro", "percorso.adesso.trave",
				"percorso.adesso.manichino", "percorso.adesso.manichino.carico", "percorso.adesso.torre", "percorso.adesso.campana"}) {
			PagineScritte.testo(PaginaCarriera.t(key));
		}
	}

	private static void parole(String key, boolean said) {
		PagineScritte.testo(PaginaCarriera.t(key));
		for (int k = 1; k <= Concorso.RISPOSTE; k++) {
			PagineScritte.testo(PaginaCarriera.t(key + "." + k));
			if (said) {
				PagineScritte.testo(PaginaCarriera.t(key + "." + k + ".dice"));
			}
		}
	}
}
