package it.trapanimafia.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The wheels of a model, found by their names (wheel_..., front_wheel, rear_wheel, rimorchio_ruota_...): each turns by as much road as its own radius says, so a tractor turns the small ones faster than the big ones. The front
 * ones steer; where a handlebar and its fork have a bone of their own (gira), it is that one that turns, with the wheel on it; the steering wheel (corona) goes round with them.
 */
public final class Ruote {
	/** Where the ground is in the space of a model, in its pixels; how many times the steering wheel goes further than the wheels. */
	private static final float GROUND = 24, GEAR = 4.5f;

	private record Ruota(String name, ModelPart part, float radius, boolean front) {
	}

	private final List<Ruota> all = new ArrayList<>();
	private final ModelPart fork, rim;
	private final float base;

	public Ruote(ModelPart root) {
		Function<String, ModelPart> parts = root.createPartLookup();
		Map<String, float[]> spots = new LinkedHashMap<>();
		root.visit(new PoseStack(), (pose, path, k, cube) -> {
			String name = path.substring(path.lastIndexOf('/') + 1);
			if (ruota(name)) {
				spots.putIfAbsent(name, new float[] {pose.pose().m31() * 16, pose.pose().m32() * 16});
			}
		});
		float ahead = Float.MAX_VALUE, next = Float.MAX_VALUE;
		for (Map.Entry<String, float[]> e : spots.entrySet()) {
			if (!e.getKey().startsWith("rimorchio")) {
				ahead = Math.min(ahead, e.getValue()[1]);
			}
		}
		for (float[] spot : spots.values()) {
			if (spot[1] > ahead + 4) {
				next = Math.min(next, spot[1]);
			}
		}
		float first = ahead;
		base = next == Float.MAX_VALUE ? 2 : Math.max(0.5f, (next - first) / 16);
		for (Map.Entry<String, float[]> e : spots.entrySet()) {
			boolean front = !e.getKey().startsWith("rimorchio") && e.getValue()[1] < first + 1;
			all.add(new Ruota(e.getKey(), parts.apply(e.getKey()), Math.max(1, GROUND - e.getValue()[0]), front));
		}
		fork = parts.apply("gira");
		rim = parts.apply("corona");
	}

	private static boolean ruota(String name) {
		return name.startsWith("wheel_") || name.equals("front_wheel") || name.equals("rear_wheel") || name.startsWith("rimorchio_ruota");
	}

	public List<String> nomi() {
		return all.stream().map(Ruota::name).sorted().toList();
	}

	/** How far the first axle is from the next, in blocks: that is what a bend is made with. */
	public float passo() {
		return base;
	}

	/** @param strada how far it has gone, in blocks; sterzata how far the wheels are turned, in radians, more than nothing to the right */
	public void gira(double strada, float sterzata) {
		for (Ruota w : all) {
			w.part.xRot = (float) (strada * 16 / w.radius % (Math.PI * 2));
			if (w.front && fork == null) {
				w.part.yRot = sterzata;
			}
		}
		if (fork != null) {
			fork.yRot = sterzata;
		}
		if (rim != null) {
			rim.zRot = -sterzata * GEAR;
		}
	}
}
