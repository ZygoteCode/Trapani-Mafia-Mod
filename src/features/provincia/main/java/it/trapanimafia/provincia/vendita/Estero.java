package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * The large order that comes once a year (phase 25 [IT-43]): somebody who was here on holiday has a shop far away, and has not forgotten the oil. A whole barrel, some tins, some jars: only what the farm can
 * make; each thing goes when it is ready, before the lorry leaves. Saved as its fields. Pure.
 */
public final class Estero {
	/** Where they come from: a town far away, and nothing else about them. */
	public static final List<String> CITTA = List.of("lubecca", "utrecht", "lione", "graz", "gent", "aarhus", "bergen", "basilea");

	public long anno = -1, dal = -1;
	public String citta = "";
	/** What is still to go: whether a barrel, how many tins, how many jars; how much has been paid so far, in cents. */
	public boolean botte;
	public int latte, vasi;
	public long pagato;
	public boolean finito;

	/** Whether an order comes on a day for a farm: with a cellar, with olives, with a kitchen where things go into jars. @return the order, or null */
	public static Estero arriva(String who, long day, boolean cellar, boolean olives, boolean jars, Estero last) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		int today = CityCalendar.cycleDay(day), first = Tabella.intero("azienda.estero_giorno");
		if (today < first || today > first + 3 || last != null && last.anno == year || !cellar && !olives) {
			return null;
		}
		Estero e = new Estero();
		e.anno = year;
		e.dal = day;
		e.citta = CITTA.get((int) Math.floorMod(CityHash.mix(who.hashCode() * 31L + year), (long) CITTA.size()));
		e.botte = cellar;
		e.latte = olives ? Tabella.intero("azienda.estero_olio") : 0;
		e.vasi = jars ? Tabella.intero("azienda.estero_vasi") : 0;
		return e;
	}

	public boolean aperto(long day) {
		return !finito && Math.floorDiv(day, (long) CityCalendar.CYCLE) == anno && CityCalendar.cycleDay(day) <= Tabella.intero("azienda.estero_entro");
	}

	/** How much more they pay than anybody here. */
	public static double paga() {
		return 1 + Tabella.numero("azienda.estero_piu") / 100;
	}

	/** Something has gone. @return whether that was the last thing */
	public boolean parte(String what, int n, long cents) {
		switch (what) {
			case "botte" -> botte = false;
			case "latte" -> latte = Math.max(0, latte - n);
			default -> vasi = Math.max(0, vasi - n);
		}
		pagato += cents;
		finito = !botte && latte == 0 && vasi == 0;
		return finito;
	}
}
