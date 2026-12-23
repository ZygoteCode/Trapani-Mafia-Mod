package it.trapanimafia.realestate.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A page of the server on a sheet of paper (phase 23): pinned at the top, as long as it takes, to be scrolled when it is longer than the screen. */
public final class FoglioScreen extends Screen {
	private static final int W = 214, MARGIN = 14;
	private Pagina page;
	private final PaginaVista vista = new PaginaVista();
	private int left, top, tall, scroll, content;

	public FoglioScreen(Pagina page) {
		super(Component.translatable("trapani_mafia.foglio"));
		this.page = page;
	}

	void aggiorna(Pagina now) {
		if (now.voci().isEmpty()) {
			onClose();
		} else {
			page = now;
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = 14;
		tall = height - 28;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int shown = Math.min(tall, content + 34);
		g.fill(left + 3, top + 4, left + W + 3, top + shown + 4, 0x50000000);
		g.fill(left, top, left + W, top + shown, 0xFFF7F2E4);
		g.fill(left, top, left + W, top + 1, 0xFFFFFFFF);
		g.fill(left, top + shown - 1, left + W, top + shown, 0xFFCFC5AC);
		g.enableScissor(left, top + 10, left + W, top + shown - 6);
		content = vista.disegna(g, font, page, left + MARGIN, top + 14 - scroll, W - 2 * MARGIN, left, top) - (top + 14 - scroll);
		g.disableScissor();
		scroll = Math.clamp(scroll, 0, Math.max(0, content + 24 - tall));
		int cx = left + W / 2; // the drawing pin
		g.fill(cx - 3, top - 3, cx + 3, top + 3, 0xFFB5322A);
		g.fill(cx - 2, top - 2, cx, top, 0xFFE2716A);
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (event.x() < left || event.x() > left + W || event.y() < top || event.y() > top + tall) {
			onClose();
			return true;
		}
		return vista.clicca(event.x() - left, event.y() - top, a -> ClientPlayNetworking.send(new Pagine.Preme(a))) || super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double up) {
		scroll = Math.clamp(scroll - (int) Math.signum(up) * 18, 0, Math.max(0, content + 24 - tall));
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
