package it.trapanimafia.forze;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A mark that goes to and fro on a bar over the hands, to be stopped in the middle (phase 28 [FA-14, FA-19]): the folds of a blanket, the push-ups. Pure but for the words. */
final class Barra {
	static final int LARGA = 21;

	private Barra() {
	}

	/** Where the mark is after so many ticks, when it takes {@code turn} of them to go and come back. */
	static int posto(long ticks, int turn) {
		double t = Math.floorMod(ticks, (long) turn) / (double) turn;
		return (int) Math.round((t < 0.5 ? t * 2 : 2 - t * 2) * (LARGA - 1));
	}

	/** How well it was stopped there: 2 in the middle, 1 near it, 0 elsewhere. */
	static int voto(int at) {
		int off = Math.abs(at - LARGA / 2);
		return off <= 1 ? 2 : off <= 4 ? 1 : 0;
	}

	static Component disegno(int at) {
		MutableComponent out = Component.empty();
		for (int k = 0; k < LARGA; k++) {
			int good = voto(k);
			out.append(Component.literal(k == at ? "█" : "▪").withStyle(k == at ? ChatFormatting.WHITE : good == 2 ? ChatFormatting.GREEN : good == 1 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
		}
		return out;
	}
}
