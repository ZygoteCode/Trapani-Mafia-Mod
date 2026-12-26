package it.trapanimafia.sanita;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What somebody may have (phase 27 [OS-1]): a handful of plain words, those one hears in a waiting room, each with how grave it is by the five numbers of the emergency departments. Nothing here is of any use to a doctor, nor is meant to
 * be: the levels, the hours, how it ends are rules of the game, written in {@code sanita/condizioni.json}.
 *
 * @param livello  from 1, at once, to 5, it can wait
 * @param voce     which of the few answers one gives on the telephone it goes with
 * @param ore      after how many hours of the game it is gone by itself; 0 for what does not pass alone
 * @param rete     what the hospital must have for it: {@link Presidio#reti}
 * @param giorni   how many days in a ward
 * @param segno    what one wears for some days after: a plaster, a bandage, a crutch, a stick; or nothing
 * @param cura     the kind of box the chemist gives for it, never its name; or nothing
 * @param diventa  what it becomes when nobody looks after it for so many hours ({@code dopo}); or nothing
 * @param tutti    whether a player may have it too, or only the people of the town
 */
public record Condizione(String id, int livello, Voce voce, Set<Sintomo> sintomi, double ore, String rete, List<Esame> esami, Esito esito, int giorni, String segno, String cura, String diventa, double dopo, boolean tutti) {
	/** What one says to the operator, in one touch. */
	public enum Voce {
		MALE, MALESSERE, CIBO, TROPPO, TERRA, PARTO;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What one feels, and the screen shows. */
	public enum Sintomo {
		DOLORE, APPANNATO, LENTO, RESPIRO, BRIVIDI
	}

	/** The examinations, as whoever has had one remembers them. */
	public enum Esame {
		RADIOGRAFIA, PRELIEVO, ECOGRAFIA, TAC, ELETTROCARDIOGRAMMA;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** How the visit ends. */
	public enum Esito {
		/** Home, with a letter; some hours under observation; some days in a ward; an operation, then the ward; a child is born. */
		DIMISSIONE, OSSERVAZIONE, RICOVERO, OPERAZIONE, NASCITA;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private static Map<String, Condizione> all;

	private static <E extends Enum<E>> E uno(Class<E> kind, JsonElement e) {
		return Enum.valueOf(kind, e.getAsString().toUpperCase(Locale.ROOT));
	}

	private static synchronized Map<String, Condizione> tabella() {
		if (all == null) {
			Map<String, Condizione> out = new LinkedHashMap<>();
			for (JsonElement e : Dati.leggi("condizioni").getAsJsonArray("condizioni")) {
				JsonObject o = e.getAsJsonObject();
				Set<Sintomo> feels = EnumSet.noneOf(Sintomo.class);
				o.getAsJsonArray("sintomi").forEach(s -> feels.add(uno(Sintomo.class, s)));
				List<Esame> exams = new ArrayList<>();
				o.getAsJsonArray("esami").forEach(s -> exams.add(uno(Esame.class, s)));
				String id = o.get("id").getAsString();
				out.put(id, new Condizione(id, o.get("livello").getAsInt(), uno(Voce.class, o.get("voce")), Set.copyOf(feels), o.get("ore").getAsDouble(), o.get("rete").getAsString(), List.copyOf(exams), uno(Esito.class, o.get("esito")),
						o.get("giorni").getAsInt(), o.get("segno").getAsString(), o.get("cura").getAsString(), o.get("diventa").getAsString(), o.get("dopo").getAsDouble(), o.get("chi").getAsString().equals("tutti")));
			}
			all = out;
		}
		return all;
	}

	public static List<Condizione> tutte() {
		return List.copyOf(tabella().values());
	}

	/** The one with a name, or null. */
	public static Condizione di(String id) {
		return id == null || id.isEmpty() ? null : tabella().get(id);
	}

	/** Whether one who has it cannot call for help, nor stand. */
	public boolean aTerra() {
		return livello <= 2 && voce == Voce.TERRA || livello == 1;
	}

	/** Its name in the texts: «una frattura», «un colpo di calore». */
	public String key() {
		return "trapani_mafia.sanita.cond." + id;
	}

	/** What the doctor says of it when it is over, in plain words. */
	public String referto() {
		return "trapani_mafia.sanita.referto." + id;
	}
}
