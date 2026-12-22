package it.trapanimafia.core;

import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What holds for the world that is open now, and goes with it [NC2-4]. In single player the same program opens one world after the other: the shifts, the orders under way, the «already
 * done today» of the first one must not be found again in the second. The classes that keep such things in static fields are written in a list (sessione/stati.txt, that StatiDiPartitaTest
 * keeps up to date): the first time a world starts, when the mod is ready and nobody has played yet, their fields are looked at as they are; when a world is closed they are put back so.
 * <p>
 * What a feature has filled for good while it was starting, its providers, its registers, is there at that first look, and stays.
 */
public final class Sessione {
	/** Where a feature that keeps something in the world asks to come before the fields are put back. */
	private static final net.minecraft.resources.Identifier DOPO = TrapaniIds.id("dopo_tutti");

	/** A field and what it held at the start: of a collection, what was in it. */
	private record Campo(Field field, Object value, Object content) {
		static Campo di(Field f) throws IllegalAccessException {
			Object v = f.get(null), inside = null;
			if (v instanceof Map<?, ?> m) {
				inside = new LinkedHashMap<>(m);
			} else if (v instanceof Collection<?> c) {
				inside = new ArrayList<>(c);
			} else if (v != null && v.getClass().isArray()) {
				inside = copia(v);
			}
			return new Campo(f, v, inside);
		}

		private static Object copia(Object array) {
			int n = Array.getLength(array);
			Object out = Array.newInstance(array.getClass().getComponentType(), n);
			System.arraycopy(array, 0, out, 0, n);
			return out;
		}

		@SuppressWarnings({"unchecked", "rawtypes"})
		void ridai() throws IllegalAccessException {
			if (value instanceof Map m && content instanceof Map was) {
				if (!m.equals(was)) {
					m.clear();
					m.putAll(was);
				}
			} else if (value instanceof Collection c && content instanceof Collection was) {
				if (c.size() != was.size() || !new ArrayList<>(c).equals(new ArrayList<>(was))) {
					c.clear();
					c.addAll(was);
				}
			} else if (value != null && content != null) {
				System.arraycopy(content, 0, value, 0, Array.getLength(value));
			}
			if (!Modifier.isFinal(field.getModifiers())) {
				field.set(null, value);
			}
		}
	}

	/** The fields of a list, as they were when it was read. */
	public static final class Memoria {
		private final List<Campo> fields = new ArrayList<>();

		/** Looks at the fields of a list: a class on each line, and after a # only those fields of it. */
		public static Memoria legge(String resource) {
			Memoria m = new Memoria();
			try (InputStream in = Sessione.class.getResourceAsStream(resource)) {
				if (in == null) {
					throw new IOException("missing " + resource);
				}
				BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				for (String line = r.readLine(); line != null; line = r.readLine()) {
					if (!line.isBlank() && !line.startsWith("//")) {
						String[] v = line.trim().split("#");
						m.aggiungi(v[0], v.length > 1 ? List.of(v[1].split(",")) : null);
					}
				}
			} catch (IOException e) {
				TrapaniMafiaMod.LOGGER.error("Stato di partita: {}", resource, e);
			}
			return m;
		}

		private void aggiungi(String name, List<String> only) {
			try {
				for (Field f : Class.forName(name).getDeclaredFields()) {
					boolean fixed = Modifier.isFinal(f.getModifiers());
					if (!Modifier.isStatic(f.getModifiers()) || f.isSynthetic() || only != null && !only.contains(f.getName())
							|| fixed && !Map.class.isAssignableFrom(f.getType()) && !Collection.class.isAssignableFrom(f.getType()) && !f.getType().isArray()) {
						continue;
					}
					f.setAccessible(true);
					fields.add(Campo.di(f));
				}
			} catch (ReflectiveOperationException | LinkageError e) {
				TrapaniMafiaMod.LOGGER.error("Stato di partita: {}", name, e);
			}
		}

		public void ridai() {
			for (Campo c : fields) {
				try {
					c.ridai();
				} catch (IllegalAccessException | UnsupportedOperationException e) {
					TrapaniMafiaMod.LOGGER.error("Stato di partita: {}", c.field, e);
				}
			}
		}

		public int quanti() {
			return fields.size();
		}
	}

	private static Memoria memoria;

	private Sessione() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			if (memoria == null) {
				memoria = Memoria.legge("/sessione/stati.txt");
				TrapaniMafiaMod.LOGGER.debug("Stato di partita: {} campi", memoria.quanti());
			}
		});
		// after everybody else has put away what is theirs
		ServerLifecycleEvents.SERVER_STOPPED.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, DOPO);
		ServerLifecycleEvents.SERVER_STOPPED.register(DOPO, server -> {
			if (memoria != null) {
				memoria.ridai();
			}
		});
	}
}
