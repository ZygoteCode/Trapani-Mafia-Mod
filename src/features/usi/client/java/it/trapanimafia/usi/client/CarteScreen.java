package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.client.Ritratti;
import it.trapanimafia.usi.Tavolo;
import it.trapanimafia.usi.carte.Carte;
import it.trapanimafia.usi.carte.Gioco;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * The card table: the cloth, who sits before the player, the cards. One click plays a card; where it can take in more than one way, the right button turns through them, and what it would take is
 * framed in gold.
 */
public final class CarteScreen extends Screen {
	private static final Identifier CARDS = TrapaniIds.id("textures/gui/carte/siciliane.png");
	private static final int CW = 34, CH = 56, SHEET_W = 340, SHEET_H = 280, W = 316, H = 222;
	private static final int CLOTH = 0xFF2C6246, SEAM = 0xFF3A7A58, WOOD = 0xFF6B4528, LIGHT = 0xFFF4EBD2, MUTED = 0xFFB9D0C0, GOLD = 0xFFFFD27A, SHADE = 0x55000000, FULL = 0xFFFFFFFF;
	/** How long a card takes to reach the table, how long a trick stays there before it goes, in ticks. */
	private static final float FLIGHT = 6, SEEN = 22, GONE = 34;

	private Tavolo view;
	private int left, top, way, chosen = -1, age;

	public CarteScreen(Tavolo view) {
		super(Component.translatable("trapani_mafia.carte.title"));
		this.view = view;
	}

	public Tavolo view() {
		return view;
	}

	/** A new state of the same table. */
	public void update(Tavolo next) {
		if (next.moves() != view.moves() || !next.game().equals(view.game())) {
			age = 0;
			chosen = -1;
			way = 0;
		}
		boolean buttons = next.game().isEmpty() != view.game().isEmpty() || next.winner() != view.winner();
		view = next;
		if (buttons) {
			rebuildWidgets();
		}
	}

	private static void send(String what, int index, int way) {
		if (ClientPlayNetworking.canSend(Tavolo.Giocata.TYPE)) {
			ClientPlayNetworking.send(new Tavolo.Giocata(what, index, way));
		}
	}

	private boolean over() {
		return view.winner() > -2;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(4, (height - H) / 2);
		if (view.game().isEmpty() || over()) {
			int y = view.game().isEmpty() ? top + 136 : top + H - 28, x = left + 20;
			for (String game : new String[] {"briscola", "scopa"}) {
				addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.carte.gioco." + game), b -> send(game, 0, 0)).bounds(x, y, 90, 20).build()));
				x += 93;
			}
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.carte.lascia"), b -> onClose()).bounds(x, y, 90, 20).build()));
		}
	}

	@Override
	public void tick() {
		super.tick();
		age++;
	}

	@Override
	public void onClose() {
		send("lascia", 0, 0);
		super.onClose();
	}

	// ------------------------------------------------------------------ where things lie

	private int handX(int k) {
		return left + W / 2 - view.hand().length * 20 + k * 40 + 3;
	}

	private int handY(int k) {
		return top + H - CH - 10 - (k == chosen && view.turn() == 0 ? 5 : 0);
	}

	/** Where the k-th card of the table lies: one row, two when they are many. */
	private int[] place(int k, int many) {
		int row = Math.min(many, 5), inRow = k < row ? row : many - row;
		return new int[] {left + 146 - inRow * 19 + (k % 5) * 38, top + 80 + (many > 5 ? k / 5 * 26 - 12 : 0)};
	}

	/** The card of the hand under the mouse, or -1. */
	private int under(double mx, double my) {
		for (int k = view.hand().length - 1; k >= 0; k--) {
			if (mx >= handX(k) && mx < handX(k) + CW && my >= handY(k) && my < handY(k) + CH + 5) {
				return k;
			}
		}
		return -1;
	}

	// ------------------------------------------------------------------ the hands

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = view.turn() == 0 ? under(event.x(), event.y()) : -1;
		if (k < 0) {
			return super.mouseClicked(event, twice);
		}
		List<int[]> ways = view.ways().get(k);
		if (k != chosen) {
			chosen = k;
			way = 0;
		}
		if (event.button() == 1) {
			way = (way + 1) % ways.size();
		} else {
			send("carta", k, way);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	// ------------------------------------------------------------------ drawing

	private static void card(GuiGraphicsExtractor g, int card, float x, float y, int tint) {
		int u = card < 0 ? 0 : card % 10, v = card < 0 ? 4 : card / 10;
		g.blit(GuiPipeline.TEXTURED, CARDS, Math.round(x), Math.round(y), (float) u * CW, (float) v * CH, CW, CH, CW, CH, SHEET_W, SHEET_H, tint);
	}

	private static MutableComponent name(int card) {
		return Component.translatable("trapani_mafia.carte.carta", Component.translatable(Carte.rankKey(card)), Component.translatable(Carte.suitKey(card)));
	}

	private void right(GuiGraphicsExtractor g, Component text, int y, int colour) {
		g.text(font, text, left + W - 10 - font.width(text), y, colour, true);
	}

	private void cloth(GuiGraphicsExtractor g) {
		g.fill(left - 6, top - 4, left + W + 6, top + H + 6, WOOD);
		g.fill(left, top, left + W, top + H, CLOTH);
		g.fill(left + 4, top + 4, left + W - 4, top + 5, SEAM);
		g.fill(left + 4, top + H - 5, left + W - 4, top + H - 4, SEAM);
		g.fill(left + 4, top + 4, left + 5, top + H - 4, SEAM);
		g.fill(left + W - 5, top + 4, left + W - 4, top + H - 4, SEAM);
	}

	private void rival(GuiGraphicsExtractor g) {
		if (view.look() == Tavolo.AMICO) { // one of us: their own face
			Volti.amico(g, view.name(), left + 12, top + 12, 32, WOOD);
			g.text(font, Component.literal(view.name()), left + 12, top + 49, LIGHT, true);
			return;
		}
		Identifier skin = Ritratti.of(view.look()).texture();
		int x = left + 12, y = top + 12;
		g.fill(x - 1, y - 1, x + 33, y + 33, WOOD);
		g.blit(skin, x, y, x + 32, y + 32, 8 / 128f, 16 / 128f, 8 / 64f, 16 / 64f);
		g.blit(skin, x, y, x + 32, y + 32, 40 / 128f, 48 / 128f, 8 / 64f, 16 / 64f);
		g.text(font, view.name().isEmpty() ? Component.translatable("trapani_mafia.carte.rivale") : Component.literal(view.name()), x, y + 37, LIGHT, true);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		cloth(g);
		rival(g);
		if (view.game().isEmpty()) {
			g.centeredText(font, Component.translatable("trapani_mafia.carte.scegli").withStyle(ChatFormatting.BOLD), left + W / 2, top + 70, GOLD);
			int y = top + 88;
			for (var l : font.split(Component.translatable("trapani_mafia.carte.regole"), W - 60)) {
				g.centeredText(font, l, left + W / 2, y, MUTED);
				y += 10;
			}
			super.extractRenderState(g);
			return;
		}
		// the cards of the other, seen from behind
		for (int k = 0; k < view.rival(); k++) {
			card(g, -1, left + 134 + k * 20, top - 14, FULL);
		}
		// the deck, with the trump half under it
		if (view.trump() >= 0 && !over()) {
			card(g, view.trump(), left + W - 62, top + 74, view.deck() > 0 ? FULL : 0x90FFFFFF);
		}
		for (int k = 0; k < Math.min(3, (view.deck() + 9) / 10); k++) {
			card(g, -1, left + W - 44 + k, top + 74 - k, FULL);
		}
		if (view.deck() > 0) {
			right(g, Component.literal("" + view.deck()), top + 133, MUTED);
		}
		drawTable(g);
		drawHand(g);
		drawScore(g);
		if (over()) {
			drawEnd(g);
		}
		super.extractRenderState(g);
	}

	private void drawTable(GuiGraphicsExtractor g) {
		int[] table = view.table();
		List<int[]> ways = chosen >= 0 && chosen < view.ways().size() && view.turn() == 0 ? view.ways().get(chosen) : List.of();
		int[] takes = ways.isEmpty() ? new int[0] : ways.get(Math.min(way, ways.size() - 1));
		Gioco.Mossa last = view.last();
		for (int k = 0; k < table.length; k++) {
			int[] at = place(k, table.length);
			for (int t : takes) {
				if (t == table[k]) {
					g.fill(at[0] - 2, at[1] - 2, at[0] + CW + 2, at[1] + CH + 2, GOLD);
				}
			}
			float t = last != null && last.card() == table[k] && age < FLIGHT ? age / FLIGHT : 1, fromX = left + W / 2f - 17, fromY = last != null && last.who() == 1 ? top - 14 : top + H - CH;
			card(g, table[k], fromX + (at[0] - fromX) * t, fromY + (at[1] - fromY) * t, FULL);
		}
		// what has just been taken lies there for a moment, then goes to who took it
		if (last != null && last.taken().length > 0 && age < GONE) {
			float away = age < SEEN ? 0 : (age - SEEN) / (GONE - SEEN);
			int many = last.taken().length, tint = (int) ((1 - away) * 255) << 24 | 0xFFFFFF;
			for (int k = 0; k < many; k++) {
				int x = left + 146 - many * 18 + k * 36, y = top + 80 + (table.length > 0 ? 18 : 0);
				g.fill(x - 2, y - 2, x + CW + 2, y + CH + 2, (int) ((1 - away) * 130) << 24);
				card(g, last.taken()[k], x, y + (last.to() == 1 ? -60 : 60) * away, tint);
			}
		}
	}

	private void drawHand(GuiGraphicsExtractor g) {
		int hover = view.turn() == 0 ? under(g.mouseX(), g.mouseY()) : -1;
		if (hover >= 0 && hover != chosen) {
			chosen = hover;
			way = 0;
		}
		for (int k = 0; k < view.hand().length; k++) {
			g.fill(handX(k) + 2, handY(k) + 3, handX(k) + CW + 2, handY(k) + CH + 2, SHADE);
			card(g, view.hand()[k], handX(k), handY(k), view.turn() == 0 ? FULL : 0xFFC4C4C4);
		}
		if (hover >= 0) {
			MutableComponent tip = name(view.hand()[hover]);
			if (view.ways().get(hover).size() > 1) {
				tip.append(Component.literal("\n")).append(Component.translatable("trapani_mafia.carte.altro_modo").withStyle(ChatFormatting.GRAY));
			}
			g.setTooltipForNextFrame(font, font.split(tip, 170), g.mouseX(), g.mouseY() - 16);
		}
	}

	private void drawScore(GuiGraphicsExtractor g) {
		boolean briscola = view.game().equals("briscola");
		String what = briscola ? "trapani_mafia.carte.punti" : "trapani_mafia.carte.scope";
		g.text(font, Component.translatable(what, view.theirs()), left + 52, top + 14, LIGHT, true);
		g.text(font, Component.translatable("trapani_mafia.carte.prese", view.theirCards()), left + 52, top + 25, MUTED, false);
		if (!over()) {
			g.text(font, Component.translatable(what, view.mine()), left + 12, top + H - 30, LIGHT, true);
			g.text(font, Component.translatable("trapani_mafia.carte.prese", view.myCards()), left + 12, top + H - 19, MUTED, false);
			right(g, Component.translatable(view.turn() == 0 ? "trapani_mafia.carte.tocca_a_te" : "trapani_mafia.carte.pensa"), top + H - 19, view.turn() == 0 ? GOLD : MUTED);
		}
		if (briscola && !over()) {
			right(g, Component.translatable("trapani_mafia.carte.briscola_a", Component.translatable(Carte.suitKey(view.trump()))), top + 60, GOLD);
		}
		Gioco.Mossa last = view.last();
		if (last != null && !last.event().isEmpty() && age < 40 && !over()) {
			Component loud = Component.translatable("trapani_mafia.carte.evento." + last.event()).withStyle(ChatFormatting.BOLD);
			g.pose().pushMatrix();
			g.pose().translate(left + W / 2f - font.width(loud), top + 137);
			g.pose().scale(2f, 2f);
			g.text(font, loud, 0, 0, GOLD, true);
			g.pose().popMatrix();
		}
	}

	private void drawEnd(GuiGraphicsExtractor g) {
		int w = 200, h = 36 + view.count().size() * 11, x = left + (W - w) / 2, y = top + 62;
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, WOOD);
		g.fill(x, y, x + w, y + h, 0xF41E3A2C);
		g.centeredText(font, Component.translatable("trapani_mafia.carte.fine." + (view.winner() < 0 ? "pari" : view.winner() == 0 ? "vinto" : "perso")).withStyle(ChatFormatting.BOLD), x + w / 2, y + 6, GOLD);
		g.text(font, Component.translatable("trapani_mafia.carte.conto.tu"), x + w - 66, y + 18, MUTED, false);
		g.text(font, Component.translatable("trapani_mafia.carte.conto.lui"), x + w - 32, y + 18, MUTED, false);
		int row = y + 30;
		for (Gioco.Riga r : view.count()) {
			g.text(font, Component.translatable(r.key()), x + 8, row, LIGHT, false);
			g.text(font, "" + r.first(), x + w - 60, row, r.first() > r.second() ? GOLD : LIGHT, false);
			g.text(font, "" + r.second(), x + w - 26, row, r.second() > r.first() ? GOLD : LIGHT, false);
			row += 11;
		}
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
