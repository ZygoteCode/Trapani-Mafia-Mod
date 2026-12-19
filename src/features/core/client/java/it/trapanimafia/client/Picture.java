package it.trapanimafia.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * A picture that the mod draws itself, pixel by pixel, and keeps on the graphics card: the minimap, the map of the phone, the citizens. Made the
 * way the game makes the ones of its own maps (MapTextureManager). Only from the render thread.
 */
public final class Picture implements AutoCloseable {
	/** A texture that is written from the program and read while drawing, as the game asks for its maps. */
	private static final int USAGE = 5;

	public final int width, height;
	private final Identifier id;
	private final TextureResources texture;

	/** @param smooth whether its pixels melt into each other when it is drawn at another size */
	public Picture(String name, int width, int height, boolean smooth) {
		this.width = width;
		this.height = height;
		id = TrapaniIds.id("picture/" + name);
		GpuTexture made = RenderSystem.getDevice().createTexture(() -> "Trapani Mafia " + name, USAGE, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
		texture = new TextureResources(made, RenderSystem.getDevice().createTextureView(made),
				RenderSystem.getSamplerCache().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST));
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
	}

	/** Where the game finds it, to draw something with it. */
	public Identifier id() {
		return id;
	}

	/** Puts the colours (ARGB, row by row) on the card. */
	public void upload(int[] argb) {
		try (NativeImage image = new NativeImage(width, height, false)) {
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					image.setPixel(x, y, argb[y * width + x]);
				}
			}
			image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
		}
	}

	/** Draws it whole in a rectangle of the screen. */
	public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.blit(GuiPipeline.TEXTURED, id, x, y, 0f, 0f, w, h, w, h);
	}

	@Override
	public void close() {
		Minecraft.getInstance().getTextureManager().release(id);
		texture.close();
	}
}
