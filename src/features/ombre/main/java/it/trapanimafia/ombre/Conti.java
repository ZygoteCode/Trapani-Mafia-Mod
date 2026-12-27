package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

/**
 * What evenings like that cost (phase 30 [DD-8]). Nobody asks for anything and nothing has a price, anywhere: in the morning some money is not there any more, and when there was none somebody one knows has paid the evening and wants it back.
 * There is no way of earning by it. Pure.
 *
 * @param domani the morning on which one finds out, {@code cents} how much; {@code chi} who is owed something, {@code debito} how much, {@code entro} by which day; {@code detto} how many times they have asked
 */
record Conti(long domani, long cents, String chi, long debito, long entro, int detto) {
	static final Conti NIENTE = new Conti(Long.MIN_VALUE / 2, 0, "", 0, 0, 0);
	static final Codec<Conti> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("domani", Long.MIN_VALUE / 2).forGetter(Conti::domani), Codec.LONG.optionalFieldOf("cents", 0L).forGetter(Conti::cents),
			Codec.STRING.optionalFieldOf("chi", "").forGetter(Conti::chi), Codec.LONG.optionalFieldOf("debito", 0L).forGetter(Conti::debito), Codec.LONG.optionalFieldOf("entro", 0L).forGetter(Conti::entro),
			Codec.INT.optionalFieldOf("detto", 0).forGetter(Conti::detto)).apply(i, Conti::new));
	/** How many days one has to give it back; how many more before they stop asking. */
	static final int GIORNI = 3, PAZIENZA = 3;

	/** What is missing after the n-th time: nothing after the first; then from twenty to ninety euros, a fifth more every three times. */
	static long manca(int times, long seed) {
		if (times <= 1) {
			return 0;
		}
		double base = 2_000 + Math.floorMod(CityHash.mix(seed), 2_600L);
		return Math.round(Math.min(9_000, base * Math.pow(1.2, (times - 1) / 3)) / 100) * 100;
	}

	Conti domani(long day, long more) {
		return more <= 0 ? this : new Conti(day, cents + more, chi, debito, entro, detto);
	}

	/** The morning has come: that money is gone, as far as there was any; the rest is owed to somebody. */
	Conti trovato(long had, String who, long day) {
		long owed = Math.max(0, cents - had);
		return new Conti(Long.MIN_VALUE / 2, 0, debito > 0 ? chi : owed > 0 ? who : "", debito + owed, debito > 0 ? entro : day + GIORNI, detto);
	}

	boolean mattina(long day) {
		return cents > 0 && day >= domani;
	}

	/** Whether they write today: when the days are over, and once more when their patience is. */
	int scrive(long day) {
		return debito <= 0 ? 0 : detto == 0 && day >= entro ? 1 : detto == 1 && day >= entro + PAZIENZA ? 2 : 0;
	}

	/** They have asked; the second time is the last: they would rather lose the money, and one loses them. */
	Conti chiesto() {
		return new Conti(domani, cents, chi, debito, entro, detto + 1);
	}

	Conti restituito() {
		return new Conti(domani, cents, "", 0, 0, 0);
	}
}
