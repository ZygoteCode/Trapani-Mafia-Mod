package it.trapanimafia.client.test;

import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Where the game stands still (phase 33): while a tick of the server, what it does between two ticks, or a frame lasts longer than it should, somebody looks every few milliseconds at what
 * its thread is doing; at the end a line says how long it took and in which methods it was. Only with the tests on.
 */
public final class Inceppi {
	/** Beyond this one sees it: in nanoseconds. How often one looks, in milliseconds. */
	private static final long LUNGO = 60_000_000L, OGNI = 8;

	/** A thread that is watched: what it is doing began at {@code dal}, 0 when it is doing nothing. */
	private static final class Occhio {
		final String nome;
		volatile Thread chi;
		volatile long dal;
		volatile String che = "";
		private final Map<String, Integer> visti = new HashMap<>();

		Occhio(String name) {
			this.nome = name;
		}

		/** What it was doing is over, and something else begins. */
		void passa(String next) {
			long now = System.nanoTime(), began = dal;
			chi = Thread.currentThread();
			if (began != 0 && now - began > LUNGO) {
				dice((now - began) / 1e6);
			}
			synchronized (visti) {
				visti.clear();
			}
			che = next;
			dal = now;
		}

		private void dice(double ms) {
			StringBuilder s = new StringBuilder();
			int all = 0;
			synchronized (visti) {
				all = visti.values().stream().mapToInt(Integer::intValue).sum();
				visti.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(3).forEach(e -> s.append("; ").append(e.getValue()).append("x ").append(e.getKey()));
			}
			if (all > 0) {
				TrapaniMafiaMod.LOGGER.info("[TRAPANI-AUTOTEST] [INCEPPO] {} {}: {} ms, {} sguardi{}", nome, che, String.format(Locale.ROOT, "%.0f", ms), all, s);
			}
		}

		void guarda() {
			Thread t = chi;
			long began = dal;
			if (t == null || began == 0 || System.nanoTime() - began < LUNGO / 3) {
				return;
			}
			String where = dove(t.getStackTrace());
			if (where != null && dal == began) {
				synchronized (visti) {
					visti.merge(where, 1, Integer::sum);
				}
			}
		}
	}

	private static final Occhio SERVER = new Occhio("server"), DISEGNO = new Occhio("disegno");

	private Inceppi() {
	}

	/** Our methods it is in, from the innermost out; those of the game when there is none of ours; null when it waits for its time to come. */
	private static String dove(StackTraceElement[] all) {
		java.util.List<String> ours = new java.util.ArrayList<>(), game = new java.util.ArrayList<>();
		for (StackTraceElement e : all) {
			String c = e.getClassName(), m = e.getMethodName();
			if (m.equals("waitUntilNextTick") || m.equals("limitDisplayFPS")) {
				return null;
			}
			String name = c.substring(c.lastIndexOf('.') + 1) + "." + m + ":" + e.getLineNumber();
			if (c.startsWith("it.trapanimafia.") && !c.contains(".mixin.") && !c.contains(".Riparo")) {
				ours.add(name);
			} else if (!c.startsWith("java.") && !c.startsWith("jdk.") && ours.isEmpty() && game.size() < 18) {
				game.add(name);
			}
		}
		if (ours.isEmpty()) { // the game by itself: more of it, or one never knows what it was after
			return String.join(" < ", game);
		}
		if (game.size() > 5) {
			game.subList(5, game.size()).clear();
		}
		if (ours.size() > 12) { // who does it, and who has asked for it
			ours = new java.util.ArrayList<>(ours);
			ours.subList(7, ours.size() - 4).clear();
			ours.add(7, "…");
		}
		return (game.isEmpty() ? "" : "(" + String.join(" < ", game) + ") ") + String.join(" < ", ours);
	}

	/** Until when one looks at everything the two threads do, not only at what lasts too long: where the time goes ({@link #profilo}). */
	private static volatile long fino;
	private static final Map<String, Integer> DENTRO = new HashMap<>();
	private static int sguardi, fermi;

	/** Looks for some seconds at where the time goes, on the server and in the drawing; then it says it in the log. */
	public static void profilo(int seconds) {
		synchronized (DENTRO) {
			DENTRO.clear();
			sguardi = fermi = 0;
		}
		fino = System.nanoTime() + seconds * 1_000_000_000L;
	}

	private static void conta(Occhio which) {
		Thread t = which.chi;
		if (t == null) {
			return;
		}
		StackTraceElement[] all = t.getStackTrace();
		java.util.Set<String> seen = new java.util.HashSet<>();
		String leaf = null, last = null;
		boolean idle = false;
		for (StackTraceElement e : all) {
			String c = e.getClassName(), m = e.getMethodName();
			if (m.equals("waitUntilNextTick") || m.equals("limitDisplayFPS") || m.equals("park") && last == null) {
				idle = true;
				break;
			}
			String name = c.substring(c.lastIndexOf('.') + 1) + "." + m;
			last = last == null ? name : last;
			if (c.startsWith("it.trapanimafia.") && !c.contains(".mixin.") && !c.contains(".Riparo") && !c.contains(".test.")) {
				leaf = leaf == null ? name : leaf;
				seen.add(name);
			} else if (c.startsWith("net.minecraft.") && (m.contains("tick") || m.contains("render") || m.contains("extract") || m.contains("submit") || m.contains("travel") || m.contains("findPath"))) {
				seen.add(name);
			}
		}
		synchronized (DENTRO) {
			if (which == SERVER) {
				sguardi++;
				fermi += idle ? 1 : 0;
			}
			if (!idle) {
				DENTRO.merge(which.nome + " tutto", 1, Integer::sum);
				for (String s : seen) {
					DENTRO.merge(which.nome + " in " + s, 1, Integer::sum);
				}
				if (leaf != null) {
					DENTRO.merge(which.nome + " foglia " + leaf + (last.equals(leaf) ? "" : " > " + last), 1, Integer::sum);
				}
			}
		}
	}

	private static void dice() {
		synchronized (DENTRO) {
			TrapaniMafiaMod.LOGGER.info("[TRAPANI-AUTOTEST] [PROFILO] {} sguardi, server fermo in {}%", sguardi, fermi * 100 / Math.max(1, sguardi));
			for (String who : new String[] {SERVER.nome + " in ", SERVER.nome + " foglia ", DISEGNO.nome + " in ", DISEGNO.nome + " foglia "}) {
				int whole = Math.max(1, DENTRO.getOrDefault(who.substring(0, who.indexOf(' ')) + " tutto", 1));
				DENTRO.entrySet().stream().filter(e -> e.getKey().startsWith(who)).sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(34)
						.forEach(e -> TrapaniMafiaMod.LOGGER.info("[TRAPANI-AUTOTEST] [PROFILO] {}% {}", String.format(Locale.ROOT, "%5.1f", e.getValue() * 100.0 / whole), e.getKey()));
			}
		}
	}

	static void accendi() {
		ServerTickEvents.START_SERVER_TICK.register(s -> SERVER.passa("passo"));
		ServerTickEvents.END_SERVER_TICK.register(s -> SERVER.passa("tra i passi"));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> DISEGNO.passa("fotogramma"));
		Thread.ofPlatform().daemon().name("Trapani, inceppi").start(() -> {
			while (true) {
				SERVER.guarda();
				DISEGNO.guarda();
				if (fino != 0) {
					conta(SERVER);
					conta(DISEGNO);
					if (System.nanoTime() > fino) {
						fino = 0;
						dice();
					}
				}
				try {
					Thread.sleep(OGNI);
				} catch (InterruptedException e) {
					return;
				}
			}
		});
	}
}
