package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Messe.Comunita;
import net.minecraft.network.chat.Component;

/**
 * The evening school of Italian in some parishes (phase 23 [CC-39]), for adults: who has come from far away, who left school as a child. The player sits next to somebody and helps with three sentences of
 * every day: the post office, the doctor, a contract. The answers stay in Italian in every language of the game: that is the lesson. Pure.
 *
 * @param numero how many have been done; {@code giuste} how many at the first try; {@code seme} which sentences
 */
public record ScuolaItaliano(int numero, int giuste, long seme, boolean sbagliata) {
	public static final int FRASI = 9, QUANTE = 3;
	static final double DALLE = 18.5, ALLE = 20.4;
	private static final String K = "trapani_mafia.scuola_italiano.";

	public static ScuolaItaliano nuova(long seed) {
		return new ScuolaItaliano(0, 0, seed, false);
	}

	public static boolean ha(Chiesa c) {
		return c.comunita() == Comunita.PARROCCHIA && Math.floorMod(CityHash.mix(c.ref() * 41), 3L) == 0;
	}

	/** On Mondays and Thursdays, when the schools are open. */
	public static boolean ora(long day, double hour) {
		int wd = CityCalendar.weekday(day);
		return (wd == 0 || wd == 3) && it.trapanimafia.core.DailyEvents.school(day) && hour >= DALLE && hour < ALLE;
	}

	int frase() {
		return (int) Math.floorMod(seme + numero * 4L, (long) FRASI); // 4 and 9 have nothing in common: never the same twice
	}

	/** In which place, from 0 to 2, the right answer is written: "a" in the texts is always the right one. */
	int giusta() {
		return (int) Math.floorMod(CityHash.mix(seme + numero * 97L), 3L);
	}

	public boolean finita() {
		return numero >= QUANTE;
	}

	/** One answers: the right one goes on, the wrong one is laughed over together and tried again. */
	public ScuolaItaliano risponde(int place) {
		return finita() ? this : place == giusta() ? new ScuolaItaliano(numero + 1, giuste + (sbagliata ? 0 : 1), seme, false) : new ScuolaItaliano(numero, giuste, seme, true);
	}

	public Pagina pagina() {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.translatable(K + "titolo"));
		if (finita()) {
			p.buono(Component.translatable(K + (giuste == QUANTE ? "fine.tutte" : "fine")));
			p.tasto(Component.translatable(K + "esci"), "rete:indietro");
			return p.pagina("scuola");
		}
		p.piccolo(Component.translatable(K + "numero", numero + 1, QUANTE));
		p.testo(Component.translatable(K + "frase." + frase()));
		if (sbagliata) {
			p.avviso(Component.translatable(K + "riprova"));
		}
		String[] names = {"b", "c"};
		int other = 0;
		for (int k = 0; k < 3; k++) {
			String which = k == giusta() ? "a" : names[other++];
			p.tasto(Component.translatable(K + "frase." + frase() + "." + which), "rete:risposta:" + k);
		}
		return p.pagina("scuola");
	}
}
