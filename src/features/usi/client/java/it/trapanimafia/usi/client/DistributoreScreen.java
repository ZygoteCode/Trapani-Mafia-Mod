package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.economy.Money;
import it.trapanimafia.usi.Distributore;
import it.trapanimafia.usi.Distributore.Molla;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The vending machine close up (phase 22 [CO-9]): nine springs behind the glass, the price under each; the one that is pressed turns, and the thing falls. */
public final class DistributoreScreen extends Screen {
	private static final int W = 176, H = 200, CELL = 40;
	private final Distributore view;
	private int left, top, cade = -1;
	private long quando;

	public DistributoreScreen(Distributore view) {
		super(Component.translatable("trapani_mafia.usi.distributore.titolo"));
		this.view = view;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
	}

	private int cella(double mx, double my) {
		int c = (int) Math.floor((mx - left - 12) / CELL), r = (int) Math.floor((my - top - 26) / (CELL + 4));
		return c < 0 || c > 2 || r < 0 || r > 2 ? -1 : r * 3 + c;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left, top, left + W, top + H, 0xFF9E2A25);
		g.fill(left + 2, top + 2, left + W - 2, top + H - 2, 0xFFC23A33);
		Talianu.text(g, font, title, left + 12, top + 9, 0xFFFFF4DC, true);
		int x0 = left + 10, y0 = top + 22;
		g.fillGradient(x0, y0, x0 + 3 * CELL + 4, y0 + 3 * (CELL + 4) + 4, 0xFF2C3E4A, 0xFF16222A);
		long now = System.currentTimeMillis();
		int over = cella(g.mouseX(), g.mouseY());
		for (int k = 0; k < Distributore.MOLLE.size(); k++) {
			Molla m = Distributore.MOLLE.get(k);
			int x = left + 12 + k % 3 * CELL, y = top + 26 + k / 3 * (CELL + 4);
			g.fill(x, y, x + CELL, y + CELL, k == over ? 0x40FFFFFF : 0x18FFFFFF);
			g.fill(x, y + 27, x + CELL, y + 29, 0xFF8D99A2);
			double t = k == cade ? (now - quando) / 700.0 : 2;
			ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(m.item())));
			for (int back = 1; back >= 0; back--) { // one behind the other, a little higher
				g.item(stack, x + 12 + back * 3, y + 10 - back * 3);
			}
			if (t < 1) { // the first one comes forward and drops
				g.nextStratum();
				g.item(stack, x + 12, y + 10 + (int) (t * t * (top + H - 40 - y)));
			}
			g.centeredText(font, Component.literal(Money.format(m.cents())), x + CELL / 2, y + 31, k == over ? 0xFFF6D98A : 0xFFE8EEF2);
		}
		int px = left + 12 + 3 * CELL + 8;
		g.fill(px, top + 26, left + W - 10, top + 76, 0xFF23282D);
		g.fill(px + 3, top + 29, left + W - 13, top + 39, 0xFF1F5B35);
		g.centeredText(font, Component.literal(over < 0 ? "--" : String.valueOf(over + 1)), (px + left + W - 10) / 2, top + 30, 0xFF9CF2B0);
		for (int k = 0; k < 9; k++) {
			g.fill(px + 4 + k % 3 * 6, top + 43 + k / 3 * 9, px + 9 + k % 3 * 6, top + 50 + k / 3 * 9, k == over ? 0xFFF6D98A : 0xFFC9D0D5);
		}
		g.fill(left + 12, top + H - 32, left + 12 + 3 * CELL, top + H - 12, 0xFF1A1E22);
		g.fill(left + 14, top + H - 30, left + 10 + 3 * CELL, top + H - 24, 0xFF353C43);
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = cella(event.x(), event.y());
		if (k >= 0 && k < Distributore.MOLLE.size()) {
			if (System.currentTimeMillis() - quando > 700) {
				cade = k;
				quando = System.currentTimeMillis();
				ClientPlayNetworking.send(new Distributore.Preme(view.pos(), k));
			}
			return true;
		}
		if (event.x() < left || event.x() > left + W || event.y() < top || event.y() > top + H) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, twice);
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
