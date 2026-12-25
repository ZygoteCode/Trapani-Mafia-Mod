package it.trapanimafia.world;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Tempo;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * What the months do to the green of Trapani (phase 14 [TF-13, TF-25]): the grass that comes up with the rains of November and is straw in July, the coral trees pruned in the winter, in flower in the
 * spring, the oranges on the trees until April, then their white flowers. Nothing of it is written in the world: the client draws a leaf in the place of another, and a colour in the place of another,
 * by the day of the calendar. The fields change by themselves ({@link ColturaBlock}). Pure.
 */
public final class Stagioni {
	/** How green the grass is in each month, from straw (0) to the green of February (1). */
	private static final double[] VERDE = {0.92, 1, 1, 0.95, 0.62, 0.25, 0.06, 0, 0.12, 0.42, 0.7, 0.85};
	/** The green of the winter and the straw of the summer. */
	private static final int PRATO = 0x7DA445, PAGLIA = 0xBCAB6B;
	/** The green at which a biome has the colour that is written in it: that of the end of May. */
	private static final double COMEE = 0.45;
	/** In how many steps the colour changes: at each the land is drawn anew. */
	private static final int PASSI = 8;

	private Stagioni() {
	}

	/** How green the grass is on a day, between one month and the next, in steps. */
	public static double verde(long day) {
		int c = CityCalendar.cycleDay(day);
		double here = VERDE[Tempo.mese(day) - 1], next = VERDE[Tempo.mese(day + 1) - 1];
		return Math.round((c == CityCalendar.CYCLE - 1 ? here : here * 0.6 + next * 0.4) * PASSI) / (double) PASSI;
	}

	/** The colour of the grass of a biome on a day as green as that. */
	public static int erba(int colour, double verde) {
		return verde >= COMEE ? mescola(colour, PRATO, (verde - COMEE) / (1 - COMEE) * 0.85) : mescola(colour, PAGLIA, (COMEE - verde) / COMEE * 0.8);
	}

	private static int mescola(int a, int b, double t) {
		int out = a & 0xFF000000;
		for (int shift = 0; shift <= 16; shift += 8) {
			int from = a >> shift & 255, to = b >> shift & 255;
			out |= (int) Math.round(from + (to - from) * t) << shift;
		}
		return out;
	}

	/** The leaves one sees in a month in the place of those of the ground; only those that change. */
	public static Map<Block, Block> foglie(int month) {
		Map<Block, Block> out = new IdentityHashMap<>();
		if (month == 12 || month <= 2) {
			out.put(Verde.FOGLIE_ERITRINA, Verde.FOGLIE_ERITRINA_POTATA);
		} else if (month >= 8) {
			out.put(Verde.FOGLIE_ERITRINA, Verde.FOGLIE_ERITRINA_VERDE);
		}
		if (month >= 10 || month <= 4) {
			out.put(Verde.FOGLIE_OLEANDRO, Verde.FOGLIE_OLEANDRO_VERDE);
		}
		if (month == 4 || month == 5) {
			out.put(Verde.FOGLIE_AGRUMI, Verde.FOGLIE_AGRUMI_ZAGARA);
		} else if (month >= 6 && month <= 10) {
			out.put(Verde.FOGLIE_AGRUMI, Verde.FOGLIE_AGRUMI_VERDI);
		}
		return out;
	}

	/** A leaf as it is drawn: the state of the other block, with the same water and the same distance from its trunk. */
	public static BlockState mostra(BlockState state, Map<Block, Block> month) {
		Block other = month.get(state.getBlock());
		return other == null ? state : other.defaultBlockState().setValue(LeavesBlock.DISTANCE, state.getValue(LeavesBlock.DISTANCE)).setValue(LeavesBlock.PERSISTENT, state.getValue(LeavesBlock.PERSISTENT))
				.setValue(LeavesBlock.WATERLOGGED, state.getValue(LeavesBlock.WATERLOGGED));
	}

	/**
	 * What the season and the wind do to the colour of the sky, as three factors for red, green and blue: paler and greyer in the winter, washed out by the heat of July, deep and clean when the
	 * tramontana or the maestrale has swept it. The scirocco has its own sand ({@code Atmosphere}).
	 */
	public static float[] cielo(long day) {
		float[] out = switch (Tempo.stagione(day)) {
			case INVERNO -> new float[] {1.12f, 1.02f, 0.93f};
			case PRIMAVERA -> new float[] {0.97f, 1, 1};
			case ESTATE -> new float[] {1.1f, 1.05f, 0.99f};
			case AUTUNNO -> new float[] {1.05f, 1, 0.96f};
		};
		if (CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
			out[0] *= 0.82f;
			out[1] *= 0.95f;
			out[2] *= 1.03f;
		}
		return out;
	}
}
