package it.trapanimafia.world;

import it.trapanimafia.world.city.CityData;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

/**
 * Something worked out from a dataset the first time it is asked for: the plan of the traffic lights, the beaches, the walls. It is kept in the dataset itself and goes
 * with it: the province is many of them, a square of eight kilometres each, that come and go while people travel ({@link CityRepository#at}).
 * <p>
 * Safe to ask from the threads that generate the chunks: one works it out, the others wait for it.
 */
public final class Derivato<T> {
	private static final AtomicInteger NEXT = new AtomicInteger();
	private static final Object NONE = new Object();

	private static final java.util.List<Derivato<?>> TUTTI = new java.util.concurrent.CopyOnWriteArrayList<>();

	private final int slot = NEXT.getAndIncrement();
	/** Whether somebody has asked for it since the game began: who gets to the next square will ask for it too; and whether it is so large, or so seldom needed, that one waits to be asked. */
	private volatile boolean chiesto;
	private boolean pigro;
	private final BiFunction<CityData, CityIndex, T> make;

	/** @param make how it is worked out; it may be null, and stays so */
	public Derivato(BiFunction<CityData, CityIndex, T> make) {
		this.make = make;
		TUTTI.add(this);
	}

	/** It is worked out only for who asks for it, never ahead. */
	public Derivato<T> pigro() {
		pigro = true;
		return this;
	}

	/** For a dataset that has just been read, aside: all that has been asked of the others, before somebody has to wait for it in the middle of the game (phase 33). */
	static void prepara(CityData data, CityIndex index) {
		for (Derivato<?> d : TUTTI) {
			if (d.chiesto && !d.pigro && data.kept().get(d.slot) == null) {
				try {
					d.work(data, index);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.error("Preparazione di un riquadro della mappa", e);
				}
			}
		}
	}

	/** For what does not need the index of the dataset. */
	public T of(CityData data) {
		return of(data, null);
	}

	/** What has been worked out already; null when nobody has asked for it yet, or when there is nothing. Never works it out: for who cannot wait. */
	@SuppressWarnings("unchecked")
	public T noto(CityData data) {
		Object v = data.kept().get(slot);
		return v == null || v == NONE ? null : (T) v;
	}

	/** The datasets it is being worked out for, aside. */
	private final java.util.Set<CityData> inCorso = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** The same for who is on the thread of the game and can do without for a moment: it is worked out aside, and until it is known the answer is {@code meanwhile}. */
	public T oppure(CityData data, CityIndex index, T meanwhile) {
		if (data.kept().get(slot) != null || !Preparativi.gioco()) {
			return of(data, index);
		}
		chiesto = true;
		if (inCorso.add(data)) {
			net.minecraft.util.Util.backgroundExecutor().execute(() -> {
				try {
					work(data, index);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.error("Preparazione di un riquadro della mappa", e);
				} finally {
					inCorso.remove(data);
				}
			});
		}
		return meanwhile;
	}

	@SuppressWarnings("unchecked")
	public T of(CityData data, CityIndex index) {
		Object v = data.kept().get(slot);
		if (v == null) {
			chiesto = true;
			long began = System.nanoTime();
			v = work(data, index);
			long ms = (System.nanoTime() - began) / 1_000_000;
			if (ms >= 25 && Preparativi.gioco()) { // everybody has waited for it: it wants to be prepared
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Il gioco ha aspettato {} ms: {}", ms, Preparativi.chi());
			}
		}
		return v == NONE ? null : (T) v;
	}

	private Object work(CityData data, CityIndex index) {
		synchronized (data.kept().lock(slot)) {
			Object v = data.kept().get(slot);
			if (v == null) {
				v = make.apply(data, index);
				v = v == null ? NONE : v;
				data.kept().set(slot, v);
			}
			return v;
		}
	}
}
