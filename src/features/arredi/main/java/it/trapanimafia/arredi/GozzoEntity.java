package it.trapanimafia.arredi;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

/**
 * A gozzo of Trapani (E-57): the fishermen's boat pointed at both ends, five metres of painted planks, rowed. It goes like
 * every boat of the game, only heavier; each colour is a kind of its own, as the woods are for the others.
 */
public final class GozzoEntity extends Boat {
	/** The colours of the hull, in the order of {@link ArrediFeature#GOZZI}; a texture each (tools/gen_arredi_textures.py). */
	public static final String[] COLOURS = {"azzurro", "rosso", "verde", "giallo"};

	GozzoEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> item) {
		super(type, level, item);
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return 0.42; // on the thwarts, not on the bottom
	}

	@Override
	protected int getMaxPassengers() {
		return 3;
	}

	@Override
	public boolean hasEnoughSpaceFor(Entity entity) {
		return entity.getBbWidth() < getBbWidth();
	}
}
