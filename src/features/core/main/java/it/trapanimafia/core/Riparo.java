package it.trapanimafia.core;

import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ReportedException;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What the parts of the mod do at every tick, each under its own roof (phase 33). There are hundreds of them, a queue at a counter, a bin at the kerb: without this the mistake of one stops the whole
 * game, and whoever plays loses their evening. Here the one that fails says so in the log, rests for a while and tries again; everybody else goes on. The tests in the game read {@link #guasti()} and
 * count every one of them.
 */
public final class Riparo {
	/** How long the one that has failed rests, in milliseconds: ten seconds, and five minutes from the fifth time on. */
	private static final long REST = 10_000, LONG_REST = 300_000;
	private static final List<String> GUASTI = new CopyOnWriteArrayList<>();

	private Riparo() {
	}

	/** One of the parts: how many times it has failed and until when it rests. */
	public static final class Tetto {
		private final String who;
		private int times;
		private long until;

		public Tetto(String who) {
			this.who = who;
		}

		/** Does it, if it is not resting. */
		public void fa(Runnable what) {
			if (times > 0 && System.currentTimeMillis() < until) {
				return;
			}
			try {
				what.run();
			} catch (RuntimeException | LinkageError e) {
				until = System.currentTimeMillis() + (++times < 5 ? REST : LONG_REST);
				guasto(who, e, times);
			}
		}
	}

	/** At the end of each tick of the server. */
	public static void server(ServerTickEvents.EndTick what) {
		Tetto roof = new Tetto(chi());
		ServerTickEvents.END_SERVER_TICK.register(server -> roof.fa(() -> what.onEndTick(server)));
	}

	/** At the end of each tick of each world. */
	public static void mondo(ServerTickEvents.EndLevelTick what) {
		Tetto roof = new Tetto(chi());
		ServerTickEvents.END_LEVEL_TICK.register(level -> roof.fa(() -> what.onEndTick(level)));
	}

	/** Who asks for a roof: the class that calls the method that called this. */
	public static String chi() {
		return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(s -> s.skip(2).findFirst()).map(f -> f.getDeclaringClass().getSimpleName()).orElse("?");
	}

	private static final ClassValue<Boolean> OURS = new ClassValue<>() {
		@Override
		protected Boolean computeValue(Class<?> type) {
			return type.getName().startsWith("it.trapanimafia.");
		}
	};
	/** How many times each creature has failed: three are forgiven, at the fourth it goes. */
	private static final Map<Entity, Integer> CADUTE = Collections.synchronizedMap(new WeakHashMap<>());

	/** Whether a creature is one of the mod. */
	public static boolean nostra(Entity e) {
		return OURS.get(e.getClass());
	}

	/** A creature of ours has failed in its tick: it tries again at the next one, and if it goes on failing it is taken away. */
	public static void caduta(Entity e, RuntimeException why) {
		Throwable cause = why instanceof ReportedException && why.getCause() != null ? why.getCause() : why;
		int times = CADUTE.merge(e, 1, Integer::sum);
		guasto(e.getClass().getSimpleName() + (e.level().isClientSide() ? " (disegnato)" : "") + " a " + e.blockPosition().toShortString(), cause, times);
		if (times > 3) {
			e.discard();
		}
	}

	/** Something has gone wrong and the game goes on: written down, whole the first times. */
	public static void guasto(String who, Throwable e, int times) {
		GUASTI.add(who + ": " + e);
		if (times <= 3) {
			TrapaniMafiaMod.LOGGER.error("Guasto in {} (volta {}): si ferma un po' e riprova, il resto va avanti", who, times, e);
		} else {
			TrapaniMafiaMod.LOGGER.error("Guasto in {} (volta {}): {}", who, times, e.toString());
		}
	}

	/** Everything that has failed since the game was started. */
	public static List<String> guasti() {
		return List.copyOf(GUASTI);
	}
}
