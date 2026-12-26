package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Enti.Bando;
import it.trapanimafia.forze.Enti.Ente;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A player and the civil service (phase 28 [FA-27, FA-28, FA-29]): the call of the spring with its week more, one project and one only, the talk, the list, somebody who gives up and makes room, then nine or twelve months, which are
 * three or four weeks of the game: twenty-five hours in each, four lessons in the first, the allowance at the end of every one. Pure.
 *
 * @param ente      which of the eight ({@link Enti})
 * @param dal       from which day the present step counts: the application, the first day of service
 * @param punti     what the talk has given, from 0 to 10, and the place in the list; the day the list came out
 * @param turni     shifts done in all; the hours of this week, the last day of work and the shifts of it
 * @param moduli    which lessons have been passed, a bit each; the day of the last one
 * @param settimane how many weeks are over; how many in a row without an hour; the money kept back until the lessons are done, in cents
 */
public record Operatore(Passo passo, int ente, long dal, int punti, int posto, long lista, int turni, int ore, long oggi, int fatti, int moduli, long lezione, int settimane, int vuote, long fermo) {
	public enum Passo {
		FUORI, COLLOQUIO, LISTA, ATTESA, SERVIZIO, FINITO
	}

	static final int LEZIONI = 4;
	/** From how many hours a week the allowance is whole. */
	static final int INTERO = 20;

	public static final Operatore NIENTE = new Operatore(Passo.FUORI, 0, -1, 0, 0, -1, 0, 0, -1, 0, 0, -1, 0, 0, 0);
	public static final Codec<Operatore> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).fieldOf("passo").forGetter(Operatore::passo), Codec.INT.optionalFieldOf("ente", 0).forGetter(Operatore::ente),
			Codec.LONG.optionalFieldOf("dal", -1L).forGetter(Operatore::dal), Codec.INT.optionalFieldOf("punti", 0).forGetter(Operatore::punti), Codec.INT.optionalFieldOf("posto", 0).forGetter(Operatore::posto), Codec.LONG.optionalFieldOf("lista", -1L).forGetter(Operatore::lista),
			Codec.INT.optionalFieldOf("turni", 0).forGetter(Operatore::turni), Codec.INT.optionalFieldOf("ore", 0).forGetter(Operatore::ore), Codec.LONG.optionalFieldOf("oggi", -1L).forGetter(Operatore::oggi), Codec.INT.optionalFieldOf("fatti", 0).forGetter(Operatore::fatti),
			Codec.INT.optionalFieldOf("moduli", 0).forGetter(Operatore::moduli), Codec.LONG.optionalFieldOf("lezione", -1L).forGetter(Operatore::lezione), Codec.INT.optionalFieldOf("settimane", 0).forGetter(Operatore::settimane),
			Codec.INT.optionalFieldOf("vuote", 0).forGetter(Operatore::vuote), Codec.LONG.optionalFieldOf("fermo", 0L).forGetter(Operatore::fermo)).apply(i, Operatore::new));

	public Ente suo() {
		return Enti.di(ente);
	}

	private Operatore con(Passo step, long from) {
		return new Operatore(step, ente, from, punti, posto, lista, turni, ore, oggi, fatti, moduli, lezione, settimane, vuote, fermo);
	}

	// ------------------------------------------------------------------ the call

	static boolean aperto(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= Enti.bando().apre() && c <= Enti.bando().proroga();
	}

	/** Whether it should have been shut by now, and has been left open a while more, as happens every year. */
	static boolean prorogato(long day) {
		return aperto(day) && CityCalendar.cycleDay(day) > Enti.bando().chiude();
	}

	/** In how many days it opens; 0 while it is open. */
	static int prossimo(long day) {
		return aperto(day) ? 0 : Math.floorMod(Enti.bando().apre() - CityCalendar.cycleDay(day), CityCalendar.CYCLE);
	}

	public boolean puoFareDomanda(long day) {
		return (passo == Passo.FUORI || passo == Passo.FINITO) && aperto(day);
	}

	/** One application, to one project. */
	public Operatore domanda(int which, long day) {
		return !puoFareDomanda(day) ? this : new Operatore(Passo.COLLOQUIO, which, day, 0, 0, -1, 0, 0, -1, 0, 0, -1, 0, 0, 0);
	}

	/** A day of the year of the application, by its place in it. */
	private long del(int dayOfYear) {
		return Math.floorDiv(dal, (long) CityCalendar.CYCLE) * CityCalendar.CYCLE + dayOfYear;
	}

	public long primoColloquio() {
		return del(Enti.bando().colloquiDal());
	}

	public long ultimoColloquio() {
		return del(Enti.bando().colloquiAl());
	}

	public long giornoLista() {
		return del(Enti.bando().lista());
	}

	public boolean colloquiabile(long day, double hour) {
		return passo == Passo.COLLOQUIO && day >= primoColloquio() && day <= ultimoColloquio() && aperta(day, hour);
	}

	/** The desks: every day but Sundays and holidays. */
	static boolean aperta(long day, double hour) {
		return CityCalendar.weekday(day) < 6 && !CityCalendar.holiday(day) && hour >= Enti.bando().dalle() && hour < Enti.bando().alle();
	}

	/** From three answers worth two at the most each. */
	static int puntiColloquio(int worth) {
		return Math.clamp(4 + worth, 0, 10);
	}

	public Operatore presentato(int points) {
		return passo != Passo.COLLOQUIO ? this : new Operatore(Passo.LISTA, ente, dal, Math.clamp(points, 0, 10), 0, -1, 0, 0, -1, 0, 0, -1, 0, 0, 0);
	}

	/** Who has not come to the talk is out. */
	public boolean mancato(long day) {
		return passo == Passo.COLLOQUIO && day > ultimoColloquio();
	}

	// ------------------------------------------------------------------ the list

	/** The others who have asked for the same project: more than there are places, but not many. */
	static List<Ferma.Candidato> altri(int which, long list) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(list * 0x9E3779B97F4A7C15L + which * 7919L + 0x5C));
		int many = Enti.di(which).posti() + 3 + rng.nextInt(5);
		List<Ferma.Candidato> out = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			out.add(new Ferma.Candidato(NameBank.surname(rng) + " " + "ABCDEFGILMNPRSV".charAt(rng.nextInt(15)) + ".", 4 + rng.nextInt(4) + rng.nextInt(3)));
		}
		out.sort(Comparator.comparingInt(c -> -c.punti()));
		return out;
	}

	/** How many of those taken think better of it in the first days: a job in the north, a course. */
	static int rinunce(int which, long list) {
		return (int) Math.floorMod(CityHash.mix(list * 31L + which * 977L + 5), 3L);
	}

	/** The list is out: in from the first day, in for who gives up a week later, or not. */
	public Operatore graduatoria() {
		if (passo != Passo.LISTA) {
			return this;
		}
		long day = giornoLista();
		int place = 1 + (int) altri(ente, day).stream().filter(c -> c.punti() > punti).count(), room = suo().posti();
		Bando b = Enti.bando();
		boolean in = place <= room, later = !in && place <= room + rinunce(ente, day);
		return new Operatore(in || later ? Passo.ATTESA : Passo.FUORI, ente, in ? del(b.inizio()) : later ? del(b.subentro()) : dal, punti, place, day, 0, 0, -1, 0, 0, -1, 0, 0, 0);
	}

	/** Whether one is in only because somebody else has given up. */
	public boolean subentra() {
		return posto > suo().posti();
	}

	public Operatore inizia(long day) {
		return passo != Passo.ATTESA || day < dal ? this : con(Passo.SERVIZIO, dal);
	}

	// ------------------------------------------------------------------ the service

	public boolean inServizio() {
		return passo == Passo.SERVIZIO;
	}

	/** How many shifts are still to be had on a day: two at the most, and no more than the hours of the week. */
	public int restano(long day) {
		Bando b = Enti.bando();
		return !inServizio() || day < dal ? 0 : Math.max(0, Math.min(b.alGiorno() - (oggi == day ? fatti : 0), (b.ore() - ore) / b.turno()));
	}

	/** Five hours done. */
	public Operatore lavora(long day) {
		return restano(day) <= 0 ? this : new Operatore(passo, ente, dal, punti, posto, lista, turni + 1, ore + Enti.bando().turno(), day, (oggi == day ? fatti : 0) + 1, moduli, lezione, settimane, vuote, fermo);
	}

	/** The next lesson, from 0, or -1 when they are all done. */
	public int prossimaLezione() {
		for (int k = 0; k < LEZIONI; k++) {
			if ((moduli >> k & 1) == 0) {
				return k;
			}
		}
		return -1;
	}

	public int lezioni() {
		return Integer.bitCount(moduli);
	}

	/** One lesson a day, and it counts as a shift. */
	public boolean puoStudiare(long day) {
		return restano(day) > 0 && prossimaLezione() >= 0 && lezione != day;
	}

	/** The lesson has been heard; it is passed with three answers in four. */
	public Operatore studia(long day, int right) {
		int k = prossimaLezione();
		if (!puoStudiare(day)) {
			return this;
		}
		Operatore o = lavora(day);
		return new Operatore(o.passo, ente, dal, punti, posto, lista, o.turni, o.ore, o.oggi, o.fatti, right >= Enti.bando().giuste() ? moduli | 1 << k : moduli, day, settimane, vuote, fermo);
	}

	/** Whether the first days are over and there are lessons left: the allowance waits. */
	public boolean sospeso(long day) {
		return inServizio() && prossimaLezione() >= 0 && day - dal > Enti.bando().formazione();
	}

	/** What a week that is over has brought: how one is then, what is paid now, whether one has been away for too long. */
	public record Settimana(Operatore poi, long paga, boolean fuori) {
	}

	/** The weeks that are over and have not been counted: one at a time; null when there is none. */
	public Settimana settimana(long day) {
		if (!inServizio() || Math.floorDiv(day - dal, 7L) <= settimane) {
			return null;
		}
		Bando b = Enti.bando();
		long due = ore >= INTERO ? b.assegno() : b.assegno() * ore / b.ore();
		int empty = ore == 0 ? vuote + 1 : 0;
		boolean out = empty >= 2, over = settimane + 1 >= suo().settimane(), wait = prossimaLezione() >= 0 && !over && 7 * (settimane + 1) > b.formazione();
		long pay = wait ? 0 : due + fermo;
		return new Settimana(new Operatore(out ? Passo.FUORI : over ? Passo.FINITO : passo, ente, out || over ? day : dal, punti, posto, lista, turni, 0, oggi, fatti, moduli, lezione, settimane + 1, empty, wait ? fermo + due : 0), pay, out);
	}

	/** One gives up. */
	public Operatore lascia(long day) {
		return con(Passo.FUORI, day);
	}
}
