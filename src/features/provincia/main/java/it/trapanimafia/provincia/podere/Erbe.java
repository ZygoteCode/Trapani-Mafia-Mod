package it.trapanimafia.provincia.podere;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What grows by itself at the edge of the towns (phase 25 [IT-21]): the fennel in the spring, the oregano when the summer begins. Some tufts round every piece of bare land; one takes a handful, leaves the
 * root, and after a week there is some more. Server thread.
 */
public final class Erbe {
	private static final DelMondo<Map<String, Long>> COLTE = new DelMondo<>("erbe_colte", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());

	private Erbe() {
	}

	static void register() {
		SetUps.register((day, x0, z0, side) -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			for (Appezzamento a : Appezzamento.tutti()) {
				if (a.x() >= x0 - 80 && a.x() < x0 + side + 80 && a.z() >= z0 - 80 && a.z() < z0 + side + 80) {
					Campo.ciuffi(a, day, COLTE.noto()).stream().filter(s -> s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).forEach(out::add);
				}
			}
			return out;
		});
		Usi.on(Erbe::coglie, "origano_selvatico", "finocchietto_selvatico");
	}

	public static boolean coglie(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		for (Appezzamento a : Appezzamento.tutti()) {
			if (Math.hypot(a.x() - pos.getX(), a.z() - pos.getZ()) > 90) {
				continue;
			}
			for (String herb : List.of("origano", "finocchietto")) {
				for (int k = 0; k < Campo.CIUFFI; k++) {
					String id = Campo.nome(a, herb, k);
					if (pos.equals(SetUps.posto(id))) {
						Map<String, Long> all = new HashMap<>(COLTE.di(city.getServer()));
						all.values().removeIf(d -> day - d > Campo.TORNA);
						all.put(id, day);
						COLTE.salva(city.getServer(), Map.copyOf(all));
						Raccolti.miei(p, herb, Campo.MANCIATA);
						city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
						p.sendOverlayMessage(Component.translatable("trapani_mafia.erbe." + herb));
						SetUps.again();
						return true;
					}
				}
			}
		}
		return false;
	}
}
