package it.trapanimafia.arredi;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * Starts the whole mod without the game, in a process of its own: every part of it in the order of fabric.mod.json, then the registries are closed as the game closes them. What would stop the game at its start stops this.
 * Then, if asked ({@code cose}), all that the parts put up in the streets is tried on the ground as it is built.
 */
public final class Avvio {
	private Avvio() {
	}

	public static void main(String[] args) throws Exception {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		Path dir = Files.createTempDirectory("trapani-avvio");
		for (String field : new String[] {"gameDir", "configDir"}) {
			Field f = net.fabricmc.loader.impl.FabricLoaderImpl.class.getDeclaredField(field);
			f.setAccessible(true);
			f.set(net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE, dir);
		}
		List<Registry<?>> all = registri();
		for (Registry<?> r : all) {
			apri(r, r == BuiltInRegistries.BLOCK || r == BuiltInRegistries.ITEM || r == BuiltInRegistries.ENTITY_TYPE || r == BuiltInRegistries.BLOCK_ENTITY_TYPE || r == BuiltInRegistries.FLUID);
		}
		int wrong = 0, parts = 0;
		for (String name : parti("main")) {
			parts++;
			try {
				((ModInitializer) Class.forName(name).getDeclaredConstructor().newInstance()).onInitialize();
			} catch (Throwable t) {
				wrong++;
				dice(name, t);
			}
		}
		int screens = 0;
		if (args.length > 0 && args[0].equals("client")) {
			// a game that has not begun: who asks for it finds it, with nothing in it
			Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
			unsafe.setAccessible(true);
			Field game = net.minecraft.client.Minecraft.class.getDeclaredField("instance");
			game.setAccessible(true);
			game.set(null, ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(net.minecraft.client.Minecraft.class));
			for (String name : parti("client")) {
				screens++;
				try {
					((net.fabricmc.api.ClientModInitializer) Class.forName(name).getDeclaredConstructor().newInstance()).onInitializeClient();
				} catch (Throwable t) {
					wrong++;
					dice(name, t);
				}
			}
		}
		if (screens > 0) { // whoever has no drawing stops the game the first time somebody sees them
			for (var type : BuiltInRegistries.ENTITY_TYPE) {
				var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
				if (id.getNamespace().equals("trapani_mafia") && !net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER.containsKey(id)) {
					wrong++;
					System.out.println("ERRORE " + id + ": nessuno lo disegna");
				}
			}
			// a sound with no entry in sounds.json is never heard
			var sounds = JsonParser.parseReader(new InputStreamReader(Avvio.class.getResourceAsStream("/assets/trapani_mafia/sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
			for (var sound : BuiltInRegistries.SOUND_EVENT.keySet()) {
				if (sound.getNamespace().equals("trapani_mafia") && !sounds.has(sound.getPath())) {
					wrong++;
					System.out.println("ERRORE suono " + sound + ": non è in sounds.json");
				}
			}
			System.out.println("AVVIO creature e mezzi " + BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals("trapani_mafia")).count());
		}
		for (Registry<?> r : all) { // as the game does: what was made and never registered stops it
			String left = chiudi(r);
			if (left != null) {
				wrong++;
				System.out.println("ERRORE " + r.key().identifier() + ": fatti e mai registrati " + left);
			}
		}
		GameBlocks.avviata = true;
		System.out.println("AVVIO " + parts + " parti, " + screens + " del client, " + wrong + " errori");
		if (wrong == 0 && screens > 0) {
			List<String> bad = DatiDelMondo.prova();
			bad.forEach(b -> System.out.println("ERRORE dati del mondo: " + b));
			wrong += bad.size();
		}
		if (wrong == 0 && args.length > 0 && args[0].equals("cose")) {
			TuttoCiSta.prova();
		}
		if (wrong == 0 && args.length > 0 && args[0].equals("programmi")) {
			ProgrammiDelGiorno.prova();
		}
		System.exit(wrong == 0 ? 0 : 3);
	}

	private static void dice(String what, Throwable t) {
		Throwable c = t;
		while (c.getCause() != null) {
			c = c.getCause();
		}
		System.out.println("ERRORE " + what + ": " + c);
		StackTraceElement[] at = c.getStackTrace();
		for (int k = 0; k < Math.min(9, at.length); k++) {
			System.out.println("ERRORE     " + at[k]);
		}
	}

	/** The names of the classes that start, as the loader reads them. */
	static List<String> parti(String side) throws Exception {
		List<String> out = new ArrayList<>();
		for (URL u : Collections.list(Avvio.class.getClassLoader().getResources("fabric.mod.json"))) {
			try (var in = new InputStreamReader(u.openStream(), StandardCharsets.UTF_8)) {
				var o = JsonParser.parseReader(in).getAsJsonObject();
				if (o.get("id").getAsString().equals("trapani_mafia")) {
					for (JsonElement e : o.getAsJsonObject("entrypoints").getAsJsonArray(side)) {
						out.add(e.getAsString());
					}
				}
			}
		}
		if (out.isEmpty()) {
			throw new IllegalStateException("no fabric.mod.json of the mod");
		}
		return out;
	}

	private static List<Registry<?>> registri() throws Exception {
		List<Registry<?>> out = new ArrayList<>();
		for (Field f : BuiltInRegistries.class.getDeclaredFields()) {
			if (Modifier.isStatic(f.getModifiers()) && Registry.class.isAssignableFrom(f.getType())) {
				f.setAccessible(true);
				if (f.get(null) instanceof MappedRegistry<?> r) {
					out.add(r);
				}
			}
		}
		return out;
	}

	/** @return what has been made and not registered, or null */
	private static String chiudi(Registry<?> r) throws Exception {
		Field flag = MappedRegistry.class.getDeclaredField("frozen"), waiting = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		flag.setAccessible(true);
		waiting.setAccessible(true);
		flag.setBoolean(r, true);
		java.util.Map<?, ?> left = (java.util.Map<?, ?>) waiting.get(r);
		Field values = MappedRegistry.class.getDeclaredField("byValue");
		values.setAccessible(true);
		java.lang.reflect.Method bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
		bind.setAccessible(true);
		for (var e : ((java.util.Map<?, ?>) values.get(r)).entrySet()) {
			bind.invoke(e.getValue(), e.getKey());
		}
		waiting.set(r, null);
		return left == null || left.isEmpty() ? null : left.size() + ": " + left.keySet().stream().limit(5).toList();
	}

	private static void apri(Registry<?> r, boolean holders) throws Exception {
		Field flag = MappedRegistry.class.getDeclaredField("frozen"), waiting = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		flag.setAccessible(true);
		waiting.setAccessible(true);
		flag.setBoolean(r, false);
		if (holders) {
			waiting.set(r, new IdentityHashMap<>());
		}
	}
}
