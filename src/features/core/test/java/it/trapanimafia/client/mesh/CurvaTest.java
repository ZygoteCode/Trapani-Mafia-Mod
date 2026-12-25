package it.trapanimafia.client.mesh;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clips never go past their poses (phase 15 [NC3-226]): between two keys no turn is beyond the two, in every clip of the mod. */
class CurvaTest {
	private static Keyframe key(float t, float x) {
		return new Keyframe(t, new Vector3f(x, 0, 0), Curva.DOLCE);
	}

	@Test
	void itStopsWhereItMust() {
		Keyframe[] keys = {key(0, 0), key(0.4f, 1), key(1.2f, 1), key(2, 0)};
		Vector3f out = new Vector3f();
		for (int k = 0; k < 3; k++) {
			assertEquals(keys[k].postTarget().x(), Curva.DOLCE.apply(out, 0, keys, k, k + 1, 1).x, 1e-6, "it is where the key says");
			assertEquals(keys[k + 1].postTarget().x(), Curva.DOLCE.apply(out, 1, keys, k, k + 1, 1).x, 1e-6);
		}
		for (float t = 0; t <= 1; t += 0.05f) {
			assertEquals(1, Curva.DOLCE.apply(out, t, keys, 1, 2, 1).x, 1e-6, "held");
		}
		assertEquals(0.5f, Curva.DOLCE.apply(out, 1, keys, 0, 1, 0.5f).x, 1e-6, "half of it");
		// a wheel that goes round and round: from the last key to the first at the same speed
		Keyframe[] sway = {key(0, 0), key(0.5f, 1), key(1.5f, -1), key(2, 0)};
		float begins = Curva.DOLCE.apply(new Vector3f(), 0.02f, sway, 0, 1, 1).x / 0.01f, ends = -Curva.DOLCE.apply(new Vector3f(), 0.98f, sway, 2, 3, 1).x / 0.01f;
		assertTrue(begins > 0.5 && Math.abs(begins - ends) < 0.1, "no jerk where it begins again: " + begins + " and " + ends);
	}

	@Test
	void noClipGoesPastItsPoses() throws Exception {
		int clips = 0, channels = 0;
		List<String> bad = new ArrayList<>();
		for (Class<?> type : models()) {
			for (Field f : type.getDeclaredFields()) {
				if (f.getType() != AnimationDefinition.class || !Modifier.isStatic(f.getModifiers())) {
					continue;
				}
				f.setAccessible(true);
				AnimationDefinition clip = (AnimationDefinition) f.get(null);
				clips++;
				for (var bone : clip.boneAnimations().entrySet()) {
					for (AnimationChannel channel : bone.getValue()) {
						channels++;
						Keyframe[] keys = channel.keyframes();
						for (int k = 0; k + 1 < keys.length; k++) {
							for (int q = 1; q < 10; q++) {
								Vector3f at = keys[k + 1].interpolation().apply(new Vector3f(), q / 10f, keys, k, k + 1, 1);
								for (int axis = 0; axis < 3; axis++) {
									float a = keys[k].postTarget().get(axis), b = keys[k + 1].postTarget().get(axis);
									if (at.get(axis) < Math.min(a, b) - 1e-3 || at.get(axis) > Math.max(a, b) + 1e-3) {
										bad.add(type.getSimpleName() + "." + f.getName() + " " + bone.getKey());
									}
								}
							}
						}
					}
				}
			}
		}
		System.out.println("clip: " + clips + ", canali " + channels);
		assertTrue(clips > 150, "only " + clips);
		assertTrue(bad.isEmpty(), "beyond their poses: " + bad.stream().distinct().toList());
	}

	/** The classes written by the tools that have clips in them. */
	private static List<Class<?>> models() throws IOException, ClassNotFoundException {
		List<Class<?>> out = new ArrayList<>();
		try (Stream<Path> files = Files.walk(Path.of("src/features"))) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java") && f.toString().replace('\\', '/').contains("/client/java/")).toList()) {
				if (Files.readString(file).contains("AnimationDefinition.Builder.withLength")) {
					String name = file.toString().replace('\\', '/').replaceAll(".*/client/java/", "").replace('/', '.').replace(".java", "");
					out.add(Class.forName(name));
				}
			}
		}
		return out;
	}
}
