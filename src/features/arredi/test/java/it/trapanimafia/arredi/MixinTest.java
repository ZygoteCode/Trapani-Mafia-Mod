package it.trapanimafia.arredi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the mixins of the mod weave into the game is there to be woven into: the class, the method, its arguments. One that finds nothing stops the game at its start, and nobody else would say it before. */
class MixinTest {
	private static ClassNode classe(String name) throws Exception {
		try (InputStream in = MixinTest.class.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
			if (in == null) {
				return null;
			}
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static Object valore(AnnotationNode a, String key) {
		for (int k = 0; a.values != null && k < a.values.size(); k += 2) {
			if (a.values.get(k).equals(key)) {
				return a.values.get(k + 1);
			}
		}
		return null;
	}

	private static List<AnnotationNode> note(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
		List<AnnotationNode> out = new ArrayList<>(visible == null ? List.of() : visible);
		out.addAll(invisible == null ? List.of() : invisible);
		return out;
	}

	@Test
	void everyMixinFindsItsPlace() throws Exception {
		List<Path> configs;
		try (Stream<Path> files = Files.walk(Path.of("src/features"))) {
			configs = files.filter(f -> f.toString().endsWith(".mixins.json")).toList();
		}
		assertTrue(configs.size() >= 2);
		String mod = Files.readString(Path.of("src/features/core/main/resources/fabric.mod.json"));
		List<String> bad = new ArrayList<>();
		int woven = 0;
		for (Path config : configs) {
			if (!mod.contains(config.getFileName().toString())) {
				bad.add(config + " is not in fabric.mod.json");
			}
			JsonObject o = JsonParser.parseReader(new InputStreamReader(Files.newInputStream(config), StandardCharsets.UTF_8)).getAsJsonObject();
			for (String side : new String[] {"mixins", "client", "server"}) {
				for (JsonElement e : o.has(side) ? o.getAsJsonArray(side) : new com.google.gson.JsonArray()) {
					String name = o.get("package").getAsString() + "." + e.getAsString();
					ClassNode ours = classe(name);
					if (ours == null) {
						bad.add(name + " does not exist");
						continue;
					}
					AnnotationNode mixin = note(ours.visibleAnnotations, ours.invisibleAnnotations).stream().filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
					if (!(valore(mixin, "value") instanceof List<?> targets)) {
						// into another mod, that may not be there or may change from one version to the next: it must never stop the game
						boolean pseudo = note(ours.visibleAnnotations, ours.invisibleAnnotations).stream().anyMatch(a -> a.desc.endsWith("/Pseudo;"));
						boolean loose = ours.methods.stream().flatMap(m -> note(m.visibleAnnotations, m.invisibleAnnotations).stream()).filter(a -> valore(a, "method") != null)
								.allMatch(a -> Integer.valueOf(0).equals(valore(a, "require")));
						if (!pseudo || !loose || !(valore(mixin, "targets") instanceof List<?> others) || others.isEmpty()) {
							bad.add(name + ": into another mod, and able to stop the game (it wants @Pseudo, and require = 0 on every handler)");
						}
						continue;
					}
					for (Object t : targets) {
						ClassNode target = classe(((Type) t).getClassName());
						if (target == null) {
							bad.add(name + ": no class " + t);
							continue;
						}
						for (MethodNode m : ours.methods) {
							for (AnnotationNode a : note(m.visibleAnnotations, m.invisibleAnnotations)) {
								if (valore(a, "method") instanceof List<?> names) {
									for (Object n : names) {
										woven++;
										String why = manca(target, (String) n, m, a.desc);
										if (why != null) {
											bad.add(name + "." + m.name + " -> " + target.name + "." + n + ": " + why);
										}
									}
								}
							}
						}
					}
				}
			}
		}
		System.out.println("mixin: " + woven + " innesti in " + configs.size() + " elenchi, senza posto " + bad);
		assertTrue(woven >= 8, "" + woven);
		assertEquals(List.of(), bad);
	}

	/** Why a handler does not fit its place, or null. */
	private static String manca(ClassNode target, String method, MethodNode handler, String kind) {
		int par = method.indexOf('(');
		String name = par < 0 ? method : method.substring(0, par);
		List<MethodNode> found = target.methods.stream().filter(m -> m.name.equals(name) && (par < 0 || m.desc.equals(method.substring(par)))).toList();
		if (found.isEmpty()) {
			return "no such method; there are " + target.methods.stream().filter(m -> m.name.equals(name)).map(m -> m.name + m.desc).toList();
		}
		for (MethodNode m : found) {
			Type[] his = Type.getArgumentTypes(m.desc), ours = Type.getArgumentTypes(handler.desc);
			Type back = Type.getReturnType(m.desc);
			if (kind.endsWith("/Inject;")) {
				String last = ours.length == 0 ? "" : ours[ours.length - 1].getClassName();
				boolean info = last.endsWith(back == Type.VOID_TYPE ? ".CallbackInfo" : ".CallbackInfoReturnable");
				if (info && (ours.length == 1 || ours.length == his.length + 1 && Arrays.equals(his, Arrays.copyOf(ours, his.length)))) {
					return null;
				}
			} else if (kind.endsWith("/ModifyReturnValue;")) {
				if (ours.length >= 1 && ours[0].equals(back) && Type.getReturnType(handler.desc).equals(back)) {
					return null;
				}
			} else {
				return null; // of another kind: only that its method is there
			}
		}
		return "its arguments are " + handler.desc + ", those there " + found.stream().map(m -> m.desc).toList();
	}
}
