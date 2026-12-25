package it.trapanimafia.provincia.attrezzi;

import it.trapanimafia.provincia.Tabella;

import java.util.Locale;

/**
 * What one works the land with (phase 25 [IT-5]): each lasts so many strokes, then its handle goes and it has to be mended; it is never lost. The good ones last twice as long and one stroke in six is
 * worth two. Prices and strokes are in {@code terra/regole.json}. Pure.
 */
public enum Attrezzo {
	ZAPPA("zappa_orto", false), VANGA("vanga", false), RASTRELLO("rastrello", false), FORBICI("forbici_pota", false),
	ZAPPA_BUONA("zappa_buona", true), VANGA_BUONA("vanga_buona", true), RASTRELLO_BUONO("rastrello_buono", true), FORBICI_BUONE("forbici_buone", true),
	CESTO("cesto_raccolta", false), CARRIOLA("carriola_orto", false), GUANTI("guanti_spine", false);

	/** The item. */
	public final String id;
	public final boolean buono;

	Attrezzo(String id, boolean good) {
		this.id = id;
		this.buono = good;
	}

	/** The plain one that does the same work. */
	public Attrezzo tipo() {
		return switch (this) {
			case ZAPPA_BUONA -> ZAPPA;
			case VANGA_BUONA -> VANGA;
			case RASTRELLO_BUONO -> RASTRELLO;
			case FORBICI_BUONE -> FORBICI;
			default -> this;
		};
	}

	public static Attrezzo di(String id) {
		for (Attrezzo a : values()) {
			if (a.id.equals(id)) {
				return a;
			}
		}
		return null;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public long prezzo() {
		return Tabella.cents("attrezzi." + id + ".prezzo");
	}

	/** How many strokes it lasts. */
	public int usi() {
		return Tabella.intero("attrezzi." + id + ".usi");
	}

	/** What it costs to have it mended, by how worn it is: from two euros to eight. */
	public long riparazione(int worn) {
		if (worn <= 0) {
			return 0;
		}
		long least = Tabella.cents("attrezzi.ripara_da"), most = Tabella.cents("attrezzi.ripara_a");
		return Math.round((least + (most - least) * Math.min(1.0, worn / (double) usi())) / 10.0) * 10;
	}

	/** What a stroke is worth after so many: with a good tool every sixth is worth two. */
	public int vale(int worn) {
		return buono && worn % 6 == 5 ? 2 : 1;
	}

	/** Whether it cannot work any more until it is mended. */
	public boolean rotto(int worn) {
		return worn >= usi();
	}
}
