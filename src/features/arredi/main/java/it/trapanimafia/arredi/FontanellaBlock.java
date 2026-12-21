package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The drinking fountain of the squares (E-13): one drinks from it, or fills a bottle or a bucket. Some of those that OpenStreetMap has
 * in Trapani give water every other day ("a giorni alterni"): {@link #TURNI}, and on the days without one finds it dry.
 */
public final class FontanellaBlock extends ArredoBlock {
	/** Whether it has water every other day only. */
	public static final BooleanProperty TURNI = BooleanProperty.create("turni");

	public FontanellaBlock(Properties properties, VoxelShape north) {
		super(properties, north);
		registerDefaultState(defaultBlockState().setValue(TURNI, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TURNI);
	}

	/** Whether the fountains of a place are dry now, because its town has the water by turns (phase 20 [PV-14]); both sides. */
	@FunctionalInterface
	public interface Secca {
		boolean at(double x, double z, long clock);
	}

	public static volatile Secca secca = (x, z, clock) -> false;

	/** Whether there is water on a day. */
	public static boolean flows(BlockState state, long day) {
		return !state.getValue(TURNI) || Math.floorMod(day, 2L) == 0;
	}

	private static boolean flows(BlockState state, Level level, BlockPos pos) {
		return flows(state, day(level)) && !secca.at(pos.getX(), pos.getZ(), level.getOverworldClockTime());
	}

	private static long day(Level level) {
		return it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime());
	}

	private static boolean dry(BlockState state, Level level, BlockPos pos, Player player) {
		if (flows(state, level, pos)) {
			return false;
		}
		if (player instanceof ServerPlayer reader) {
			reader.sendOverlayMessage(Component.translatable("trapani_mafia.fontanella.dry"));
		}
		return true;
	}

	private static void run(Level level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.7f, 1.2f);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		boolean bottle = stack.is(Items.GLASS_BOTTLE);
		if (!bottle && !stack.is(Items.BUCKET)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (!dry(state, level, pos, player) && !level.isClientSide()) {
			ItemStack full = bottle ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(Items.WATER_BUCKET);
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, full));
			run(level, pos, bottle ? SoundEvents.BOTTLE_FILL : SoundEvents.BUCKET_FILL);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!dry(state, level, pos, player) && player instanceof ServerPlayer drinker) {
			run(level, pos, SoundEvents.GENERIC_DRINK.value());
			drinker.clearFire();
			drinker.sendOverlayMessage(Component.translatable("trapani_mafia.fontanella.drink"));
		}
		return InteractionResult.SUCCESS;
	}

	/** The tap that never shuts well. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(3) == 0 && flows(state, level, pos)) {
			Direction facing = state.getValue(FACING);
			double[] at = FontanaBlock.turned(facing, 0.5, 3.6 / 16);
			level.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + at[0], pos.getY() + 9.6 / 16, pos.getZ() + at[1], 0, 0, 0);
		}
	}
}
