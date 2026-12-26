package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * What moves on the tracked one (phase 28 [FA-44], tools/mezzi_corazzati.py): its two tracks, each the same belt drawn four times with the links a quarter of a step on, one shown at a time; the wheels in them; the turret and the tube, that
 * goes back a little when it has made its noise. In a bend the outer track runs more than the inner one, and where it turns on the spot one goes ahead and the other back.
 */
final class Cingoli {
	/** From a link to the next and from the middle of the vehicle to that of a track, in blocks; how many drawings make a step. */
	static final double PASSO = 4.7719 / 16, META = 21.2 / 16;
	static final int FASI = 4;
	/** The wheels on the ground and the two at the ends; how big each kind is, in the units of the model. */
	private static final int A_TERRA = 4, TUTTI = 6;
	private static final float GRANDE = 6.8f, PICCOLO = 4.5f;
	/** How far back the tube goes, and for how many ticks. */
	private static final float RINCULO = 4.5f, TEMPO = 9;

	/** Where the turret and the tube are on the screen: they follow what the server says with no jumps. */
	static final class Moto {
		private static final Map<VehicleEntity, Moto> ALL = new WeakHashMap<>();
		private int tick = Integer.MIN_VALUE;
		private float turn, turnBefore, up, upBefore;

		static Moto di(VehicleEntity e) {
			Moto m = ALL.computeIfAbsent(e, k -> new Moto());
			if (m.tick != e.tickCount) {
				boolean first = m.tick == Integer.MIN_VALUE;
				m.tick = e.tickCount;
				m.turnBefore = m.turn;
				m.upBefore = m.up;
				var o = e.opera();
				m.turn += Mth.wrapDegrees(o.giro() - m.turn) * (first ? 1 : 0.5f);
				m.up += (o.alza() - m.up) * (first ? 1 : 0.5f);
				if (first) {
					m.turnBefore = m.turn;
					m.upBefore = m.up;
				}
			}
			return m;
		}

		float giro(float partial) {
			return turnBefore + Mth.wrapDegrees(turn - turnBefore) * partial;
		}

		float alza(float partial) {
			return Mth.lerp(partial, upBefore, up);
		}
	}

	private final ModelPart[][] belts = new ModelPart[2][FASI], wheels = new ModelPart[2][TUTTI];
	private final ModelPart turret, tube;
	private final boolean some;

	Cingoli(Function<String, ModelPart> parts) {
		for (int side = 0; side < 2; side++) {
			String name = side == 0 ? "dx" : "sx";
			for (int k = 0; k < FASI; k++) {
				belts[side][k] = parts.apply("cinghia_" + name + "_" + k);
			}
			for (int k = 0; k < TUTTI; k++) {
				wheels[side][k] = parts.apply("rullo_" + name + "_" + k);
			}
		}
		turret = parts.apply("torre");
		tube = parts.apply("canna");
		some = belts[0][0] != null;
	}

	/** Which of the four drawings shows a track that has run so far. Pure. */
	static int fase(double gone) {
		return Math.floorMod(-(int) Math.floor(gone / PASSO * FASI), FASI);
	}

	/** How far a track has run: the right one less than the left one when it turns to the right. Pure. */
	static double corso(double road, double turned, boolean right) {
		return road + (right ? -1 : 1) * META * turned;
	}

	/** How far back the tube is so many ticks after its noise, from 0 to 1. Pure. */
	static float rinculo(float since) {
		return since < 0 || since >= TEMPO ? 0 : since < 1.5f ? since / 1.5f : 1 - (since - 1.5f) / (TEMPO - 1.5f);
	}

	void muovi(VehicleRenderState state) {
		if (!some) {
			return;
		}
		for (int side = 0; side < 2; side++) {
			double gone = corso(state.road, state.turned, side == 0);
			int now = fase(gone);
			for (int k = 0; k < FASI; k++) {
				belts[side][k].visible = k == now;
			}
			for (int k = 0; k < TUTTI; k++) {
				if (wheels[side][k] != null) {
					wheels[side][k].xRot = (float) (gone * 16 / (k < A_TERRA ? GRANDE : PICCOLO) % (Math.PI * 2));
				}
			}
		}
		if (turret != null && tube != null) {
			turret.yRot += (float) Math.toRadians(state.turret);
			tube.xRot -= (float) Math.toRadians(state.gun);
			tube.z += RINCULO * rinculo(state.shot);
		}
	}
}
