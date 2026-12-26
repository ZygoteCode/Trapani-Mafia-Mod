package it.trapanimafia.sanita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.sanita.Cup.Impegnativa;
import it.trapanimafia.sanita.Cup.Prenotazione;

import java.util.ArrayList;
import java.util.List;

/**
 * What a player has to do with the care near home (phase 27 [OS-34…OS-38]), kept with them: who their doctor is, what has been written for them, what they have booked and what was said there, the blood they have given, the shifts they have
 * done for who cannot drive. Pure.
 *
 * @param medico    who the family doctor is: the id, and the name
 * @param saltate   how many bookings have been let go by without a word
 * @param analisi   the day the blood was drawn for the tests, or -1; {@code vaccino} that of the last vaccine
 * @param fino      until which day the certificate of good health is worth something; {@code biglietto} the day of the note of the doctor for the emergency room
 * @param organi    what one has decided about giving one's organs: 0 nothing yet, 1 yes, 2 no; nobody but them reads it
 */
public record Libretto(String medico, String nomeMedico, List<Impegnativa> impegnative, List<Prenotazione> prenotazioni, List<Referto> referti, int saltate, long analisi, long vaccino, long fino, long biglietto, List<Long> donazioni, int organi, Vento vento) {
	/** What was said at a visit: {@code esito} which of the sentences. */
	public record Referto(String servizio, String presidio, long giorno, int esito) {
		public static final Codec<Referto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("servizio").forGetter(Referto::servizio), Codec.STRING.fieldOf("presidio").forGetter(Referto::presidio), Codec.LONG.fieldOf("giorno").forGetter(Referto::giorno), Codec.INT.fieldOf("esito").forGetter(Referto::esito)).apply(i, Referto::new));
	}

	/** Among the volunteers who drive people to the hospital and back: the lessons done, -1 for who has not asked; the day of the last; the shifts, the people taken. */
	public record Vento(int lezioni, long ultima, int turni, int persone) {
		public static final Vento NO = new Vento(-1, -1, 0, 0);
		public static final Codec<Vento> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("lezioni").forGetter(Vento::lezioni), Codec.LONG.fieldOf("ultima").forGetter(Vento::ultima), Codec.INT.optionalFieldOf("turni", 0).forGetter(Vento::turni), Codec.INT.optionalFieldOf("persone", 0).forGetter(Vento::persone)).apply(i, Vento::new));

		public boolean iscritto() {
			return lezioni >= 0;
		}

		public boolean pronto() {
			return lezioni >= (int) Territorio.numero("vento", "lezioni");
		}
	}

	private static final int RICORDATI = 24;
	public static final Libretto NUOVO = new Libretto("", "", List.of(), List.of(), List.of(), 0, -1, -1, -1, -1, List.of(), 0, Vento.NO);

	public static final Codec<Libretto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("medico", "").forGetter(Libretto::medico), Codec.STRING.optionalFieldOf("nome_medico", "").forGetter(Libretto::nomeMedico),
			Impegnativa.CODEC.listOf().optionalFieldOf("impegnative", List.of()).forGetter(Libretto::impegnative), Prenotazione.CODEC.listOf().optionalFieldOf("prenotazioni", List.of()).forGetter(Libretto::prenotazioni),
			Referto.CODEC.listOf().optionalFieldOf("referti", List.of()).forGetter(Libretto::referti), Codec.INT.optionalFieldOf("saltate", 0).forGetter(Libretto::saltate), Codec.LONG.optionalFieldOf("analisi", -1L).forGetter(Libretto::analisi),
			Codec.LONG.optionalFieldOf("vaccino", -1L).forGetter(Libretto::vaccino), Codec.LONG.optionalFieldOf("fino", -1L).forGetter(Libretto::fino), Codec.LONG.optionalFieldOf("biglietto", -1L).forGetter(Libretto::biglietto),
			Codec.LONG.listOf().optionalFieldOf("donazioni", List.of()).forGetter(Libretto::donazioni), Codec.INT.optionalFieldOf("organi", 0).forGetter(Libretto::organi), Vento.CODEC.optionalFieldOf("vento", Vento.NO).forGetter(Libretto::vento)).apply(i, Libretto::new));

	public Libretto conMedico(String id, String name) {
		return new Libretto(id, name, impegnative, prenotazioni, referti, saltate, analisi, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	/** One more letter: a second one for the same thing takes the place of the first. */
	public Libretto conImpegnativa(Impegnativa what) {
		List<Impegnativa> all = new ArrayList<>(impegnative);
		all.removeIf(o -> o.servizio().equals(what.servizio()));
		all.addFirst(what);
		return new Libretto(medico, nomeMedico, List.copyOf(all.subList(0, Math.min(6, all.size()))), prenotazioni, referti, saltate, analisi, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	public Impegnativa impegnativa(String servizio) {
		return impegnative.stream().filter(o -> o.servizio().equals(servizio)).findFirst().orElse(null);
	}

	/** It is booked: the letter has been handed in. */
	public Libretto prenota(Prenotazione p) {
		List<Prenotazione> all = new ArrayList<>(prenotazioni);
		all.add(p);
		all.sort(java.util.Comparator.comparingDouble(o -> o.giorno() * 24 + o.ora()));
		return new Libretto(medico, nomeMedico, impegnative.stream().filter(o -> !o.servizio().equals(p.servizio())).toList(), List.copyOf(all), referti, saltate, analisi, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	/** One of the bookings is no longer there; {@code instead} what takes its place, or null; {@code missed} whether nobody has been told. */
	public Libretto togli(Prenotazione p, Prenotazione instead, boolean missed) {
		List<Prenotazione> all = new ArrayList<>(prenotazioni);
		all.remove(p);
		if (instead != null) {
			all.add(instead);
			all.sort(java.util.Comparator.comparingDouble(o -> o.giorno() * 24 + o.ora()));
		}
		return new Libretto(medico, nomeMedico, impegnative, List.copyOf(all), referti, saltate + (missed ? 1 : 0), analisi, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	/** It has been done: what was said is kept, and who turns up is trusted again. */
	public Libretto referta(Referto r) {
		List<Referto> all = new ArrayList<>(referti);
		all.addFirst(r);
		return new Libretto(medico, nomeMedico, impegnative.stream().filter(o -> !o.servizio().equals(r.servizio())).toList(), prenotazioni, List.copyOf(all.subList(0, Math.min(RICORDATI, all.size()))), Math.max(0, saltate - 1), analisi, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	public Libretto conAnalisi(long day) {
		return new Libretto(medico, nomeMedico, impegnative.stream().filter(o -> !o.servizio().equals("analisi")).toList(), prenotazioni, referti, saltate, day, vaccino, fino, biglietto, donazioni, organi, vento);
	}

	public Libretto vaccinato(long day) {
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, day, fino, biglietto, donazioni, organi, vento);
	}

	public Libretto certificato(long until) {
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, vaccino, until, biglietto, donazioni, organi, vento);
	}

	public Libretto conBiglietto(long day) {
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, vaccino, fino, day, donazioni, organi, vento);
	}

	public Libretto dona(long day) {
		List<Long> all = new ArrayList<>(donazioni);
		all.addFirst(day);
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, vaccino, fino, biglietto, List.copyOf(all), organi, vento);
	}

	public Libretto conOrgani(int choice) {
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, vaccino, fino, biglietto, donazioni, choice, vento);
	}

	public Libretto conVento(Vento v) {
		return new Libretto(medico, nomeMedico, impegnative, prenotazioni, referti, saltate, analisi, vaccino, fino, biglietto, donazioni, organi, v);
	}

	/** Whether the vaccine of this winter has been done: it lasts for one. */
	public boolean protetto(long day) {
		return vaccino >= 0 && day - vaccino < 14;
	}

	/** Whether somebody has looked one over not long ago: small troubles go by sooner for who knows what to do. */
	public boolean seguito(long day) {
		return !referti.isEmpty() && day - referti.getFirst().giorno() <= 10;
	}
}
