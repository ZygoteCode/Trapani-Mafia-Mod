package it.trapanimafia.usi.quartiere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The day of the free shops (phase 22 [CO-55]): once a year, in October, the shops that pay nobody put a poster beside the door and take a tenth off; who buys in three of them has done their part, and
 * who has gone round in the days before to have the posters put up has done more. How it went, from 0 to 100, slows down the shops that shut the year after. No prize in money. Pure.
 *
 * @param anno   which year it counts for
 * @param locandine the shops that have said yes to a poster because a player asked
 * @param acquisti  the shops each player has bought in on the day
 */
public record CommercioLibero(long anno, List<Long> locandine, Map<String, List<Long>> acquisti) {
	public static final Codec<CommercioLibero> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("anno").forGetter(CommercioLibero::anno), Codec.LONG.listOf().fieldOf("locandine").forGetter(CommercioLibero::locandine),
			Codec.unboundedMap(Codec.STRING, Codec.LONG.listOf()).fieldOf("acquisti").forGetter(CommercioLibero::acquisti)).apply(i, CommercioLibero::new));
	public static final CommercioLibero NUOVO = new CommercioLibero(-1, List.of(), Map.of());

	/** The day of the cycle, how many days before one may go round with the posters, what one takes off, how many shops make a card full. */
	public static final int GIORNO = 20, PRIMA = 4, SCONTO = 10, TIMBRI = 3;
	static final int MASSIMO = 12;

	public static boolean oggi(long day) {
		return CityCalendar.cycleDay(day) == GIORNO;
	}

	public static boolean preparativi(long day) {
		int left = GIORNO - CityCalendar.cycleDay(day);
		return left > 0 && left <= PRIMA;
	}

	/** Whether a shop puts the poster up by itself: a third of them, and all those of the committee. */
	public static boolean aderisce(long ref, boolean committee) {
		return committee || Math.floorMod(CityHash.mix(ref ^ 0xC0AL), 3L) == 0;
	}

	/** Whether one that has not made up its mind says yes to who asks: two in three. */
	public static boolean convinto(long ref, long day) {
		return Math.floorMod(CityHash.mix(ref * 7 ^ Math.floorDiv(day, (long) CityCalendar.CYCLE)), 3L) != 0;
	}

	private CommercioLibero di(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		return anno == year ? this : new CommercioLibero(year, List.of(), Map.of());
	}

	public CommercioLibero locandina(long ref, long day) {
		CommercioLibero now = di(day);
		if (now.locandine.contains(ref) || now.locandine.size() >= MASSIMO) {
			return now;
		}
		List<Long> all = new java.util.ArrayList<>(now.locandine);
		all.add(ref);
		return new CommercioLibero(now.anno, List.copyOf(all), now.acquisti);
	}

	public CommercioLibero acquisto(String who, long ref, long day) {
		CommercioLibero now = di(day);
		Set<Long> mine = new HashSet<>(now.acquisti.getOrDefault(who, List.of()));
		if (!mine.add(ref)) {
			return now;
		}
		Map<String, List<Long>> all = new java.util.HashMap<>(now.acquisti);
		all.put(who, List.copyOf(mine));
		return new CommercioLibero(now.anno, now.locandine, Map.copyOf(all));
	}

	public int timbri(String who, long day) {
		return di(day).acquisti.getOrDefault(who, List.of()).size();
	}

	public boolean esposta(long ref, boolean committee, long day) {
		return aderisce(ref, committee) || di(day).locandine.contains(ref);
	}

	/** How the day went, from 0 to 100: the shops of the committee, the posters somebody has carried round, who has bought. */
	public int indice(int committee, long day) {
		CommercioLibero now = di(day);
		int bought = now.acquisti.values().stream().mapToInt(l -> Math.min(8, l.size())).sum();
		return Math.clamp(18 + 3L * Math.min(12, committee) + 3L * now.locandine.size() + 3L * Math.min(14, bought), 0, 100);
	}
}
