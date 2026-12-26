package it.trapanimafia.sanita;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The health service without the game (phase 27 [OS-50]): when asked with {@code TRAPANI_SANITA=<day>} it writes into {@code build/anteprime-sanita} what {@code tools/anteprima_sanita.py} draws: where everything is, a day of the
 * emergency room hour by hour, a day of calls with who goes and where to, when one flies from each island. All of it comes from the same rules the game uses.
 */
class AnteprimaSanitaTest {
	private static final Path DIR = Path.of("build/anteprime-sanita");

	private static String n(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}

	@Test
	void write() throws Exception {
		String asked = System.getenv("TRAPANI_SANITA");
		long day = asked == null || asked.isBlank() ? 15 : Long.parseLong(asked);
		// always worked out for one day, so that it cannot rot; written only when asked
		StringBuilder places = new StringBuilder("tipo;id;nome;x;z;altro\n");
		Presidio.tutti().forEach(p -> places.append("presidio;").append(p.id()).append(';').append(p.nome()).append(';').append(p.x()).append(';').append(p.z()).append(';').append(String.join(" ", p.reti())).append('\n'));
		Postazione.tutte().forEach(p -> places.append("postazione;").append(p.id()).append(';').append(p.nome()).append(';').append(p.x()).append(';').append(p.z()).append(';').append(p.medico(0, day, 11) ? "medico" : p.declassata(0, day, 11) ? "manca" : "").append('\n'));
		Piazzola.tutte().forEach(p -> places.append("piazzola;").append(p.id()).append(';').append(p.nome()).append(';').append(p.x()).append(';').append(p.z()).append(';').append(p.notte() ? "notte" : "giorno").append('\n'));
		Piazzola.moli().forEach(p -> places.append("molo;").append(p.id()).append(';').append(p.nome()).append(';').append(p.mare()[0]).append(';').append(p.mare()[1]).append(";\n"));
		StringBuilder queue = new StringBuilder("presidio;ora;presenti;codice1;codice2;codice3;codice4;codice5\n");
		int waits = 0;
		for (Presidio p : Presidio.tutti()) {
			for (int hour = 0; hour < 24; hour++) {
				queue.append(p.id()).append(';').append(hour).append(';').append(TriageSala.presenti(p.id(), day, hour + 0.5));
				for (int code = 1; code <= 5; code++) {
					int wait = TriageSala.attesa(p.id(), day, hour + 0.5, code).minuti();
					waits += wait;
					queue.append(';').append(wait);
				}
				queue.append('\n');
			}
		}
		StringBuilder calls = new StringBuilder("ora;comune;tipo;condizione;livello;x;z;da;px;pz;minuti;verso;hx;hz;mezzo\n");
		List<Caso> cases = GeneratoreCasi.giorno(day);
		for (Caso c : cases) {
			Assegnazione sent = c.ambulanza() ? CentraleOperativa.assegna(c.x(), c.z(), c.cosa().livello(), Set.of(), day, c.ora()) : null;
			Presidio to = Destinazione.scegli(c.cosa(), c.x(), c.z(), day).verso();
			MissioneSoccorso m = MissioneSoccorso.per(c.cosa(), c.x(), c.z(), to, day, c.ora());
			calls.append(n(c.ora())).append(';').append(c.comune()).append(';').append(c.tipo()).append(';').append(c.condizione()).append(';').append(c.cosa().livello()).append(';').append(c.x()).append(';').append(c.z()).append(';')
					.append(sent == null ? ";;;;" : sent.da().id() + ";" + sent.da().x() + ";" + sent.da().z() + ";" + sent.minuti()).append(sent == null ? "" : ";").append(to.id()).append(';').append(to.x()).append(';').append(to.z()).append(';').append(m.mezzo()).append('\n');
		}
		StringBuilder flights = new StringBuilder("piazzola;giorno;vento;ora;stato\n");
		Piazzola home = Piazzola.di("abate");
		int flown = 0;
		for (Piazzola p : Piazzola.tutte()) {
			if (p.isola().isEmpty()) {
				continue;
			}
			for (long d = 0; d < CityCalendar.CYCLE; d++) {
				for (int hour = 1; hour < 24; hour += 3) {
					FinestraDiVolo.Stato now = FinestraDiVolo.di(p, home, d, hour);
					flown += now != FinestraDiVolo.Stato.FERMO ? 1 : 0;
					flights.append(p.id()).append(';').append(d).append(';').append(Tempo.di(d).vento()).append(' ').append(FinestraDiVolo.vento(d)).append(';').append(hour).append(';').append(now).append('\n');
				}
			}
		}
		assertTrue(cases.size() > 5 && waits > 0 && flown > 0);
		if (asked == null) {
			return;
		}
		GameBlocks.containers();
		StringBuilder plans = new StringBuilder("presidio;piano;stanza;reparto;numero;x;z\n");
		for (Presidio p : Presidio.tutti()) {
			for (Reparti.Sala s : Reparti.cerca(p)) {
				plans.append(p.id()).append(';').append(s.piano()).append(';').append(s.stanza()).append(';').append(s.reparto()).append(';').append(s.numero()).append(';').append(s.x()).append(';').append(s.z()).append('\n');
			}
		}
		Files.createDirectories(DIR);
		Files.writeString(DIR.resolve("luoghi.csv"), places);
		Files.writeString(DIR.resolve("coda.csv"), queue);
		Files.writeString(DIR.resolve("chiamate.csv"), calls);
		Files.writeString(DIR.resolve("voli.csv"), flights);
		Files.writeString(DIR.resolve("piante.csv"), plans);
		Files.writeString(DIR.resolve("giorno.txt"), Long.toString(day));
		System.out.println("anteprima sanita: giorno " + day + ", " + cases.size() + " casi");
	}
}
