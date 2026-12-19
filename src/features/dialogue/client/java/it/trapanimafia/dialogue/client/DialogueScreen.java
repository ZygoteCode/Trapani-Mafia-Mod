package it.trapanimafia.dialogue.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Conversation with a citizen: portrait taken from their skin, name (once introduced), job, affinity,
 * the line in the dialogue language with a subtitle, and the available choices.
 */
public final class DialogueScreen extends Screen {
	private static final int PANEL_W = 360;
	private static final int BG = 0xE6141A22;
	private static final int FRAME = 0xFFC9A45C;
	private static final int TEXT = 0xFFF2E8D5;
	private static final int MUTED = 0xFF9AA5B1;
	private static final int LINE = 0xFFFFE08A;

	private DialoguePayloads.View view;
	private int left, top, panelW = PANEL_W, panelH;

	public DialogueScreen(DialoguePayloads.View view) {
		super(Component.translatable("trapani_mafia.dialogue.title"));
		this.view = view;
	}

	public int entityId() {
		return view.entityId();
	}

	public DialoguePayloads.View view() {
		return view;
	}

	public void update(DialoguePayloads.View newView) {
		this.view = newView;
		rebuildWidgets();
	}

	private List<FormattedCharSequence> lineLines() {
		return font.split(Component.literal("«" + view.line() + "»"), PANEL_W - 84);
	}

	private String subtitle() {
		boolean english = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
		String sub = english ? view.english() : view.italian();
		return sub == null || sub.isEmpty() || sub.equals(view.line()) ? null : sub;
	}

	@Override
	protected void init() {
		int textLines = lineLines().size();
		String sub = subtitle();
		int subLines = sub == null ? 0 : font.split(Component.literal(sub), PANEL_W - 84).size();
		int header = Math.max(66, 48 + (textLines + subLines) * 10 + 8);
		int buttons = view.options().size();
		// many options (e.g. a shop list) on a short window: two columns on a wider panel
		int columns = buttons > 1 && header + buttons * 22 + 10 > height - 16 ? 2 : 1;
		int rows = (buttons + columns - 1) / columns;
		panelW = columns == 1 ? PANEL_W : Math.max(PANEL_W, Math.min(width - 16, 560));
		panelH = header + rows * 22 + 10 + 26; // and the line to ask freely
		left = (width - panelW) / 2;
		top = Math.max(8, (height - panelH) / 2);
		int colW = (panelW - 24 - (columns - 1) * 6) / columns;
		int i = 0;
		for (DialoguePayloads.View.Opt opt : view.options()) {
			String id = opt.id();
			int col = i / rows, row = i % rows;
			// with the Sicilian language the Italian of the option shows on hover
			addRenderableWidget(it.trapanimafia.client.Talianu.tip(Button.builder(opt.label(), b -> choose(id))
					.bounds(left + 12 + col * (colW + 6), top + header + row * 22, colW, 20).build()));
			i++;
		}
		// «Chiedi in siciliano» (phase 16): a question written freely, matched with the options on the server
		int askY = top + panelH - 30;
		ask = new net.minecraft.client.gui.components.EditBox(font, left + 12, askY, panelW - 24 - 64, 20, Component.translatable("trapani_mafia.dialogue.chiedi"));
		ask.setMaxLength(DialoguePayloads.Ask.MAX);
		ask.setHint(Component.translatable("trapani_mafia.dialogue.chiedi.hint"));
		addRenderableWidget(ask);
		addRenderableWidget(Button.builder(Component.translatable("trapani_mafia.dialogue.chiedi"), b -> askNow())
				.bounds(left + panelW - 12 - 60, askY, 60, 20).build());
	}

	private net.minecraft.client.gui.components.EditBox ask;

	private void askNow() {
		if (ask != null && !ask.getValue().isBlank() && ClientPlayNetworking.canSend(DialoguePayloads.Ask.TYPE)) {
			ClientPlayNetworking.send(new DialoguePayloads.Ask(view.entityId(), ask.getValue()));
			ask.setValue("");
		}
	}

	private void choose(String optionId) {
		if (ClientPlayNetworking.canSend(DialoguePayloads.Choice.TYPE)) {
			ClientPlayNetworking.send(new DialoguePayloads.Choice(view.entityId(), optionId));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 1, top - 1, left + panelW + 1, top + panelH + 1, FRAME);
		g.fill(left, top, left + panelW, top + panelH, BG);
		// portrait: head front + hat layer of the citizen skin
		Identifier skin = it.trapanimafia.residents.client.Ritratti.of(view.look()).texture();
		int px = left + 12, py = top + 12;
		g.fill(px - 2, py - 2, px + 50, py + 50, 0xFF2A323D);
		g.blit(skin, px, py, px + 48, py + 48, 8 / 128f, 16 / 128f, 8 / 64f, 16 / 64f);
		g.blit(skin, px, py, px + 48, py + 48, 40 / 128f, 48 / 128f, 8 / 64f, 16 / 64f);

		int tx = left + 72;
		g.text(font, view.name(), tx, top + 12, 0xFFFFD27A, true);
		g.text(font, view.title(), tx, top + 24, MUTED, false);
		// affinity bar (-100..100)
		int barX = tx, barY = top + 36, barW = 120;
		g.fill(barX, barY, barX + barW, barY + 4, 0xFF39414C);
		int mid = barX + barW / 2;
		int len = (int) (Math.abs(view.affinity()) / 100f * (barW / 2f));
		if (view.affinity() >= 0) {
			g.fill(mid, barY, mid + len, barY + 4, 0xFF5CC46E);
		} else {
			g.fill(mid - len, barY, mid, barY + 4, 0xFFE0605A);
		}
		g.text(font, Component.translatable("trapani_mafia.dialogue.affinity", view.affinity()), barX + barW + 6, barY - 2, MUTED, false);

		int y = top + 48;
		for (FormattedCharSequence l : lineLines()) {
			g.text(font, l, tx, y, LINE, true);
			y += 10;
		}
		String sub = subtitle();
		if (sub != null) {
			for (FormattedCharSequence l : font.split(Component.literal(sub).withStyle(net.minecraft.ChatFormatting.ITALIC), PANEL_W - 84)) {
				g.text(font, l, tx, y, TEXT & 0xB0FFFFFF, false);
				y += 10;
			}
		}
		super.extractRenderState(g);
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
