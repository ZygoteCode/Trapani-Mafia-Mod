package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * The door of the lift on a landing: a click takes one to the next door over it, a click while crouching to the one below; from
 * the last floor up it goes back to the ground. The doors of a lift are those in the same column that look the same way.
 */
public final class AscensoreBlock extends MultiArredoBlock {
	/** How far over or under a door the shaft is looked through. */
	private static final int SHAFT = 80;

	private AscensoreBlock(Properties properties, int[][] offsets, VoxelShape[] north, VoxelShape[] open, SoundEvent openSound, SoundEvent closeSound) {
		super(properties, offsets, north, open, openSound, closeSound);
	}

	public static MultiArredoBlock create(Properties properties, int[][] offsets, VoxelShape... north) {
		return build(AscensoreBlock::new, properties, offsets, north, null, null, null);
	}

	/** The heights of the doors of the shaft a door is in, from the ground up. */
	public List<Integer> floors(Level level, BlockPos door, Direction facing) {
		List<Integer> out = new ArrayList<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = Math.max(level.getMinY(), door.getY() - SHAFT); y <= Math.min(level.getMaxY(), door.getY() + SHAFT); y++) {
			BlockState state = level.getBlockState(at.set(door.getX(), y, door.getZ()));
			if (state.is(this) && state.getValue(partProperty()) == 0 && state.getValue(FACING) == facing) {
				out.add(y);
			}
		}
		return out;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(player instanceof ServerPlayer rider)) {
			return InteractionResult.SUCCESS;
		}
		long clock = level.getServer().overworld().getOverworldClockTime();
		if (it.trapanimafia.core.Corrente.manca(pos.getX(), pos.getZ(), it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock))) {
			rider.sendSystemMessage(Component.translatable("message.trapani_mafia.ascensore.corrente"), true);
			return InteractionResult.SUCCESS;
		}
		Direction facing = state.getValue(FACING);
		BlockPos door = origin(pos, state);
		List<Integer> floors = floors(level, door, facing);
		int here = floors.indexOf(door.getY()), to = player.isSecondaryUseActive() ? here - 1 : here + 1 < floors.size() ? here + 1 : 0;
		if (to < 0 || to == here) {
			rider.sendSystemMessage(Component.translatable("message.trapani_mafia.ascensore.fermo"), true);
			return InteractionResult.SUCCESS;
		}
		// the landings are alike: one gets out where one got in, or else before the door
		double dy = floors.get(to) - door.getY(), x = player.getX(), z = player.getZ();
		if (!level.noCollision(player, player.getBoundingBox().move(0, dy, 0)) || player.distanceToSqr(door.getX() + 0.5, door.getY(), door.getZ() + 0.5) > 16) {
			x = door.getX() + 0.5;
			z = door.getZ() + 0.5;
		}
		level.playSound(null, door, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5f, 1.2f);
		rider.teleportTo(x, floors.get(to), z);
		level.playSound(null, door.atY(floors.get(to)), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5f, 0.9f);
		rider.sendSystemMessage(to == 0 ? Component.translatable("message.trapani_mafia.ascensore.terra") : Component.translatable("message.trapani_mafia.ascensore.piano", to), true);
		return InteractionResult.SUCCESS;
	}
}
