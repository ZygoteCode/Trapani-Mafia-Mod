package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The transparent budget of the Comune (phase 16 [NC-51]): what comes in and what goes out in a month of the game, in the scale of the game, worked out from
 * the world as it is: the people who pay the local taxes, the region's transfer, the damages paid by the convicted; the buses, the confiscated buildings
 * kept open, the feasts of the month, the schools, the upkeep, and the extraordinary commission when the Comune is dissolved. Everyone can read it.
 */
final class Bilancio {
	/** Damages paid to the civil parties since the server started, in cents (the Comune is one of them). */
	static final AtomicLong DAMAGES = new AtomicLong();

	static final long TAX = 900, REGION = 2_500_000, BUS = 60_000, LINES = 17, BUILDING = 120_000, FEAST = 400_000, SCHOOLS = 800_000, UPKEEP = 600_000,
			COMMISSION = 300_000;

	private Bilancio() {
	}

	/** A line of the budget: its key ({@code trapani_mafia.bilancio.<key>}) and the amount in cents, positive in, negative out. */
	record Voce(String key, long cents) {
	}

	/** The feast days of a cycle: the town's own and the four great processions. */
	static int feasts(long day) {
		long first = day - CityCalendar.cycleDay(day);
		int n = 4;
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			n += CityCalendar.festa(first + d).isEmpty() ? 0 : 1;
		}
		return n;
	}

	static List<Voce> lines(long adults, long damages, int openBuildings, int feasts, boolean dissolved) {
		List<Voce> out = new ArrayList<>();
		out.add(new Voce("tributi", adults * TAX));
		out.add(new Voce("regione", REGION));
		if (damages > 0) {
			out.add(new Voce("risarcimenti", damages));
		}
		out.add(new Voce("trasporti", -BUS * LINES));
		out.add(new Voce("beni", -BUILDING * openBuildings));
		out.add(new Voce("feste", -FEAST * feasts));
		out.add(new Voce("scuole", -SCHOOLS));
		out.add(new Voce("manutenzione", -UPKEEP));
		if (dissolved) {
			out.add(new Voce("commissione", -COMMISSION));
		}
		return out;
	}

	/** The budget of the month as the Comune app receives it: "key=cents;key=cents...". */
	static String tallies(MinecraftServer server, long day) {
		Census census = ResidentsFeature.census();
		long adults = census == null ? 0 : census.residents().stream().filter(r -> r.alive && r.identity().age() >= 18).count();
		int open = 0;
		for (CivicData.Confiscation c : CivicFeature.data(server).confiscations()) {
			open += CivicData.Phase.of(c, day) == CivicData.Phase.OPEN ? 1 : 0;
		}
		StringBuilder s = new StringBuilder();
		List<Voce> all = lines(adults, DAMAGES.get(), open, feasts(day), Comune.data(server).dissolved(day));
		if (PianoComune.current() != 0) {
			all.add(new Voce("piano", PianoTraffico.of(PianoTraffico.decode(PianoComune.current())).cents()));
		}
		Velocita.Conto c = Velocita.conto(server, day);
		if (c.incasso() > 0) {
			all.add(new Voce("multe_" + Velocita.destinazione(PianoTraffico.decode(PianoComune.current())), c.incasso()));
		}
		for (Voce v : all) {
			s.append(s.isEmpty() ? "" : ";").append(v.key()).append('=').append(v.cents());
		}
		return s.toString();
	}
}
