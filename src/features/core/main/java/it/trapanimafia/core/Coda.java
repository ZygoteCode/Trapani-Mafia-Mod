package it.trapanimafia.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Who has called and waits for a vehicle to be free [NC2-20]: the same queue for the taxi, the tow truck and the fire brigade. The grave ones go first, then the nearest; but whoever has waited for half a minute more than the others comes
 * before all of the same gravity, and after two minutes before everybody: nobody is left behind for ever. A vehicle that has set off is never taken away. Pure.
 *
 * @param <K> who calls: a player, a call
 */
public final class Coda<K> {
	/** Somebody who waits: how grave it is, how far, since when, in ticks. */
	private record Attesa(int gravita, double lontano, long da) {
	}

	/** After how many ticks the time counts more than the distance; after how many it counts more than anything. */
	public static final int EQUA = 30 * 20, MAI_OLTRE = 120 * 20;

	private final int mezzi;
	private final Map<K, Attesa> attese = new LinkedHashMap<>();
	private final Map<K, Long> fuori = new LinkedHashMap<>();

	/** @param mezzi how many vehicles can be out at once */
	public Coda(int mezzi) {
		this.mezzi = mezzi;
	}

	/** Somebody calls. @return whether a vehicle sets off at once */
	public boolean chiama(K who, int gravita, double lontano, long now) {
		if (fuori.containsKey(who)) {
			return true;
		}
		attese.putIfAbsent(who, new Attesa(gravita, lontano, now));
		avanza(now);
		return fuori.containsKey(who);
	}

	/** Those who wait, the next one first. */
	public List<K> fila(long now) {
		List<K> out = new ArrayList<>(attese.keySet());
		out.sort((a, b) -> prima(attese.get(a), attese.get(b), now));
		return out;
	}

	/** Negative when the first of two goes before the second. */
	private static int prima(Attesa a, Attesa b, long now) {
		boolean old = now - a.da >= MAI_OLTRE, older = now - b.da >= MAI_OLTRE;
		if (old || older) {
			return old && older ? Long.compare(a.da, b.da) : old ? -1 : 1;
		}
		if (a.gravita != b.gravita) {
			return Integer.compare(b.gravita, a.gravita);
		}
		boolean fair = now - a.da >= EQUA, fairer = now - b.da >= EQUA;
		if (fair || fairer) {
			return fair && fairer ? Long.compare(a.da, b.da) : fair ? -1 : 1;
		}
		return a.lontano != b.lontano ? Double.compare(a.lontano, b.lontano) : Long.compare(a.da, b.da);
	}

	/** The free vehicles set off. @return who has one now, that had none before */
	public List<K> avanza(long now) {
		List<K> out = new ArrayList<>();
		for (K who : fila(now)) {
			if (fuori.size() >= mezzi) {
				break;
			}
			attese.remove(who);
			fuori.put(who, now);
			out.add(who);
		}
		return out;
	}

	/** How many go before somebody: 0 for who is the next one, -1 for who does not wait. */
	public int davanti(K who, long now) {
		return attese.containsKey(who) ? fila(now).indexOf(who) : -1;
	}

	public boolean servito(K who) {
		return fuori.containsKey(who);
	}

	/** How many wait. */
	public int quanti() {
		return attese.size();
	}

	/** The vehicle is back, or who had called has hung up. */
	public void libera(K who) {
		attese.remove(who);
		fuori.remove(who);
	}

	/** Those that have been out since long ago, for who counts the vehicles that belong to nobody. */
	public List<K> fuoriDa(long ticks, long now) {
		return fuori.entrySet().stream().filter(e -> now - e.getValue() >= ticks).map(Map.Entry::getKey).toList();
	}

	public void svuota() {
		attese.clear();
		fuori.clear();
	}
}
