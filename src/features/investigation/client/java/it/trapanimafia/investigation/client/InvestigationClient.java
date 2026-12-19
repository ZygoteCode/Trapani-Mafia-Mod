package it.trapanimafia.investigation.client;

import it.trapanimafia.client.Talianu;
import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.investigation.CaseGenerator;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Client side of investigations: the board (key B) and the "Indagine" phone app. */
public final class InvestigationClient implements ClientModInitializer {
	public static final KeyMapping BOARD = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.board", InputConstants.KEY_B, PhoneClient.CATEGORY));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (BOARD.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					mc.gui.setScreen(new BoardScreen());
				}
			}
		});
		PhoneApps.register(new CaseApp());
		InvestigationAutotest.register();
		NetworkCaseAutotest.register();
	}

	/** Phone app with the current case and its leads. */
	static final class CaseApp implements PhoneApps.App {
		public String id() { return "indagine"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.case"); }
		public int color() { return 0xFF6B4A2B; }
		public String glyph() { return "?"; }
		public int order() { return 46; }

		@Override
		public int badge() {
			InvestigationCase c = BoardScreen.active();
			return c == null || !InvestigationCase.OPEN.equals(c.status()) ? 0 : c.leads().size() - c.found();
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			int start = y;
			InvestigationCase c = BoardScreen.active();
			// with the Sicilian language every text shows its Italian on hover, or under it with the IT chip
			if (c == null) {
				y += Talianu.wrap(g, font, Component.translatable("trapani_mafia.case.app.none"), x, y, w, 0xFF6B7380, 0xFF8A93A0);
				return y - start;
			}
			y += Talianu.wrap(g, font, Component.translatable(CaseGenerator.titleKey(c.kind()), c.place()).withStyle(ChatFormatting.BOLD),
					x, y, w, 0xFF20242B, 0xFF6B7380);
			Talianu.text(g, font, Component.translatable("trapani_mafia.case.app.status." + c.status()), x, y, 0xFF4A5260, false);
			y += 13;
			for (Lead l : c.leads()) {
				Component t = l.found() ? InvestigationService.describe(l, c.kind())
						: Lead.WITNESS.equals(l.type()) ? Component.translatable("trapani_mafia.case.board.todo_witness", l.witnessName())
						: Component.translatable("trapani_mafia.case.board.todo_clue");
				y += Talianu.wrap(g, font, Component.literal(l.found() ? "✔ " : "• ").append(t), x, y, w,
						l.found() ? 0xFF2E9E5B : 0xFF4A5260, 0xFF6B7380);
				y += 2;
			}
			y += 4;
			y += Talianu.wrap(g, font, Component.translatable("trapani_mafia.case.app.hint", BOARD.getTranslatedKeyMessage()), x, y, w,
					0xFF6B7380, 0xFF8A93A0);
			return y - start;
		}
	}
}
