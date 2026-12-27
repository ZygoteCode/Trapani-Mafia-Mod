package it.trapanimafia.usi;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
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

import java.util.function.Predicate;

/**
 * What one does with the furniture of the town (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, the column of the interactions): a click on a piece, standing, answers as the thing would: the counter calls who
 * serves, the machine makes a coffee, the cards are dealt. Crouching, or with a block in hand, the piece is only a block.
 */
public final class Usi {
	/** What a piece does ({@link Tocco}). */
	public interface Uso extends Tocco.Uso {
	}

	private static final Identifier FIRST = TrapaniIds.id("usi");
	/** Who else receives at a desk by a door ({@code banco_piantone}), for the features that come after this one: the fire brigade. The first that answers has answered. */
	public static final java.util.List<Uso> BANCO = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Who else has something to do at the window of a town hall, when it is one's turn: the papers of an enterprise (phase 25 [IT-35]). The first that answers has answered. */
	public static final java.util.List<Predicate<ServerPlayer>> COMUNE = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Who else receives at a window, when it is one's turn: the licences at the Questura (phase 29 [AR-10]). The first that answers has answered. */
	public static final java.util.List<Uso> SPORTELLO = new java.util.concurrent.CopyOnWriteArrayList<>();
	/** Who is behind a window for a reason of their own, and not because it is where they work. */
	public static final java.util.List<Predicate<CittadinoEntity>> AL_LAVORO = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Who runs the numbers where there is a real queue (phase 32 [AD-8]): asked before the machine that calls one after a while. */
	public interface Numeri {
		/** The machine is touched. @return false where the office has no queue of its own */
		boolean numero(ServerPlayer p, ServerLevel level, BlockPos machine);

		/** One comes to a window. */
		Turno turno(ServerPlayer p, ServerLevel level, BlockPos window);

		boolean inFila(ServerPlayer p);

		/** Whether it is one's turn: then the number is done with. */
		boolean tocca(ServerPlayer p);
	}

	/** At a window: no queue of its own here, no number, one has to wait, it is one's turn. */
	public enum Turno {
		ALTROVE, SENZA, ASPETTA, MIO
	}

	public static volatile Numeri numeri;

	private Usi() {
	}

	/** Whether somebody has a number that has been called: then it is their turn, and the number is done with. */
	public static boolean tocca(ServerPlayer p) {
		return Banchi.tocca(p);
	}

	/** Whether somebody has a number and waits. */
	public static boolean inFila(ServerPlayer p) {
		return Banchi.inFila(p);
	}

	/** The cash window opened by who is behind it, and not by a click on the glass (phase 32). */
	public static void contanti(ServerPlayer p, BlockPos where) {
		Banchi.contanti(p, where);
	}

	/** Gives some pieces their use; a name that ends with "*" is for all those that begin so. */
	public static void on(Uso uso, String... pieces) {
		Tocco.on(uso, pieces);
	}

	static java.util.Set<String> pieces() {
		return Tocco.pieces();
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
		Tocco.Uso uso = id.getNamespace().equals(TrapaniMafiaMod.MOD_ID) ? Tocco.of(id.getPath()) : null;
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
		Tocco.Uso uso = Tocco.of(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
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
