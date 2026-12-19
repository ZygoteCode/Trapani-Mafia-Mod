package it.trapanimafia.factions.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Opening choice: join one of the four (fictional) organisations, or live Trapani as an honest citizen,
 * law enforcement officer, entrepreneur, journalist or lawyer. Each path has its own start.
 */
public final class RoleChoiceScreen extends Screen {
	private record Choice(String role, Faction faction, int color) {
		Component title() {
			return faction != null ? Component.translatable(faction.nameKey()) : Component.translatable("trapani_mafia.role." + role);
		}

		Component description() {
			return faction != null ? Component.translatable(faction.mottoKey())
					: Component.translatable("trapani_mafia.role." + role + ".description");
		}
	}

	private final List<Choice> choices = new ArrayList<>();
	private final boolean schoolMode;
	private Choice hovered;

	public RoleChoiceScreen() {
		this(false);
	}

	/** {@code schoolMode}: the organisations are not offered (the column explains why). */
	public RoleChoiceScreen(boolean schoolMode) {
		super(Component.translatable("trapani_mafia.title"));
		this.schoolMode = schoolMode;
		for (Faction f : Faction.values()) {
			choices.add(new Choice("famiglia", f, f.color()));
		}
		choices.add(new Choice("cittadino", null, 0xFF5D8A5B));
		choices.add(new Choice("forze_ordine", null, 0xFF2B4A7A));
		choices.add(new Choice("imprenditore", null, 0xFFB7853A));
		choices.add(new Choice("giornalista", null, 0xFF6B6B6B));
		choices.add(new Choice("avvocato", null, 0xFF4A3B5C));
	}

	@Override
	protected void init() {
		int colW = Math.min(220, (width - 40) / 2);
		int x0 = width / 2 - colW - 4;
		int y0 = 72;
		for (int i = 0; i < choices.size(); i++) {
			Choice c = choices.get(i);
			int col = i < 4 ? 0 : 1;
			int row = i < 4 ? i : i - 4;
			int x = x0 + col * (colW + 8);
			int y = y0 + row * 26;
			if (schoolMode && c.faction() != null) {
				continue;
			}
			addRenderableWidget(Talianu.tip(Button.builder(c.title(), b -> pick(c)).bounds(x, y, colW, 22).build()));
		}
	}

	private void pick(Choice c) {
		if (ClientPlayNetworking.canSend(FactionsFeature.Pick.TYPE)) {
			ClientPlayNetworking.send(new FactionsFeature.Pick(c.role(), c.faction() == null ? "" : c.faction().id()));
		}
		onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0xE00B0E13);
		g.fill(0, 0, width, 3, 0xFFC9A45C);
		g.centeredText(font, Component.literal("TRAPANI MAFIA").withStyle(ChatFormatting.BOLD), width / 2, 18, 0xFFFFD27A);
		g.centeredText(font, Component.translatable("trapani_mafia.title.welcome"), width / 2, 32, 0xFFF2E8D5);
		g.centeredText(font, Component.translatable("trapani_mafia.subtitle").withStyle(ChatFormatting.ITALIC), width / 2, 44, 0xFF9AA5B1);
		int colW = Math.min(220, (width - 40) / 2);
		int x0 = width / 2 - colW - 4;
		g.text(font, Component.translatable("trapani_mafia.role.column.families"), x0, 60, 0xFFE0605A, false);
		g.text(font, Component.translatable("trapani_mafia.role.column.others"), x0 + colW + 8, 60, 0xFF5CC46E, false);
		// description of the hovered choice
		hovered = null;
		int mx = g.mouseX(), my = g.mouseY();
		for (int i = 0; i < choices.size(); i++) {
			int col = i < 4 ? 0 : 1;
			int row = i < 4 ? i : i - 4;
			int x = x0 + col * (colW + 8);
			int y = 72 + row * 26;
			if (schoolMode && choices.get(i).faction() != null) {
				continue;
			}
			g.fill(x - 3, y, x - 1, y + 22, choices.get(i).color());
			if (mx >= x && mx < x + colW && my >= y && my < y + 22) {
				hovered = choices.get(i);
			}
		}
		if (schoolMode) {
			int y = 76;
			for (FormattedCharSequence l : font.split(Component.translatable("trapani_mafia.role.school_mode"), colW)) {
				g.text(font, l, x0, y, 0xFF9AA5B1, false);
				y += 10;
			}
		}
		int dy = 72 + 5 * 26 + 10;
		Choice show = hovered != null ? hovered : null;
		if (show != null) {
			List<FormattedCharSequence> description = font.split(show.description(), colW * 2);
			// with the Sicilian language the Italian of the description follows it: the choice must be understood
			List<FormattedCharSequence> italian = Talianu.active() && Talianu.differs(show.description())
					? font.split(Talianu.italian(show.description()).withStyle(ChatFormatting.ITALIC), colW * 2) : List.of();
			int boxH = Math.max(46, 10 + (description.size() + italian.size()) * 10 + (show.faction() != null ? 14 : 0));
			g.fill(x0, dy, x0 + colW * 2 + 8, dy + boxH, 0xC0141A22);
			int y = dy + 6;
			for (FormattedCharSequence l : description) {
				g.text(font, l, x0 + 6, y, 0xFFF2E8D5, false);
				y += 10;
			}
			for (FormattedCharSequence l : italian) {
				g.text(font, l, x0 + 6, y, 0xFF9AA5B1, false);
				y += 10;
			}
			if (show.faction() != null) {
				Talianu.text(g, font, Component.translatable("trapani_mafia.role.leader", show.faction().leader(),
						Component.translatable(show.faction().territoryKey())), x0 + 6, y + 2, 0xFF9AA5B1, false);
			}
		} else {
			g.centeredText(font, Component.translatable("trapani_mafia.role.hint"), width / 2, dy + 10, 0xFF9AA5B1);
		}
		Component disclaimer = Component.translatable("trapani_mafia.role.disclaimer").withStyle(ChatFormatting.ITALIC);
		if (Talianu.active() && Talianu.differs(disclaimer)) {
			// in Sicilian with the Italian under it: nobody may misread that the organisations are invented
			g.centeredText(font, disclaimer, width / 2, height - 38, 0xFF6B7380);
			g.centeredText(font, Talianu.italian(disclaimer).withStyle(ChatFormatting.ITALIC), width / 2, height - 26, 0xFF6B7380);
		} else {
			g.centeredText(font, disclaimer, width / 2, height - 26, 0xFF6B7380);
		}
		g.centeredText(font, Component.translatable("trapani_mafia.role.age"), width / 2, height - 14, 0xFF8A93A0);
		super.extractRenderState(g);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
