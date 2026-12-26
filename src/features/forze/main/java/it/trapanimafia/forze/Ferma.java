package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

/**
 * A player who asks to serve as a volunteer, or does (phase 28 [FA-18…FA-22, FA-26]): the application in one of the three windows of the year, the run, the push-ups and the talk, the list, five days of course and the oath, then the shifts one
 * puts one's name down for, the ranks, the leave, and what happens to who does not turn up. The numbers are in {@code data/trapani_mafia/forze/carriera.json}: they are the game's. Pure.
 *
 * @param dal     from which day the present step can be done
 * @param prove   what the three trials have given
 * @param corso   how the course is going
 * @param servizio what has been done since the oath
 */
public record Ferma(Passo passo, long dal, Prove prove, Corso corso, Servizio servizio) {
	public enum Passo {
		/** Not yet, or not any more. */
		FUORI, PROVE, GRADUATORIA, CORSO, SERVIZIO
	}

	/** The three trials: which have been done (a bit each, in the order run, push-ups, talk), the points of each from 0 to 10, the place in the list and the day it came out. */
	public record Prove(int fatte, int corsa, int forza, int colloquio, int posto, long lista) {
		static final Prove NESSUNA = new Prove(0, 0, 0, 0, 0, -1);
		static final Codec<Prove> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("fatte", 0).forGetter(Prove::fatte), Codec.INT.optionalFieldOf("corsa", 0).forGetter(Prove::corsa), Codec.INT.optionalFieldOf("forza", 0).forGetter(Prove::forza),
				Codec.INT.optionalFieldOf("colloquio", 0).forGetter(Prove::colloquio), Codec.INT.optionalFieldOf("posto", 0).forGetter(Prove::posto),
				Codec.LONG.optionalFieldOf("lista", -1L).forGetter(Prove::lista)).apply(i, Prove::new));

		public boolean fatta(Prova p) {
			return (fatte >> p.ordinal() & 1) != 0;
		}

		public boolean tutte() {
			return fatte == (1 << Prova.values().length) - 1;
		}

		public int punti() {
			return corsa + forza + colloquio;
		}
	}

	public enum Prova {
		CORSA, FORZA, COLLOQUIO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What there is to do on a day of the course. */
	public enum Compito {
		CUBO, LEZIONE, LETTERA, GINNASTICA, PULIZIA, BANDIERA, MARCIA, PERCORSO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The days gone well, the day under way and which of its things are done (a bit each), the days missed, what was written home. */
	public record Corso(int giorni, long oggi, int fatti, int assenze, int lettera) {
		static final Corso NIENTE = new Corso(0, -1, 0, 0, 0);
		static final Codec<Corso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("giorni", 0).forGetter(Corso::giorni), Codec.LONG.optionalFieldOf("oggi", -1L).forGetter(Corso::oggi), Codec.INT.optionalFieldOf("fatti", 0).forGetter(Corso::fatti),
				Codec.INT.optionalFieldOf("assenze", 0).forGetter(Corso::assenze), Codec.INT.optionalFieldOf("lettera", 0).forGetter(Corso::lettera)).apply(i, Corso::new));
	}

	/** A trade of a shift. */
	public enum Turno {
		ACCOGLIENZA, PULIZIA, MANUTENZIONE, MAGAZZINO, CUCINA;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * Since the oath: the rank, the points, how many shifts, where; the shift one has put one's name down for (the day and the hour, or -1); the reprimands not yet forgotten and the day of the last one; the days of leave taken this year and
	 * which year; the shifts done on a day.
	 */
	public record Servizio(int grado, int punti, int turni, String sede, long prenotato, double ora, int richiami, long ultimo, int licenze, long anno, long giorno, int oggi) {
		static final Servizio NIENTE = new Servizio(0, 0, 0, CasermeAperte.ZONA, -1, 0, 0, -1, 0, -1, -1, 0);
		static final Codec<Servizio> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("grado", 0).forGetter(Servizio::grado), Codec.INT.optionalFieldOf("punti", 0).forGetter(Servizio::punti), Codec.INT.optionalFieldOf("turni", 0).forGetter(Servizio::turni),
				Codec.STRING.optionalFieldOf("sede", CasermeAperte.ZONA).forGetter(Servizio::sede), Codec.LONG.optionalFieldOf("prenotato", -1L).forGetter(Servizio::prenotato), Codec.DOUBLE.optionalFieldOf("ora", 0.0).forGetter(Servizio::ora),
				Codec.INT.optionalFieldOf("richiami", 0).forGetter(Servizio::richiami), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Servizio::ultimo), Codec.INT.optionalFieldOf("licenze", 0).forGetter(Servizio::licenze),
				Codec.LONG.optionalFieldOf("anno", -1L).forGetter(Servizio::anno), Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Servizio::giorno), Codec.INT.optionalFieldOf("oggi", 0).forGetter(Servizio::oggi)).apply(i, Servizio::new));

		Servizio con(int rank, int points, int shifts) {
			return new Servizio(rank, points, shifts, sede, prenotato, ora, richiami, ultimo, licenze, anno, giorno, oggi);
		}

		Servizio prenota(long day, double hour) {
			return new Servizio(grado, punti, turni, sede, day, hour, richiami, ultimo, licenze, anno, giorno, oggi);
		}

		Servizio richiamato(int many, long day) {
			return new Servizio(grado, punti, turni, sede, -1, 0, many, day, licenze, anno, giorno, oggi);
		}
	}

	public static final Ferma NIENTE = new Ferma(Passo.FUORI, 0, Prove.NESSUNA, Corso.NIENTE, Servizio.NIENTE);
	public static final Codec<Ferma> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).fieldOf("passo").forGetter(Ferma::passo), Codec.LONG.optionalFieldOf("dal", 0L).forGetter(Ferma::dal),
			Prove.CODEC.optionalFieldOf("prove", Prove.NESSUNA).forGetter(Ferma::prove), Corso.CODEC.optionalFieldOf("corso", Corso.NIENTE).forGetter(Ferma::corso), Servizio.CODEC.optionalFieldOf("servizio", Servizio.NIENTE).forGetter(Ferma::servizio)).apply(i, Ferma::new));

	// ------------------------------------------------------------------ the numbers

	/** A window for the applications, in days of the cycle, and how many are taken. */
	public record Finestra(int dal, int al, int posti) {
	}

	/** A rank: how many points it takes, what a shift is paid, in cents, whether there is an examination. */
	public record Grado(String id, int punti, long paga, boolean esame) {
	}

	public record Regole(List<Finestra> finestre, int[] eta, int ferma, int candidati, int attesa, int ritenta, List<String> via, int[] tempi, List<List<Compito>> corso, int assenze, int licenza, int turni, List<Grado> gradi, boolean verificato) {
	}

	private static Regole rules;

	private static List<Integer> interi(JsonArray a) {
		return a.asList().stream().map(JsonElement::getAsInt).toList();
	}

	public static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Ferma.class.getResourceAsStream("/data/trapani_mafia/forze/carriera.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Finestra> windows = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("finestre")) {
					windows.add(new Finestra(e.getAsJsonObject().get("dal").getAsInt(), e.getAsJsonObject().get("al").getAsInt(), e.getAsJsonObject().get("posti").getAsInt()));
				}
				List<List<Compito>> days = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("corso")) {
					days.add(e.getAsJsonArray().asList().stream().map(c -> Compito.valueOf(c.getAsString())).toList());
				}
				List<Grado> ranks = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("gradi")) {
					JsonObject g = e.getAsJsonObject();
					ranks.add(new Grado(g.get("id").getAsString(), g.get("punti").getAsInt(), g.get("paga").getAsLong(), g.get("esame").getAsBoolean()));
				}
				JsonObject run = o.getAsJsonObject("corsa");
				rules = new Regole(List.copyOf(windows), interi(o.getAsJsonArray("eta")).stream().mapToInt(n -> n).toArray(), o.get("ferma_anni").getAsInt(), o.get("candidati").getAsInt(), o.get("attesa").getAsInt(), o.get("ritenta").getAsInt(),
						run.getAsJsonArray("via").asList().stream().map(JsonElement::getAsString).toList(), interi(run.getAsJsonArray("tempi")).stream().mapToInt(n -> n).toArray(), List.copyOf(days), o.get("assenze").getAsInt(), o.get("licenza").getAsInt(),
						o.get("turni_al_giorno").getAsInt(), List.copyOf(ranks), o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("carriera.json", e);
			}
		}
		return rules;
	}

	// ------------------------------------------------------------------ the call

	/** The window of a day, or null. */
	public static Finestra finestra(long day) {
		int c = CityCalendar.cycleDay(day);
		return regole().finestre.stream().filter(f -> c >= f.dal && c <= f.al).findFirst().orElse(null);
	}

	/** How many days there are until the next window opens; 0 while one is open. */
	public static int prossima(long day) {
		int n = 0;
		while (finestra(day + n) == null) {
			n++;
		}
		return n;
	}

	/** Whether one may apply today: a window is open, no other step under way, and those turned down have waited. */
	public boolean puoFareDomanda(long day) {
		return passo == Passo.FUORI && day >= dal && finestra(day) != null;
	}

	public Ferma domanda(long day) {
		return new Ferma(Passo.PROVE, day + 1, Prove.NESSUNA, Corso.NIENTE, servizio);
	}

	// ------------------------------------------------------------------ the trials

	/** Whether a trial can be done now: on a working day, from eight to five. */
	public boolean provabile(Prova p, long day, double hour) {
		return passo == Passo.PROVE && day >= dal && !prove.fatta(p) && Orario.feriale(day) && hour >= 8 && hour < 17;
	}

	/** The points of a run, from its time in tenths of a second: ten for the first of the times of the rules, two less for each of the others. */
	public static int puntiCorsa(int tenths) {
		int[] times = regole().tempi;
		for (int k = 0; k < times.length; k++) {
			if (tenths <= times[k] * 10) {
				return 10 - 2 * k;
			}
		}
		return 0;
	}

	/** Of the push-ups, from what ten of them have given, two at the most each. */
	public static int puntiForza(int votes) {
		return Math.clamp(votes / 2, 0, 10);
	}

	/** Of the talk, from three answers worth two at the most each. */
	public static int puntiColloquio(int worth) {
		return Math.clamp(Math.round(worth * 10 / 6f), 0, 10);
	}

	/** A trial is done; after the last one waits for the list. */
	public Ferma provata(Prova p, int points, long day) {
		if (passo != Passo.PROVE || prove.fatta(p)) {
			return this;
		}
		int v = Math.clamp(points, 0, 10);
		Prove now = new Prove(prove.fatte | 1 << p.ordinal(), p == Prova.CORSA ? v : prove.corsa, p == Prova.FORZA ? v : prove.forza, p == Prova.COLLOQUIO ? v : prove.colloquio, 0, -1);
		return now.tutte() ? new Ferma(Passo.GRADUATORIA, day + regole().attesa, now, corso, servizio) : new Ferma(passo, dal, now, corso, servizio);
	}

	/** Somebody in the list: the name, the points. */
	public record Candidato(String nome, int punti) {
	}

	/** The others in a list, the best first: invented names, points as in any class. */
	public static List<Candidato> altri(long list) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(list * 0x9E3779B97F4A7C15L + 0x28));
		List<Candidato> out = new ArrayList<>();
		for (int k = 0; k < regole().candidati; k++) {
			double bell = rng.nextDouble() + rng.nextDouble() + rng.nextDouble();
			out.add(new Candidato(NameBank.surname(rng) + " " + "ABCDEFGILMNPRSV".charAt(rng.nextInt(15)) + ".", (int) Math.clamp(Math.round(4 + bell * 7.6), 5, 28)));
		}
		out.sort(Comparator.comparingInt(c -> -c.punti));
		return out;
	}

	/** How many are taken from the list that comes out on a day: as many as the window before it had places. */
	public static int posti(long day) {
		for (int back = 0; back < CityCalendar.CYCLE; back++) {
			Finestra f = finestra(day - back);
			if (f != null) {
				return f.posti;
			}
		}
		return regole().finestre.getFirst().posti;
	}

	/** The list is out: in, from the next working day, or out for some days. */
	public Ferma graduatoria() {
		if (passo != Passo.GRADUATORIA) {
			return this;
		}
		int place = 1 + (int) altri(dal).stream().filter(c -> c.punti > prove.punti()).count();
		Prove p = new Prove(prove.fatte, prove.corsa, prove.forza, prove.colloquio, place, dal);
		return place <= posti(dal) ? new Ferma(Passo.CORSO, feriale(dal + 1), p, Corso.NIENTE, servizio) : new Ferma(Passo.FUORI, dal + regole().ritenta, p, Corso.NIENTE, servizio);
	}

	/** The first working day from one on. */
	static long feriale(long day) {
		long d = day;
		while (!Orario.feriale(d) || CasermeAperte.giorno(d)) {
			d++;
		}
		return d;
	}

	// ------------------------------------------------------------------ the course

	/** Whether what is left of the course is the oath. */
	public boolean giuramento() {
		return passo == Passo.CORSO && corso.giorni >= regole().corso.size();
	}

	/** What there is to do today: nothing on a day of rest, nor when the day has gone well already. */
	public List<Compito> compiti(long day) {
		return passo != Passo.CORSO || giuramento() || day < dal || !Orario.feriale(day) || CasermeAperte.giorno(day) ? List.of() : regole().corso.get(corso.giorni);
	}

	public boolean fatto(Compito c, long day) {
		int k = compiti(day).indexOf(c);
		return k >= 0 && corso.oggi == day && (corso.fatti >> k & 1) != 0;
	}

	/** One of the things of the day is done; with the last one the day has gone well, and the next is tomorrow's. */
	public Ferma fa(Compito c, long day) {
		int k = compiti(day).indexOf(c);
		if (k < 0 || fatto(c, day)) {
			return this;
		}
		int done = (corso.oggi == day ? corso.fatti : 0) | 1 << k;
		boolean all = done == (1 << compiti(day).size()) - 1;
		return new Ferma(passo, all ? feriale(day + 1) : dal, prove, all ? new Corso(corso.giorni + 1, -1, 0, corso.assenze, corso.lettera) : new Corso(corso.giorni, day, done, corso.assenze, corso.lettera), servizio);
	}

	public Ferma scrive(int letter) {
		return new Ferma(passo, dal, prove, new Corso(corso.giorni, corso.oggi, corso.fatti, corso.assenze, letter), servizio);
	}

	/** A morning: whether yesterday, or the days before, were days of the course that nobody has finished. The third time one is sent home. */
	public Ferma mattina(long day) {
		if (passo == Passo.CORSO && day > dal && Orario.feriale(dal)) {
			int missed = corso.assenze + 1;
			return missed >= regole().assenze ? new Ferma(Passo.FUORI, day + regole().ritenta, prove, Corso.NIENTE, servizio) : new Ferma(passo, feriale(day), prove, new Corso(corso.giorni, -1, 0, missed, corso.lettera), servizio);
		}
		return this;
	}

	/** The oath: one is a soldier. */
	public Ferma giura(long day) {
		return !giuramento() ? this : new Ferma(Passo.SERVIZIO, day, prove, corso, new Servizio(0, 3, 0, servizio.sede, -1, 0, 0, -1, 0, -1, -1, 0));
	}

	// ------------------------------------------------------------------ the service

	public boolean inServizio() {
		return passo == Passo.SERVIZIO;
	}

	public Grado grado() {
		return regole().gradi.get(Math.clamp(servizio.grado, 0, regole().gradi.size() - 1));
	}

	/** The rank after this one, or null. */
	public Grado dopo() {
		return servizio.grado + 1 < regole().gradi.size() ? regole().gradi.get(servizio.grado + 1) : null;
	}

	/** Whether the points are there for the next rank: then one is promoted, or may sit the examination. */
	public boolean promuovibile() {
		return inServizio() && dopo() != null && servizio.punti >= dopo().punti;
	}

	public Ferma promosso() {
		return !promuovibile() ? this : new Ferma(passo, dal, prove, corso, servizio.con(servizio.grado + 1, servizio.punti, servizio.turni));
	}

	/** How many shifts one can still do on a day. */
	public int restano(long day) {
		return !inServizio() ? 0 : regole().turni - (servizio.giorno == day ? servizio.oggi : 0);
	}

	/**
	 * A shift is over: from one to three points for how it went, and one for having put one's name down for it.
	 *
	 * @param vote 0 badly, 1 so and so, 2 well
	 */
	public Ferma smonta(int vote, long day) {
		if (restano(day) <= 0) {
			return this;
		}
		Servizio s = servizio;
		boolean booked = s.prenotato == day;
		Servizio now = new Servizio(s.grado, s.punti + 1 + Math.clamp(vote, 0, 2) + (booked ? 1 : 0), s.turni + 1, s.sede, booked ? -1 : s.prenotato, booked ? 0 : s.ora, s.richiami, s.ultimo, s.licenze, s.anno, day, (s.giorno == day ? s.oggi : 0) + 1);
		return new Ferma(passo, dal, prove, corso, now);
	}

	/** What a shift is paid: nothing with a written reprimand, or while one is kept in. */
	public long paga(int vote) {
		return Disciplina.di(this) == Disciplina.NIENTE || Disciplina.di(this) == Disciplina.RICHIAMO ? grado().paga * (8 + Math.clamp(vote, 0, 2)) / 10 : 0;
	}

	/** Puts one's name down for a shift of tomorrow, or takes it off. */
	public Ferma prenota(long day, double hour) {
		return !inServizio() || Disciplina.di(this) == Disciplina.CONSEGNA ? this : new Ferma(passo, dal, prove, corso, servizio.prenota(day, hour));
	}

	/** Those who had put their name down and were not there half an hour later: a reprimand. */
	public boolean inRitardo(long day, double hour) {
		return inServizio() && servizio.prenotato >= 0 && (day > servizio.prenotato || day == servizio.prenotato && hour > servizio.ora + 0.5);
	}

	public Ferma richiamato(long day) {
		return new Ferma(passo, dal, prove, corso, servizio.richiamato(servizio.richiami + 1, day));
	}

	/** A cycle without another one, or the week-end kept in: all forgotten. */
	public Ferma perdonato() {
		return new Ferma(passo, dal, prove, corso, new Servizio(servizio.grado, servizio.punti, servizio.turni, servizio.sede, servizio.prenotato, servizio.ora, 0, -1, servizio.licenze, servizio.anno, servizio.giorno, servizio.oggi));
	}

	/** The days of leave that are left this year. */
	public int licenza(long day) {
		return !inServizio() ? 0 : regole().licenza - (servizio.anno == Math.floorDiv(day, (long) CityCalendar.CYCLE) ? servizio.licenze : 0);
	}

	/** A day of leave: whoever expected one tomorrow will do without. */
	public Ferma inLicenza(long day) {
		if (licenza(day) <= 0) {
			return this;
		}
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		Servizio s = servizio;
		return new Ferma(passo, dal, prove, corso, new Servizio(s.grado, s.punti, s.turni, s.sede, -1, 0, s.richiami, s.ultimo, (s.anno == year ? s.licenze : 0) + 1, year, s.giorno, s.oggi));
	}

	/** To another barracks. */
	public Ferma trasferito(String where) {
		Servizio s = servizio;
		return !inServizio() || where.equals(s.sede) ? this : new Ferma(passo, dal, prove, corso, new Servizio(s.grado, s.punti, s.turni, where, -1, 0, s.richiami, s.ultimo, s.licenze, s.anno, s.giorno, s.oggi));
	}

	/** One leaves, with a handshake: nobody is kept. */
	public Ferma congedo(long day) {
		return new Ferma(Passo.FUORI, day + 1, Prove.NESSUNA, Corso.NIENTE, servizio);
	}
}
