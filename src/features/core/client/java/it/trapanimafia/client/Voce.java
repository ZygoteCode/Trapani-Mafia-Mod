package it.trapanimafia.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * A button whose words are read all at once: when they do not fit they are written a little smaller, down to two thirds, instead of running back and forth inside it as those of the
 * game do.
 */
public class Voce extends Button {
	/** The smallest the words may become, and what is left free on the two sides. */
	private static final float LEAST = 0.66f;
	private static final int MARGIN = 4;

	public Voce(int x, int y, int width, int height, Component label, OnPress then) {
		super(x, y, width, height, label, then, DEFAULT_NARRATION);
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g) {
		extractDefaultSprite(g);
		Font font = Minecraft.getInstance().font;
		float wide = font.width(getMessage()), k = Math.clamp((getWidth() - 2 * MARGIN) / Math.max(1, wide), LEAST, 1);
		int colour = active ? 0xFFFFFFFF : 0xFFA0A0A0;
		g.pose().pushMatrix();
		g.pose().translate(getX() + getWidth() / 2f, getY() + (getHeight() - 8 * k) / 2f);
		g.pose().scale(k, k);
		g.text(font, getMessage(), Math.round(-wide / 2), 0, colour, true);
		g.pose().popMatrix();
	}
}
