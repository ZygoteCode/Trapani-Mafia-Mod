package it.trapanimafia.missions.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.client.Navigator;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** The way to the goal of a mission (the navigator), the phone's "Missioni" app and the goals on the maps. */
public final class MissionsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		GameplayAutotest.register();
		Navigator.register(MissionsClient::goal);
		PhoneApps.register(new MissionsApp());
		PhoneApps.registerGoals(() -> {
			List<PhoneApps.Marker> out = new ArrayList<>();
			Mission.Log log = log();
			if (log != null) {
				for (Mission m : log.active()) {
					out.add(new PhoneApps.Marker(m.targetX(), m.targetZ(), 0xFFFFC107, m.template()));
				}
			}
			return out;
		});
	}

	static Mission.Log log() {
		var p = Minecraft.getInstance().player;
		return p == null ? null : p.getAttached(MissionsFeature.MISSIONS);
	}

	private static Mission led;
	private static Navigator.Goal goal;

	/** The goal of the first mission, with its address: the navigator leads there while the player has not chosen another place. */
	private static Navigator.Goal goal() {
		Mission.Log log = log();
		if (log == null || log.active().isEmpty()) {
			led = null;
			return goal = null;
		}
		Mission m = log.active().getFirst();
		if (!m.equals(led)) {
			led = m;
			CityRepository.Loaded city = CityRepository.get();
			CityPlaces.Here here = city == null ? null : CityPlaces.describe(city, m.targetX() + 0.5, m.targetZ() + 0.5);
			Component where = here == null || here.street() == null ? Component.translatable("trapani_mafia.mission.goal")
					: here.number() == null ? Component.literal(here.street()) : Component.translatable("trapani_mafia.hud.street_number", here.street(), here.number());
			goal = new Navigator.Goal(m.title(), where, m.targetX(), m.targetZ(), 0xFFFFC107, 3, null);
		}
		return goal;
	}

	static final class MissionsApp implements PhoneApps.App {
		public String id() { return "missioni"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.missions"); }
		public int color() { return 0xFFE08E0B; }
		public String glyph() { return "!"; }
		public int order() { return 15; }

		@Override
		public int badge() {
			Mission.Log log = log();
			return log == null ? 0 : log.active().size();
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			Mission.Log log = log();
			int start = y;
			if (log == null || log.active().isEmpty()) {
				Talianu.text(g, font, Component.translatable("trapani_mafia.mission.none"), x, y, 0xFF6B7380, false);
				y += 14;
			} else {
				for (Mission m : log.active()) {
					Talianu.text(g, font, m.title().withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
					y += 11;
					// with the Sicilian language: the Italian on hover, or under the Sicilian with the IT chip
					y += Talianu.wrap(g, font, m.stageText(), x, y, w, 0xFF4A5260, 0xFF6B7380);
					if (m.reward() > 0) {
						Talianu.text(g, font, Component.translatable("trapani_mafia.mission.reward", it.trapanimafia.economy.Money.format(m.reward())),
								x, y, 0xFF2E9E5B, false);
						y += 10;
					}
					g.fill(x, y + 3, x + w, y + 4, 0xFFDDD6C8);
					y += 8;
				}
			}
			if (log != null) {
				Talianu.text(g, font, Component.translatable("trapani_mafia.mission.history", log.history().size()), x, y + 4, 0xFF6B7380, false);
				y += 16;
			}
			return y - start;
		}
	}
}
