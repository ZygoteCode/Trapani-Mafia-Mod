package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Palina;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The panel of a bus stop: the lines, where they go, in how many minutes; what is written at the foot is the most reliable part. */
public final class PalinaScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/avvisi/palina.png");
	private static final int W = 220, H = 212, INK = 0xFF20303C, MUTED = 0xFF6A7680, WHITE = 0xFFF2F6F8;
	private static final int[] COLOURS = {0xFFC8483C, 0xFF2E7A4A, 0xFF2C6AB0, 0xFFB07818, 0xFF7A4A98, 0xFF2A8890};

	private final Palina view;

	public PalinaScreen(Palina view) {
		super(Component.translatable("trapani_mafia.palina.title"));
		this.view = view;
	}

	public Palina view() {
		return view;
	}

	private String fit(String text, int most) {
		return font.width(text) <= most ? text : font.plainSubstrByWidth(text, most - font.width("…")) + "…";
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int left = (width - W) / 2, top = Math.max(2, (height - H) / 2);
		g.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0f, 0f, 224, 216, 224, 216, 224, 216, 0xFFFFFFFF);
		g.text(font, getTitle().copy().withStyle(ChatFormatting.BOLD), left + 44, top + 11, WHITE, false);
		g.text(font, fit(view.stop(), W - 56), left + 44, top + 23, 0xFFBFD4EC, false);
		int y = top + 44;
		if (view.lines().isEmpty()) {
			for (var line : font.split(Component.translatable("trapani_mafia.palina.nessuna"), W - 32)) {
				g.text(font, line, left + 16, y + 7, INK, false);
				y += 10;
			}
		}
		for (Palina.Corsa c : view.lines()) {
			int w = Math.max(20, font.width(c.line()) + 8);
			g.fill(left + 12, y + 4, left + 12 + w, y + 18, COLOURS[Math.floorMod(c.line().hashCode(), COLOURS.length)]);
			g.centeredText(font, Component.literal(c.line()).withStyle(ChatFormatting.BOLD), left + 12 + w / 2, y + 7, WHITE);
			Component when = c.minutes() == 0 ? Component.translatable("trapani_mafia.palina.arriva") : Component.translatable("trapani_mafia.palina.minuti", c.minutes());
			int ww = font.width(when);
			boolean blink = c.seen() && System.currentTimeMillis() / 500 % 2 == 0;
			g.text(font, when, left + W - 14 - ww, y + 7, c.seen() ? 0xFF1E7A3C : INK, false);
			if (blink) {
				g.fill(left + W - 20 - ww, y + 9, left + W - 17 - ww, y + 12, 0xFF1E9A4C);
			}
			g.text(font, fit(c.to(), W - 44 - w - ww), left + 18 + w, y + (c.after().isEmpty() ? 7 : 2), INK, false);
			if (!c.after().isEmpty()) {
				g.text(font, fit(Component.translatable("trapani_mafia.palina.poi", String.join(", ", c.after())).getString(), W - 44 - w - ww), left + 18 + w, y + 12, MUTED, false);
			}
			y += 22;
		}
		y = top + 178;
		g.text(font, Component.translatable("trapani_mafia.palina.orario." + view.table()), left + 14, y, INK, false);
		y += 10;
		for (var line : font.split(Component.translatable("trapani_mafia.palina.nota." + view.note(), view.first()), 156)) {
			g.text(font, line, left + 14, y, MUTED, false);
			y += 9;
		}
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		onClose();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x66000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
