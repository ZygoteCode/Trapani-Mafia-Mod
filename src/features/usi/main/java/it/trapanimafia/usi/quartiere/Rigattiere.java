package it.trapanimafia.usi.quartiere;

import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.ArrayList;
import java.util.List;

/** What the second-hand dealer has (phase 22 [CO-39]): five things a week, each with where it comes from written on it, nothing that was ever dug up or carried off; and what one's own things are worth to them. Pure. */
public final class Rigattiere {
	/** The pieces that may turn up, with what they cost at the most, in cents. */
	static final List<String> ROBA = List.of("orologio_parete:3000", "tv_tubo:4500", "damigiana:2600", "bilancia_bottega:7200", "valigia_rosso:1900", "valigia_azzurro:1900", "bicicletta:9500", "specchio_parete:3800", "cassa_legno:1200",
			"macinadosatore:6800", "quadro_egadi:2900", "quadro_barca:2700", "sedia_bistrot:1700", "cesta_pane:900", "ventilatore_piantana:2400", "poltrona_verde:8200", "como_noce:9900", "lampadario:5200", "trecce_aglio:700", "bancarella_souvenir:4100");
	/** How many texts there are of where a thing comes from. */
	public static final int ORIGINI = 10;
	/** What one gets for one's own things, in hundredths of what they cost new. */
	public static final int PAGA = 40;

	public record Pezzo(String cosa, long cent, int origine) {
	}

	private Rigattiere() {
	}

	/** What is on the pavement in a week: never the same thing twice, a price that goes from two thirds to the whole. */
	public static List<Pezzo> settimana(long week) {
		List<Pezzo> out = new ArrayList<>();
		for (int k = 0; out.size() < 5; k++) {
			String[] w = ROBA.get((int) Math.floorMod(CityHash.mix(week * 7_907L + k * 104_729L), (long) ROBA.size())).split(":");
			if (out.stream().noneMatch(p -> p.cosa.endsWith(w[0]))) {
				long price = Long.parseLong(w[1]) * (66 + Math.floorMod(CityHash.mix(week * 31 + k * 7), 35L)) / 1_000 * 10;
				out.add(new Pezzo("trapani_mafia:" + w[0], price, (int) Math.floorMod(CityHash.mix(week * 61 + k * 13), (long) ORIGINI)));
			}
		}
		return List.copyOf(out);
	}

	/** What something is worth to them, in cents: two fifths of the lowest price it has in a shop; nothing for what no shop sells, or for food. */
	public static long vale(String item) {
		long best = 0;
		for (PoiKind k : List.of(PoiKind.CLOTHES, PoiKind.SHOES, PoiKind.HARDWARE, PoiKind.GIFT, PoiKind.ELECTRONICS, PoiKind.BOOKS)) {
			for (ShopCatalog.Offer o : ShopCatalog.offers(k)) {
				if (o.itemId().equals(item)) {
					best = best == 0 ? o.priceCents() : Math.min(best, o.priceCents());
				}
			}
		}
		for (Negozio n : Negozio.tutti()) {
			for (Negozio.Merce m : n.vende()) {
				if (m.cosa().equals(item)) {
					best = best == 0 ? m.cent() : Math.min(best, m.cent());
				}
			}
		}
		return best * PAGA / 100;
	}
}
