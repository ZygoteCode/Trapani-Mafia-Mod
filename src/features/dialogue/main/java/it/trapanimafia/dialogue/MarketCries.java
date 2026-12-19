package it.trapanimafia.dialogue;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.live.Fair;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Abbanniate: in the morning, fishmongers and greengrocers at work call out their goods when a player walks by, as at
 * the markets of Trapani ("abbanniari", to cry one's wares: docs/studi/CULTURA_SICILIANA.md); whoever has a stall at the weekly
 * market or at a feast (Fair) cries what is on it, as long as it is there. One cry per vendor every half minute at most; the
 * lines are in Sicilian with subtitles.
 */
final class MarketCries {
	/** Game time of each vendor's last cry. */
	private static final Map<UUID, Long> LAST = new HashMap<>();
	static final int PAUSE_TICKS = 20 * 30;
	static int cries;

	private MarketCries() {
	}

	static void tick(ServerLevel city) {
		if (city.getGameTime() % 40 != 11) {
			return;
		}
		double hour = RoutinePlanner.hour(city.getOverworldClockTime());
		boolean morning = hour >= 7 && hour < 13.5;
		long now = city.getGameTime();
		for (ServerPlayer p : city.players()) {
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(14), x -> !x.speaking())) {
				Resident r = e.resident();
				if (r == null || r.activity != Activity.WORK) {
					continue;
				}
				Fair.Stall stall = r.onDuty && e.inPlace() ? Fair.stall(r.targetX, r.targetZ) : null;
				String topic = stall != null ? topic(stall.goods()) : morning && !r.onDuty ? topic(r.profession()) : null;
				if (topic == null || now - LAST.getOrDefault(r.id(), Long.MIN_VALUE / 2) < PAUSE_TICKS) {
					continue;
				}
				LAST.put(r.id(), now);
				if (Dialogue.say(e, r, null, topic, null).isPresent()) {
					cries++;
				}
				break; // one voice at a time near each player
			}
		}
	}

	/** The cries for what is on a stall. */
	static String topic(String goods) {
		return switch (goods) {
			case "frutta", "verdura" -> "abbanniata_frutta";
			case "pesce" -> "abbanniata_pisci";
			case "formaggi", "olive" -> "abbanniata_tumazzu";
			case "dolciumi", "calia" -> "abbanniata_calia";
			case "casalinghi", "giocattoli" -> "abbanniata_casa";
			default -> "abbanniata_robba";
		};
	}

	/** The cries of a trade, or null for trades that do not cry their wares. */
	static String topic(Profession p) {
		return switch (p) {
			case PESCIVENDOLO -> "abbanniata_pisci";
			case FRUTTIVENDOLO -> "abbanniata_frutta";
			default -> null;
		};
	}
}
