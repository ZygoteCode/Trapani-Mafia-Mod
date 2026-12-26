package it.trapanimafia.vehicles.client;

import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.model.geom.ModelPart;

import java.util.function.Function;

/**
 * What moves on the trucks of the fire brigade (phase 26 [VF-5], tools/mezzi_vvf.py): the legs that come out of the sides, the ladder and the boom in three lengths, the basket that stays level, the hook on its rope, the shutters, the
 * mast of the lamps. A bone that a truck has not is not looked for twice.
 */
final class Attrezzi {
	/** How far the beams of the legs come out, how far their feet go down; how far the mast rises; how far each length of a ladder and of a boom slides out, how long the rope of the hook is: units of the model. */
	private static final float FUORI = 14, GIU = 2.4f, PALO = 30, SCALA = 86, GRU = 74, FUNE = 28, CALATA = 62;
	/** The doors behind of an ambulance: how far they turn, in radians; how far the one on the side slides back, and comes out of the body. */
	private static final float ANTE = 1.95f, SCORRE = 13.4f, STACCA = 1.1f;

	private final ModelPart turret, first, second, third, basket, tip, rope, hook, right, left, rightFoot, leftFoot, shutters, mast, fireman, cannon, backRight, backLeft, side;
	private final boolean some;

	Attrezzi(Function<String, ModelPart> parts) {
		turret = parts.apply("torretta");
		first = parts.apply("braccio_1");
		second = parts.apply("braccio_2");
		third = parts.apply("braccio_3");
		basket = parts.apply("cesta");
		tip = parts.apply("cima");
		rope = parts.apply("cavo");
		hook = parts.apply("gancio");
		right = parts.apply("appoggio_destro");
		left = parts.apply("appoggio_sinistro");
		rightFoot = parts.apply("piede_destro");
		leftFoot = parts.apply("piede_sinistro");
		shutters = parts.apply("serrande");
		mast = parts.apply("torre_faro");
		fireman = parts.apply("pompiere_cesta");
		cannon = parts.apply("cannone");
		backRight = parts.apply("porta_dx");
		backLeft = parts.apply("porta_sx");
		side = parts.apply("porta_lato");
		some = turret != null || shutters != null || cannon != null || backRight != null;
	}

	void muove(Opera.Posa p) {
		if (!some) {
			return;
		}
		if (fireman != null) {
			fireman.visible = p.allunga() > 0;
		}
		if (p.ferma()) {
			return;
		}
		if (backRight != null && backLeft != null) {
			backRight.yRot -= ANTE * p.gambe();
			backLeft.yRot += ANTE * p.gambe();
			if (side != null) {
				side.x -= STACCA * Math.min(1, p.gambe() * 4);
				side.z += SCORRE * p.gambe();
			}
		}
		if (cannon != null) { // the monitor on the roof, that follows who aims it
			cannon.yRot += (float) Math.toRadians(p.giro());
			cannon.xRot -= (float) Math.toRadians(p.alza());
		}
		if (right != null && left != null) {
			// in the frame of a ModelPart the right side is where x is less than nothing
			right.x -= FUORI * p.gambe();
			left.x += FUORI * p.gambe();
			rightFoot.y += GIU * p.gambe();
			leftFoot.y += GIU * p.gambe();
		}
		if (shutters != null) {
			shutters.yScale = 1 - 0.94f * p.gambe();
		}
		if (mast != null) {
			mast.y -= PALO * p.allunga();
		}
		if (turret == null || first == null) {
			return;
		}
		float up = (float) Math.toRadians(p.alza()), out = (basket != null ? SCALA : GRU) * p.allunga();
		turret.yRot += (float) Math.toRadians(p.giro());
		first.xRot -= up;
		second.z -= out;
		third.z -= out;
		if (basket != null) {
			basket.xRot += up;
		}
		if (tip != null) {
			tip.xRot += up;
			// the rope pays out as soon as the boom is over the cab
			float down = CALATA * Math.min(1, p.alza() / 12);
			rope.yScale = (FUNE + down) / FUNE;
			hook.y += down;
		}
	}

	/** Whether a kind of truck reaches far out of itself when it works. */
	static boolean lontano(VehicleType kind) {
		return Opera.braccio(kind) != null;
	}
}
