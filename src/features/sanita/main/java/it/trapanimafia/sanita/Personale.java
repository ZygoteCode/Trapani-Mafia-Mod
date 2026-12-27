package it.trapanimafia.sanita;

import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Who works in a hospital, where and when (phase 27 [OS-8, OS-12, OS-13, NC2-22]): one name for every place and every shift, so that the nurse of the mornings is always the same. Three shifts, from
 * seven to two, to nine, to seven; the windows and the machines have the hours of an office. Pure: {@link Turni} gives them a face.
 */
public final class Personale {
	/** What somebody does there. */
	public enum Ruolo {
		TRIAGE, VISITA, ROSSO, RADIOLOGIA, TAC, ECOGRAFIA, PRELIEVI, OSSERVAZIONE, PORTINERIA, CUP, BAR, INFERMIERE, MEDICO, NIDO, DIALISI, CAPPELLA, VOLONTARIO, CHIRURGO, FISIOTERAPISTA, SPECIALISTA;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		Abito abito() {
			return switch (this) {
				case VISITA, ROSSO, ECOGRAFIA, MEDICO, SPECIALISTA -> Abito.MEDICO;
				case PORTINERIA, CUP -> null;
				case BAR -> Abito.BARISTA;
				case CAPPELLA -> Abito.PRETE;
				case VOLONTARIO -> Abito.VOLONTARIO_OSPEDALE;
				case CHIRURGO -> Abito.SALA_OPERATORIA;
				case FISIOTERAPISTA -> Abito.OSS;
				default -> Abito.INFERMIERE;
			};
		}

		Gesto gesto(double hour) {
			boolean late = hour < 7 || hour > 22;
			return switch (this) {
				case TRIAGE, CUP -> late ? Gesto.LEGGE : Gesto.BATTE_A_MACCHINA;
				case VISITA, MEDICO, RADIOLOGIA, TAC, SPECIALISTA -> Gesto.SCRIVE;
				case BAR -> Gesto.ASCIUGA;
				case PORTINERIA -> Gesto.LEGGE;
				case VOLONTARIO -> Gesto.CHIACCHIERA;
				case CAPPELLA -> Gesto.MANI_DIETRO;
				case CHIRURGO, FISIOTERAPISTA -> Gesto.BRACCIA_CONSERTE;
				default -> Gesto.SCRIVE;
			};
		}

		/** Of what trade whoever does it is, when there is one of them free. */
		Profession mestiere() {
			return switch (this) {
				case VISITA, ROSSO, ECOGRAFIA, MEDICO, CHIRURGO, SPECIALISTA -> Profession.MEDICO;
				case TRIAGE, RADIOLOGIA, TAC, PRELIEVI, OSSERVAZIONE, INFERMIERE, NIDO, DIALISI, FISIOTERAPISTA -> Profession.INFERMIERE;
				case BAR -> Profession.BARISTA;
				case CAPPELLA -> Profession.PRETE;
				case PORTINERIA, CUP -> Profession.IMPIEGATO;
				case VOLONTARIO -> Profession.PENSIONATO;
			};
		}

		/** Whether somebody is there at an hour of a day of the week, from 0, Monday; whoever is needed at night is called. */
		public boolean diTurno(int number, double hour, int weekday) {
			boolean office = weekday < 5 ? hour >= 8 && hour < 13 || hour >= 15 && hour < 17.5 : weekday == 5 && hour >= 8 && hour < 12;
			return switch (this) {
				case TRIAGE, OSSERVAZIONE, INFERMIERE, NIDO -> true;
				case VISITA -> number == 0 || hour >= 8 && hour < 20;
				case RADIOLOGIA, TAC, ECOGRAFIA -> hour >= 7.5 && hour < 20;
				case PRELIEVI -> hour >= 7 && hour < 13;
				case PORTINERIA -> hour >= 6.5 && hour < 21.5;
				case CUP -> office;
				case SPECIALISTA -> weekday < 5 && (hour >= 8 && hour < 13.5 || hour >= 15 && hour < 17.5);
				case BAR -> hour >= 6 && hour < 20;
				case MEDICO -> hour >= 8 && hour < (weekday < 5 ? 20 : 14);
				case DIALISI -> weekday < 6 && hour >= 7 && hour < 19;
				case CAPPELLA -> hour >= 8 && hour < 9.5 || hour >= 17 && hour < 18.5;
				case VOLONTARIO -> hour >= 9 && hour < 12 || hour >= 16 && hour < 18.5;
				case FISIOTERAPISTA -> weekday < 6 && hour >= 8.5 && hour < 13;
				case ROSSO, CHIRURGO -> false;
			};
		}
	}

	/** One place of work: {@code numero} counts those of the same kind in the hospital, from 0. */
	public record Addetto(Ruolo ruolo, int numero, Sala sala, Posto posto) {
		/** The name of the place in a shift: who has it is always the same. */
		public String chiave(String presidio, int shift) {
			return presidio + "/" + ruolo.key() + "/" + numero + "/" + shift;
		}
	}

	/** In how many of the surgeries somebody receives who has booked. */
	static final int SPECIALISTI = 8;

	private Personale() {
	}

	/** 0 the morning, 1 the afternoon, 2 the night. */
	public static int turno(double hour) {
		return hour >= 7 && hour < 14 ? 0 : hour >= 14 && hour < 21 ? 1 : 2;
	}

	private static Ruolo ruolo(Stanza s) {
		return switch (s) {
			case TRIAGE -> Ruolo.TRIAGE;
			case VISITA -> Ruolo.VISITA;
			case CODICE_ROSSO -> Ruolo.ROSSO;
			case RADIOLOGIA -> Ruolo.RADIOLOGIA;
			case TAC -> Ruolo.TAC;
			case ECOGRAFIA -> Ruolo.ECOGRAFIA;
			case PRELIEVI -> Ruolo.PRELIEVI;
			case OSSERVAZIONE -> Ruolo.OSSERVAZIONE;
			case ATRIO -> Ruolo.PORTINERIA;
			case CUP -> Ruolo.CUP;
			case BAR -> Ruolo.BAR;
			case INFERMIERI -> Ruolo.INFERMIERE;
			case MEDICI -> Ruolo.MEDICO;
			case NIDO -> Ruolo.NIDO;
			case DIALISI, DAY_HOSPITAL -> Ruolo.DIALISI;
			case CAPPELLA -> Ruolo.CAPPELLA;
			case VOLONTARI -> Ruolo.VOLONTARIO;
			case SALA_OPERATORIA, EMODINAMICA -> Ruolo.CHIRURGO;
			case PALESTRA -> Ruolo.FISIOTERAPISTA;
			default -> null;
		};
	}

	/** Which way one looks who stands in the middle of a room: towards what is done there. */
	private static int verso(Sala s) {
		if (s.pezzi().isEmpty()) {
			return 2;
		}
		int dx = s.pezzi().getFirst().x() - s.x(), dz = s.pezzi().getFirst().z() - s.z();
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	private static boolean riceve(Sala s) {
		return s.stanza() == Stanza.AMBULATORIO && s.primo("lettino_medico") != null;
	}

	/** Where somebody receives who has booked: the first surgeries of the ground floor, not those of a ward that is down there too. */
	static List<Sala> visite(List<Sala> rooms) {
		List<Sala> all = rooms.stream().filter(Personale::riceve).toList(), low = all.stream().filter(s -> s.piano() == 0 && s.reparto().equals("servizi")).toList(), from = low.isEmpty() ? all : low;
		return from.subList(0, Math.min(SPECIALISTI, from.size()));
	}

	/** Every place of work of a hospital: one for each room, two at the windows and at the bar; one doctor for each ward, and one who receives where nobody sleeps. */
	public static List<Addetto> tutti(List<Sala> rooms) {
		List<Addetto> out = new ArrayList<>();
		int[] many = new int[Ruolo.values().length];
		Set<String> doctors = new HashSet<>();
		Set<Sala> booked = new HashSet<>(visite(rooms));
		Set<String> asleep = new HashSet<>(Set.of("servizi", "pronto")), byDay = new HashSet<>();
		rooms.stream().filter(s -> s.stanza() == Stanza.DEGENZA).forEach(s -> asleep.add(s.reparto()));
		for (Sala s : rooms) {
			Ruolo r = ruolo(s.stanza());
			if (booked.contains(s) || riceve(s) && !asleep.contains(s.reparto()) && byDay.add(s.reparto())) {
				r = Ruolo.SPECIALISTA;
			}
			if (r == null || r == Ruolo.MEDICO && (s.reparto().equals("servizi") || !doctors.add(s.reparto()))) {
				continue;
			}
			int here = r == Ruolo.CUP || r == Ruolo.BAR || r == Ruolo.TRIAGE ? 2 : 1;
			for (int k = 0; k < Math.min(here, Math.max(1, s.lavora().size())); k++) {
				Posto at = s.lavora().isEmpty() ? new Posto("", s.x(), s.y(), s.z(), verso(s)) : s.lavora().get(k);
				out.add(new Addetto(r, many[r.ordinal()]++, s, at));
			}
		}
		return List.copyOf(out);
	}
}
