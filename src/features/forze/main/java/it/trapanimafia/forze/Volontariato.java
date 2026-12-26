package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A player among the volunteers of the Protezione civile (phase 28 [FA-30, FA-31]): the association one has chosen, the three short courses, the turns, one a day, the five stations of the exercise. No money but the petrol. The associations and
 * the days are in {@code data/trapani_mafia/forze/protezione_civile.json}. Pure.
 *
 * @param associazione whose jacket one wears, or empty
 * @param corsi        which of the {@link Corso}s have been passed, a bit each
 * @param turni        how many turns, and the day of the last one
 * @param stazioni     which of the {@link Stazione}s have been done at the exercise of the year {@code prova}, a bit each
 * @param prove        how many exercises have been done from the first station to the last
 */
public record Volontariato(String associazione, int corsi, int turni, long oggi, int stazioni, long prova, int prove) {
	/** The courses: to speak on the radio, to start a pump, to pitch a tent. */
	public enum Corso {
		RADIO, POMPA, TENDA;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What one does at the exercise. */
	public enum Stazione {
		RADIO, POMPA, TENDA, SACCHI, APPELLO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What there is to do on a day: to look over the woods, to help where the water has come, to put the store in order. */
	public enum Turno {
		VIGILANZA, ALLUVIONE, MAGAZZINO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final Volontariato NIENTE = new Volontariato("", 0, 0, -1, 0, -1, 0);
	public static final Codec<Volontariato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("associazione", "").forGetter(Volontariato::associazione), Codec.INT.optionalFieldOf("corsi", 0).forGetter(Volontariato::corsi),
			Codec.INT.optionalFieldOf("turni", 0).forGetter(Volontariato::turni), Codec.LONG.optionalFieldOf("oggi", -1L).forGetter(Volontariato::oggi), Codec.INT.optionalFieldOf("stazioni", 0).forGetter(Volontariato::stazioni),
			Codec.LONG.optionalFieldOf("prova", -1L).forGetter(Volontariato::prova), Codec.INT.optionalFieldOf("prove", 0).forGetter(Volontariato::prove)).apply(i, Volontariato::new));

	// ------------------------------------------------------------------ the numbers

	/** An association of the game and the town it is of. */
	public record Associazione(String id, String comune) {
	}

	/** Where a camp is pitched, and the way its gate looks. */
	public record Dove(int x, int z, int way) {
	}

	public record Regole(List<Associazione> associazioni, long rimborso, List<int[]> vedette, int vigilaDal, int vigilaAl, double vigilaDalle, double vigilaAlle, int provaGiorno, double provaDalle, double provaAlle, Dove provaCampo, int ospitaDal, int ospitaAl, Dove ospitaCampo, boolean verificato) {
	}

	private static Regole rules;

	private static Dove dove(JsonArray a) {
		return new Dove(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
	}

	public static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Volontariato.class.getResourceAsStream("/data/trapani_mafia/forze/protezione_civile.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Associazione> all = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("associazioni")) {
					all.add(new Associazione(e.getAsJsonObject().get("id").getAsString(), e.getAsJsonObject().get("comune").getAsString()));
				}
				List<int[]> watch = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("vedette")) {
					watch.add(new int[] {e.getAsJsonArray().get(0).getAsInt(), e.getAsJsonArray().get(1).getAsInt()});
				}
				JsonObject v = o.getAsJsonObject("vigilanza"), p = o.getAsJsonObject("esercitazione"), a = o.getAsJsonObject("accoglienza");
				rules = new Regole(List.copyOf(all), o.get("rimborso").getAsLong(), List.copyOf(watch), v.get("dal").getAsInt(), v.get("al").getAsInt(), v.get("dalle").getAsDouble(), v.get("alle").getAsDouble(), p.get("giorno").getAsInt(), p.get("dalle").getAsDouble(),
						p.get("alle").getAsDouble(), dove(p.getAsJsonArray("campo")), a.get("dal").getAsInt(), a.get("al").getAsInt(), dove(a.getAsJsonArray("campo")), o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("protezione_civile.json", e);
			}
		}
		return rules;
	}

	// ------------------------------------------------------------------ the days

	/** The day of the exercise. */
	static boolean esercitazione(long day) {
		return CityCalendar.cycleDay(day) == regole().provaGiorno;
	}

	static boolean esercitazione(long day, double hour) {
		return esercitazione(day) && hour >= regole().provaDalle && hour < regole().provaAlle;
	}

	/** Why the camp of Calatafimi is up on a day: the columns of the other regions are there for the fires, or the rain is heavy enough for people to be taken in; empty when it is not. */
	static String accoglienza(long day) {
		int c = CityCalendar.cycleDay(day);
		return emergenza(day) || emergenza(day - 1) ? "pioggia" : c >= regole().ospitaDal && c <= regole().ospitaAl ? "estate" : "";
	}

	/** A day of red alert for the rain. */
	static boolean emergenza(long day) {
		Allerte.Allerta a = Allerte.di(day);
		return a.motivo() == Allerte.Motivo.PIOGGIA && a.livello() == Allerte.Livello.ROSSA;
	}

	/** What the turn of a day is. */
	static Turno turno(long day, double hour, boolean water) {
		int c = CityCalendar.cycleDay(day);
		return water ? Turno.ALLUVIONE : c >= regole().vigilaDal && c <= regole().vigilaAl && hour >= regole().vigilaDalle && hour < regole().vigilaAlle - 1 ? Turno.VIGILANZA : Turno.MAGAZZINO;
	}

	// ------------------------------------------------------------------ whoever plays

	public boolean iscritto() {
		return !associazione.isEmpty();
	}

	/** One belongs to one association; one may change it. */
	public Volontariato iscrive(String which) {
		return regole().associazioni.stream().noneMatch(a -> a.id.equals(which)) ? this : new Volontariato(which, corsi, turni, oggi, stazioni, prova, prove);
	}

	public Volontariato lascia() {
		return new Volontariato("", corsi, turni, oggi, stazioni, prova, prove);
	}

	public boolean ha(Corso c) {
		return (corsi >> c.ordinal() & 1) != 0;
	}

	/** Whether the three courses are done: one has the jacket, and goes out. */
	public boolean abilitato() {
		return iscritto() && corsi == (1 << Corso.values().length) - 1;
	}

	public Volontariato supera(Corso c) {
		return !iscritto() ? this : new Volontariato(associazione, corsi | 1 << c.ordinal(), turni, oggi, stazioni, prova, prove);
	}

	public boolean puoUscire(long day) {
		return abilitato() && oggi != day;
	}

	/** A turn is over. */
	public Volontariato smonta(long day) {
		return !puoUscire(day) ? this : new Volontariato(associazione, corsi, turni + 1, day, stazioni, prova, prove);
	}

	private static long anno(long day) {
		return Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	/** Whether a station of this year's exercise has been done. */
	public boolean fatta(Stazione s, long day) {
		return prova == anno(day) && (stazioni >> s.ordinal() & 1) != 0;
	}

	/** Whether all of them have. */
	public boolean tutte(long day) {
		return prova == anno(day) && stazioni == (1 << Stazione.values().length) - 1;
	}

	public Volontariato passa(Stazione s, long day) {
		if (!esercitazione(day) || fatta(s, day)) {
			return this;
		}
		int done = (prova == anno(day) ? stazioni : 0) | 1 << s.ordinal();
		boolean all = done == (1 << Stazione.values().length) - 1;
		return new Volontariato(associazione, corsi, turni, oggi, done, anno(day), prove + (all ? 1 : 0));
	}
}
