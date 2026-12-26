package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Condizione.Esame;
import it.trapanimafia.sanita.Condizione.Esito;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;

import java.util.ArrayList;
import java.util.List;

/**
 * What one goes through in a hospital, from the desk to the door (phase 27 [OS-7…OS-12]): the wait, somebody who listens, the examinations, what it was, some hours or some days in a bed. Two ways
 * of it: on one's feet, going from a room to the next; on a stretcher, taken there. Pure.
 */
public final class Percorso {
	public enum Fase {
		ATTESA, VISITA, ESAME, RISULTATI, ESITO, OSSERVAZIONE, TRASFERIMENTO, OPERAZIONE, RICOVERO
	}

	/** One step: which, and for an examination which one. */
	public record Tappa(Fase fase, Esame esame) {
		/** In which room it is, the first of those there are. */
		public List<Stanza> dove(int code) {
			return switch (fase) {
				case ATTESA, RISULTATI -> List.of(Stanza.ATTESA_PS);
				case VISITA, ESITO -> code <= 2 ? List.of(Stanza.CODICE_ROSSO, Stanza.VISITA) : List.of(Stanza.VISITA);
				case ESAME -> switch (esame) {
					case RADIOGRAFIA -> List.of(Stanza.RADIOLOGIA);
					case PRELIEVO -> code <= 2 ? List.of(Stanza.CODICE_ROSSO, Stanza.PRELIEVI) : List.of(Stanza.PRELIEVI, Stanza.VISITA);
					case ECOGRAFIA -> List.of(Stanza.ECOGRAFIA);
					case TAC -> List.of(Stanza.TAC);
					case ELETTROCARDIOGRAMMA -> code <= 2 ? List.of(Stanza.CODICE_ROSSO, Stanza.VISITA) : List.of(Stanza.VISITA);
				};
				case OSSERVAZIONE -> List.of(Stanza.OSSERVAZIONE);
				case TRASFERIMENTO -> List.of(Stanza.CODICE_ROSSO, Stanza.VISITA);
				case OPERAZIONE -> List.of(Stanza.SALA_OPERATORIA);
				case RICOVERO -> List.of(Stanza.DEGENZA);
			};
		}
	}

	private Percorso() {
	}

	private static Tappa t(Fase f) {
		return new Tappa(f, null);
	}

	/**
	 * The steps for a condition.
	 *
	 * @param carried whether one is brought in on a stretcher: then nobody waits
	 */
	public static List<Tappa> di(Condizione c, boolean carried) {
		return di(c, carried, false);
	}

	/** The same; {@code onward} when the operation is done in Palermo: one is taken there, and brought back for the days of rest. */
	public static List<Tappa> di(Condizione c, boolean carried, boolean onward) {
		List<Tappa> out = new ArrayList<>();
		if (!carried && c.livello() > 1) {
			out.add(t(Fase.ATTESA));
		}
		out.add(t(Fase.VISITA));
		for (Esame e : c.esami()) {
			out.add(new Tappa(Fase.ESAME, e));
		}
		if (!c.esami().isEmpty() && !carried) {
			out.add(t(Fase.RISULTATI));
		}
		out.add(t(Fase.ESITO));
		if (c.esito() == Esito.OSSERVAZIONE) {
			out.add(t(Fase.OSSERVAZIONE));
		} else if (c.esito() == Esito.OPERAZIONE) {
			out.add(t(onward ? Fase.TRASFERIMENTO : Fase.OPERAZIONE));
		}
		if (c.giorni() > 0) {
			out.add(t(Fase.RICOVERO));
		}
		return List.copyOf(out);
	}

	/** The steps of who has booked a visit, or has come for the tests or to give blood: one waits a little, one is called, it is done. */
	public static List<Tappa> prenotata(String what) {
		return switch (what) {
			case "analisi", "sangue" -> List.of(t(Fase.ATTESA), new Tappa(Fase.ESAME, Esame.PRELIEVO));
			case "ecografia" -> List.of(t(Fase.ATTESA), new Tappa(Fase.ESAME, Esame.ECOGRAFIA));
			default -> List.of(t(Fase.ATTESA), t(Fase.VISITA));
		};
	}

	/** How many ticks something goes on once one is there: long enough to look round, never long enough to be bored. */
	public static int dura(Tappa t, Condizione c) {
		return switch (t.fase) {
			case ATTESA -> 0; // the queue says
			case VISITA -> 160;
			case ESAME -> switch (t.esame) {
				case RADIOGRAFIA -> 130;
				case PRELIEVO -> 110;
				case ECOGRAFIA -> 170;
				case TAC -> 240;
				case ELETTROCARDIOGRAMMA -> 140;
			};
			case RISULTATI -> 360;
			case ESITO -> 160;
			case OSSERVAZIONE -> 1_000;
			case TRASFERIMENTO -> 700;
			case OPERAZIONE -> 520;
			case RICOVERO -> c.giorni() * Degenza.giornoTick();
		};
	}

	/** The ward for a condition: the net it belongs to, or medicine. */
	public static String reparto(Condizione c, Presidio p) {
		String want = switch (c.rete()) {
			case "ortopedia", "trauma" -> "ortopedia";
			case "chirurgia" -> "chirurgia";
			case "cuore" -> "cardiologia";
			case "ictus" -> "neurologia";
			case "ostetricia" -> "ostetricia";
			case "pediatria" -> "pediatria";
			default -> "medicina";
		};
		return p.reparti().contains(want) ? want : p.reparti().contains("medicina") ? "medicina" : p.reparti().isEmpty() ? "" : p.reparti().getFirst();
	}
}
