package it.trapanimafia.justice.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.justice.net.JusticePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * A step of the justice procedure: police station, hearing, sentence. Shows what the server sent and offers its
 * options; it cannot be closed with Esc (the procedure has to reach its end).
 */
public final class JusticeScreen extends Screen {
	private static final int PANEL_W = 400;
	private static final int BG = 0xEE10151C;
	private static final int FRAME = 0xFF8FA3BF;
	private static final int TITLE = 0xFFE9D8A6;
	private static final int TEXT = 0xFFE6E9EE;

	private JusticePayloads.View view;
	private final List<FormattedCharSequence> wrapped = new ArrayList<>();
	/** Where each line sent by the server starts in {@link #wrapped} and how many rows it takes (for the Italian on hover). */
	private final List<int[]> blocks = new ArrayList<>();
	private int left, top, panelH;

	public JusticeScreen(JusticePayloads.View view) {
		super(view.title());
		this.view = view;
	}

	public JusticePayloads.View view() {
		return view;
	}

	public void update(JusticePayloads.View newView) {
		this.view = newView;
		rebuildWidgets();
	}

	@Override
	protected void init() {
		wrapped.clear();
		blocks.clear();
		for (Component line : view.lines()) {
			List<FormattedCharSequence> rows = font.split(line, PANEL_W - 28);
			blocks.add(new int[]{wrapped.size(), rows.size()});
			wrapped.addAll(rows);
			wrapped.add(FormattedCharSequence.EMPTY);
		}
		if (!wrapped.isEmpty()) {
			wrapped.removeLast();
		}
		int textH = wrapped.size() * 10;
		int header = 30 + textH + 10;
		panelH = header + view.options().size() * 22 + 10;
		left = (width - PANEL_W) / 2;
		top = Math.max(6, (height - panelH) / 2);
		int y = top + header;
		for (JusticePayloads.Opt opt : view.options()) {
			String id = opt.id();
			addRenderableWidget(Talianu.tip(Button.builder(opt.label(), b -> choose(id)).bounds(left + 14, y, PANEL_W - 28, 20).build()));
			y += 22;
		}
	}

	private void choose(String option) {
		if (ClientPlayNetworking.canSend(JusticePayloads.Choice.TYPE)) {
			ClientPlayNetworking.send(new JusticePayloads.Choice(view.stage(), option));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 1, top - 1, left + PANEL_W + 1, top + panelH + 1, FRAME);
		g.fill(left, top, left + PANEL_W, top + panelH, BG);
		g.fill(left, top, left + PANEL_W, top + 24, 0xFF1C2633);
		g.centeredText(font, view.title(), left + PANEL_W / 2, top + 8, TITLE);
		Talianu.hover(g, font, view.title(), left, top, PANEL_W, 24);
		int y = top + 32;
		for (FormattedCharSequence l : wrapped) {
			g.text(font, l, left + 14, y, TEXT, false);
			y += 10;
		}
		// with the Sicilian language each line shows its Italian on hover (official formulas are already Italian)
		for (int i = 0; i < blocks.size() && i < view.lines().size(); i++) {
			int[] b = blocks.get(i);
			Talianu.hover(g, font, view.lines().get(i), left + 14, top + 32 + b[0] * 10, PANEL_W - 28, b[1] * 10);
		}
		super.extractRenderState(g);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x88000000);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
