package it.trapanimafia.world;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.Riparo;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What takes long is worked out aside (phase 33): where the wardens stand, the ways of the processions, the widest square of a town. The first who asked for it kept the whole game waiting, in the
 * middle of a walk. What is known from the start is prepared as soon as the map has been read, one thing after the other; what belongs to a place, the first time somebody asks for it
 * ({@link #aparte}); the squares of the map, before one gets there ({@link CityRepository#intorno}). What is given here must be safe to work out on another thread.
 */
public final class Preparativi {
	private record Cosa(String nome, Consumer<CityRepository.Loaded> fa) {
	}

	private record Chiave(int tabella, Object di) {
	}

	private static final List<Cosa> COSE = new CopyOnWriteArrayList<>();
	private static final Set<Chiave> IN_CORSO = ConcurrentHashMap.newKeySet();
	/** The thread of the game, while a world is open. */
	private static volatile Thread gioco;

	private Preparativi() {
	}

	public static void aggiungi(String name, Consumer<CityRepository.Loaded> what) {
		COSE.add(new Cosa(name, what));
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> gioco = Thread.currentThread());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> gioco = null);
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 3) {
				for (ServerPlayer p : level.players()) {
					CityRepository.intorno(p.getBlockX(), p.getBlockZ());
				}
			}
		});
	}

	/** Whether this is the thread of the game, that must never wait. */
	public static boolean gioco() {
		return Thread.currentThread() == gioco;
	}

	/** Who has asked, beyond those that only know the ground: for the log. */
	static String chi() {
		return StackWalker.getInstance().walk(s -> s.map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber())
				.filter(f -> !f.matches("(Preparativi|CityRepository|CityTerrain|StreetLevels|OpenGround|Derivato|Livellamento)\\..*")).limit(3).collect(java.util.stream.Collectors.joining(" < ")));
	}

	/** Something slow about a place, kept once it is known. Where one can wait (the threads that make the world, the tests) it is worked out at once; on the thread of the game it is null until
	 * it has been worked out aside. */
	public static <K, V> V aparte(Map<K, V> known, K key, Function<K, V> make) {
		V v = known.get(key);
		if (v != null) {
			return v;
		}
		if (!gioco()) {
			return known.computeIfAbsent(key, make);
		}
		Chiave one = new Chiave(System.identityHashCode(known), key);
		if (IN_CORSO.add(one)) {
			Util.backgroundExecutor().execute(() -> {
				try {
					known.computeIfAbsent(key, make);
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.error("Preparativi: {}", key, e);
				} finally {
					IN_CORSO.remove(one);
				}
			});
		}
		return null;
	}

	/** All that is known from the start; aside. */
	static void prepara(CityRepository.Loaded city) {
		long began = System.nanoTime();
		StringBuilder slow = new StringBuilder();
		for (Cosa c : COSE) {
			long t = System.nanoTime();
			try {
				c.fa.accept(city);
			} catch (RuntimeException e) {
				TrapaniMafiaMod.LOGGER.error("Preparativi: {}", c.nome, e);
			}
			long ms = (System.nanoTime() - t) / 1_000_000;
			if (ms >= 5) {
				slow.append(slow.isEmpty() ? "" : ", ").append(c.nome).append(' ').append(ms);
			}
		}
		TrapaniMafiaMod.LOGGER.info("Preparativi: {} cose in {} ms ({})", COSE.size(), (System.nanoTime() - began) / 1_000_000, slow);
	}
}
