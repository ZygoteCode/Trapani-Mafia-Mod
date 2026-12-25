package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.sera.Freccette;
import it.trapanimafia.usi.sera.FreccetteGioco.Dardo;
import it.trapanimafia.usi.sera.FreccetteGioco.Stato;
import it.trapanimafia.usi.sera.FreccetteGioco.Tira;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The dartboard close up (phase 22 [NC3-116]): one keeps the button down, the hand trembles, is still for a moment, then tires; the dart goes when one lets go. */
public final class FreccetteScreen extends Screen {
	private static final Identifier BOARD = TrapaniIds.id("textures/block/arredi/sera_freccette.png");
	private static final String K = "trapani_mafia.sera.freccette.";
	private static final int R = 92;
	private Stato view;
	private int cx, cy;
	/** When the arm went up, 0 while it is down. */
	private long su;

	public FreccetteScreen(Stato view) {
		super(Component.translatable(K + "titolo"));
		this.view = view;
	}

	/** The next state of the match, while the board is open. */
	public void aggiorna(Stato now) {
		view = now;
		su = 0;
	}

	@Override
	protected void init() {
		cx = width / 2 - 40;
		cy = height / 2;
	}

	private int ticks() {
		return su == 0 ? 0 : (int) ((System.currentTimeMillis() - su) / 50);
	}

	/** How a seconds bar looks: green while the hand is still. */
	static int colore(double seconds) {
		double a = Freccette.tremito(seconds);
		return a < 0.045 ? 0xFF5BC46A : a < 0.075 ? 0xFFE9BE3B : 0xFFD2473A;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(cx - R - 12, cy - R - 12, cx + R + 100, cy + R + 12, 0xFF3A2618);
		g.fill(cx - R - 9, cy - R - 9, cx + R + 97, cy + R + 9, 0xFF5A3B24);
		g.blit(GuiPipeline.TEXTURED, BOARD, cx - R, cy - R, 0f, 0f, 2 * R, 2 * R, 2 * R, 2 * R);
		for (int k = 0; k < 20; k++) { // the numbers, round the edge
			double a = Math.toRadians(k * 18);
			int x = cx + (int) Math.round(Math.sin(a) * R * 0.885), y = cy - (int) Math.round(Math.cos(a) * R * 0.885);
			int n = numero(k);
			g.centeredText(font, Component.literal(String.valueOf(n)), x, y - 4, 0xFFF4F0E2);
		}
		for (Dardo d : view.ultimi()) {
			int x = cx + Math.round(d.x() * R), y = cy + Math.round(d.y() * R), c = d.suo() ? 0xFF3C7BD0 : 0xFFE0483C;
			g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF1B1C1F);
			g.fill(x, y, x + 1, y + 1, 0xFFF4F0E2);
			g.fill(x + 2, y - 4, x + 4, y - 1, c);
			g.fill(x + 4, y - 7, x + 7, y - 3, c);
		}
		int px = cx + R + 8, py = cy - R;
		Talianu.text(g, font, title, px, py, 0xFFF6D98A, true);
		riga(g, px, py + 18, Component.translatable(K + "tu"), view.mio(), 0xFFE0483C);
		riga(g, px, py + 40, Component.literal(view.altro()), view.suo(), 0xFF3C7BD0);
		for (int k = 0; k < view.dardi(); k++) {
			g.fill(px + k * 10, py + 64, px + k * 10 + 3, py + 76, 0xFFC09A48);
			g.fill(px + k * 10 - 2, py + 60, px + k * 10 + 5, py + 65, 0xFFE0483C);
		}
		int turn = 0;
		for (Dardo d : view.ultimi()) {
			turn += d.suo() ? 0 : d.punti();
		}
		g.text(font, Component.translatable(K + "turno", turn), px, py + 84, 0xFFE8DEC8, false);
		if (view.esito() != 0) {
			capo(g, Component.translatable(view.esito() == 1 ? K + "hai_vinto" : K + "ha_vinto", view.altro()), px, py + 104, 0xFFF6D98A);
		} else if (su == 0) {
			capo(g, Component.translatable(K + "come"), px, py + 104, 0xFFD8CBB0);
		}
		if (su != 0) {
			double s = ticks() / 20.0;
			double[] hand = Freccette.mano(view.seme(), s);
			int x = (int) Math.round(g.mouseX() + hand[0] * R), y = (int) Math.round(g.mouseY() + hand[1] * R), c = colore(s);
			g.nextStratum();
			g.fill(x - 6, y, x - 1, y + 1, c);
			g.fill(x + 2, y, x + 7, y + 1, c);
			g.fill(x, y - 6, x + 1, y - 1, c);
			g.fill(x, y + 2, x + 1, y + 7, c);
			int wide = (int) Math.round(84 * Math.min(1, s / 3));
			g.fill(px, cy + R - 8, px + 84, cy + R - 4, 0xFF2A1C12);
			g.fill(px, cy + R - 8, px + wide, cy + R - 4, c);
		}
		super.extractRenderState(g);
	}

	private void capo(GuiGraphicsExtractor g, Component text, int x, int y, int colour) {
		int line = y;
		for (var l : font.split(text, 86)) {
			g.text(font, l, x, line, colour, false);
			line += 10;
		}
	}

	private void riga(GuiGraphicsExtractor g, int x, int y, Component who, int left, int colour) {
		g.fill(x, y, x + 84, y + 18, 0xFF2A1C12);
		g.fill(x, y, x + 2, y + 18, colour);
		g.text(font, who, x + 6, y + 5, 0xFFE8DEC8, false);
		String n = String.valueOf(left);
		g.text(font, Component.literal(n), x + 80 - font.width(n), y + 5, 0xFFF6D98A, false);
	}

	private static int numero(int k) {
		double a = Math.toRadians(k * 18);
		return Freccette.punti(0.6 * Math.sin(a), -0.6 * Math.cos(a));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (Math.hypot(event.x() - cx, event.y() - cy) <= R * 1.1) {
			if (view.esito() == 0 && su == 0) {
				su = System.currentTimeMillis();
			}
			return true;
		}
		if (event.x() < cx - R - 12 || event.x() > cx + R + 100 || event.y() < cy - R - 12 || event.y() > cy + R + 12) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (su != 0) {
			ClientPlayNetworking.send(new Tira((float) ((event.x() - cx) / R), (float) ((event.y() - cy) / R), ticks()));
			su = 0;
			return true;
		}
		return super.mouseReleased(event);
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
