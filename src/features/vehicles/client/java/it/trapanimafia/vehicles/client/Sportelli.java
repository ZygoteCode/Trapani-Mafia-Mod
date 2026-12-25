package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * The doors of a vehicle (phase 15): they open when somebody gets in or out, on the side where that seat is, and shut behind them; those of a bus fold inwards and stay open a little longer. Nothing is sent for
 * it: each one's screen sees who is on board from one tick to the next. The doors are bones of the bodies made of free faces, cut by tools/sportelli.py.
 */
public final class Sportelli {
	/** How long they stay open, in ticks; how far they turn, in radians. */
	private static final int APERTI = 13, BUS = 34;
	private static final float FUORI = 1.08f, DENTRO = 1.42f;
	private static final Map<Entity, Sportelli> ALL = new WeakHashMap<>();

	private int tick = Integer.MIN_VALUE;
	private List<Integer> riders = List.of();
	private final int[] until = new int[2];
	private final float[] open = new float[2], was = new float[2];

	Sportelli() {
	}

	/** Those of a vehicle, brought up to this tick. */
	static Sportelli di(VehicleEntity e) {
		Sportelli s = ALL.computeIfAbsent(e, k -> new Sportelli());
		List<Integer> now = new ArrayList<>();
		for (Entity rider : e.getPassengers()) {
			now.add(rider.getId());
		}
		int shut = s.avanza(e.tickCount, now, e.kind().bus());
		if (shut > 0) {
			e.level().playLocalSound(e.getX(), e.getY() + 0.8, e.getZ(), e.kind().bus() ? SoundEvents.PISTON_CONTRACT : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 0.45f, e.kind().bus() ? 1.5f : 0.75f, false);
		}
		return s;
	}

	/** One tick after the other; how many doors have shut just now. The seats of the left are the even ones: the first is that of who drives. */
	int avanza(int now, List<Integer> on, boolean bus) {
		if (now == tick) {
			return 0;
		}
		boolean known = tick != Integer.MIN_VALUE && now > tick && now - tick <= 5;
		tick = now;
		if (!known) { // one has just come into sight: nobody is getting in
			riders = List.copyOf(on);
			until[0] = until[1] = 0;
			open[0] = open[1] = was[0] = was[1] = 0;
			return 0;
		}
		if (!riders.equals(on)) {
			for (int k = 0; k < on.size(); k++) {
				if (!riders.contains(on.get(k))) {
					until[bus ? 1 : k % 2] = now + (bus ? BUS : APERTI);
				}
			}
			for (int k = 0; k < riders.size(); k++) {
				if (!on.contains(riders.get(k))) {
					until[bus ? 1 : k % 2] = now + (bus ? BUS : APERTI);
				}
			}
			riders = List.copyOf(on);
		}
		int shut = 0;
		for (int s = 0; s < 2; s++) {
			was[s] = open[s];
			open[s] = now < until[s] ? Math.min(1, open[s] + 0.22f) : Math.max(0, open[s] - 0.26f);
			shut += was[s] > 0 && open[s] == 0 ? 1 : 0;
		}
		return shut;
	}

	/** How open the doors of a side are, 0 to 1: the left one is that of who drives. */
	float quanto(boolean left, float partial) {
		float t = Mth.lerp(partial, was[left ? 0 : 1], open[left ? 0 : 1]);
		return t * t * (3 - 2 * t);
	}

	/** The doors of a body, with their glass. */
	static final class Ossa {
		private record Anta(ModelPart part, boolean left, float turn, boolean glass) {
		}

		private final List<Anta> doors = new ArrayList<>();

		Ossa(Function<String, ModelPart> parts) {
			for (String glass : new String[] {"", "vetri_"}) {
				add(parts.apply(glass + "sportello_sx"), true, FUORI, glass);
				add(parts.apply(glass + "sportello_dx"), false, -FUORI, glass);
				for (int k = 0; k < 6; k++) {
					add(parts.apply(glass + "anta_a_" + k), false, DENTRO, glass);
					add(parts.apply(glass + "anta_b_" + k), false, -DENTRO, glass);
				}
			}
		}

		private void add(ModelPart part, boolean left, float turn, String glass) {
			if (part != null) {
				doors.add(new Anta(part, left, turn, !glass.isEmpty()));
			}
		}

		/** Turns them; seen from a seat in first person there is no glass. */
		void muovi(VehicleRenderState state, boolean panes) {
			for (Anta a : doors) {
				a.part.yRot = a.turn * (a.left ? state.leftDoor : state.rightDoor);
				if (a.glass && !panes) {
					a.part.visible = false;
				}
			}
		}
	}
}
