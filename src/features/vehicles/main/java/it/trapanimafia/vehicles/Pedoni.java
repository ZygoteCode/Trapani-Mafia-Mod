package it.trapanimafia.vehicles;

import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.signals.SignalPlan;
import it.trapanimafia.world.signals.SignalPlan.Lamp;
import it.trapanimafia.world.signals.SignalPlan.Signal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.List;

/** Who goes on foot waits for the green on the kerb (leftover of the seventh phase): where there is a light the little man of its pole says the same as this. */
final class Pedoni {
	/** How far from a light one still crosses by it; how long before the cars get the green nobody sets off any more, in seconds. */
	static final double VICINO = 15;
	static final int IN_TEMPO = 5;

	private Pedoni() {
	}

	/** Whether who stands at a place and is about to step down going (dx, dz) has to wait: a light near, whose street one crosses, has the cars going, or is about to. Pure. */
	static boolean attende(List<Signal> near, double x, double z, double dx, double dz, long seconds) {
		double len = Math.hypot(dx, dz);
		if (len < 1e-3) {
			return false;
		}
		for (Signal s : near) {
			double wx = s.x() + 0.5 - x, wz = s.z() + 0.5 - z;
			if (Math.hypot(wx, wz) > VICINO || Math.abs(dx / len * s.axisX() + dz / len * s.axisZ()) > 0.55 || Math.abs(wx * -s.axisZ() + wz * s.axisX()) > 8) {
				continue; // far, or one walks along that street, or it is another street
			}
			if (SignalPlan.lamp(s, seconds) != Lamp.RED || SignalPlan.lamp(s, seconds + IN_TEMPO) != Lamp.RED) {
				return true;
			}
		}
		return false;
	}

	/** Whether the next step of a citizen goes down on the carriageway at a light that is red for them. */
	static boolean fermo(Level level, BlockPos from, BlockPos next) {
		if (StradaBlock.low(level.getBlockState(from.below())) || StradaBlock.low(level.getBlockState(from)) || !StradaBlock.low(level.getBlockState(next.below())) && !StradaBlock.low(level.getBlockState(next))) {
			return false;
		}
		return attende(TrafficLights.near(from.getX(), from.getZ()), from.getX() + 0.5, from.getZ() + 0.5, next.getX() - from.getX(), next.getZ() - from.getZ(), level.getGameTime() / 20);
	}
}
