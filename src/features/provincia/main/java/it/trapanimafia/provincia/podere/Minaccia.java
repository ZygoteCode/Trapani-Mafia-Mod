package it.trapanimafia.provincia.podere;

import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

/**
 * Somebody asks for money of who has a farm that does well (phase 25 [IT-48]). Nobody says who: only that one does not pay. One reports it with the association, and then the neighbours keep watch in turns
 * and the Fund gives back what was lost; who waits finds a tool less in the shed, or the prunings burnt. Things break, nobody is hurt. Saved as its fields; money in cents. Pure.
 */
public final class Minaccia {
	public static final String ATTREZZO = "attrezzo", FUOCO = "fuoco";

	/** Since when somebody has asked, or -1; until when the neighbours keep watch; what has happened, and when; what it has cost. */
	public long richiesta = -1, protetta = -1, quando = -1, danno;
	public String che = "";

	/**
	 * A day goes by.
	 *
	 * @param thrives whether the farm does well enough for somebody to notice; {@code listed} whether who has it is in the white list: nobody tries there
	 * @return "richiesta", "attrezzo", "fuoco", or null
	 */
	public String giorno(String farm, long day, boolean thrives, boolean listed) {
		long h = Math.floorMod(CityHash.mix(farm.hashCode() * 31L ^ day * 0x9E3779B97F4A7C15L), 10_000L);
		if (richiesta < 0) {
			if (thrives && !listed && day >= protetta && h < Tabella.numero("minaccia.percento") * 100) {
				richiesta = day;
				return "richiesta";
			}
			return null;
		}
		if (danno == 0 && day - richiesta >= Tabella.intero("minaccia.aspettano")) {
			che = h % 2 == 0 ? ATTREZZO : FUOCO;
			danno = Tabella.cents("minaccia.danno_" + che);
			quando = day;
			return che;
		}
		return null;
	}

	/** Whether the burnt prunings still lie there. */
	public boolean cenere(long day) {
		return che.equals(FUOCO) && quando >= 0 && day - quando < 5;
	}

	/** One reports it. @return what the Fund gives back, in cents; -1 when there is nothing to report */
	public long denuncia(long day) {
		if (richiesta < 0) {
			return -1;
		}
		long back = danno;
		danno = 0;
		richiesta = -1;
		protetta = day + Tabella.intero("minaccia.protezione");
		return back;
	}
}
