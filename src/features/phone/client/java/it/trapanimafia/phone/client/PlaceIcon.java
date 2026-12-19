package it.trapanimafia.phone.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.guide.Guida;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** The small white signs of the places, in the order tools/gen_mappa_textures.py draws them. */
enum PlaceIcon {
	STAR, CUP, BAG, CROSS, COLUMNS, BUS, BED, HEART, CLOCK, ROAD, PIN, SEARCH;

	static final Identifier SHEET = TrapaniIds.id("textures/gui/mappa.png");
	static final int WIDTH = values().length * 12;

	float u() {
		return ordinal() * 12f;
	}

	/** The sign on a square of a colour, 16 pixels. */
	void draw(GuiGraphicsExtractor g, int x, int y, int colour) {
		g.fill(x + 1, y, x + 15, y + 16, 0xFF000000 | colour);
		g.fill(x, y + 1, x + 16, y + 15, 0xFF000000 | colour);
		plain(g, x + 2, y + 2, 0xFFFFFFFF);
	}

	/** The sign alone, in a colour, 12 pixels. */
	void plain(GuiGraphicsExtractor g, int x, int y, int colour) {
		g.blit(GuiPipeline.TEXTURED, SHEET, x, y, u(), 0f, 12, 12, WIDTH, 12, colour);
	}

	/** The sign twice as large, around a point: the apps on the first screen. */
	void large(GuiGraphicsExtractor g, int cx, int cy) {
		g.blit(GuiPipeline.TEXTURED, SHEET, cx - 12, cy - 12, u(), 0f, 24, 24, 12, 12, WIDTH, 12, 0xFFFFFFFF);
	}

	static PlaceIcon of(Guida.Category c) {
		return switch (c) {
			case METE -> STAR;
			case MANGIARE -> CUP;
			case BOTTEGHE -> BAG;
			case SALUTE -> CROSS;
			case UFFICI -> COLUMNS;
			case FERMATE -> BUS;
			case DORMIRE -> BED;
		};
	}

	static PlaceIcon of(Guida.Found f) {
		if (f.meta() != null) {
			return STAR;
		}
		if (f.poi() != null) {
			Guida.Category c = Guida.Category.of(f.poi());
			return c == null ? PIN : of(c);
		}
		return f.id().startsWith("punto") ? PIN : ROAD;
	}
}
