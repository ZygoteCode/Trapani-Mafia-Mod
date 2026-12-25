package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.calcetto.Calcetto;
import it.trapanimafia.usi.calcetto.Calcetto.Vista;
import it.trapanimafia.usi.calcetto.CalcettoGioco.Apre;
import it.trapanimafia.usi.calcetto.CalcettoGioco.Mano;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The table football from above (phase 23 [NC3-116]): the rods go up and down with the mouse, a click or the space bar kicks. One's own goal is always on the left. */
public final class CalcettoScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/calcetto/campo.png");
	private static final String K = "trapani_mafia.calcetto.";
	private static final int W = 298, H = 181, EDGE = 14, SHEET_W = 320, SHEET_H = 224;
	private static final double CM = 2.25;
	private static final int BACK = 0xFF241B16, LIGHT = 0xFFF4EBD8, MUTED = 0xFFB9A994, GOLD = 0xFFF0C869, RED = 0xFFD63A30, BLUE = 0xFF346CCC;
	private Apre chi;
	private long prima, dopo, quando;
	private int left, top;
	private float mandata = 9;
	private double topo;
	private boolean tiro, finita;

	public CalcettoScreen(Apre chi) {
		super(Component.translatable(K + "titolo"));
		this.chi = chi;
	}

	/** Somebody has come to the other side. */
	public void aggiorna(Apre now) {
		chi = now;
		prima = dopo = 0;
		quando = 0;
	}

	/** The table a moment later. */
	public void campo(long number) {
		prima = quando == 0 ? number : dopo;
		dopo = number;
		quando = System.currentTimeMillis();
		Vista v = Calcetto.vista(number, chi.lato());
		boolean over = v.mie() >= Calcetto.GOL || v.sue() >= Calcetto.GOL;
		if (over != finita) {
			finita = over;
			rebuildWidgets();
		}
	}

	private static void manda(float hand, int what) {
		if (ClientPlayNetworking.canSend(Mano.TYPE)) {
			ClientPlayNetworking.send(new Mano(hand, what));
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(36, (height - H) / 2 + 8);
		if (finita) {
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable(K + "rivincita"), b -> manda(0, 4)).bounds(left + W / 2 - 104, top + H / 2 + 14, 100, 20).build()));
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable(K + "lascia"), b -> onClose()).bounds(left + W / 2 + 4, top + H / 2 + 14, 100, 20).build()));
		} else {
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable(K + "semplice"), b -> {
				manda(0, 3);
				super.onClose();
			}).bounds(left + W - 84, top + H + 3, 84, 16).build()));
		}
	}

	private float mano(double my) {
		return (float) Math.clamp((my - (top + H / 2.0)) / (H * 0.36), -1, 1);
	}

	@Override
	public void tick() {
		float hand = mano(topo);
		if (!finita && (tiro || Math.abs(hand - mandata) > 0.004)) {
			manda(hand, tiro ? 1 : 0);
			mandata = hand;
			tiro = false;
		}
	}

	private void pezzo(GuiGraphicsExtractor g, double x, double y, int u, int v, int w, int h) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.blit(GuiPipeline.TEXTURED, SHEET, 0, 0, (float) u, (float) v, w, h, w, h, SHEET_W, SHEET_H, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	private static double fra(double a, double b, double t) {
		return a + (b - a) * t;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		topo = g.mouseY();
		double t = quando == 0 ? 1 : Math.clamp((System.currentTimeMillis() - quando) / 50.0, 0, 1);
		Vista a = Calcetto.vista(prima, chi.lato()), b = Calcetto.vista(dopo, chi.lato());
		if (Math.abs(a.x() - b.x()) > 14) { // a new ball does not fly across the table
			a = b;
		}
		double mine = fra(a.mia(), b.mia(), t), theirs = fra(a.sua(), b.sua(), t), bx = fra(a.x(), b.x(), t), by = fra(a.y(), b.y(), t);
		punti(g, b);
		g.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0f, 0f, W, H, SHEET_W, SHEET_H);
		double fx = left + EDGE, fy = top + EDGE;
		if (!b.attesa() || System.currentTimeMillis() / 120 % 2 == 0) {
			pezzo(g, fx + bx * CM - 5.6, fy + by * CM - 5.6, 144, 184, 12, 12);
		}
		g.nextStratum();
		for (int rod = 0; rod < 8; rod++) {
			boolean me = Calcetto.di(rod) == 0;
			double hand = me ? mine : theirs, kick = me ? b.mioCalcio() : b.suoCalcio(), x = fx + Calcetto.asta(rod) * CM;
			int rx = (int) Math.round(x), out = (int) Math.round(hand * 7);
			g.fill(rx - 1, top - 5, rx + 2, top + H + 5, 0xFF7C848C);
			g.fill(rx, top - 5, rx + 1, top + H + 5, 0xFFE6ECF0);
			pezzo(g, x - 4, me ? top + H - 4 + out : top - 12 + out, me ? 160 : 170, 184, 8, 16);
			for (int m = 0; m < Calcetto.omini(rod); m++) {
				double y = fy + Calcetto.omino(rod, m, hand) * CM;
				int frame = kick <= 0 ? 0 : kick < 0.6 ? 1 : 2;
				pezzo(g, me ? x - 8.4 : x - 13.6, y - 7, (me ? 0 : 72) + 24 * frame, 184, 22, 14);
			}
		}
		if (finita) {
			g.nextStratum();
			int y = top + H / 2 - 22;
			g.fill(left + 52, y - 8, left + W - 52, y + 64, 0xE0241B16);
			g.centeredText(font, Component.translatable(K + (b.mie() > b.sue() ? "hai_vinto" : "ha_vinto"), chi.altro()), left + W / 2, y + 4, GOLD);
			g.centeredText(font, Component.literal(b.mie() + " - " + b.sue()), left + W / 2, y + 18, LIGHT);
		} else {
			Talianu.text(g, font, Component.translatable(K + "come"), left + 2, top + H + 7, MUTED, false);
		}
		super.extractRenderState(g);
	}

	private void punti(GuiGraphicsExtractor g, Vista v) {
		int y = top - 35;
		g.fill(left + 40, y, left + W - 40, y + 15, BACK);
		g.fill(left + 40, y, left + 43, y + 15, RED);
		g.fill(left + W - 43, y, left + W - 40, y + 15, BLUE);
		g.text(font, Component.translatable(K + "tu"), left + 49, y + 4, MUTED, false);
		Component other = Component.literal(chi.altro());
		g.text(font, other, left + W - 49 - font.width(other), y + 4, MUTED, false);
		g.centeredText(font, Component.literal(v.mie() + "  :  " + v.sue()), left + W / 2, y + 4, LIGHT);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		tiro = true;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE && !finita) {
			tiro = true;
			return true;
		}
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void onClose() {
		manda(0, 2);
		super.onClose();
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
