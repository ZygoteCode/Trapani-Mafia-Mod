package it.trapanimafia.silvestro;

import com.google.gson.JsonObject;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What a town spends on the last evening of the year, at table and on what sparkles (phase 31 [CB-38]). Pure. */
record Consumi(int famiglie, long tavola, long botti) {
	private static final String T = "trapani_mafia.silvestro.conti.";

	/** Of so many people; less goes up in the air where the town has chosen a quiet night. */
	static Consumi di(int people, boolean quiet) {
		JsonObject o = Dati.leggi("consumi");
		int homes = (int) Math.round(people / o.get("persone_per_famiglia").getAsDouble());
		double part = quiet ? o.get("botti_se_tranquilla").getAsDouble() : 1;
		return new Consumi(homes / 100 * 100, tondo(homes * o.getAsJsonObject("tavola").get("centesimi").getAsLong()), tondo(Math.round(homes * part * o.getAsJsonObject("botti").get("centesimi").getAsLong())));
	}

	/** To a thousand euros: it is an estimate, and says so. */
	private static long tondo(long cents) {
		return Math.round(cents / 100_000.0) * 100_000;
	}

	/** How many times as much goes on the table. */
	long volte() {
		return Math.round(tavola / (double) Math.max(1, botti));
	}

	/** The two columns, the figures, and what one has spent oneself. Pure. */
	Pagina pagina(long mine) {
		int w = Disegno.LARGO, high = 48, low = (int) Math.max(2, Math.round(high * botti / (double) Math.max(1, tavola)));
		Disegno d = new Disegno(66).pieno(0, 0, w, 66, 0xF3ECDA).pieno(10, 58, w - 10, 59, 0x8A8272);
		d.pieno(34, 58 - high, 78, 58, 0xB5302A).pieno(102, 58 - low, 146, 58, 0xE0A92E);
		// a plate on the one, a sparkler on the other
		d.poligono(0xFBF8EE, 42, 24, 50, 18, 62, 18, 70, 24, 62, 30, 50, 30).pieno(48, 22, 64, 26, 0x6E4C2C);
		d.linea(0x8A8272, 118, 56 - low, 124, 30);
		for (int k = 0; k < 8; k++) {
			double a = k * Math.PI / 4;
			d.linea(0xE0A92E, (int) (124 + 3 * Math.cos(a)), (int) (28 + 3 * Math.sin(a)), (int) (124 + 9 * Math.cos(a)), (int) (28 + 9 * Math.sin(a)));
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(d).testo(Component.translatable(T + "testo", String.format(java.util.Locale.ITALY, "%,d", famiglie), volte()));
		p.dato(Component.translatable(T + "tavola"), Component.literal(Money.format(tavola)), 0xB5302A).dato(Component.translatable(T + "botti"), Component.literal(Money.format(botti)), 0xE0A92E);
		p.riga().dato(Component.translatable(T + "tu"), Component.literal(Money.format(mine)));
		return p.piccolo(Component.translatable(T + "nota")).pagina("botti/conti");
	}
}
