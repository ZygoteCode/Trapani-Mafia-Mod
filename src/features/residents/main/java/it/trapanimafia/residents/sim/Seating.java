package it.trapanimafia.residents.sim;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.SeatEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has which place inside the shops, the offices and the churches ({@link Premises}): who works there gets one behind the
 * counter, who comes one of the chairs or a place before it; nobody two, and no two the same. And how one sits down, citizen or
 * player: on an invisible seat as high as the piece of furniture says.
 */
public final class Seating {
	private static final Map<Premises.Spot, UUID> TAKEN = new HashMap<>();
	/** The post of somebody who has a desk of their own in a place: nobody else takes it. */
	public record Desk(UUID who, Premises.Spot spot) {
	}

	private static final List<java.util.function.Function<Premises.Place, Desk>> DESKS = new java.util.concurrent.CopyOnWriteArrayList<>();
	/** The hips of a sitting body over its feet, for a citizen of one metre and eighty. */
	private static final double HIPS = 0.58;

	private Seating() {
	}

	/** Tells who has a desk of their own in a place, or null for the places it knows nothing about. */
	public static void desk(java.util.function.Function<Premises.Place, Desk> whose) {
		DESKS.add(whose);
	}

	/** Whether an activity has its own place: at a counter, at a table, on a bench, on the chair before the door. */
	public static boolean placed(Activity a) {
		return switch (a) {
			case WORK, SCHOOL, BAR, CHURCH, MARKET, RESTAURANT, FRESCO, MARE -> true;
			default -> false;
		};
	}

	/**
	 * Reserves one of the free places of a gathering in the open within some blocks of a point, one of the nearest; null when there
	 * is none.
	 */
	public static Premises.Spot near(Premises.Place place, UUID who, Activity activity, RandomSource random, double x, double z, double within) {
		leave(who);
		List<Premises.Spot> free = new ArrayList<>();
		for (Premises.Spot s : activity == Activity.WORK ? place.posts() : place.guests()) {
			if (!TAKEN.containsKey(s) && Math.hypot(s.x() + 0.5 - x, s.z() + 0.5 - z) <= within) {
				free.add(s);
			}
		}
		if (free.isEmpty()) {
			return null;
		}
		free.sort(java.util.Comparator.comparingDouble(s -> Math.hypot(s.x() + 0.5 - x, s.z() + 0.5 - z)));
		Premises.Spot s = free.get(random.nextInt(Math.min(free.size(), within > 30 ? free.size() : 9)));
		TAKEN.put(s, who);
		return s;
	}

	/** Reserves a free place for a citizen, or returns null when there is none. */
	public static Premises.Spot take(Premises.Place place, UUID who, Activity activity, RandomSource random) {
		leave(who);
		List<Premises.Spot> free = new ArrayList<>();
		if (activity == Activity.WORK) {
			Desk kept = null;
			for (java.util.function.Function<Premises.Place, Desk> whose : DESKS) {
				kept = kept == null ? whose.apply(place) : kept;
			}
			if (kept != null && kept.who().equals(who) && !TAKEN.containsKey(kept.spot())) {
				TAKEN.put(kept.spot(), who);
				return kept.spot();
			}
			for (Premises.Spot s : place.posts()) {
				if (!TAKEN.containsKey(s) && (kept == null || !kept.spot().equals(s))) {
					TAKEN.put(s, who);
					return s; // the first post is the one behind the counter
				}
			}
			return null;
		}
		boolean sits = activity == Activity.FRESCO || activity != Activity.MARKET && random.nextInt(4) != 0;
		for (int round = 0; round < 2 && free.isEmpty(); round++) {
			for (Premises.Spot s : place.guests()) {
				if (s.seat() == (sits == (round == 0)) && !TAKEN.containsKey(s)) {
					free.add(s);
				}
			}
		}
		if (free.isEmpty()) {
			return null;
		}
		Premises.Spot s = free.get(random.nextInt(free.size()));
		TAKEN.put(s, who);
		return s;
	}

	public static void leave(UUID who) {
		TAKEN.values().removeIf(who::equals);
	}

	public static void clear() {
		TAKEN.clear();
	}

	/** Who has a place, or null. */
	public static UUID chi(Premises.Spot s) {
		return TAKEN.get(s);
	}

	/** A column where one can appear to take a place: the place itself, or one beside the chair. */
	public static BlockPos beside(ServerLevel city, Premises.Spot s) {
		BlockPos at = new BlockPos(s.x(), s.y(), s.z());
		// behind the counter of a hut of Christmas there is just room for one; and the boards of a stage bear people, though one sees through under them
		if (!s.seat() && (PopulationDirector.walkable(city, at) || city.getBlockState(at.below()).isFaceSturdy(city, at.below(), Direction.UP) || it.trapanimafia.world.StradaBlock.low(city.getBlockState(at.below()))
				&& city.noCollision(new AABB(at.getX() + 0.2, at.getY() + 0.01, at.getZ() + 0.2, at.getX() + 0.8, at.getY() + 1.8, at.getZ() + 0.8)))) {
			return at;
		}
		Vec3 off = standUp(city, at, s.yaw());
		return off == null ? null : BlockPos.containing(off);
	}

	// ------------------------------------------------------------------ sitting down

	/** Where one stands up from a chair: before it, or beside it and behind it where there is a table; null where it is shut in. */
	private static Vec3 standUp(ServerLevel level, BlockPos chair, float yaw) {
		Direction ahead = Direction.fromYRot(yaw);
		for (Direction d : new Direction[] {ahead, ahead.getClockWise(), ahead.getCounterClockWise(), ahead.getOpposite()}) {
			BlockPos at = chair.relative(d);
			if (it.trapanimafia.world.Arrivo.ce(level, at) && PopulationDirector.walkable(level, at)) {
				return Vec3.atBottomCenterOf(at);
			}
		}
		return null;
	}

	/** How high one sits on a block, 0 where one cannot. */
	public static double height(BlockState state) {
		return ArrediInterni.seat(state.getBlock());
	}

	/** Seats somebody on a piece of furniture; false where it is no seat, or somebody has it. */
	public static boolean sit(ServerLevel level, BlockPos at, LivingEntity who, double hips) {
		BlockState state = level.getBlockState(at);
		double high = height(state);
		if (high <= 0 || who.isPassenger() || !level.getEntitiesOfClass(SeatEntity.class, new AABB(at).inflate(0.1, 0.6, 0.1), e -> e.isVehicle() && e.blockPosition().getX() == at.getX() && e.blockPosition().getZ() == at.getZ()).isEmpty()) {
			return false;
		}
		float yaw = state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING).toYRot() : who.getYRot();
		SeatEntity seat = ResidentsFeature.SEAT.create(level, EntitySpawnReason.TRIGGERED);
		if (seat == null) {
			return false;
		}
		Vec3 off = standUp(level, at, yaw);
		Direction ahead = Direction.fromYRot(yaw);
		seat.snapTo(at.getX() + 0.5 + ahead.getStepX() * 0.08, at.getY() + high - hips, at.getZ() + 0.5 + ahead.getStepZ() * 0.08, yaw, 0f);
		seat.setStandUpAt(off == null ? who.position() : off);
		level.addFreshEntity(seat);
		if (!who.startRiding(seat, true, true)) {
			seat.discard();
			return false;
		}
		who.setYRot(yaw);
		who.setYBodyRot(yaw);
		who.setYHeadRot(yaw);
		return true;
	}

	/** The hips of a citizen over its feet. */
	public static double hips(double scale) {
		return HIPS * scale;
	}

	/** A click with an empty hand on a chair, a bench, a bed of a cell: the player sits down; crouching gets up again. */
	public static InteractionResult click(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos at = hit.getBlockPos();
		if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive() || player.isSpectator() || player.isPassenger() || height(level.getBlockState(at)) <= 0
				|| player.getMainHandItem().getItem() instanceof BlockItem || player.distanceToSqr(Vec3.atCenterOf(at)) > 9) {
			return InteractionResult.PASS;
		}
		if (!level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			// the game hangs a riding player by a point at 0.6 over the feet: the seat is as much higher as the hips are over it
			return sit(server, at, player, 0.1) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS;
	}
}
