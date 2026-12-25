package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Talianu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Where the screens of the fire brigade draw: the game, or a list for the previews without it. */
public interface Tela {
	void fill(int x0, int y0, int x1, int y1, int colour);

	void text(Component text, int x, int y, int colour);

	int width(Component text);

	/** One of the pictures the mod makes itself, by its name. */
	void figura(String name, int x, int y, int w, int h);

	/** The screen of the game, from a corner on; {@code pictures} puts the pictures on it. */
	static Tela gioco(GuiGraphicsExtractor g, Font font, int ox, int oy, boolean words, Figure pictures) {
		return new Tela() {
			@Override
			public void fill(int x0, int y0, int x1, int y1, int colour) {
				g.fill(ox + x0, oy + y0, ox + x1, oy + y1, colour);
			}

			@Override
			public void text(Component text, int x, int y, int colour) {
				g.text(font, text, ox + x, oy + y, colour, false);
				if (words) {
					Talianu.hover(g, font, text, ox + x, oy + y, width(text), 9);
				}
			}

			@Override
			public int width(Component text) {
				return font.width(text);
			}

			@Override
			public void figura(String name, int x, int y, int w, int h) {
				pictures.mette(name, ox + x, oy + y, w, h);
			}
		};
	}

	interface Figure {
		void mette(String name, int x, int y, int w, int h);
	}

	/** Draws nothing: to know where things are. */
	Tela MUTA = new Tela() {
		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
		}

		@Override
		public int width(Component text) {
			return 0;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
		}
	};
}
