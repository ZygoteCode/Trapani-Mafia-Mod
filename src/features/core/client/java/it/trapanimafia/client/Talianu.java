package it.trapanimafia.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Italian of the "Sicilianu" language (scn_it) on the client (docs/studi/SICILIANIZZAZIONE.md, 4.2):
 * <ul>
 * <li>on hover: the mod's chat messages, buttons and texts of the mod's screens, plus a grey line in the tooltips of
 * the mod's items;</li>
 * <li>beside: in the phone apps and on the board the Italian follows the Sicilian when switched on (I key or the IT
 * chip; the starting state comes from {@code sicilian.italianBeside});</li>
 * <li>Minecraft's own menus: in Sicilian where the mod translates them (assets/minecraft/lang/scn_it.json, phase 17: blocks, items, options,
 * menus, keys, advancements, creatures, death messages), in Italian instead of English for the rest (Minecraft has no Sicilian of its own).</li>
 * </ul>
 * Nothing happens with any other language. The Italian comes from the mod's own tables ({@link ModLang}).
 */
public final class Talianu {
	public static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.italian", InputConstants.KEY_I, TrapaniKeys.CATEGORY));
	private static final Identifier FALLBACK = TrapaniIds.id("italian_fallback");
	private static Boolean beside;
	/** Where the Italian on hover may show (the visible part of a scrolling app); null: everywhere. */
	private static int[] clip;

	private Talianu() {
	}

	static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (KEY.consumeClick()) {
				if (active() && mc.player != null) {
					toggle();
					mc.player.sendOverlayMessage(Component.translatable(beside() ? "trapani_mafia.talianu.toggled.on"
							: "trapani_mafia.talianu.toggled.off").withStyle(ChatFormatting.GRAY));
				}
			}
		});
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> overlay ? message : decorate(message));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> itemLine(stack, lines));
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(FALLBACK,
				(ResourceManagerReloadListener) Talianu::italianFallback);
		ResourceLoader.get(PackType.CLIENT_RESOURCES).addListenerOrdering(ResourceReloaderKeys.Client.LANGUAGES, FALLBACK);
	}

	/** True when the player chose the Sicilian language. */
	public static boolean active() {
		Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.getLanguageManager() != null && ModLang.SICILIAN.equals(mc.getLanguageManager().getSelected());
	}

	private static boolean onHover() {
		return active() && TrapaniConfig.get().sicilian.italianOnHover;
	}

	/** True when the Italian is shown beside the Sicilian in the phone apps and on the board. */
	public static boolean beside() {
		if (beside == null) {
			beside = TrapaniConfig.get().sicilian.italianBeside;
		}
		return beside;
	}

	/** Switches the Italian beside the Sicilian on or off for this session. */
	public static void toggle() {
		beside = !beside();
	}

	/** The I key pressed in one of the mod's screens: switches the Italian beside. @return true if handled */
	public static boolean keyPressed(KeyEvent event) {
		if (active() && KEY.matches(event)) {
			toggle();
			return true;
		}
		return false;
	}

	/** True when the text, in Sicilian, is not the same as in Italian. */
	public static boolean differs(Component text) {
		return !ModLang.text(ModLang.SICILIAN, text).equals(ModLang.text(second(), text));
	}

	/** The Italian of a text of the mod. */
	public static MutableComponent italian(Component text) {
		return Component.literal(ModLang.text(second(), text));
	}

	/** «N talianu: ...», for hovers and tooltips. */
	/** The language beside the Sicilian: Italian, or English for who asked for it in the configuration (phase 17). */
	public static String second() {
		return english() ? "en_us" : ModLang.ITALIAN;
	}

	private static boolean english() {
		return "en_us".equals(TrapaniConfig.get().sicilian.besideLanguage);
	}

	public static Component tooltip(Component text) {
		return Component.translatable(english() ? "trapani_mafia.talianu.hover_en" : "trapani_mafia.talianu.hover", ModLang.text(second(), text)).withStyle(ChatFormatting.GRAY);
	}

	/** Gives a button (or any widget) the Italian of its label as tooltip, with the Sicilian language. @return the widget */
	public static <T extends AbstractWidget> T tip(T widget) {
		if (onHover() && differs(widget.getMessage())) {
			widget.setTooltip(Tooltip.create(tooltip(widget.getMessage())));
		}
		return widget;
	}

	// ------------------------------------------------------------------ drawing in the mod's screens

	/** Limits the Italian on hover to a rectangle (the visible part of a scrolling app) until {@link #unclip()}. */
	public static void clip(int x0, int y0, int x1, int y1) {
		clip = new int[]{x0, y0, x1, y1};
	}

	public static void unclip() {
		clip = null;
	}

	/** Shows the Italian of {@code text} when the mouse is over the given area. */
	public static void hover(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int h) {
		if (!onHover()) {
			return;
		}
		int mx = g.mouseX(), my = g.mouseY();
		if (mx < x || mx >= x + w || my < y || my >= y + h) {
			return;
		}
		if (clip != null && (mx < clip[0] || mx >= clip[2] || my < clip[1] || my >= clip[3])) {
			return;
		}
		if (differs(text)) {
			g.setTooltipForNextFrame(font, tooltip(text), mx, my);
		}
	}

	/** Draws a line of text as {@code g.text} does, with the Italian on hover. */
	public static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color, boolean shadow) {
		g.text(font, text, x, y, color, shadow);
		hover(g, font, text, x, y, font.width(text), 9);
	}

	/**
	 * Draws a wrapped text with the Italian on hover; when the Italian beside is on, the Italian follows in italics in
	 * {@code italianColor}. @return the height drawn (10 pixels a line)
	 */
	public static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color, int italianColor) {
		List<FormattedCharSequence> lines = font.split(text, w);
		int top = y;
		for (FormattedCharSequence l : lines) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		hover(g, font, text, x, top, w, y - top);
		if (active() && beside() && differs(text)) {
			for (FormattedCharSequence l : font.split(italian(text).withStyle(ChatFormatting.ITALIC), w)) {
				g.text(font, l, x, y, italianColor, false);
				y += 10;
			}
		}
		return y - top;
	}

	/** The width of the IT chip (0 without the Sicilian language). */
	public static int chipWidth(Font font) {
		return active() ? font.width(Component.translatable("trapani_mafia.talianu.chip")) + 6 : 0;
	}

	/** Draws the IT chip that switches the Italian beside, with its tooltip. @return its width (0 without Sicilian) */
	public static int chip(GuiGraphicsExtractor g, Font font, int x, int y) {
		int w = chipWidth(font);
		if (w == 0) {
			return 0;
		}
		boolean on = beside();
		g.fill(x, y, x + w, y + 10, on ? 0xFF2E9E5B : 0xFF6B7380);
		g.text(font, Component.translatable("trapani_mafia.talianu.chip"), x + 3, y + 1, 0xFFFFFFFF, false);
		int mx = g.mouseX(), my = g.mouseY();
		if (mx >= x && mx < x + w && my >= y && my < y + 10) {
			g.setTooltipForNextFrame(font, Component.translatable(on ? "trapani_mafia.talianu.chip.on" : "trapani_mafia.talianu.chip.off"), mx, my);
		}
		return w;
	}

	/** A click on the IT chip drawn at (x, y). @return true if it switched */
	public static boolean chipClicked(Font font, int x, int y, double mx, double my) {
		int w = chipWidth(font);
		if (w > 0 && mx >= x && mx < x + w && my >= y && my < y + 10) {
			toggle();
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ chat, items, Minecraft's menus

	/** A chat message from the server: the mod's texts in Sicilian get their Italian on hover. */
	static Component decorate(Component message) {
		return onHover() ? withHover(message) : message;
	}

	/**
	 * A copy of the message where the first text of the mod that differs in Italian gets the whole Italian sentence on
	 * hover (its arguments are not visited, its siblings inherit the hover as Minecraft styles do); a hover that is
	 * already there (for instance the OpenStreetMap link) is never replaced.
	 */
	private static Component withHover(Component c) {
		boolean decorate = c.getContents() instanceof TranslatableContents t && ModLang.known(t.getKey())
				&& c.getStyle().getHoverEvent() == null && differs(c);
		MutableComponent copy = MutableComponent.create(c.getContents()).setStyle(decorate
				? c.getStyle().withHoverEvent(new HoverEvent.ShowText(tooltip(c))) : c.getStyle());
		for (Component sibling : c.getSiblings()) {
			copy.append(decorate ? sibling : withHover(sibling));
		}
		return copy;
	}

	private static void itemLine(ItemStack stack, List<Component> lines) {
		if (!active() || lines.isEmpty()) {
			return;
		}
		String key = stack.getItem().getDescriptionId();
		if (ModLang.known(key) && ModLang.sicilianDiffers(key)) {
			lines.add(1, Component.translatable(english() ? "trapani_mafia.talianu.item_en" : "trapani_mafia.talianu.item", ModLang.raw(second(), key))
					.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		}
	}

	/**
	 * After Minecraft loads the languages ("en_us" then the chosen one), with Sicilian: loads "en_us", "it_it", "scn_it"
	 * so that Minecraft's own texts fall back on Italian instead of English. Any problem leaves Minecraft's table.
	 */
	private static void italianFallback(ResourceManager manager) {
		if (!active() || !TrapaniConfig.get().sicilian.italianFallback) {
			return;
		}
		try {
			ClientLanguage language = ClientLanguage.loadFrom(manager, List.of("en_us", ModLang.ITALIAN, ModLang.SICILIAN), false);
			Language.inject(language);
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				mc.player.connection.updateSearchTrees();
			}
		} catch (RuntimeException e) {
			TrapaniMafiaMod.LOGGER.warn("Italiano di riserva per il siciliano non caricato: restano i testi di Minecraft", e);
		}
	}
}
