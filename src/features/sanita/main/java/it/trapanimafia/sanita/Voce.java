package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * How the hospitals are, as the town tells it (phase 27 [OS-43, OS-47]): how many of those who should work there do on a day, and the days on which everything happens at once. Kept in {@code sanita/voce.json}. Pure.
 */
public final class Voce {
	/** How a hospital is staffed on a day, in a hundred; how many are on their second shift. */
	public record Organico(int percento, int doppi) {
		/** 0 enough, 1 few, 2 too few. */
		public int livello() {
			return percento >= 88 ? 0 : percento >= 76 ? 1 : 2;
		}
	}

	/** A day on which many arrive together: of what, how many, from which hour. */
	public record Maxi(Tipo tipo, int feriti, double ora) {
		public int livello() {
			return feriti >= 20 ? 3 : feriti >= 13 ? 2 : 1;
		}

		public boolean attiva(double hour) {
			return hour >= ora && hour < ora + Territorio.zero(di("maxi"), "dura");
		}
	}

	public enum Tipo {
		/** The heat, that takes the old by the dozen; a coach that has braked; a cellar full of smoke. Nobody is badly hurt. */
		CALDO, PULLMAN, FUMO;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private Voce() {
	}

	static JsonObject di(String part) {
		return Dati.leggi("voce").getAsJsonObject(part);
	}

	static JsonArray lista(String part) {
		return Dati.leggi("voce").getAsJsonArray(part);
	}

	/** @param more what the town has obtained, in points of a hundred */
	public static Organico organico(String presidio, long day, int more) {
		int month = Tempo.mese(day), week = CityCalendar.weekday(day);
		int out = 84 - (month >= 7 && month <= 8 ? 10 : month == 6 || month == 9 ? 4 : 0) - (week >= 5 ? 4 : 0) + (int) Math.floorMod(CityHash.mix(presidio.hashCode() * 31L + day * 7L), 11L) - 5 + more;
		out = Math.clamp(out, 55, 97);
		return new Organico(out, out < 70 ? 4 : out < 78 ? 3 : out < 86 ? 2 : out < 92 ? 1 : 0);
	}

	/** Whether nothing of this kind belongs on a day: a feast, a day of mourning, a day that has its own, the first week of a new world. */
	private static boolean presa(long day) {
		int c = CityCalendar.cycleDay(day);
		return day < 7 || CityCalendar.holiday(day) || CityCalendar.quiet(day) || CityCalendar.solemn(day) || c == 1 || c >= 3 && c <= 9 || c == 14 || c == 16 || c == 17 || c == di("presidio").get("giorno").getAsInt() || c >= 20 && c != 24;
	}

	/** The great emergency of a day, or null: in a year once, in some years never. */
	public static Maxi maxi(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE), h = CityHash.mix(year * 0x9E3779B97F4A7C15L ^ 0x4D415849L);
		if (Math.floorMod(h, 100L) >= Territorio.zero(di("maxi"), "probabilita")) {
			return null;
		}
		int at = (int) Math.floorMod(h >>> 9, (long) CityCalendar.CYCLE);
		for (int k = 0; k < CityCalendar.CYCLE; k++) {
			long d = year * CityCalendar.CYCLE + (at + k) % CityCalendar.CYCLE;
			if (!presa(d)) {
				if (d != day) {
					return null;
				}
				int month = Tempo.mese(d);
				Tipo what = month >= 6 && month <= 9 ? Tipo.CALDO : Math.floorMod(h >>> 17, 2L) == 0 ? Tipo.PULLMAN : Tipo.FUMO;
				return new Maxi(what, (what == Tipo.CALDO ? 14 : 8) + (int) Math.floorMod(h >>> 23, 9L), what == Tipo.CALDO ? 13 : 9.5 + Math.floorMod(h >>> 31, 6L));
			}
		}
		return null;
	}

	/** Whether the days of the week are those of an office: the sit-in is on one of them. */
	public static boolean presidio(long day) {
		return CityCalendar.cycleDay(day) == di("presidio").get("giorno").getAsInt();
	}

	static List<String> tipi() {
		return java.util.Arrays.stream(Tipo.values()).map(Tipo::key).toList();
	}
}
