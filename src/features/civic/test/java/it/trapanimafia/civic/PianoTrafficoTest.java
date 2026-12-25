package it.trapanimafia.civic;

import it.trapanimafia.civic.PianoTraffico.Esito;
import it.trapanimafia.civic.PianoTraffico.Misura;
import it.trapanimafia.civic.PianoTraffico.Zona;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The traffic plan of phase 19 [UL-46]: how it moves with each measure, the money, the votes, and no package that is the best on everything. */
class PianoTrafficoTest {
	private static final int ALL = 1 << Misura.values().length;

	@Test
	void everyMeasureTakesCarsOffTheTown() {
		for (int bits = 0; bits < ALL; bits++) {
			Set<Misura> plan = PianoTraffico.decode(bits);
			assertEquals(bits, PianoTraffico.code(plan));
			for (Misura m : Misura.values()) {
				if (plan.contains(m)) {
					continue;
				}
				Set<Misura> more = EnumSet.copyOf(plan.isEmpty() ? EnumSet.noneOf(Misura.class) : plan);
				more.add(m);
				assertTrue(PianoTraffico.traffic(more, "") <= PianoTraffico.traffic(plan, "") + 1e-9, "never more cars in the whole town: " + plan + " + " + m);
				assertTrue(PianoTraffico.traffic(more, "CENTRO") <= PianoTraffico.traffic(plan, "CENTRO") + 1e-9, "nor in the old town: " + plan + " + " + m);
				assertEquals(m.cents, PianoTraffico.of(more).cents() - PianoTraffico.of(plan).cents(), "the money adds up");
			}
		}
		assertTrue(PianoTraffico.traffic(EnumSet.of(Misura.ZTL_SERA), "BORGO") > 1, "the cars kept out of the centre go round by the avenues");
		assertTrue(PianoTraffico.traffic(EnumSet.of(Misura.SOSTA_CARA), "VILLA_ROSINA") > 1, "and who does not pay parks farther out");
	}

	@Test
	void fewerCarsFasterAndQuieter() {
		Esito now = PianoTraffico.of(Set.of()), shuttle = PianoTraffico.of(EnumSet.of(Misura.NAVETTA));
		for (Zona z : new Zona[] {Zona.CENTRO, Zona.NUOVA}) {
			assertTrue(shuttle.zones().get(z).minutes() < now.zones().get(z).minutes() && shuttle.zones().get(z).noise() < now.zones().get(z).noise(), z.name());
		}
		assertTrue(PianoTraffico.of(EnumSet.of(Misura.ZONA_30)).zones().get(Zona.PERIFERIA).minutes() > now.zones().get(Zona.PERIFERIA).minutes(), "at thirty one goes slower");
		assertTrue(PianoTraffico.of(EnumSet.of(Misura.ZONA_30)).zones().get(Zona.PERIFERIA).noise() < now.zones().get(Zona.PERIFERIA).noise() - 2, "and quieter");
		for (Zona z : Zona.values()) {
			assertEquals(0, now.zones().get(z).shops(), 1e-9);
			assertEquals(0, now.zones().get(z).esteem(), 1e-9, "the town as it is, is the measure of the rest");
		}
	}

	private static int best(ToDoubleFunction<Esito> of) {
		int best = 0;
		for (int bits = 1; bits < ALL; bits++) {
			if (of.applyAsDouble(PianoTraffico.of(PianoTraffico.decode(bits))) > of.applyAsDouble(PianoTraffico.of(PianoTraffico.decode(best)))) {
				best = bits;
			}
		}
		return best;
	}

	@Test
	void noPackageIsTheBestOnEverything() {
		Set<Integer> winners = new HashSet<>();
		winners.add(best(Esito::esteem));
		winners.add(best(e -> -e.minutes()));
		winners.add(best(e -> e.zones().get(Zona.CENTRO).shops()));
		winners.add(best(e -> e.cents()));
		assertTrue(winners.size() >= 4, "a different package for the people, for the clock, for the shops and for the money: " + winners.stream().map(PianoTraffico::decode).toList());
	}

	@Test
	void theCouncil() {
		Set<Misura> liked = EnumSet.of(Misura.NAVETTA, Misura.SCUOLE), stern = EnumSet.of(Misura.SOSTA_CARA, Misura.ZTL_SERA);
		assertTrue(PianoTraffico.votes(liked, 30) >= PianoTraffico.MAJORITY, "the shuttle and the schools pass: " + PianoTraffico.votes(liked, 30));
		assertTrue(PianoTraffico.votes(stern, 0) < PianoTraffico.MAJORITY, "paying more and nothing else does not: " + PianoTraffico.votes(stern, 0));
		assertEquals(0, PianoTraffico.votes(Set.of(), 100), "there is nothing to vote on");
		int passed = 0;
		for (int bits = 1; bits < ALL; bits++) {
			Set<Misura> plan = PianoTraffico.decode(bits);
			assertTrue(PianoTraffico.votes(plan, 60) >= PianoTraffico.votes(plan, 0), "who is esteemed is heard more");
			passed += PianoTraffico.votes(plan, 20) >= PianoTraffico.MAJORITY ? 1 : 0;
		}
		assertTrue(passed >= ALL / 7 && passed <= ALL * 7 / 10, "some packages pass and some do not: " + passed + " of " + (ALL - 1));
	}

	/** For tools/mappa_piano.py, when TRAPANI_PIANO says where: the town as it is and three packages. */
	@Test
	void writesThePlansForTheMap() throws Exception {
		String target = System.getenv("TRAPANI_PIANO");
		if (target == null) {
			return;
		}
		StringBuilder json = new StringBuilder("[");
		for (int bits : new int[] {0, PianoTraffico.code(EnumSet.of(Misura.ZTL_SERA, Misura.SOSTA_CARA)), PianoTraffico.code(EnumSet.of(Misura.NAVETTA, Misura.SCUOLE)),
				PianoTraffico.code(EnumSet.of(Misura.ZTL_SERA, Misura.NAVETTA, Misura.CICLABILE, Misura.SCUOLE))}) {
			Set<Misura> plan = PianoTraffico.decode(bits);
			Esito e = PianoTraffico.of(plan);
			json.append(json.length() > 1 ? "," : "").append("{\"misure\":[");
			int k = 0;
			for (Misura m : plan) {
				json.append(k++ == 0 ? "" : ",").append('"').append(m.name()).append('"');
			}
			json.append("],\"cents\":").append(e.cents()).append(",\"voti\":").append(PianoTraffico.votes(plan, 20)).append(",\"zone\":{");
			k = 0;
			for (Zona z : Zona.values()) {
				PianoTraffico.Voce v = e.zones().get(z);
				json.append(k++ == 0 ? "" : ",").append(String.format(java.util.Locale.ROOT, "\"%s\":[%.1f,%.2f,%.1f,%.1f,%.1f,%.3f]", z.name(), v.cars(), v.minutes(), v.noise(), v.shops(), v.esteem(),
						v.cars() / z.room));
			}
			json.append("}}");
		}
		Path out = Path.of(target);
		Files.createDirectories(out.getParent());
		Files.writeString(out, json.append("]").toString());
		// which zone each square of a hundred blocks belongs to, for the colours of the map
		StringBuilder grid = new StringBuilder();
		for (int z = -3000; z < 3000; z += 100) {
			for (int x = -1600; x < 5200; x += 100) {
				grid.append(Zona.of(it.trapanimafia.residents.gen.Quartiere.at(x + 50, z + 50).name()).name().charAt(0));
			}
			grid.append('\n');
		}
		Files.writeString(out.resolveSibling("zone.txt"), grid.toString());
	}
}
