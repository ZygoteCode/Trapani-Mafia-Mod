package it.trapanimafia.residents.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Ground navigation that passes and opens doors (citizens walk in and out of houses and shops). */
final class CittadinoNavigation extends GroundPathNavigation {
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
}
