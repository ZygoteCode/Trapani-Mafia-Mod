package it.trapanimafia.viaggi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.viaggi.Gite;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The day on the Egadi: the postcard of the island one chooses, what there is to know of it, and the way back to the quay of Trapani. */
public final class GitaScreen extends Screen {
	private static final int W = 356, PAPER = 0xFFF6F3EA, INK = 0xFF263040, SEA = 0xFF1E5AA0, DIM = 0xFF6A7480;

	private String island;
	/** Where one gets off when the page is closed; empty for the feasts, from which one comes home. */
	private final String verso;
	private int left, top;
	/** Where the story of the day begins and where the buttons are, from the top of the page: lower when there is more to read. */
	private int story = 126, foot = 170;
	private boolean sent;

	public GitaScreen(String island, String verso) {
		super(Component.translatable("trapani_mafia.egadi.titolo"));
		this.island = island;
		this.verso = verso;
	}

	@Override
	protected void init() {
		lay();
	}

	/** What there is to know of the place, and what one does there. */
	private Component[] words() {
		// a comune of the province: its page tells the day (phase 12)
		var comune = it.trapanimafia.memoria.client.PagineProvincia.of(island);
		boolean english = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
		return comune != null ? new Component[] {Component.literal(comune.name()), Component.literal(comune.text("lo_sapevi", english)), Component.literal(comune.text("paesaggio", english))}
				: new Component[] {Component.translatable("trapani_mafia.egadi.isola." + island), Component.translatable("trapani_mafia.egadi.testo." + island), Component.translatable("trapani_mafia.egadi.giornata." + island)};
	}

	/** Makes room for the words: the buttons never lie on them. */
	private void lay() {
		Component[] w = words();
		story = Math.max(126, 26 + font.split(w[1], W - 222).size() * 10 + 6);
		foot = Math.max(170, story + font.split(w[2], W - 20).size() * 10 + 6);
		left = (width - W) / 2;
		top = Math.max(2, (height - high()) / 2);
	}

	private int high() {
		return foot + 44;
	}

	/** The tabs of the three islands (0-2) and the way back (3). */
	private int button(double mx, double my) {
		for (int k = 0; k < 3; k++) {
			int x = left + 10 + k * 68, y = top + foot;
			if (mx >= x && mx < x + 64 && my >= y && my < y + 18) {
				return k;
			}
		}
		if (island.equals("cous_cous") && mx >= left + 10 && mx < left + 160 && my >= top + foot && my < top + foot + 32) {
			return 4; // the contest
		}
		return mx >= left + W - 10 - wide() && mx < left + W - 10 && my >= top + foot && my < top + foot + 32 ? 3 : -1;
	}

	private String where() {
		return it.trapanimafia.viaggi.Rotte.nome(choice() ? island : verso);
	}

	/** How wide the button to get off is: as much as the name of the place asks for, and no less than it always was. */
	private int wide() {
		return verso.isEmpty() ? 110 : Math.max(110, font.width(where()) + 14);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = button(event.x(), event.y());
		if (k < 0) {
			return super.mouseClicked(event, twice);
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.BOOK_PAGE_TURN.value()), 1f, 0.6f));
		if (k == 4) {
			// to the contest: the bowl opens instead of the way home
			sent = true;
			ClientPlayNetworking.send(new it.trapanimafia.viaggi.Feste.Gara());
			super.onClose();
		} else if (k < 3) {
			if (choice()) {
				island = Gite.ISLANDS.get(k);
			}
		} else {
			onClose();
		}
		return true;
	}

	/** Whether one still chooses the island: aboard the hydrofoil that has left the harbour. */
	private boolean choice() {
		return Gite.ISLANDS.contains(island) && Gite.ISLANDS.contains(verso) && Minecraft.getInstance().player != null && Minecraft.getInstance().player.isPassenger();
	}

	/** Closing the screen is getting off: on the island one has chosen, in the town the run goes to. */
	@Override
	public void onClose() {
		if (!sent && ClientPlayNetworking.canSend(Gite.Ritorno.TYPE)) {
			sent = true;
			ClientPlayNetworking.send(new Gite.Ritorno(island));
		}
		super.onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		lay();
		g.fill(left - 2, top - 2, left + W + 2, top + high() + 2, 0xFF0E2A4C);
		g.fill(left, top, left + W, top + high(), PAPER);
		g.blit(GuiPipeline.TEXTURED, TrapaniIds.id("textures/gui/cartoline/" + island + ".png"), left + 10, top + 10, 0f, 0f, 192, 108, 256, 144, 256, 144, 0xFFFFFFFF);
		Component[] w = words();
		Component about = w[1], day = w[2];
		g.text(font, w[0].copy().withStyle(ChatFormatting.BOLD), left + 212, top + 12, SEA, false);
		int y = top + 26;
		for (var line : font.split(about, W - 222)) {
			g.text(font, line, left + 212, y, INK, false);
			y += 10;
		}
		y = top + story;
		for (var line : font.split(day, W - 20)) {
			g.text(font, line, left + 10, y, DIM, false);
			y += 10;
		}
		int over = button(g.mouseX(), g.mouseY());
		if (island.equals("cous_cous")) {
			g.fill(left + 10, top + foot, left + 160, top + foot + 32, over == 4 ? 0xFFD07A2C : 0xFFB8601E);
			g.centeredText(font, Component.translatable("trapani_mafia.feste.iscriviti"), left + 85, top + foot + 12, 0xFFFFFFFF);
		}
		for (int k = 0; k < (choice() ? 3 : 0); k++) {
			int x = left + 10 + k * 68, yy = top + foot;
			boolean on = Gite.ISLANDS.get(k).equals(island);
			g.fill(x, yy, x + 64, yy + 18, on ? SEA : k == over ? 0xFFB8C8DC : 0xFFDCE2EA);
			Component name = Component.translatable("trapani_mafia.egadi.isola." + Gite.ISLANDS.get(k));
			g.text(font, name, x + 32 - font.width(name) / 2, yy + 5, on ? 0xFFFFFFFF : INK, on); // dark words have no shadow
		}
		int wide = wide(), middle = left + W - 10 - wide / 2;
		g.fill(left + W - 10 - wide, top + foot, left + W - 10, top + foot + 32, over == 3 ? 0xFF2C70BC : SEA);
		g.centeredText(font, Component.translatable(verso.isEmpty() ? "trapani_mafia.egadi.torna" : "trapani_mafia.provincia.scendi"), middle, top + foot + (verso.isEmpty() ? 12 : 7), 0xFFFFFFFF);
		if (!verso.isEmpty()) {
			g.centeredText(font, where(), middle, top + foot + 18, 0xFFCFE0F4);
		}
		super.extractRenderState(g);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x88000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
