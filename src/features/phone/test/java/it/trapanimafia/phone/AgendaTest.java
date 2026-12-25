package it.trapanimafia.phone;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The diary: the hour one writes at the beginning of a note, and the order of the entries. */
class AgendaTest {
	@BeforeAll
	static void game() {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
	}

	private static void legge(String text, double hour, String words) {
		double[] h = {-1};
		assertEquals(words, Agenda.senzaOra(text, h), text);
		assertEquals(hour, h[0], 1e-9, text);
	}

	@Test
	void theHourAtTheBeginning() {
		legge("18:30 dal barbiere", 18.5, "dal barbiere");
		legge("9.15 comprare il pane", 9.25, "comprare il pane");
		legge("alle 7 al porto", 7, "al porto");
		legge("Alle 21:00 cena", 21, "cena");
		legge("ore 8 medico", 8, "medico");
		legge("comprare 2 melanzane", -1, "comprare 2 melanzane");
		legge("3 chili di arance", -1, "3 chili di arance");
		legge("25:10 non esiste", -1, "25:10 non esiste");
		assertEquals("8:05", Agenda.ora(8 + 5 / 60.0));
		assertEquals("16:30", Agenda.ora(16.5));
	}

	@Test
	void firstTheWholeDayThenTheHours() {
		Component t = Component.empty();
		Agenda.Impegno late = new Agenda.Impegno(3, 18, Agenda.Tipo.NOTA, t), early = new Agenda.Impegno(3, 9, Agenda.Tipo.IMPEGNO, t), feast = new Agenda.Impegno(3, -1, Agenda.Tipo.FESTA, t), before = new Agenda.Impegno(2, 23, Agenda.Tipo.NOTA, t);
		assertEquals(List.of(before, feast, early, late), Agenda.ordina(List.of(late, early, feast, before)));
	}
}
