package it.trapanimafia.economy.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.city.CityEnums.PoiKind;

/**
 * What one has had written down at a shop (phase 22 [CO-46]): for who is known, up to so much, without interest, ever; one pays when one can, within two weeks. Who forgets is reminded, and gets no more
 * until they have paid; nobody threatens anybody. Pure.
 */
public record Conto(long ref, String bottega, long cents, long dal, boolean ricordato) {
	public static final Codec<Conto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("ref").forGetter(Conto::ref), Codec.STRING.fieldOf("bottega").forGetter(Conto::bottega), Codec.LONG.fieldOf("cents").forGetter(Conto::cents),
			Codec.LONG.fieldOf("dal").forGetter(Conto::dal), Codec.BOOL.optionalFieldOf("ricordato", false).forGetter(Conto::ricordato)).apply(i, Conto::new));

	/** From which confidence a shopkeeper takes out the exercise book; when one is reminded, when no more is written down. */
	public static final int FIDUCIA = 22, RICORDA = 7, BASTA = 14;

	/** The shops of every day, those where one goes without the wallet. */
	public static boolean segna(PoiKind kind) {
		return kind == PoiKind.BAKERY || kind == PoiKind.GREENGROCER || kind == PoiKind.BUTCHER || kind == PoiKind.CONVENIENCE || kind == PoiKind.DELI || kind == PoiKind.BAR || kind == PoiKind.FISHMONGER || kind == PoiKind.TOBACCO;
	}

	/** Up to how much, in cents: fifty euros, and a hundred and fifty for a friend of the house. */
	public static long limite(int affinity) {
		return affinity < FIDUCIA ? 0 : Math.min(15_000, 5_000 + (affinity - FIDUCIA) * 150L);
	}

	/** Whether something more can be written down on a day. */
	public static boolean puo(Conto now, long price, int affinity, long day) {
		return (now == null ? 0 : now.cents) + price <= limite(affinity) && (now == null || day - now.dal < BASTA);
	}

	public static Conto aggiunge(Conto now, long ref, String shop, long price, long day) {
		return now == null ? new Conto(ref, shop, price, day, false) : new Conto(ref, shop, now.cents + price, now.dal, now.ricordato);
	}

	public boolean daRicordare(long day) {
		return !ricordato && day - dal >= RICORDA;
	}

	public Conto ricorda() {
		return new Conto(ref, bottega, cents, dal, true);
	}
}
