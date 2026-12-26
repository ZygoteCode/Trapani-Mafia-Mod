package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Ricettario;
import it.trapanimafia.usi.cucina.Ricetta;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The cookery notebook by the stove: the dishes on the left page, how one is made and what it takes on the right one. */
public final class RicettarioScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/cucina/quaderno.png");
	private static final int W = 312, H = 208, ROW = 21, INK = 0xFF2A3A6A, DARK = 0xFF3C2E24, RED = 0xFFB0342C, GREEN = 0xFF2E7A3C;
	/** How many dishes a page of the notebook holds. */
	private static final int RIGHE = 7;

	private final List<Ricetta> recipes;
	private int left, top, chosen, first;
	private Button fire;

	public RicettarioScreen(Ricettario view) {
		super(Component.translatable("trapani_mafia.cucina.title"));
		this.recipes = Ricetta.at(view.station());
		for (int k = 0; k < recipes.size(); k++) {
			if (ready(recipes.get(k))) { // the first that can be done now
				chosen = k;
				first = k / RIGHE * RIGHE;
				break;
			}
		}
	}

	private static ItemStack thing(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
	}

	private static int count(Ricetta.Serve need) {
		var player = net.minecraft.client.Minecraft.getInstance().player;
		int n = 0;
		for (int k = 0; player != null && k < player.getInventory().getContainerSize(); k++) {
			ItemStack stack = player.getInventory().getItem(k);
			if (!stack.isEmpty() && need.things().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
				n += stack.getCount();
			}
		}
		return n;
	}

	private static boolean ready(Ricetta r) {
		return r.needs().stream().allMatch(n -> count(n) >= n.many());
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
		fire = addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.cucina.fuoco"), b -> {
			if (ClientPlayNetworking.canSend(Ricettario.Cucina.TYPE)) {
				ClientPlayNetworking.send(new Ricettario.Cucina(recipes.get(chosen).id()));
			}
			onClose();
		}).bounds(left + 182, top + H - 34, 100, 20).build()));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = (int) Math.floor((event.y() - top - 32) / ROW);
		if (event.x() > left + 10 && event.x() < left + 150 && k >= 0 && k < RIGHE && first + k < recipes.size()) {
			chosen = first + k;
			return true;
		}
		if (recipes.size() > RIGHE && k == RIGHE && event.x() > left + 10 && event.x() < left + 150) { // the corner of the page
			first = event.x() < left + 80 ? Math.max(0, first - RIGHE) : first + RIGHE < recipes.size() ? first + RIGHE : first;
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	private String fit(String text, int most) {
		return font.width(text) <= most ? text : font.plainSubstrByWidth(text, most - font.width("…")) + "…";
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0f, 0f, 320, 212, 320, 212, 320, 212, 0xFFFFFFFF);
		g.text(font, getTitle().copy().withStyle(ChatFormatting.BOLD), left + 26, top + 15, RED, false);
		if (recipes.size() > RIGHE) {
			int y = top + 32 + RIGHE * ROW + 4, pages = (recipes.size() + RIGHE - 1) / RIGHE;
			g.text(font, "◀", left + 30, y, first > 0 ? RED : 0xFFC9BDA4, false);
			g.text(font, "▶", left + 132, y, first + RIGHE < recipes.size() ? RED : 0xFFC9BDA4, false);
			String where = first / RIGHE + 1 + " / " + pages;
			g.text(font, where, left + 85 - font.width(where) / 2, y, INK, false);
		}
		for (int k = first; k < Math.min(recipes.size(), first + RIGHE); k++) {
			Ricetta r = recipes.get(k);
			int y = top + 32 + (k - first) * ROW;
			if (k == chosen) { // the marker pen
				g.fill(left + 24, y + 2, left + 146, y + 17, 0x70FFE04A);
			}
			ItemStack dish = thing(r.gives());
			g.fakeItem(dish, left + 26, y + 1);
			g.text(font, fit(dish.getHoverName().getString(), 88), left + 46, y + 5, k == chosen ? DARK : INK, false);
			if (ready(r)) {
				g.text(font, "✔", left + 137, y + 5, GREEN, false);
			}
		}
		Ricetta r = recipes.get(chosen);
		ItemStack dish = thing(r.gives());
		g.pose().pushMatrix();
		g.pose().translate(left + 168, top + 14);
		g.pose().scale(2, 2);
		g.fakeItem(dish, 0, 0);
		g.pose().popMatrix();
		int y = top + 17;
		for (var line : font.split(dish.getHoverName().copy().withStyle(ChatFormatting.BOLD), 84)) {
			g.text(font, line, left + 204, y, RED, false);
			y += 10;
		}
		g.text(font, Component.translatable("trapani_mafia.cucina.resa", r.many(), r.ticks() / 20), left + 204, y + 1, INK, false);
		y = Math.max(top + 52, y + 13);
		for (var line : font.split(Component.translatable(r.storyKey()), 122)) {
			g.text(font, line, left + 168, y, DARK, false);
			y += 9;
		}
		y += 4;
		for (Ricetta.Serve need : r.needs()) {
			boolean any = need.things().size() > 1;
			int which = any ? (int) (System.currentTimeMillis() / 1200 % need.things().size()) : 0, has = count(need);
			ItemStack stack = thing(need.things().get(which));
			g.fakeItem(stack, left + 166, y - 4);
			String name = any ? Component.translatable("trapani_mafia.cucina.pesce").getString() : stack.getHoverName().getString(), much = Math.min(has, 99) + "/" + need.many();
			g.text(font, fit(name, 78), left + 185, y, INK, false);
			g.text(font, much, left + 290 - font.width(much), y, has >= need.many() ? GREEN : RED, false);
			y += 15;
		}
		fire.active = ready(r);
		super.extractRenderState(g);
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
