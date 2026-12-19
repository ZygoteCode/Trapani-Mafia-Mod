package it.trapanimafia.phone.client;

import it.trapanimafia.phone.PhoneFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A call in progress: it rings, then the contact answers in Sicilian (with subtitles), or does not answer. */
public final class CallScreen extends Screen {
	private static final int PANEL_W = 260, BG = 0xF0151A21, FRAME = 0xFF3D4552, MUTED = 0xFF9AA4B2;
	private final Screen parent;
	private final String name;
	private int ticks;
	private int left, top;

	public CallScreen(Screen parent, String name) {
		super(Component.translatable("trapani_mafia.phone.call.title"));
		this.parent = parent;
		this.name = name;
		PhoneClient.clearCall();
	}

	@Override
	protected void init() {
		left = (width - PANEL_W) / 2;
		top = Math.max(10, height / 2 - 80);
		addRenderableWidget(it.trapanimafia.client.Talianu.tip(Button.builder(Component.translatable("trapani_mafia.phone.call.hang_up"), b -> onClose())
				.bounds(left + PANEL_W / 2 - 50, top + 132, 100, 20).build()));
	}

	@Override
	public void tick() {
		super.tick();
		ticks++;
	}

	/** The answer is shown after a couple of rings, as on a real phone. */
	public PhoneFeature.CallView answer() {
		return ticks < 30 ? null : PhoneClient.lastCall();
	}

	@Override
	public void onClose() {
		PhoneClient.clearCall();
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 1, top - 1, left + PANEL_W + 1, top + 161, FRAME);
		g.fill(left, top, left + PANEL_W, top + 160, BG);
		g.centeredText(font, Component.literal(name).withStyle(ChatFormatting.BOLD), left + PANEL_W / 2, top + 12, 0xFFFFFFFF);
		PhoneFeature.CallView v = answer();
		int y = top + 34;
		if (v == null) {
			String dots = ".".repeat(1 + (ticks / 8) % 3);
			g.centeredText(font, Component.translatable("trapani_mafia.phone.call.ringing").append(dots), left + PANEL_W / 2, y, MUTED);
		} else if (!"answered".equals(v.outcome())) {
			g.centeredText(font, Component.translatable("trapani_mafia.phone.call." + v.outcome()), left + PANEL_W / 2, y, 0xFFE0A050);
		} else {
			g.centeredText(font, Component.translatable("trapani_mafia.phone.call.answered"), left + PANEL_W / 2, y, 0xFF5CC46E);
			y += 16;
			for (FormattedCharSequence l : font.split(Component.literal("«" + v.line() + "»"), PANEL_W - 24)) {
				g.text(font, l, left + 12, y, 0xFFF1F3F6, false);
				y += 10;
			}
			boolean english = minecraft.getLanguageManager().getSelected().startsWith("en");
			String sub = english ? v.english() : v.italian();
			if (!sub.isEmpty() && !sub.equals(v.line())) {
				y += 2;
				for (FormattedCharSequence l : font.split(Component.literal(sub).withStyle(ChatFormatting.ITALIC), PANEL_W - 24)) {
					g.text(font, l, left + 12, y, MUTED, false);
					y += 10;
				}
			}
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
