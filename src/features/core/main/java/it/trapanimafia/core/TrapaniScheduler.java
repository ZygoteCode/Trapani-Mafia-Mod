package it.trapanimafia.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

import java.util.PriorityQueue;
import java.util.function.Consumer;

/**
 * Runs delayed tasks on the server thread (e.g. the reply of an NPC two seconds after a line).
 * Tasks are dropped when the server stops; nothing here is persistent.
 */
public final class TrapaniScheduler {
	private record Task(long dueTick, long order, Consumer<MinecraftServer> action) {
	}

	private static final PriorityQueue<Task> QUEUE = new PriorityQueue<>((a, b) -> a.dueTick != b.dueTick
			? Long.compare(a.dueTick, b.dueTick) : Long.compare(a.order, b.order));
	private static long tick;
	private static long counter;

	private TrapaniScheduler() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			tick++;
			while (!QUEUE.isEmpty() && QUEUE.peek().dueTick <= tick) {
				Task t = QUEUE.poll();
				try {
					t.action.accept(server);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.error("Scheduled task failed", e);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> QUEUE.clear());
	}

	/** Must be called from the server thread. */
	public static void later(int ticks, Consumer<MinecraftServer> action) {
		QUEUE.add(new Task(tick + Math.max(1, ticks), counter++, action));
	}
}
