package it.trapanimafia.armi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/** Where one goes out in the morning, and on which days (phase 29 [AR-25, AR-27]): five bars that open before five, three grounds for a drive in a team; from {@code armi/uscite.json}. Pure. */
final class Uscite {
	/** A morning with friends: the town, the street in front of the door of its bar, the place one is given to wait in. */
	record Meta(String id, String comune, int barX, int barZ, int postaX, int postaZ) {
		String nome() {
			return Uscite.nome(comune);
		}
	}

	/** Ground for a drive: the posts stand along (ux, uz) on both sides of a point; what is driven comes from the side one has on the left when one goes that way. */
	record Terreno(String id, String comune, String specie, int giorno, int x, int z, double ux, double uz) {
		/** The column of a point: so far along the line of the posts, so far out in front of it. */
		double px(double u, double v) {
			return x + ux * u - uz * v;
		}

		double pz(double u, double v) {
			return z + uz * u + ux * v;
		}

		/** The other way round: how far along the line somebody is, how far in front of it. */
		double u(double px, double pz) {
			return (px - x) * ux + (pz - z) * uz;
		}

		double v(double px, double pz) {
			return (pz - z) * ux - (px - x) * uz;
		}

		String nome() {
			return Uscite.nome(comune);
		}

		String specieKey() {
			return "trapani_mafia.armi.fauna." + specie;
		}
	}

	private static final List<Integer> GIORNI;
	private static final List<Meta> METE = new ArrayList<>();
	private static final List<Terreno> TERRENI = new ArrayList<>();

	static {
		JsonObject all = Dati.leggi("uscite");
		GIORNI = all.getAsJsonArray("giorni").asList().stream().map(JsonElement::getAsInt).toList();
		for (JsonElement e : all.getAsJsonArray("mattine")) {
			JsonObject o = e.getAsJsonObject();
			JsonArray bar = o.getAsJsonArray("bar"), post = o.getAsJsonArray("posta");
			METE.add(new Meta(o.get("id").getAsString(), o.get("comune").getAsString(), bar.get(0).getAsInt(), bar.get(1).getAsInt(), post.get(0).getAsInt(), post.get(1).getAsInt()));
		}
		for (JsonElement e : all.getAsJsonArray("battute")) {
			JsonObject o = e.getAsJsonObject();
			double ux = o.get("ux").getAsDouble(), uz = o.get("uz").getAsDouble(), n = Math.hypot(ux, uz);
			TERRENI.add(new Terreno(o.get("id").getAsString(), o.get("comune").getAsString(), o.get("specie").getAsString(), o.get("giorno").getAsInt(), o.get("x").getAsInt(), o.get("z").getAsInt(), ux / n, uz / n));
		}
	}

	private Uscite() {
	}

	private static String nome(String town) {
		Comuni.Profilo c = Comuni.of(town);
		return c == null ? town : c.nome();
	}

	static List<Meta> mete() {
		return List.copyOf(METE);
	}

	static List<Terreno> terreni() {
		return List.copyOf(TERRENI);
	}

	/** Where the friends go on a day, or null when they stay at home: every time another town. A court that stops the calendar stops them too. */
	static Meta mattina(long day) {
		if (!GIORNI.contains(CityCalendar.cycleDay(day)) || Calendario.giornata(day, Caccia.sospesa.test(day)) != Calendario.Perche.SI) {
			return null;
		}
		return METE.get((int) Math.floorMod(CityHash.mix(Math.floorDiv(day, (long) CityCalendar.CYCLE)) + GIORNI.indexOf(CityCalendar.cycleDay(day)) * 2L, (long) METE.size()));
	}

	/** The drive of a day, or null. */
	static Terreno battuta(long day) {
		int c = CityCalendar.cycleDay(day);
		return Calendario.giornata(day, Caccia.sospesa.test(day)) != Calendario.Perche.SI ? null : TERRENI.stream().filter(t -> t.giorno == c).findFirst().orElse(null);
	}

	/** The next drive from a day on, within a cycle: its day, or -1. */
	static long prossima(long from) {
		for (long d = from; d < from + CityCalendar.CYCLE; d++) {
			if (battuta(d) != null) {
				return d;
			}
		}
		return -1;
	}
}
