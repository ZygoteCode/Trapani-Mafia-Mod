package it.trapanimafia.core.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Who goes from one comune of the province to another every day to study and to work (phase 20 [PV-6]): the matrix of commuting of the ISTAT census of 2011
 * (data/trapani_mafia/comuni/pendolari.json, tools/gen_pendolari.py), the last whole one. The people one sees get off the coaches and the trains in the morning come
 * from the towns in these proportions. Pure.
 */
public final class Pendolari {
	/** So many students and workers from a comune to another; how they go, in hundredths. The comuni by their ids. */
	public record Flusso(String da, String a, int studio, int lavoro, int corriera, int treno, int auto, int barca) {
		public int persone() {
			return studio + lavoro;
		}

		/** Those who come by coach or by train. */
		public double mezzi() {
			return persone() * (corriera + treno) / 100.0;
		}
	}

	/** How many minutes late the coaches from a comune are today: set by the province that lives, which knows the roads. */
	public static volatile ToIntFunction<String> ritardo = comune -> 0;
	private static volatile List<Flusso> all;

	private Pendolari() {
	}

	public static List<Flusso> all() {
		List<Flusso> l = all;
		if (l == null) {
			List<Flusso> out = new ArrayList<>();
			for (JsonElement e : Comuni.json("pendolari").getAsJsonArray("flussi")) {
				JsonArray r = e.getAsJsonArray();
				out.add(new Flusso(Comuni.byIstat(r.get(0).getAsString()).id(), Comuni.byIstat(r.get(1).getAsString()).id(), r.get(2).getAsInt(), r.get(3).getAsInt(), r.get(4).getAsInt(), r.get(5).getAsInt(), r.get(6).getAsInt(), r.get(7).getAsInt()));
			}
			all = l = List.copyOf(out);
		}
		return l;
	}

	/** Who comes to a comune, the most first. */
	public static List<Flusso> verso(String comune) {
		return all().stream().filter(f -> f.a().equals(comune)).sorted(Comparator.comparingInt(Flusso::persone).reversed().thenComparing(Flusso::da)).toList();
	}

	/** Who leaves a comune, the most first. */
	public static List<Flusso> da(String comune) {
		return all().stream().filter(f -> f.da().equals(comune)).sorted(Comparator.comparingInt(Flusso::persone).reversed().thenComparing(Flusso::a)).toList();
	}
}
