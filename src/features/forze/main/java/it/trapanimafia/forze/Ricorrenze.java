package it.trapanimafia.forze;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The days of the year that are of the armed forces and of the Republic (phase 28 [FA-10]), from ricorrenze.json: those with a ceremony one goes to, and those that are only a line in the diary of the telephone. The Gazzetta says it in the
 * morning, the town talks of it.
 */
public final class Ricorrenze {
	private static final String K = "trapani_mafia.forze.ricorrenza.";

	/**
	 * A day.
	 *
	 * @param giorno     of the cycle
	 * @param data       the real day and month
	 * @param cerimonia  what there is to go to: the square, the band, the barracks; empty for nothing
	 * @param verificato whether the real date has been looked up at an official source
	 */
	public record Voce(String id, int giorno, int[] data, String cerimonia, double dalle, double alle, boolean verificato, String fonte) {
		public String key() {
			return K + id;
		}

		public boolean siFa() {
			return !cerimonia.isEmpty();
		}
	}

	private static List<Voce> tutte;
	private static List<String> fanfara;

	private Ricorrenze() {
	}

	private static synchronized void leggi() {
		if (tutte != null) {
			return;
		}
		try (InputStream in = Ricorrenze.class.getResourceAsStream("/data/trapani_mafia/forze/ricorrenze.json")) {
			JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<Voce> out = new ArrayList<>();
			for (JsonElement e : all.getAsJsonArray("ricorrenze")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Voce(o.get("id").getAsString(), o.get("giorno").getAsInt(), new int[] {o.getAsJsonArray("data").get(0).getAsInt(), o.getAsJsonArray("data").get(1).getAsInt()}, o.get("cerimonia").getAsString(),
						o.has("dalle") ? o.get("dalle").getAsDouble() : -1, o.has("alle") ? o.get("alle").getAsDouble() : -1, o.get("verificato").getAsBoolean(), o.get("fonte").getAsString()));
			}
			fanfara = all.getAsJsonArray("fanfara").asList().stream().map(JsonElement::getAsString).toList();
			tutte = List.copyOf(out);
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("ricorrenze.json", e);
		}
	}

	public static List<Voce> tutte() {
		leggi();
		return tutte;
	}

	/** Those of a day, in the order in which they happen. */
	public static List<Voce> di(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return tutte().stream().filter(v -> v.giorno == cycle).toList();
	}

	public static Voce di(String id) {
		return tutte().stream().filter(v -> v.id.equals(id)).findFirst().orElseThrow();
	}

	/** Whether it is the day of one of them. */
	public static boolean oggi(String id, long day) {
		return CityCalendar.cycleDay(day) == di(id).giorno;
	}

	/** The streets the band runs along, as the itineraries of the processions are written. */
	static List<String> fanfara() {
		leggi();
		return fanfara;
	}

	/** What the Gazzetta puts first on a day, or null. */
	static String notizia(long day) {
		return !Sistema.CERIMONIE.acceso() ? null : oggi("unita_nazionale", day) ? "trapani_mafia.news.special.unita_nazionale" : oggi("repubblica", day) ? "trapani_mafia.news.special.repubblica" : null;
	}

	static void register() {
		Agenda.register((p, from, to, out) -> {
			for (long d = from; Sistema.CERIMONIE.acceso() && d <= to; d++) {
				for (Voce v : di(d)) {
					out.accept(new Agenda.Impegno(d, v.siFa() ? v.dalle : -1, Agenda.Tipo.FESTA, Component.translatable(v.key())));
				}
			}
		});
		NewsDesk.addSpecial(Ricorrenze::notizia);
		TalkOfTheTown.register(day -> !Sistema.CERIMONIE.acceso() ? null : oggi("unita_nazionale", day) ? "forze_novembre" : oggi("repubblica", day) ? "forze_giugno" : null);
	}
}
