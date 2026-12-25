package it.trapanimafia.realestate.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * An app of the phone whose pages are written by the server ({@link Pagine#app}). A page whose number has a slash is inside another: the arrow goes back to it. The action of a button that ends with
 * a star takes along what has been written in the field at the top.
 */
public final class PaginaApp implements PhoneApps.App {
	private static final Map<String, Pagina> PAGINE = new HashMap<>();
	private static final Map<String, Integer> NUMERI = new HashMap<>();

	private final String book, glyph;
	private final Component name, hint;
	private final int color, order, length;
	private final PaginaVista vista = new PaginaVista();
	private String typed = "";
	private boolean clear;

	/** @param hint what the field at the top says when it is empty, or null for an app without one; {@code length} how much one can write in it */
	public PaginaApp(String book, Component name, int color, String glyph, int order, Component hint, int length) {
		this.book = book;
		this.name = name;
		this.color = color;
		this.glyph = glyph;
		this.order = order;
		this.hint = hint;
		this.length = length;
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Pagine.Schermo.TYPE, (payload, context) -> PAGINE.put(payload.libro(), payload.pagina()));
		ClientPlayNetworking.registerGlobalReceiver(Pagine.Portami.TYPE, (payload, context) -> it.trapanimafia.world.client.Navigator.go(payload.nome(), payload.x(), payload.z(), 0x2E9E5B));
		ClientPlayNetworking.registerGlobalReceiver(Pagine.Numero.TYPE, (payload, context) -> NUMERI.put(payload.libro(), payload.quanti()));
	}

	/** For the tests: what an app shows. */
	public static void mostra(String book, Pagina page) {
		PAGINE.put(book, page);
	}

	private void ask(String action) {
		if (ClientPlayNetworking.canSend(Pagine.Tocca.TYPE)) {
			ClientPlayNetworking.send(new Pagine.Tocca(book, action));
		}
	}

	@Override
	public String id() {
		return book;
	}

	@Override
	public Component name() {
		return name;
	}

	@Override
	public int color() {
		return color;
	}

	@Override
	public String glyph() {
		return glyph;
	}

	@Override
	public int order() {
		return order;
	}

	@Override
	public int badge() {
		return NUMERI.getOrDefault(book, 0);
	}

	@Override
	public void onOpen() {
		typed = "";
		ask("");
	}

	@Override
	public Component search() {
		return hint;
	}

	@Override
	public int searchLength() {
		return length;
	}

	@Override
	public void typed(String text) {
		typed = text;
	}

	@Override
	public boolean cleared() {
		boolean was = clear;
		clear = false;
		return was;
	}

	@Override
	public boolean back() {
		Pagina page = PAGINE.get(book);
		if (page == null || page.id().indexOf('/') < 0) {
			return false;
		}
		ask(book + ":indietro");
		return true;
	}

	@Override
	public boolean click(double x, double y) {
		return vista.clicca(x, y, action -> {
			if (action.endsWith("*")) {
				if (typed.isBlank()) {
					return;
				}
				ask(action.substring(0, action.length() - 1) + typed.trim());
				typed = "";
				clear = true;
			} else {
				ask(action);
			}
		});
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		Pagina page = PAGINE.get(book);
		if (page == null || page.voci().isEmpty()) {
			return Talianu.wrap(g, font, Component.translatable("trapani_mafia.app.attesa"), x, y, w, 0xFF6B7380, 0xFF6B7380);
		}
		return vista.disegna(g, font, page, x, y, w, x, y) - y;
	}
}
