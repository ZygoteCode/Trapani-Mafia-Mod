package it.trapanimafia.sanita;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.city.TerreniNostri;
import it.trapanimafia.world.city.TerreniNostri.Uso;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The public service for the addictions (phase 27 [OS-33], phase 30 [DD-18]): in the five towns where there is one, a house on the avenue in the first, a small door in the others; somebody who listens, two evenings a week some chairs in a
 * ring. One does not have to say one's name. Nothing is told of substances: only that there is a place to go to, that it is free, and that people come out of it. Where they are and when they are open is what the page of the health authority says, on the day written in the data; the houses, who is in them and the chairs are of the game.
 */
public final class Serd {
	/** One of its places: the town; the real address, as the health authority writes it; its door here; whether it is the large one. */
	public record Sede(String id, String nome, String indirizzo, int x, int z, int way, boolean grande) {
		/** Where who listens sits: x, z, way. */
		public int[] ascolta() {
			if (grande) {
				return punto(ServizioDipendenze.ASCOLTA);
			}
			int[] desk = Cabina118.punto(x, z, way, 3, 2);
			return new int[] {desk[0], desk[1], way + 1 & 3};
		}

		/** Who is at the desk, in the large one; null in the others. */
		public int[] sportello() {
			return grande ? punto(ServizioDipendenze.SPORTELLO) : null;
		}
	}

	private static volatile List<Sede> sedi;
	/** Whether the armchair of who listens is somebody else's now, by the name of the place: a player's, who is at work there (phase 30 [DD-32]). */
	public static volatile java.util.function.Predicate<String> occupata = id -> false;

	private Serd() {
	}

	private static JsonObject dati() {
		return Territorio.di("serd");
	}

	/** A place of the large house, by its plan: x, z, way. */
	public static int[] punto(int[] uvt) {
		Telaio t = TerreniNostri.di(Uso.SERVIZIO).telaio();
		return new int[] {t.x(uvt[0], uvt[1]), t.z(uvt[0], uvt[1]), t.way(uvt[2])};
	}

	/** All of them, the large one first. */
	public static List<Sede> sedi() {
		List<Sede> known = sedi;
		if (known != null) {
			return known;
		}
		List<Sede> out = new ArrayList<>();
		TerreniNostri.Terreno large = TerreniNostri.di(Uso.SERVIZIO);
		out.add(new Sede("trapani", "Trapani", dati().get("trapani").getAsString(), large.telaio().gateX(), large.telaio().gateZ(), large.telaio().verso() + 2 & 3, true));
		for (JsonElement e : dati().getAsJsonArray("sedi")) {
			JsonObject o = e.getAsJsonObject();
			out.add(new Sede(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("indirizzo").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("way").getAsInt(), false));
		}
		return sedi = List.copyOf(out);
	}

	/** The day on which somebody has last looked the addresses up: «27/12/2026». */
	public static String visto() {
		String[] d = dati().get("data").getAsString().split("-");
		return d[2] + "/" + d[1] + "/" + d[0];
	}

	/** The nearest to a place. */
	public static Sede vicina(double x, double z) {
		return sedi().stream().min(Comparator.comparingDouble(s -> Math.hypot(s.x - x, s.z - z))).orElseThrow();
	}

	static int[] porta() {
		Sede s = sedi().getFirst();
		return new int[] {s.x, s.z};
	}

	/** Every morning, and two afternoons a week. */
	public static boolean aperto(long day, double hour) {
		return Territorio.feriale(day) && (Territorio.dentro(dati().getAsJsonArray("ore"), hour) || pomeriggio(day) && Territorio.dentro(dati().getAsJsonArray("ore_pomeriggio"), hour));
	}

	private static boolean pomeriggio(long day) {
		boolean today = false;
		for (JsonElement e : dati().getAsJsonArray("pomeriggi")) {
			today |= CityCalendar.weekday(day) == e.getAsInt();
		}
		return today;
	}

	/** Whether it is one of the evenings of the ring: from when to when. */
	public static boolean gruppo(long day, double hour) {
		boolean today = false;
		for (JsonElement e : dati().getAsJsonArray("gruppo")) {
			today |= CityCalendar.weekday(day) == e.getAsInt();
		}
		return today && !CityCalendar.solemn(day) && !CityCalendar.quiet(day) && hour >= dati().getAsJsonArray("gruppo_ore").get(0).getAsDouble() && hour < dati().getAsJsonArray("gruppo_ore").get(1).getAsDouble();
	}

	/** Whether it is the afternoon of those at home (phase 30 [DD-25]). */
	public static boolean familiari(long day, double hour) {
		return Territorio.feriale(day) && CityCalendar.weekday(day) == dati().get("familiari").getAsInt() && hour >= 15 && hour < 17;
	}

	/** The hours of the mornings, of the two afternoons, of a day: «8:30-13:30». */
	public static String mattina() {
		return Territorio.orari(dati().getAsJsonArray("ore"));
	}

	public static String pomeriggi() {
		return Territorio.orari(dati().getAsJsonArray("ore_pomeriggio"));
	}

	public static String orari(long day) {
		return pomeriggio(day) ? mattina() + ", " + pomeriggi() : mattina();
	}

	/** The small ones: the large one is of the town itself. */
	static List<SetUps.SetUp> sede(long day) {
		return sedi().stream().filter(s -> !s.grande).map(s -> new SetUps.SetUp("118/serd/" + s.id, s.x, s.z, 0, 24, () -> Cabina118.blocchi(s.x, s.z, s.way, Cabina118.Casa.SERD))).toList();
	}

	/** Every two seconds. */
	static void presenza(ServerLevel city, long day, double hour) {
		boolean open = aperto(day, hour);
		if (!open && !familiari(day, hour)) {
			return;
		}
		for (Sede s : sedi()) {
			if (!open && !s.grande) {
				continue; // the afternoon of those at home is only in the first
			}
			if (!it.trapanimafia.world.Arrivo.qualcuno(city, s.x, s.z, 300)) {
				continue; // the ground of a town far away is not to be read for nobody
			}
			double y = CityTerrain.standY(s.x, s.z);
			int[] who = s.ascolta(), desk = s.sportello();
			if (occupata.test(s.id)) {
				Custodi.lascia("serd/ascolto/" + s.id);
				continue;
			}
			Custodi.tiene(city, "serd/ascolto/" + s.id, 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 32, who[0], y, who[1], who[2], null, null, null, Gesto.LEGGE);
			if (desk != null) {
				Custodi.tiene(city, "serd/sportello/" + s.id, 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 26, desk[0], y, desk[1], desk[2], null, null, null, Gesto.SCRIVE);
			}
		}
	}
}
