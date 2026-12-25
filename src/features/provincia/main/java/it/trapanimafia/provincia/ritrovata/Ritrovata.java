package it.trapanimafia.provincia.ritrovata;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The public books of «Terra Ritrovata» (phase 25 [IT-51]): how much land, how many shifts, what it has brought and where it has gone. The wage is the same for everybody and nobody grows rich; what is left
 * goes back into the land. When enough hands have worked in a year the cooperative wins another piece. Now and then somebody burns what others have planted, and the next morning there are more people than
 * before. Saved as its fields; money in cents. Pure.
 */
public final class Ritrovata {
	/** What happened in a year, for whoever wants to read it. */
	public static final class Anno {
		public long anno;
		public int ettari, turni;
		public long entrate, paghe, terra;
		public boolean bando, fuoco, ripiantato;
	}

	/** How long there is to plant again after a fire. */
	static final int GIORNI = 5;

	public int ettari = Tabella.intero("ritrovata.ettari");
	/** The shifts of the players this year; since when some of it is burnt, or -1; whether it was planted again. */
	public int turni;
	public long giorno = -1, fuoco = -1;
	public boolean ripiantato;
	public List<Anno> anni = new ArrayList<>();

	/** The day of a year in which somebody sets fire to it; most years nobody does. */
	static long giornoDelFuoco(long year) {
		long h = CityHash.mix(year * 0x7E44E5L + 17);
		return Math.floorMod(h, 3L) == 0 ? year * CityCalendar.CYCLE + 13 + Math.floorMod(h >>> 8, 7L) : -1;
	}

	/** A shift has been worked. @return whether it was the one that planted again what had burnt */
	public boolean turno(long day) {
		turni++;
		if (fuoco >= 0 && day - fuoco <= GIORNI && !ripiantato) {
			ripiantato = true;
			return true;
		}
		return false;
	}

	public boolean daRipiantare(long day) {
		return fuoco >= 0 && day - fuoco <= GIORNI && !ripiantato;
	}

	/** The days go by. @return "fuoco" when it has burnt in the night, "bando" or "anno" when a year has been closed */
	public List<String> fino(long day) {
		List<String> out = new ArrayList<>();
		if (giorno < 0) {
			giorno = day;
			return out;
		}
		for (long d = Math.max(giorno + 1, day - 3L * CityCalendar.CYCLE); d <= day; d++) {
			long year = Math.floorDiv(d, (long) CityCalendar.CYCLE);
			if (giornoDelFuoco(year) == d) {
				fuoco = d;
				ripiantato = false;
				out.add("fuoco");
			}
			if (CityCalendar.cycleDay(d) == 0) {
				out.add(chiude(year - 1) ? "bando" : "anno");
			}
		}
		giorno = day;
		return out;
	}

	/** The year is closed, and written down for everybody. */
	private boolean chiude(long year) {
		Anno a = new Anno();
		a.anno = year;
		a.ettari = ettari;
		a.turni = turni;
		a.fuoco = giornoDelFuoco(year) >= 0;
		a.ripiantato = a.fuoco && ripiantato;
		a.entrate = Math.round(ettari * Tabella.cents("ritrovata.resa_euro") * (0.92 + Math.floorMod(CityHash.mix(year * 31), 17L) / 100.0) * (a.fuoco ? ripiantato ? 0.95 : 0.85 : 1));
		a.paghe = (long) (Tabella.intero("ritrovata.soci") * Tabella.intero("ritrovata.turni_socio") + turni) * Tabella.cents("ritrovata.paga");
		a.paghe = Math.min(a.paghe, a.entrate); // nobody is paid with money there is not
		a.terra = a.entrate - a.paghe;
		a.bando = turni >= Tabella.intero("ritrovata.bando") && ettari < Tabella.intero("ritrovata.massimo");
		if (a.bando) {
			ettari = Math.min(Tabella.intero("ritrovata.massimo"), ettari + Tabella.intero("ritrovata.bando_ettari"));
		}
		anni.addFirst(a);
		while (anni.size() > 6) {
			anni.removeLast();
		}
		turni = 0;
		return a.bando;
	}
}
