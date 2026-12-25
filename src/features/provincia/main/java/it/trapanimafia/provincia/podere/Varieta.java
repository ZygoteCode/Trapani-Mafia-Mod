package it.trapanimafia.provincia.podere;

import com.google.gson.JsonObject;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;
import java.util.Locale;

/**
 * What vines, what olives grow on a farm (phase 25 [IT-17, IT-19]): each gives more or less, is worth more or less, and gets sweeter by itself as the season goes on. The black grapes are where the map
 * has them; the zibibbo is of Pantelleria. The numbers are in {@code terra/regole.json}. Pure.
 */
public enum Varieta {
	GRILLO, CATARRATTO, INZOLIA, NERO_DAVOLA, ZIBIBBO, NOCELLARA, CERASUOLA, BIANCOLILLA, ARANCIO_BIONDO;

	public final Coltura coltura;
	/** How dear it is, how much it gives, how much sweeter it gets for each day of the season. */
	public final double prezzo, resa, dolce;
	public final boolean nera;

	Varieta() {
		JsonObject o = Tabella.ramo("varieta." + name().toLowerCase(Locale.ROOT));
		coltura = Coltura.di(o.getAsJsonObject("coltura").get("valore").getAsString());
		prezzo = o.getAsJsonObject("prezzo").get("valore").getAsDouble();
		resa = o.getAsJsonObject("resa").get("valore").getAsDouble();
		dolce = o.getAsJsonObject("dolce").get("valore").getAsDouble();
		nera = o.getAsJsonObject("nera").get("valore").getAsBoolean();
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Varieta di(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}

	/** What grows in a field of a town. @param black whether the grapes of the map are black there */
	static Varieta scelta(Coltura c, String town, boolean black, long seed) {
		long h = Math.floorMod(CityHash.mix(seed * 31 + 7), 100L);
		return switch (c) {
			case VITE -> town.equals("pantelleria") ? ZIBIBBO : black ? NERO_DAVOLA : h < 45 ? GRILLO : h < 75 ? CATARRATTO : INZOLIA;
			// the olives for the table are of the valley of the Belice
			case OLIVO -> List.of("castelvetrano", "campobello_di_mazara", "partanna", "santa_ninfa", "salaparuta", "poggioreale").contains(town) || h < 25 ? NOCELLARA : h < 65 ? CERASUOLA : BIANCOLILLA;
			case AGRUMI -> ARANCIO_BIONDO;
		};
	}
}
