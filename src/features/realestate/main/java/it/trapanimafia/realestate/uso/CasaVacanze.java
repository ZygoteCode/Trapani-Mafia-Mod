package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * A home let by the night to who comes to see the town (phase 21 [CI-33]): the national code shown outside, the detector and the extinguisher the law wants, the nights that sell in summer and stay
 * empty in winter, the tax of the town, what the guests write. Without the code one is found out sooner or later. Pure.
 */
public record CasaVacanze(long cinDal, boolean sicurezza, int prezzo, double voto, int recensioni, long ospitiFino, int ospiti, long ultimo) {
	static final Codec<CasaVacanze> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("cin_dal").forGetter(CasaVacanze::cinDal), Codec.BOOL.fieldOf("sicurezza").forGetter(CasaVacanze::sicurezza), Codec.INT.fieldOf("prezzo").forGetter(CasaVacanze::prezzo),
			Codec.DOUBLE.fieldOf("voto").forGetter(CasaVacanze::voto), Codec.INT.fieldOf("recensioni").forGetter(CasaVacanze::recensioni), Codec.LONG.fieldOf("ospiti_fino").forGetter(CasaVacanze::ospitiFino), Codec.INT.fieldOf("ospiti").forGetter(CasaVacanze::ospiti),
			Codec.LONG.fieldOf("ultimo").forGetter(CasaVacanze::ultimo)).apply(i, CasaVacanze::new));

	/** How long the code takes, what the things for safety cost, the fine (a tenth of the real most), the tax of the town for each guest and night, the flat tax. */
	public static final int GIORNI_CIN = 2, CEDOLARE = 21;
	public static final long COSTO_SICUREZZA = 12_000, MULTA = 80_000, SOGGIORNO = 150;
	/** The prices one may ask, in hundredths of what a night is worth there. */
	public static final int[] PREZZI = {80, 100, 130};
	private static final double[] MESE = {0, 0.14, 0.16, 0.26, 0.42, 0.5, 0.72, 0.93, 0.98, 0.74, 0.42, 0.18, 0.24};

	/** @param soldi what comes in, tax paid */
	public record Passo(CasaVacanze casa, List<Locazione.Fatto> fatti) {
	}

	public static CasaVacanze nuova(boolean code, long day) {
		return new CasaVacanze(code ? day + GIORNI_CIN : -1, code, 100, 4, 0, -1, 0, day);
	}

	public boolean cin(long day) {
		return cinDal >= 0 && day >= cinDal;
	}

	public boolean occupata(long day) {
		return day < ospitiFino;
	}

	public CasaVacanze costa(int pct) {
		return new CasaVacanze(cinDal, sicurezza, pct, voto, recensioni, ospitiFino, ospiti, ultimo);
	}

	public CasaVacanze inRegola(long day) {
		return new CasaVacanze(day + GIORNI_CIN, true, prezzo, voto, recensioni, ospitiFino, ospiti, ultimo);
	}

	/** What a night is worth, from the rent of a day in the area: three times and a half as much, in high season more. */
	public static long notte(long rent, long day) {
		return Math.round(rent * (2.4 + 1.8 * MESE[Tempo.mese(day)]) / 10) * 10;
	}

	private static long tiro(String key, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x1000193L ^ day * 7_907L ^ salt * 104_729L), of);
	}

	/** @param rent the rent of the area; {@code metres} of the home; {@code faults} what is broken in it now */
	public Passo fino(String key, long day, long rent, int metres, int faults) {
		CasaVacanze c = this;
		List<Locazione.Fatto> out = new ArrayList<>();
		long sum = 0, town = 0;
		int nights = 0;
		for (long d = Math.max(ultimo + 1, day - 56); d <= day; d++) {
			if (c.cinDal >= 0 && d < c.cinDal) {
				c = c.giorno(d);
				continue; // the code has not come yet
			}
			if (!c.cin(d) && tiro(key, d, 1, 100) < 7) {
				out.add(new Locazione.Fatto("multa_cin", List.of(), -MULTA));
				return new Passo(null, List.copyOf(out));
			}
			if (d == c.ospitiFino) { // they have gone: what they write
				int stars = Math.clamp(5 - faults * 2 - (c.prezzo > 100 ? 1 : 0) + (tiro(key, d, 2, 100) < 25 ? -1 : 0) + (tiro(key, d, 3, 100) < 20 ? 1 : 0), 1, 5);
				c = new CasaVacanze(c.cinDal, c.sicurezza, c.prezzo, (c.voto * Math.min(c.recensioni + 1, 12) + stars) / (Math.min(c.recensioni + 1, 12) + 1), c.recensioni + 1, -1, 0, d);
				out.add(new Locazione.Fatto("recensione." + stars, List.of(1 + tiro(key, d, 4, 3)), 0));
			}
			if (d >= c.ospitiFino) {
				double p = MESE[Tempo.mese(d)] * (c.prezzo == 80 ? 1.2 : c.prezzo == 100 ? 0.95 : 0.6) * (0.35 + 0.16 * (c.voto - 1));
				if (tiro(key, d, 5, 1000) < p * 720) {
					int stay = 2 + (int) tiro(key, d, 6, 4), people = 1 + (int) tiro(key, d, 7, Math.clamp(metres / 22, 1, 6));
					c = new CasaVacanze(c.cinDal, c.sicurezza, c.prezzo, c.voto, c.recensioni, d + stay, people, d);
					out.add(new Locazione.Fatto("arrivano", List.of(people, stay), 0));
				}
			}
			if (d < c.ospitiFino) {
				sum += notte(rent, d) * c.prezzo / 100;
				town += SOGGIORNO * c.ospiti;
				nights++;
			}
			c = c.giorno(d);
		}
		if (nights > 0) {
			out.addFirst(new Locazione.Fatto("notti", List.of(nights, town), sum - sum * CEDOLARE / 100));
		}
		return new Passo(c, List.copyOf(out));
	}

	private CasaVacanze giorno(long d) {
		return new CasaVacanze(cinDal, sicurezza, prezzo, voto, recensioni, ospitiFino, ospiti, d);
	}
}
