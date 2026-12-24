package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A player who wants to be, or is, a fireman by trade (phase 26 [VF-38]): the call for applications twice a cycle, the written test, the course at the tower, the talk with the commander, the list, four days of course, then the shifts of
 * one of the four crews and the ranks one after the other. The numbers are in {@code data/trapani_mafia/pompieri/carriera.json}. Pure.
 *
 * @param dal       from which day the present step can be done
 * @param risposte  how many questions of the test under way have been answered, {@code giuste} how many well
 * @param prova     the best time on the course since the step began, in tenths of a second, 0 for none
 * @param colloquio the points of the talk, and once the list is out those of the whole competition; {@code posto} the place in the list
 * @param lezioni   the days of the course that have gone well; {@code ultima} the day of the last thing done: a lesson, a test, a talk
 * @param squadra   which of the four crews, 0 for A
 * @param rapporti  how many reports have been written well; {@code pratiche} how many papers of the prevention have been judged well
 */
public record Carriera(Passo passo, long dal, int risposte, int giuste, int prova, int colloquio, int posto, int lezioni, long ultima, Grado grado, int squadra, int turni, int interventi, int rapporti, int pratiche) {
	public enum Passo {
		/** Not yet, or not any more. */
		FUORI, SCRITTO, PROVA, COLLOQUIO, GRADUATORIA,
		/** Good enough, but there were no more places: the list moves on, week after week. */
		IDONEO, CORSO, SERVIZIO
	}

	public enum Grado {
		VIGILE, ESPERTO, CAPO_SQUADRA, CAPO_REPARTO, ISPETTORE;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** The one after it, or null. */
		public Grado dopo() {
			return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
		}

		/** Whether one is in charge of the crew, and writes the reports. */
		public boolean capo() {
			return ordinal() >= CAPO_SQUADRA.ordinal();
		}

		/** Whether one gets there by a test, and not only by years. */
		public boolean esame() {
			return capo();
		}
	}

	/** The days of the course, in their order: the class, the fires in the yard, the course at the tower, the oath. */
	public enum Lezione {
		TEORIA, FUOCO, PERCORSO, GIURAMENTO
	}

	public static final Carriera NIENTE = new Carriera(Passo.FUORI, 0, 0, 0, 0, 0, 0, 0, -1, Grado.VIGILE, 0, 0, 0, 0, 0);
	public static final Codec<Carriera> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).fieldOf("passo").forGetter(Carriera::passo), Codec.LONG.optionalFieldOf("dal", 0L).forGetter(Carriera::dal),
			Codec.INT.optionalFieldOf("risposte", 0).forGetter(Carriera::risposte), Codec.INT.optionalFieldOf("giuste", 0).forGetter(Carriera::giuste), Codec.INT.optionalFieldOf("prova", 0).forGetter(Carriera::prova),
			Codec.INT.optionalFieldOf("colloquio", 0).forGetter(Carriera::colloquio), Codec.INT.optionalFieldOf("posto", 0).forGetter(Carriera::posto), Codec.INT.optionalFieldOf("lezioni", 0).forGetter(Carriera::lezioni),
			Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Carriera::ultima), Codec.STRING.xmap(Grado::valueOf, Grado::name).optionalFieldOf("grado", Grado.VIGILE).forGetter(Carriera::grado), Codec.INT.optionalFieldOf("squadra", 0).forGetter(Carriera::squadra),
			Codec.INT.optionalFieldOf("turni", 0).forGetter(Carriera::turni), Codec.INT.optionalFieldOf("interventi", 0).forGetter(Carriera::interventi), Codec.INT.optionalFieldOf("rapporti", 0).forGetter(Carriera::rapporti),
			Codec.INT.optionalFieldOf("pratiche", 0).forGetter(Carriera::pratiche)).apply(i, Carriera::new));

	// ------------------------------------------------------------------ the numbers

	/** What a rank asks for, and what it is paid for a shift, in cents. */
	public record Requisiti(int turni, int interventi, int rapporti, int percorso, long paga) {
	}

	/** The rules of the competition and of the ranks. */
	public record Regole(List<Integer> bandi, int aperto, int perProva, int domande, int sufficienza, int limite, int candidati, int posti, int scorrimento, Map<Grado, Requisiti> gradi, boolean verificato) {
	}

	private static Regole rules;

	public static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Carriera.class.getResourceAsStream("/data/trapani_mafia/pompieri/carriera.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Integer> days = new ArrayList<>();
				JsonArray calls = o.getAsJsonArray("bandi");
				calls.forEach(e -> days.add(e.getAsInt()));
				Map<Grado, Requisiti> ranks = new EnumMap<>(Grado.class);
				for (Grado g : Grado.values()) {
					JsonObject r = o.getAsJsonObject("gradi").getAsJsonObject(g.id());
					ranks.put(g, new Requisiti(r.get("turni").getAsInt(), r.get("interventi").getAsInt(), r.get("rapporti").getAsInt(), r.get("percorso").getAsInt(), r.get("paga").getAsLong()));
				}
				rules = new Regole(List.copyOf(days), o.get("giorni_aperto").getAsInt(), o.get("giorni_per_prova").getAsInt(), o.get("domande").getAsInt(), o.get("sufficienza").getAsInt(), o.get("percorso_limite").getAsInt(),
						o.get("candidati").getAsInt(), o.get("posti").getAsInt(), o.get("scorrimento").getAsInt(), ranks, o.get("verificato").getAsBoolean());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return rules;
	}

	/** Whether one may apply on a day. */
	public static boolean aperto(long day) {
		int c = CityCalendar.cycleDay(day);
		return regole().bandi().stream().anyMatch(b -> c >= b && c < b + regole().aperto());
	}

	/** How many days there are until the next call comes out; 0 while one is open. */
	public static int prossimo(long day) {
		int n = 0;
		while (!aperto(day + n)) {
			n++;
		}
		return n;
	}

	/** Which call a day belongs to: the day it came out. */
	public static long bando(long day) {
		long d = day;
		while (!regole().bandi().contains(CityCalendar.cycleDay(d))) {
			d--;
		}
		return d;
	}

	// ------------------------------------------------------------------ the competition

	private Carriera con(Passo to, long from) {
		return new Carriera(to, from, 0, 0, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche);
	}

	private Carriera test(int answers, int right, long day) {
		return new Carriera(passo, dal, answers, right, prova, colloquio, posto, lezioni, day, grado, squadra, turni, interventi, rapporti, pratiche);
	}

	/** One applies: the test is from tomorrow on. */
	public Carriera iscrive(long day) {
		return new Carriera(Passo.SCRITTO, day + 1, 0, 0, 0, 0, 0, 0, -1, Grado.VIGILE, 0, turni, interventi, rapporti, pratiche);
	}

	/** Whether there is something to do about the present step today. */
	public boolean pronto(long day) {
		return day >= dal && ultima < day;
	}

	/** Whether one has let the days go by: the place in the competition is lost. */
	public boolean decaduto(long day) {
		return (passo == Passo.SCRITTO || passo == Passo.PROVA || passo == Passo.COLLOQUIO) && day > dal + regole().perProva();
	}

	public Carriera ritira() {
		return new Carriera(Passo.FUORI, 0, 0, 0, 0, 0, 0, 0, -1, Grado.VIGILE, 0, 0, 0, 0, 0);
	}

	/** An answer of the written test. The last one decides: on to the course at the tower, or out until the next call. */
	public Carriera risponde(boolean right, long day) {
		int n = risposte + 1, good = giuste + (right ? 1 : 0);
		if (n < regole().domande()) {
			return new Carriera(passo, dal, n, good, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche);
		}
		Carriera done = test(n, good, day);
		return good < regole().sufficienza() ? new Carriera(Passo.FUORI, day, n, good, 0, 0, 0, 0, day, Grado.VIGILE, 0, 0, 0, 0, 0)
				: new Carriera(Passo.PROVA, day, n, good, 0, 0, 0, 0, done.ultima, Grado.VIGILE, 0, 0, 0, 0, 0);
	}

	/** A time on the course: within the limit, and one goes on to the talk; the best one counts. */
	public Carriera corre(int tenths, long day) {
		int best = prova == 0 ? tenths : Math.min(prova, tenths);
		boolean on = passo == Passo.PROVA && best <= regole().limite() * 10;
		return new Carriera(on ? Passo.COLLOQUIO : passo, on ? day : dal, risposte, giuste, best, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche);
	}

	/** An answer to the commander; after the last one the talk is over, and the list comes out the day after. How many have been given is kept where the lessons will be. */
	public Carriera parla(int points, long day) {
		boolean over = lezioni + 1 >= Concorso.A_COLLOQUIO;
		return new Carriera(over ? Passo.GRADUATORIA : passo, over ? day + 1 : dal, risposte, giuste, prova, colloquio + points, 0, over ? 0 : lezioni + 1, over ? day : ultima, grado, squadra, 0, 0, 0, 0);
	}

	/** The points of the whole competition, out of a hundred: the test, the course, the talk, what one has done as a volunteer. */
	public int punti(int calls, boolean volunteer) {
		int run = (int) Math.round(40 * Math.clamp((70 - prova / 10.0) / 42, 0, 1)); // the whole of it to who takes less than half a minute
		return giuste * 40 / regole().domande() + run + colloquio * 2 + (volunteer ? 3 + Math.min(5, calls / 3) : 0);
	}

	/** The list is out: among the first there is a place at the course, the others wait. The points of the talk make room for those of the whole. */
	public Carriera classifica(int place, int points, long day) {
		return new Carriera(place <= regole().posti() ? Passo.CORSO : Passo.IDONEO, day + 1, 0, 0, prova, points, place, 0, day, grado, squadra, 0, 0, 0, 0);
	}

	/** How many weeks the list takes to come down to a place. */
	public static int settimane(int place) {
		return Math.max(0, (int) Math.ceil((place - regole().posti()) / (double) regole().scorrimento()));
	}

	/** Whether the list has come down to one's name by a day. */
	public boolean chiamato(long day) {
		return passo == Passo.IDONEO && day >= dal + 7L * settimane(posto);
	}

	public Carriera alCorso(long day) {
		return con(Passo.CORSO, day);
	}

	// ------------------------------------------------------------------ the course

	/** Which lesson is the next one. */
	public Lezione lezione() {
		return Lezione.values()[Math.min(lezioni, Lezione.values().length - 1)];
	}

	/** An answer in class: three questions, two right. */
	public Carriera inClasse(boolean right, long day) {
		int n = risposte + 1, good = giuste + (right ? 1 : 0);
		if (n < 3) {
			return new Carriera(passo, dal, n, good, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche);
		}
		return good >= 2 ? impara(day) : con(passo, day).test(0, 0, day);
	}

	/** A lesson has gone well: the next one is for tomorrow; after the oath one is in service, in one of the four crews. */
	public Carriera impara(long day) {
		int n = lezioni + 1;
		boolean sworn = n >= Lezione.values().length;
		return new Carriera(sworn ? Passo.SERVIZIO : passo, day + 1, 0, 0, 0, colloquio, posto, n, day, Grado.VIGILE, sworn ? (int) Math.floorMod(posto * 7L + day, 4L) : 0, 0, 0, 0, 0);
	}

	/** It has not gone well: again tomorrow. */
	public Carriera ripete(long day) {
		return con(passo, day).test(0, 0, day);
	}

	// ------------------------------------------------------------------ in service

	public boolean inServizio() {
		return passo == Passo.SERVIZIO;
	}

	/** The letter of the crew. */
	public char lettera() {
		return (char) ('A' + squadra);
	}

	/** Which shift the crew has on a day: 0 none, 1 by day, 2 the night that begins that evening. */
	public int turno(long day) {
		return Uscite.turno(day, false) == lettera() ? 1 : Uscite.turno(day, true) == lettera() ? 2 : 0;
	}

	/** The next day with a shift, from a day on. */
	public long prossimoTurno(long day) {
		while (turno(day) == 0) {
			day++;
		}
		return day;
	}

	public long paga() {
		return regole().gradi().get(grado).paga();
	}

	/** One call more; {@code turno} at the end of a shift. */
	public Carriera intervenuto() {
		return new Carriera(passo, dal, risposte, giuste, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi + 1, rapporti, pratiche);
	}

	public Carriera smonta() {
		return new Carriera(passo, dal, risposte, giuste, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni + 1, interventi, rapporti, pratiche);
	}

	public Carriera scrive(boolean well) {
		return new Carriera(passo, dal, risposte, giuste, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti + (well ? 1 : 0), pratiche);
	}

	public Carriera giudica(boolean well) {
		return new Carriera(passo, dal, risposte, giuste, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche + (well ? 1 : 0));
	}

	/** What is still missing for the next rank, by its name: shifts, calls, reports, the course under so many seconds. Empty when nothing is; null at the top. */
	public List<String> manca() {
		Grado next = grado.dopo();
		if (!inServizio() || next == null) {
			return null;
		}
		Requisiti r = regole().gradi().get(next);
		List<String> out = new ArrayList<>();
		if (turni < r.turni()) {
			out.add("turni");
		}
		if (interventi < r.interventi()) {
			out.add("interventi");
		}
		if (rapporti < r.rapporti()) {
			out.add("rapporti");
		}
		if (r.percorso() > 0 && (prova == 0 || prova > r.percorso() * 10)) {
			out.add("percorso");
		}
		return out;
	}

	/** How many questions the test inside the Corps has, and how many are to be right. */
	public static final int INTERNO = 6, INTERNO_BASTA = 5;

	/** An answer of the test for the next rank. */
	public Carriera esaminato(boolean right, long day) {
		int n = risposte + 1, good = giuste + (right ? 1 : 0);
		if (n < INTERNO) {
			return new Carriera(passo, dal, n, good, prova, colloquio, posto, lezioni, ultima, grado, squadra, turni, interventi, rapporti, pratiche);
		}
		return good >= INTERNO_BASTA ? promuove(day) : test(0, 0, day);
	}

	public Carriera promuove(long day) {
		Grado next = grado.dopo();
		return new Carriera(passo, dal, 0, 0, prova, colloquio, posto, lezioni, day, next == null ? grado : next, squadra, turni, interventi, rapporti, pratiche);
	}
}
