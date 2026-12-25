package it.trapanimafia.residents.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Ground navigation that passes and opens doors (citizens walk in and out of houses and shops), and waits on the kerb for the green. */
final class CittadinoNavigation extends GroundPathNavigation {
	/** How long one waits at the most before going all the same, in ticks: a whole round of the lights. */
	private static final int ATTESA = 20 * 42;
	private boolean waits;
	private int since;

	CittadinoNavigation(Mob mob, Level level) {
		super(mob, level);
		setMaxVisitedNodesMultiplier(2.0f);
	}

	@Override
	protected PathFinder createPathFinder(int maxNodes) {
		this.nodeEvaluator = new WalkNodeEvaluator();
		this.nodeEvaluator.setCanPassDoors(true);
		this.nodeEvaluator.setCanOpenDoors(true);
		this.nodeEvaluator.setCanFloat(true);
		return new PathFinder(this.nodeEvaluator, maxNodes);
	}

	@Override
	public void tick() {
		if (rosso()) {
			since++;
			mob.getMoveControl().setWait();
			mob.setSpeed(0);
			mob.setZza(0);
			return;
		}
		if (!waits) {
			since = 0;
		}
		super.tick();
	}

	/** Whether one stands on the kerb and the light is red: looked at twice a second, only by who walks on their own business. */
	private boolean rosso() {
		if (path == null || path.isDone() || !(mob instanceof CittadinoEntity c) || c.panicTicks > 0 || c.occasion() != null || c.following() != null || since > ATTESA) {
			return waits = false;
		}
		if (mob.tickCount % 10 == 3 || waits && mob.tickCount % 5 == 0) {
			BlockPos from = mob.blockPosition();
			waits = false;
			for (int k = 0; k < 2 && !waits && path.getNextNodeIndex() + k < path.getNodeCount(); k++) {
				waits = CittadinoEntity.semaforo.fermo(mob.level(), from, path.getNodePos(path.getNextNodeIndex() + k));
			}
		}
		return waits;
	}
}
