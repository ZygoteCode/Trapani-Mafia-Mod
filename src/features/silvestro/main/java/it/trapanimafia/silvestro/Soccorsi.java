package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.provincia.pompieri.Pompieri;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;

/**
 * The bins that catch fire that night (phase 31 [CB-32]): somebody has thrown something in one that was not out yet; there is smoke, and one calls the fire brigade. It is never what a player has lit, and nothing burns but the bin. The
 * ambulance in the square is that of the feasts of the health service ({@code voce.json}). Server thread.
 */
final class Soccorsi {
	/** About when, in hours from midnight. */
	private static final double[] ORE = {-0.65, 0.5, 1.45};
	private static final Set<String> FATTI = new HashSet<>();

	private Soccorsi() {
	}

	static void clear() {
		FATTI.clear();
	}

	/** When the k-th of a year is. Pure. */
	static double ora(long year, int k) {
		return ORE[k] + Math.floorMod(CityHash.mix(year * 31 + k), 100L) / 100.0 * 0.3;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (Double.isNaN(h) || Esposti.tranquilla() || city.players().isEmpty()) {
			return;
		}
		long year = Diario.anno(day);
		for (int k = 0; k < ORE.length; k++) {
			String name = year + "/" + k;
			if (h < ora(year, k) || h > ora(year, k) + 0.4 || FATTI.contains(name)) {
				continue;
			}
			ServerPlayer p = city.players().get(city.getRandom().nextInt(city.players().size()));
			if (Pompieri.principio(city, p)) {
				FATTI.add(name);
				p.sendSystemMessage(Component.translatable("trapani_mafia.silvestro.cassonetto").withStyle(ChatFormatting.YELLOW));
			}
		}
	}
}
