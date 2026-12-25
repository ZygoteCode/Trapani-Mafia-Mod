package it.trapanimafia.usi;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What one does with the furniture of the town (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, the column of the interactions): a click on a piece, standing, answers as the thing would: the counter calls who
 * serves, the machine makes a coffee, the cards are dealt. Crouching, or with a block in hand, the piece is only a block.
 */
public final class Usi {
	@FunctionalInterface
	public interface Uso {
		/** What happens, on the server. False when the piece has nothing to answer this time, and the click goes on to who else wants it. */
		boolean use(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state);
	}

	private static final Identifier FIRST = TrapaniIds.id("usi");
	/** Who else receives at a desk by a door ({@code banco_piantone}), for the features that come after this one: the fire brigade. The first that answers has answered. */
	public static final java.util.List<Uso> BANCO = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final Map<String, Uso> PIECES = new HashMap<>();

	private Usi() {
	}

	/** Gives some pieces their use; a name that ends with "*" is for all those that begin so. */
	public static void on(Uso uso, String... pieces) {
		for (String piece : pieces) {
			if (PIECES.put(piece, uso) != null) {
				throw new IllegalStateException("two uses for " + piece);
			}
		}
	}

	/** The use of a piece, or null. */
	static Uso of(String piece) {
		Uso own = PIECES.get(piece);
		for (int cut = piece.lastIndexOf('_'); own == null && cut > 0; cut = piece.lastIndexOf('_', cut - 1)) {
			own = PIECES.get(piece.substring(0, cut + 1) + "*");
		}
		return own;
	}

	static java.util.Set<String> pieces() {
		return java.util.Collections.unmodifiableSet(PIECES.keySet());
	}

	static void register() {
		// before the chairs and the blocks themselves: the barber's chair is both
		UseBlockCallback.EVENT.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
		UseBlockCallback.EVENT.register(FIRST, Usi::click);
	}

	private static InteractionResult click(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive() || player.isSpectator() || player.getMainHandItem().getItem() instanceof BlockItem) {
			return InteractionResult.PASS;
		}
		BlockState state = level.getBlockState(hit.getBlockPos());
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		Uso uso = id.getNamespace().equals(TrapaniMafiaMod.MOD_ID) ? of(id.getPath()) : null;
		if (uso == null) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer p)) {
			return InteractionResult.SUCCESS; // the server decides; here it only matters that what is in the hand is not eaten, or thrown, meanwhile
		}
		return uso.use(p, p.level(), hit.getBlockPos(), state) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}

	/** Uses a piece as a click on it would (the autotest). False when it has no use, or does not answer now. */
	public static boolean use(ServerPlayer p, BlockPos pos) {
		BlockState state = p.level().getBlockState(pos);
		Uso uso = of(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
		return uso != null && uso.use(p, p.level(), pos, state);
	}

	// ------------------------------------------------------------------ for the uses

	/** The nearest citizen about a piece who can help, or null. */
	static CittadinoEntity near(ServerLevel level, BlockPos pos, double within, Predicate<CittadinoEntity> who) {
		CittadinoEntity best = null;
		for (CittadinoEntity e : level.getEntitiesOfClass(CittadinoEntity.class, new AABB(pos).inflate(within, 3, within), who)) {
			if (best == null || e.distanceToSqr(Vec3.atCenterOf(pos)) < best.distanceToSqr(Vec3.atCenterOf(pos))) {
				best = e;
			}
		}
		return best;
	}

	static void tell(ServerPlayer p, String key, Object... args) {
		p.sendOverlayMessage(Component.translatable("trapani_mafia.usi." + key, args));
	}
}
