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

	private final int slot = NEXT.getAndIncrement();
	private final BiFunction<CityData, CityIndex, T> make;

	/** @param make how it is worked out; it may be null, and stays so */
	public Derivato(BiFunction<CityData, CityIndex, T> make) {
		this.make = make;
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

	@SuppressWarnings("unchecked")
	public T of(CityData data, CityIndex index) {
		Object v = data.kept().get(slot);
		if (v == null) {
			v = work(data, index);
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
