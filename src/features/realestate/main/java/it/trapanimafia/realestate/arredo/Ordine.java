package it.trapanimafia.realestate.arredo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * Furniture that has been paid for and is on its way (phase 21 [CI-12]): it comes after two to four working days, in the morning, with who puts it together; if nobody is at home it comes back the
 * next day. Pure.
 *
 * @param giorno the day it comes; {@code giri} how many times nobody was there; {@code occupa} what is in the home already, in hundredths of a square metre
 */
public record Ordine(List<String> pezzi, long giorno, int giri, int occupa) {
	static final Codec<Ordine> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.listOf().optionalFieldOf("pezzi", List.of()).forGetter(Ordine::pezzi), Codec.LONG.optionalFieldOf("giorno", 0L).forGetter(Ordine::giorno),
			Codec.INT.optionalFieldOf("giri", 0).forGetter(Ordine::giri), Codec.INT.optionalFieldOf("occupa", 0).forGetter(Ordine::occupa)).apply(i, Ordine::new));
	public static final Ordine NIENTE = new Ordine(List.of(), 0, 0, 0);
	public static final double DALLE = 9.5, ALLE = 12.5;
	/** The most one orders at a time. */
	public static final int MASSIMO = 24;

	static long lavorativo(long day) {
		long d = day;
		while (CityCalendar.weekday(d) == 6 || CityCalendar.holiday(d)) {
			d++;
		}
		return d;
	}

	/** The day it comes, for who orders on a day. */
	public static long arriva(String key, long day) {
		return lavorativo(day + 2 + Math.floorMod(CityHash.mix(key.hashCode() * 31L + day), 3L));
	}

	public boolean inViaggio() {
		return !pezzi.isEmpty();
	}

	public Ordine ordina(List<String> what, String key, long day) {
		return new Ordine(List.copyOf(what), arriva(key, day), 0, occupa);
	}

	/** Nobody was there. */
	public Ordine ripassa() {
		return new Ordine(pezzi, lavorativo(giorno + 1), giri + 1, occupa);
	}

	public Ordine consegnato() {
		return new Ordine(List.of(), 0, 0, occupa + Catalogo.posto(pezzi));
	}
}
