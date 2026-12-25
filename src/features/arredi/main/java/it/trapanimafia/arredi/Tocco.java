package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** What a piece of furniture answers to a click: written here by whoever puts it in the town, read by the feature of the uses, which listens to the clicks. */
public final class Tocco {
	@FunctionalInterface
	public interface Uso {
		/** What happens, on the server. False when the piece has nothing to answer this time, and the click goes on to who else wants it. */
		boolean use(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state);
	}

	private static final Map<String, Uso> PIECES = new HashMap<>();

	private Tocco() {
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
	public static Uso of(String piece) {
		Uso own = PIECES.get(piece);
		for (int cut = piece.lastIndexOf('_'); own == null && cut > 0; cut = piece.lastIndexOf('_', cut - 1)) {
			own = PIECES.get(piece.substring(0, cut + 1) + "*");
		}
		return own;
	}

	public static Set<String> pieces() {
		return Collections.unmodifiableSet(PIECES.keySet());
	}
}
