package it.trapanimafia.events.client;

import it.trapanimafia.events.corrieri.Corrieri;
import it.trapanimafia.phone.client.PhoneApps;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The «Pacchi» app (phase 19 [UL-9, UL-10]): the things one may order from far away, with their price and the button to order, and one's parcels with
 * where each stands: travelling, in delivery, with a neighbour, in the locker with its code, back to the sender. Asked for on opening and after an order.
 */
final class PacchiApp implements PhoneApps.App {
	private static Corrieri.Stato state = new Corrieri.Stato(List.of(), List.of());
	/** Where the buttons of the last drawing are: {top, bottom} in content coordinates, and the item of each. */
	private final List<int[]> buttons = new ArrayList<>();
	private final List<String> items = new ArrayList<>();
	private int width;

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Corrieri.Stato.TYPE, (s, context) -> state = s);
		PhoneApps.register(new PacchiApp());
	}

	public String id() {
		return "pacchi";
	}

	public Component name() {
		return Component.translatable("trapani_mafia.phone.app.pacchi");
	}

	public int color() {
		return 0xFFB8732E;
	}

	public String glyph() {
		return "Pac";
	}

	public int order() {
		return 64;
	}

	@Override
	public void onOpen() {
		ClientPlayNetworking.send(new Corrieri.Chiedi("lista"));
	}

	private static String money(long cents) {
		return String.format(java.util.Locale.ITALY, "%d,%02d €", cents / 100, cents % 100);
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		int start = y;
		width = w;
		buttons.clear();
		items.clear();
		g.text(font, Component.translatable("trapani_mafia.corrieri.app.titolo").withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
		y += 12;
		for (String row : state.righe()) {
			y += it.trapanimafia.client.Talianu.wrap(g, font, Corrieri.line(row), x + 6, y, w - 6, 0xFF2E4A6B, 0xFF6B7380);
			g.fill(x, y - 7, x + 3, y - 4, 0xFFB8732E);
			y += 2;
		}
		y += 6;
		g.text(font, Component.translatable("trapani_mafia.corrieri.app.catalogo", money(490)).withStyle(ChatFormatting.BOLD), x, y, 0xFF20242B, false);
		y += 12;
		for (String entry : state.catalogo()) {
			String[] parts = entry.split("\\|");
			Identifier key = Identifier.tryParse(parts[0]);
			Item item = key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
			if (item == null) {
				continue;
			}
			ItemStack stack = new ItemStack(item);
			g.item(stack, x, y - 2);
			g.text(font, stack.getHoverName(), x + 20, y + 2, 0xFF20242B, false);
			String price = money(Long.parseLong(parts[1]));
			g.text(font, Component.literal(price), x + w - 70 - font.width(price), y + 2, 0xFF4A5260, false);
			g.fill(x + w - 62, y, x + w - 2, y + 12, 0xFFB8732E);
			g.centeredText(font, Component.translatable("trapani_mafia.corrieri.app.ordina"), x + w - 32, y + 2, 0xFFFFFFFF);
			buttons.add(new int[] {y - start, y - start + 12});
			items.add(parts[0]);
			y += 18;
		}
		return y - start;
	}

	@Override
	public boolean click(double x, double y) {
		if (x < width - 62) {
			return false;
		}
		for (int k = 0; k < buttons.size(); k++) {
			if (y >= buttons.get(k)[0] && y <= buttons.get(k)[1]) {
				ClientPlayNetworking.send(new Corrieri.Chiedi("ordina:" + items.get(k)));
				return true;
			}
		}
		return false;
	}
}
