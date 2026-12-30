package it.trapanimafia.world.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.client.RiparoClient;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Where am I: a small panel in the top left corner with the street and the nearest house number, the neighbourhood
 * and whether it is the comune of Trapani, and the place (monument, shop with its real name, building with floors and
 * height, square, garden, harbour, sea). Updated twice a second; H shows or hides it.
 */
public final class LocationHud {
	static final KeyMapping TOGGLE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.location", InputConstants.KEY_H, it.trapanimafia.client.TrapaniKeys.CATEGORY));
	static volatile boolean visible = true;
	private static volatile List<Component> lines = List.of();
	private static int ticks;
	/** How many lines were written the last time. */
	private static int righe;

	private LocationHud() {
	}

	static void register() {
		RiparoClient.ogni(mc -> {
			while (TOGGLE.consumeClick()) {
				visible = !visible;
			}
			if (++ticks % 10 == 0) {
				update(mc);
			}
		});
		HudElementRegistry.addLast(TrapaniIds.id("location"), LocationHud::draw);
	}

	/** The lines of the panel for where the player stands now (empty outside Trapani). */
	static List<Component> lines() {
		return lines;
	}

	static void update(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.level.dimension() != TrapaniWorld.LEVEL) {
			lines = List.of();
			return;
		}
		CityRepository.Loaded city = CityRepository.ready(mc.player.getBlockX(), mc.player.getBlockZ());
		it.trapanimafia.core.provincia.Comuni.Profilo comune = it.trapanimafia.core.provincia.Comuni.at(mc.player.getX(), mc.player.getZ());
		if (city == null) {
			// the open sea, or a square of the province that is still being read
			lines = List.of(Component.translatable(comune == null ? "trapani_mafia.hud.sea" : "trapani_mafia.hud.no_street").withStyle(ChatFormatting.BOLD),
					comune == null ? Component.translatable("trapani_mafia.hud.canale") : Component.literal(comune.nome()));
			return;
		}
		var look = mc.player.getLookAngle();
		CityPlaces.Here here = CityPlaces.describe(city, mc.player.getX(), mc.player.getZ(), look.x, look.z);
		List<Component> out = new ArrayList<>(3);
		MutableComponent street = here.street() == null ? Component.translatable("trapani_mafia.hud.no_street")
				: here.number() == null ? Component.literal(here.street()) : Component.translatable("trapani_mafia.hud.street_number", here.street(), here.number());
		out.add(street.withStyle(ChatFormatting.BOLD));
		String other = here.inComune() ? null : comune != null && !comune.id().equals("trapani") ? comune.nome() : CityPlaces.comuneOf(here.quarter());
		Component where = other != null ? Component.translatable("trapani_mafia.hud.comune", other)
				: Component.translatable(here.inComune() ? "trapani_mafia.hud.in_comune" : "trapani_mafia.hud.out_comune");
		// "Il Palazzo · Trapani", "Xitta · Trapani", "Erice · fuori dal comune di Trapani"; never "Trapani · Trapani"
		boolean same = here.quarter() == null || (here.inComune() && here.quarter().equals("Trapani")) || here.quarter().equals(other);
		out.add(same ? where.copy() : Component.literal(here.quarter() + " · ").append(where));
		boolean sea = mc.level.getBlockState(mc.player.blockPosition()).is(Blocks.WATER)
				|| mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.WATER);
		MutableComponent place = null;
		if (here.kindKey() != null && here.kindKey().startsWith("trapani_mafia.landmark.")) {
			place = Component.translatable(here.kindKey()).withStyle(ChatFormatting.GOLD);
		} else if (here.kindKey() != null) {
			place = here.place() == null ? Component.translatable(here.kindKey()) : Component.literal(here.place() + " · ").append(Component.translatable(here.kindKey()));
		} else if (sea) {
			place = Component.translatable("trapani_mafia.hud.sea");
		}
		if (place != null && here.levels() > 0) {
			place = place.append(" · ").append(Component.translatable("trapani_mafia.hud.floors", here.levels(), here.height()));
		}
		if (place != null) {
			out.add(place);
		}
		lines = List.copyOf(out);
	}

	/** Where the panel ends, for who writes under it on the same side of the screen; the top of the screen when it is not there. */
	public static int sotto() {
		return visible && !lines.isEmpty() ? 6 + Math.max(righe, lines.size()) * 11 + 6 + 3 : 4;
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		List<Component> l = lines;
		if (!visible || l.isEmpty() || mc.gui.screen() != null) {
			return;
		}
		Font font = mc.font;
		// never under the panel of the navigator, nor beyond the middle of the screen: what is longer goes on a second line
		int most = Math.max(90, Math.min(Navigator.sinistra(g.guiWidth()) - 6, g.guiWidth() / 2) - 18), w = 0;
		List<FormattedCharSequence> rows = new ArrayList<>();
		List<Integer> which = new ArrayList<>();
		for (int i = 0; i < l.size(); i++) {
			for (FormattedCharSequence row : font.split(l.get(i), most)) {
				rows.add(row);
				which.add(i);
				w = Math.max(w, font.width(row));
			}
		}
		righe = rows.size();
		int x = 6, y = 6, h = rows.size() * 11 + 6;
		g.fill(x, y, x + w + 12, y + h, 0x90141A22);
		g.fill(x, y, x + 2, y + h, 0xFFC9A45C);
		int ty = y + 4;
		int[] colors = {0xFFF2E8D5, 0xFFB8C0CC, 0xFFFFE08A};
		for (int i = 0; i < rows.size(); i++) {
			g.text(font, rows.get(i), x + 8, ty, colors[Math.min(which.get(i), colors.length - 1)], false);
			ty += 11;
		}
	}
}
