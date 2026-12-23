package it.trapanimafia.provincia.politica;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

/**
 * A hand at the count (phase 24 [PE-18, PE-19]): the ballots come out of the box one at a time, one says what each is, the president of the station says whether it is so. What counts is what the person
 * meant, when it is clear. Pure.
 *
 * @param numero how many have been read; {@code giuste} how many right at once
 */
public record Scrutinio(long seme, int numero, int giuste, String ultima) {
	public enum Esito {
		VALIDA, NULLA, BIANCA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What the ballots are: a cross on the mayor, on a list, on both, a name written well or badly, two mayors, a drawing, a signature, nothing. */
	private static final Esito[] SCHEDE = {Esito.VALIDA, Esito.VALIDA, Esito.VALIDA, Esito.VALIDA, Esito.NULLA, Esito.NULLA, Esito.NULLA, Esito.BIANCA, Esito.NULLA, Esito.VALIDA};
	public static final int QUANTE = 6;
	/** What a scrutineer is paid, in cents: the same for who is quick and for who is slow. */
	public static final long COMPENSO = 9_000;
	private static final String K = "trapani_mafia.scrutinio.";

	public static Scrutinio nuovo(long seed) {
		return new Scrutinio(seed, 0, 0, "");
	}

	int scheda() {
		return (int) Math.floorMod(CityHash.mix(seme) + numero * 3L, (long) SCHEDE.length); // 3 and 10: never the same twice
	}

	Esito esito() {
		return SCHEDE[scheda()];
	}

	public boolean finito() {
		return numero >= QUANTE;
	}

	public Scrutinio dice(String what) {
		return finito() ? this : new Scrutinio(seme, numero + 1, giuste + (esito().key().equals(what) ? 1 : 0), (esito().key().equals(what) ? "si." : "no.") + scheda());
	}

	public Pagina pagina() {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.translatable(K + "titolo"));
		if (!ultima.isEmpty()) {
			Component why = Component.translatable(K + "perche." + ultima.substring(3));
			if (ultima.startsWith("si")) {
				p.buono(why);
			} else {
				p.male(why);
			}
		}
		if (finito()) {
			p.testo(Component.translatable(K + "fine", giuste, QUANTE));
			p.tasto(Component.translatable(K + "firma"), "scrutinio:fine");
			return p.pagina("scrutinio");
		}
		p.piccolo(Component.translatable(K + "scheda", numero + 1, QUANTE));
		p.testo(Component.translatable(K + "vista." + scheda()));
		for (Esito e : Esito.values()) {
			p.tasto(Component.translatable(K + e.key()), "scrutinio:" + e.key());
		}
		return p.pagina("scrutinio");
	}
}
