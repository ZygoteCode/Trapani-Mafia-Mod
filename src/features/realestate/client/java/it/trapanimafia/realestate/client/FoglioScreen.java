package it.trapanimafia.realestate.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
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
	/** Where one writes, on the sheets that want a number or a word (phase 32). */
	private EditBox campo;

	public FoglioScreen(Pagina page) {
		super(Component.translatable("trapani_mafia.foglio"));
		this.page = page;
	}

	void aggiorna(Pagina now) {
		if (now.voci().isEmpty()) {
			onClose();
		} else {
			page = now;
			if (campo != null) {
				campo.setValue("");
				prepara();
			}
		}
	}

	/** The button that takes what has been written, or null. */
	private String chiede() {
		return page.voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO && v.azione().endsWith("*")).map(Pagina.Voce::azione).findFirst().orElse(null);
	}

	private void prepara() {
		campo.setVisible(chiede() != null);
		if (campo.isVisible()) {
			setFocused(campo);
		}
	}

	/** Whether it is longer than the screen. */
	boolean lungo() {
		return content + 34 > tall;
	}

	private void manda(String action) {
		if (!action.endsWith("*")) {
			ClientPlayNetworking.send(new Pagine.Preme(action));
		} else if (!campo.getValue().isBlank()) {
			ClientPlayNetworking.send(new Pagine.Preme(action.substring(0, action.length() - 1) + campo.getValue().trim()));
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = 14;
		tall = height - 28;
		String typed = campo == null ? "" : campo.getValue();
		campo = addRenderableWidget(new EditBox(font, left + MARGIN, top, W - 2 * MARGIN, 16, Component.translatable("trapani_mafia.foglio.scrivi")));
		campo.setMaxLength(40);
		campo.setHint(Component.translatable("trapani_mafia.foglio.scrivi"));
		campo.setValue(typed);
		prepara();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int field = campo.isVisible() ? 22 : 0, shown = Math.min(tall, content + 34 + field);
		g.fill(left + 3, top + 4, left + W + 3, top + shown + 4, 0x50000000);
		g.fill(left, top, left + W, top + shown, 0xFFF7F2E4);
		g.fill(left, top, left + W, top + 1, 0xFFFFFFFF);
		g.fill(left, top + shown - 1, left + W, top + shown, 0xFFCFC5AC);
		g.enableScissor(left, top + 10, left + W, top + shown - 6 - field);
		content = vista.disegna(g, font, page, left + MARGIN, top + 14 - scroll, W - 2 * MARGIN, left, top) - (top + 14 - scroll);
		g.disableScissor();
		scroll = Math.clamp(scroll, 0, Math.max(0, content + 24 + field - tall));
		campo.setY(top + shown - 24);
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
		if (campo.isVisible() && event.y() >= campo.getY() && event.y() < campo.getY() + campo.getHeight()) {
			return super.mouseClicked(event, twice);
		}
		return vista.clicca(event.x() - left, event.y() - top, this::manda) || super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double up) {
		scroll = Math.clamp(scroll - (int) Math.signum(up) * 18, 0, Math.max(0, content + 24 + (campo.isVisible() ? 22 : 0) - tall));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (campo.isVisible() && campo.isFocused() && event.key() != 256) { // but for the key that closes, all of them are for who writes
			if (event.key() == 257 || event.key() == 335) {
				manda(chiede());
				return true;
			}
			return super.keyPressed(event);
		}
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
