package it.trapanimafia.sanita.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.sanita.Precisione;
import it.trapanimafia.sanita.SalaOperatoria.Apri;
import it.trapanimafia.sanita.SalaOperatoria.Fatto;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The field of the surgeon (phase 27 [OS-20, OS-40]): a line of light, a point, a ring that closes. Nothing else is shown, on purpose. */
final class PrecisioneScreen extends Screen {
	private static final String K = "trapani_mafia.mestiere.sala.";
	private static final int LARGA = 320, ALTA = 150, PRIMA = 60;
	private final Apri che;
	/** Whether each ring has been caught, or let go by. */
	private final boolean[] presi = new boolean[Precisione.anelli(0).length];
	private long partita;
	private int contati = -1, sopra, colpi, lampo;
	private boolean finito;

	PrecisioneScreen(Apri what) {
		super(Component.translatable(K + "titolo"));
		che = what;
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.translatable(K + "altri"), b -> chiude(-1, 0)).bounds(width / 2 - 85, height / 2 + ALTA / 2 + 34, 170, 18).build());
	}

	/** Ticks since the line has begun to move: it waits a moment for who has just opened the eyes. */
	private double ora() {
		if (partita == 0) {
			partita = System.currentTimeMillis() + 1_500;
		}
		return (System.currentTimeMillis() - partita) / 50.0;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		double t = ora();
		int x0 = (width - LARGA) / 2, y0 = (height - ALTA) / 2;
		double hand = Math.clamp((g.mouseY() - y0) / (double) ALTA, 0, 1);
		conta(t, hand);
		quadro(g, x0, y0, t, hand);
		Talianu.text(g, font, title, x0, y0 - 24, 0xFFBFE6E0, false);
		g.text(font, Component.translatable(K + "quale", che.quale(), che.quanti()), x0 + LARGA - font.width(Component.translatable(K + "quale", che.quale(), che.quanti())), y0 - 24, 0xFF7FA6A8, false);
		g.centeredText(font, Component.translatable(K + "come"), width / 2, y0 + ALTA + 14, 0xFF8FB4B6);
		if (t >= Precisione.DURA && !finito) {
			chiude(sopra, colpi);
			return;
		}
		super.extractRenderState(g);
	}

	/** One count for each tick that has gone by, however many pictures there have been. */
	private void conta(double t, double hand) {
		for (int now = (int) Math.min(t, Precisione.DURA); contati < now; contati++) {
			if (contati >= 0 && Precisione.sopra(che.seme(), contati, hand)) {
				sopra++;
			}
			lampo = Math.max(0, lampo - 1);
		}
	}

	private void quadro(GuiGraphicsExtractor g, int x0, int y0, double t, double hand) {
		g.fill(0, 0, width, height, 0xFF050B10);
		g.fill(x0 - 6, y0 - 6, x0 + LARGA + 6, y0 + ALTA + 6, 0xFF0B1A22);
		g.fill(x0, y0, x0 + LARGA, y0 + ALTA, 0xFF0E242E);
		// the slow beat of a lamp behind, like somebody who sleeps
		int calm = (int) (10 + 8 * Math.sin(t / 22));
		g.fill(x0, y0, x0 + LARGA, y0 + ALTA, calm << 24 | 0x5FC8C0);
		int here = x0 + LARGA * PRIMA / (PRIMA + Precisione.ANTICIPO * 2);
		double perTick = (LARGA - (here - x0)) / (double) Precisione.ANTICIPO;
		int half = (int) Math.round(Precisione.LARGA * ALTA);
		boolean on = t >= 0 && Precisione.sopra(che.seme(), t, hand);
		for (int x = x0; x < x0 + LARGA; x += 2) {
			double at = t + (x - here) / perTick;
			if (at < 0 || at > Precisione.DURA) {
				continue;
			}
			int y = y0 + (int) Math.round(Precisione.linea(che.seme(), at) * ALTA);
			boolean gone = x < here;
			g.fill(x, y - half, x + 2, y + half, gone ? 0x223FA8A0 : 0x443FA8A0);
			g.fill(x, y - 1, x + 2, y + 1, gone ? 0xFF2F6F72 : on ? 0xFF9FF2E6 : 0xFF63C4BC);
		}
		int[] rings = Precisione.anelli(che.seme());
		for (int k = 0; k < rings.length; k++) {
			double left = rings[k] - t;
			if (left < -14 || left > Precisione.ANTICIPO) {
				continue;
			}
			int x = here + (int) Math.round(left * perTick), y = y0 + (int) Math.round(Precisione.linea(che.seme(), rings[k]) * ALTA), r = 6 + (int) Math.round(Math.max(0, left) / 9), c = presi[k] ? 0xFFF6D98A : Math.abs(left) <= Precisione.TOLLERANZA ? 0xFFFFFFFF : 0xFF9AB6B8;
			cerchio(g, x, y, r, c);
		}
		int py = y0 + (int) Math.round(hand * ALTA), c = lampo > 0 ? 0xFFF6D98A : on ? 0xFFFFFFFF : 0xFFE59A7A;
		g.fill(here - 3, py - 3, here + 3, py + 3, c);
		g.fill(here - 1, py - 5, here + 1, py + 5, c);
		g.fill(here - 5, py - 1, here + 5, py + 1, c);
		int wide = (int) Math.round(LARGA * Math.clamp(t / Precisione.DURA, 0, 1));
		g.fill(x0, y0 + ALTA + 3, x0 + LARGA, y0 + ALTA + 5, 0xFF12303A);
		g.fill(x0, y0 + ALTA + 3, x0 + wide, y0 + ALTA + 5, 0xFF63C4BC);
	}

	private static void cerchio(GuiGraphicsExtractor g, int cx, int cy, int r, int colour) {
		int many = Math.max(16, r * 5);
		for (int k = 0; k < many; k++) {
			double a = Math.PI * 2 * k / many;
			int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
			g.fill(x, y, x + 1, y + 1, colour);
		}
	}

	private void preme() {
		int k = Precisione.anello(che.seme(), ora());
		if (k >= 0 && !presi[k]) {
			presi[k] = true;
			colpi++;
			lampo = 8;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		preme();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 32) { // the space bar does as well as the button of the mouse
			preme();
			return true;
		}
		return super.keyPressed(event);
	}

	private void chiude(int on, int hits) {
		if (!finito) {
			finito = true;
			ClientPlayNetworking.send(new Fatto(che.seme(), on, hits));
		}
		super.onClose();
	}

	@Override
	public void onClose() {
		chiude(sopra, colpi);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
