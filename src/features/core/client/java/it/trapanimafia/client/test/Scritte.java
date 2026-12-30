package it.trapanimafia.client.test;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Whether what is written on a page can be read: it is drawn once more for nobody, and each piece of writing is looked at where it falls (phase 33). One that ends beyond the edge of the page, one that
 * lies on another: a name over a number, a price cut in the middle. What has been scrolled away counts too.
 */
public final class Scritte {
	private record Scritta(String words, ScreenRectangle at, ScreenRectangle page) {
	}

	private Scritte() {
	}

	private static Object field(GuiTextRenderState t, String name) throws ReflectiveOperationException {
		Field f = GuiTextRenderState.class.getDeclaredField(name);
		f.setAccessible(true);
		return f.get(t);
	}

	private static String words(FormattedCharSequence text) {
		StringBuilder b = new StringBuilder();
		text.accept((at, style, point) -> {
			b.appendCodePoint(point);
			return true;
		});
		return b.toString();
	}

	/** What is wrong with the writing of a screen, a line for each thing; nothing when all of it can be read. */
	public static List<String> guai(Minecraft mc, Screen s) {
		GuiRenderState drawn = new GuiRenderState();
		s.extractRenderState(new GuiGraphicsExtractor(mc, drawn, -1, -1));
		return guai(leggi(drawn, s.width, s.height));
	}

	/** The same for what is written over the game while one plays, but for the messages on the left, that the game itself draws over everything. */
	public static List<String> schermo(Minecraft mc) {
		GuiRenderState drawn = new GuiRenderState();
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		mc.gui.hud.extractRenderState(new GuiGraphicsExtractor(mc, drawn, -1, -1));
		List<Scritta> all = leggi(drawn, w, h);
		all.removeIf(s -> s.at.left() < 330 && s.at.top() > h / 2 - 30 && s.at.bottom() < h - 24);
		return guai(all);
	}

	private static List<Scritta> leggi(GuiRenderState drawn, int width, int height) {
		List<Scritta> all = new ArrayList<>();
		drawn.forEachText(t -> {
			try {
				String w = words((FormattedCharSequence) field(t, "text"));
				if (!w.isBlank()) {
					int x = (int) field(t, "x"), y = (int) field(t, "y"), wide = ((Font) field(t, "font")).width((FormattedCharSequence) field(t, "text"));
					all.add(new Scritta(w.strip(), new ScreenRectangle(x, y, wide - 1, 8).transformMaxBounds(t.pose), t.scissor == null ? new ScreenRectangle(0, 0, width, height) : t.scissor));
				}
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		return all;
	}

	private static List<String> guai(List<Scritta> all) {
		Set<String> out = new LinkedHashSet<>();
		for (int k = 0; k < all.size(); k++) {
			Scritta a = all.get(k);
			if (a.at.right() > a.page.right() + 1 || a.at.left() < a.page.left() - 1) {
				out.add("esce dalla pagina di " + Math.max(a.at.right() - a.page.right(), a.page.left() - a.at.left()) + ": «" + a.words + "»");
			}
			for (int j = k + 1; j < all.size(); j++) {
				Scritta b = all.get(j);
				ScreenRectangle both = a.at.intersection(b.at);
				if (both != null && both.width() > 2 && both.height() > 3 && !a.words.equals(b.words)) {
					out.add("si accavallano: «" + a.words + "» e «" + b.words + "»");
				}
			}
		}
		return List.copyOf(out);
	}
}
