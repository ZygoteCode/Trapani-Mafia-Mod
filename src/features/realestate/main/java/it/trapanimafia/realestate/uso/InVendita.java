package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/** One's own home for sale (phase 21 [CI-47]): with an agency or alone, for how much of what it is worth; somebody makes an offer sooner or later, and waits three days for the answer. Pure. */
public record InVendita(boolean agenzia, int prezzo, long dal, long offerta, long scade, int offerte, long ultimo) {
	static final Codec<InVendita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.fieldOf("agenzia").forGetter(InVendita::agenzia), Codec.INT.fieldOf("prezzo").forGetter(InVendita::prezzo), Codec.LONG.fieldOf("dal").forGetter(InVendita::dal),
			Codec.LONG.optionalFieldOf("offerta", 0L).forGetter(InVendita::offerta), Codec.LONG.optionalFieldOf("scade", 0L).forGetter(InVendita::scade), Codec.INT.optionalFieldOf("offerte", 0).forGetter(InVendita::offerte),
			Codec.LONG.fieldOf("ultimo").forGetter(InVendita::ultimo)).apply(i, InVendita::new));

	/** The prices, in hundredths of the worth; the fee of the agency, in hundredths of the sale; how long an offer stands. */
	public static final int[] PREZZI = {90, 100, 112};
	public static final int PROVVIGIONE = 3, VALE = 3;

	public record Passo(InVendita vendita, List<Locazione.Fatto> fatti) {
	}

	public static InVendita nuova(boolean agency, int pct, long day) {
		return new InVendita(agency, pct, day, 0, 0, 0, day);
	}

	public long chiede(long worth) {
		return Math.round(worth * prezzo / 100.0 / 1_000) * 1_000;
	}

	/** What is left of an offer after the agency. */
	public long netto(long offer) {
		return agenzia ? offer - offer * PROVVIGIONE / 100 : offer;
	}

	public InVendita rifiuta() {
		return new InVendita(agenzia, prezzo, dal, 0, 0, offerte, ultimo);
	}

	private static long tiro(String key, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x2545F491L ^ day * 6_367L ^ salt * 104_729L), of);
	}

	public Passo fino(String key, long day, long worth) {
		InVendita v = this;
		List<Locazione.Fatto> out = new java.util.ArrayList<>();
		for (long d = Math.max(ultimo + 1, day - 28); d <= day; d++) {
			if (v.offerta > 0 && d >= v.scade) {
				v = v.rifiuta();
			}
			int chance = (v.prezzo <= 90 ? 300 : v.prezzo <= 100 ? 170 : 70) * (v.agenzia ? 16 : 10) / 10;
			if (v.offerta == 0 && d > v.dal + 1 && tiro(key, d, 1, 1000) < chance) {
				long offer = Math.round(v.chiede(worth) * (90 + tiro(key, d, 2, 11)) / 100.0 / 1_000) * 1_000;
				v = new InVendita(v.agenzia, v.prezzo, v.dal, offer, d + VALE, v.offerte + 1, d);
				if (d + VALE > day) {
					out.add(new Locazione.Fatto("offerta", List.of(offer), 0));
				}
			}
			v = new InVendita(v.agenzia, v.prezzo, v.dal, v.offerta, v.scade, v.offerte, d);
		}
		return new Passo(v, List.copyOf(out));
	}
}
