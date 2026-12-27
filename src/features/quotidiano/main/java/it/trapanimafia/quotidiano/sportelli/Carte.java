package it.trapanimafia.quotidiano.sportelli;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.world.gen.CityHash;

import java.util.HashMap;
import java.util.Map;

/**
 * What the registry has of somebody (phase 32 [AD-9, AD-10]): the old card of paper and until when it is good, the electronic one from the day it is asked for to the day it expires, the two halves of its number, the certificates. The
 * receipt of a card asked for is as good as the card. A year is a cycle of twenty-eight days. Pure.
 *
 * @param vecchia     the last day the card of paper is good; -1 before the registry has ever seen them
 * @param chiesta     the day the electronic one was asked for, -1 when none is under way; {@code pronta} the day it can be collected
 * @param emessa      the day the one they have was made, -1 for none; {@code fino} the last day it is good
 * @param pin         the eight figures; half comes with the receipt, half with the card
 * @param attiva      whether it has been switched on, and does its errands from the telephone
 * @param certificati by kind, the last day it is good
 */
public record Carte(long vecchia, long chiesta, long pronta, long emessa, long fino, int pin, boolean attiva, int sbagli, Map<String, Long> certificati) {
	public static final Codec<Carte> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("vecchia", -1L).forGetter(Carte::vecchia), Codec.LONG.optionalFieldOf("chiesta", -1L).forGetter(Carte::chiesta),
			Codec.LONG.optionalFieldOf("pronta", -1L).forGetter(Carte::pronta), Codec.LONG.optionalFieldOf("emessa", -1L).forGetter(Carte::emessa), Codec.LONG.optionalFieldOf("fino", -1L).forGetter(Carte::fino),
			Codec.INT.optionalFieldOf("pin", 0).forGetter(Carte::pin), Codec.BOOL.optionalFieldOf("attiva", false).forGetter(Carte::attiva), Codec.INT.optionalFieldOf("sbagli", 0).forGetter(Carte::sbagli),
			Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("certificati", Map.of()).forGetter(Carte::certificati)).apply(i, Carte::new));
	public static final Carte NIENTE = new Carte(-1, -1, -1, -1, -1, 0, false, 0, Map.of());
	/** How many times one may get the number wrong before one has to go back to the window. */
	static final int TENTATIVI = 3;
	/** How old a player is taken to be: grown up. */
	private static final int ETA = 30;
	/** What the registry writes: birth, home, family; what the post office or the bank writes: what one has. */
	static final String NASCITA = "nascita", RESIDENZA = "residenza", FAMIGLIA = "famiglia", GIACENZA = "giacenza", DENUNCIA = "denuncia";

	/** Whoever comes to town has a card of paper that is good for a while yet. */
	static Carte prima(long day, long seed) {
		double[] old = Dati.numeri("sportelli", "carta", "carta_vecchia");
		return new Carte(day + (long) old[0] + Math.floorMod(CityHash.mix(seed), (long) old[1]), -1, -1, -1, -1, 0, false, 0, Map.of());
	}

	/** The day after so many days of work. */
	static long lavorativo(long day, int days) {
		long at = day;
		for (int n = 0; n < days; ) {
			at++;
			n += CityCalendar.weekday(at) >= 5 || CityCalendar.holiday(at) ? 0 : 1;
		}
		return at;
	}

	boolean vista() {
		return vecchia >= 0;
	}

	/** Whether there is a card, or its receipt, that says who one is on a day. */
	public boolean valida(long day) {
		return !vista() || day <= vecchia || chiesta >= 0 || elettronica(day);
	}

	boolean elettronica(long day) {
		return emessa >= 0 && day <= fino;
	}

	/** Whether one may ask for a new one: when there is none, or in its last weeks. */
	boolean rinnovabile(long day) {
		return chiesta < 0 && (emessa < 0 || day > fino - 14);
	}

	Carte chiede(long day, long seed) {
		int number = 10_000_000 + (int) Math.floorMod(CityHash.mix(seed ^ day * 0x9E3779B97F4A7C15L), 89_999_999L);
		return new Carte(vecchia, day, lavorativo(day, Dati.intero("sportelli", "carta", "attesa")), emessa, fino, number, false, 0, certificati);
	}

	boolean pronta(long day) {
		return chiesta >= 0 && day >= pronta;
	}

	Carte ritira(long day) {
		long until = day + Math.round(Dati.fascia(ETA, "sportelli", "carta", "anni") * CityCalendar.CYCLE);
		return new Carte(Math.min(vecchia, day - 1), -1, -1, day, until, pin, false, 0, certificati);
	}

	/** The first half of the number, that is on the receipt; the second, that comes with the card. */
	String meta(boolean second) {
		String all = String.valueOf(pin);
		return second ? all.substring(4) : all.substring(0, 4);
	}

	/** Somebody types the number in. */
	Carte prova(String digits) {
		boolean right = String.valueOf(pin).equals(digits.replaceAll("\\D", ""));
		return new Carte(vecchia, chiesta, pronta, emessa, fino, pin, right || attiva, right ? 0 : sbagli + 1, certificati);
	}

	boolean bloccata() {
		return sbagli >= TENTATIVI;
	}

	/** At the window they give a new number. */
	Carte sblocca(long day, long seed) {
		int number = 10_000_000 + (int) Math.floorMod(CityHash.mix(seed * 31 ^ day * 7_919L), 89_999_999L);
		return new Carte(vecchia, chiesta, pronta, emessa, fino, number, false, 0, certificati);
	}

	Carte persa(long day) {
		return new Carte(Math.min(vecchia, day - 1), -1, -1, -1, -1, 0, false, 0, certificati).certificato(DENUNCIA, day);
	}

	Carte certificato(String kind, long day) {
		Map<String, Long> all = new HashMap<>(certificati);
		all.values().removeIf(until -> until < day);
		all.put(kind, day + Dati.intero("sportelli", "certificati", "dura"));
		return new Carte(vecchia, chiesta, pronta, emessa, fino, pin, attiva, sbagli, Map.copyOf(all));
	}

	/** Whether one has a certificate that is still good. */
	public boolean ha(String kind, long day) {
		return certificati.getOrDefault(kind, -1L) >= day;
	}

	Carte senza(String kind) {
		Map<String, Long> all = new HashMap<>(certificati);
		all.remove(kind);
		return new Carte(vecchia, chiesta, pronta, emessa, fino, pin, attiva, sbagli, Map.copyOf(all));
	}

	/** The number printed on the card: two letters, five figures, two letters, as on the real ones, and nobody's. */
	String serie(long seed) {
		long h = CityHash.mix(seed * 131 + emessa);
		String a = "ZXYWQKJ";
		return "" + a.charAt((int) Math.floorMod(h, 7L)) + a.charAt((int) Math.floorMod(h >>> 8, 7L)) + String.format("%05d", Math.floorMod(h >>> 16, 100_000L)) + a.charAt((int) Math.floorMod(h >>> 32, 7L)) + a.charAt((int) Math.floorMod(h >>> 40, 7L));
	}
}
