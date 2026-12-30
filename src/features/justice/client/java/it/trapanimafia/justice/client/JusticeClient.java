package it.trapanimafia.justice.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeData;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.justice.Offence;
import it.trapanimafia.justice.net.JusticePayloads;
import it.trapanimafia.phone.client.PhoneApps;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Client side of justice: procedure screen, wanted level and detention on the HUD, the "Fascicolo" phone app. */
public final class JusticeClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(JusticePayloads.View.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			if (payload.closed()) {
				if (mc.gui.screen() instanceof JusticeScreen) {
					mc.gui.setScreen(null);
				}
			} else if (mc.gui.screen() instanceof JusticeScreen screen) {
				screen.update(payload);
			} else {
				mc.gui.setScreen(new JusticeScreen(payload));
			}
		});
		HudElementRegistry.addLast(TrapaniIds.id("justice"), JusticeClient::drawHud);
		PhoneApps.register(new RecordApp());
		JusticeAutotest.register();
	}

	static int heat() {
		var p = Minecraft.getInstance().player;
		Profile profile = p == null ? null : p.getAttached(FactionsFeature.PROFILE);
		return profile == null ? 0 : profile.heat();
	}

	static JusticeData data() {
		var p = Minecraft.getInstance().player;
		return p == null ? null : p.getAttached(JusticeFeature.JUSTICE);
	}

	static String stars(int heat) {
		return "★".repeat(Math.max(0, heat)) + "☆".repeat(Math.max(0, 5 - heat));
	}

	private static void drawHud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
			return;
		}
		int y = it.trapanimafia.world.client.LocationHud.sotto(); // under where one is
		int heat = heat();
		if (heat > 0) {
			Component label = Component.translatable("trapani_mafia.justice.hud.wanted");
			String s = stars(heat);
			int w = Math.max(mc.font.width(label), mc.font.width(s)) + 10;
			g.fill(4, y, 4 + w, y + 24, 0xB0200A0A);
			g.fill(4, y + 23, 4 + w, y + 24, 0xFFE0453A);
			g.text(mc.font, label, 9, y + 3, 0xFFFF7A6E, true);
			g.text(mc.font, s, 9, y + 13, 0xFFFFD27A, true);
			y += 28;
		}
		JusticeData d = data();
		if (d != null && d.detained()) {
			Component t = Component.translatable("trapani_mafia.justice.hud.detained", d.detentionLeft() / 60,
					String.format("%02d", d.detentionLeft() % 60));
			int w = mc.font.width(t) + 10;
			g.fill(4, y, 4 + w, y + 14, 0xB0141A22);
			g.text(mc.font, t, 9, y + 3, 0xFFE6E9EE, true);
		}
	}

	/** Human readable outcome of a record entry. */
	static Component outcome(Offence o) {
		String out = o.outcome();
		if (out.isEmpty()) {
			return Component.translatable("trapani_mafia.justice.status_name." + o.status());
		}
		String[] parts = out.split(":", 2);
		String kind = parts[0];
		String arg = parts.length > 1 ? parts[1] : "";
		return switch (kind) {
			case "multa", "oblazione", "cauzione" -> Component.translatable("trapani_mafia.justice.outcome." + kind, Money.format(parseLong(arg)));
			case "detenzione", "lavori" -> Component.translatable("trapani_mafia.justice.outcome." + kind, parseLong(arg));
			default -> Component.translatable("trapani_mafia.justice.outcome." + kind);
		};
	}

	private static long parseLong(String s) {
		try {
			return Long.parseLong(s);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** Phone app with the wanted level, the detention and the criminal record. */
	static final class RecordApp implements PhoneApps.App {
		public String id() { return "fascicolo"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.record"); }
		public int color() { return 0xFF2C3E70; }
		public String glyph() { return "Fas"; }
		public int order() { return 45; }

		@Override
		public int badge() {
			return heat();
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			int start = y;
			int heat = heat();
			Talianu.text(g, font, Component.translatable("trapani_mafia.justice.app.wanted", stars(heat)), x, y, heat > 0 ? 0xFFB0302A : 0xFF2E9E5B, false);
			y += 12;
			JusticeData d = data();
			if (d == null) {
				return y - start;
			}
			if (d.detained()) {
				g.text(font, Component.translatable("trapani_mafia.justice.hud.detained", d.detentionLeft() / 60,
						String.format("%02d", d.detentionLeft() % 60)), x, y, 0xFF20242B, false);
				y += 12;
			}
			Talianu.text(g, font, Component.translatable("trapani_mafia.justice.app.convictions", d.convictions()), x, y, 0xFF4A5260, false);
			y += 14;
			List<Offence> record = d.record();
			if (record.isEmpty()) {
				Talianu.text(g, font, Component.translatable("trapani_mafia.justice.app.clean"), x, y, 0xFF6B7380, false);
				return y + 12 - start;
			}
			for (int i = record.size() - 1; i >= 0; i--) {
				Offence o = record.get(i);
				Talianu.text(g, font, Component.translatable("trapani_mafia.justice.app.entry", o.day() + 1, Component.translatable(CrimeKind.keyOf(o.kind())))
						.withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
				y += 11;
				for (FormattedCharSequence l : font.split(outcome(o), w)) {
					g.text(font, l, x, y, o.pending() ? 0xFFB0302A : 0xFF4A5260, false);
					y += 10;
				}
				g.fill(x, y + 3, x + w, y + 4, 0xFFDDD6C8);
				y += 8;
			}
			return y - start;
		}
	}
}
