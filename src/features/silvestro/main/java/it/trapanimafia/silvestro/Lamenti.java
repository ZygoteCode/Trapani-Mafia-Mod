package it.trapanimafia.silvestro;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.silvestro.Bilancio.Che;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Those who cannot stand it (phase 31 [CB-21]): somebody old at a railing says what they think, and when it was a player who made the noise, they say it to them. One can say that they are right, or that it is only once a year, or call the
 * Polizia Municipale oneself. The calls are counted, for the paper of the morning. Server thread.
 */
final class Lamenti {
	private static final String T = "trapani_mafia.silvestro.lamenti.";
	private static final Map<UUID, Long> RISPOSTO = new HashMap<>();

	private Lamenti() {
	}

	static void clear() {
		RISPOSTO.clear();
	}

	static void register() {
		Botti.quandoScoppia(Lamenti::scoppia);
	}

	private static void scoppia(ServerLevel city, Vec3 at, int loud, @Nullable ServerPlayer by) {
		if (!Balconata.lamento(city, at.x, at.z, loud)) {
			return;
		}
		Bilancio.segna(city.getServer(), it.trapanimafia.core.CityCalendar.day(city.getOverworldClockTime()), Che.TELEFONATA, 1);
		if (by == null || city.getGameTime() - RISPOSTO.getOrDefault(by.getUUID(), -99_999L) < 1_600) {
			return;
		}
		RISPOSTO.put(by.getUUID(), city.getGameTime());
		Scelte.chiedi(by, Component.translatable(T + "titolo"), Component.translatable(T + "testo"), List.of(new Scelte.Opzione(Component.translatable(T + "ragione"), p -> {
			Annali.stima(p, 2);
			p.sendSystemMessage(Component.translatable(T + "ragione.dice").withStyle(ChatFormatting.GREEN));
		}), new Scelte.Opzione(Component.translatable(T + "anno"), p -> {
			Annali.stima(p, -1);
			p.sendSystemMessage(Component.translatable(T + "anno.dice").withStyle(ChatFormatting.YELLOW));
		})));
	}
}
