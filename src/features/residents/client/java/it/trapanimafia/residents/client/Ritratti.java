package it.trapanimafia.residents.client;

import com.mojang.blaze3d.platform.NativeImage;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.client.Picture;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.model.Aspetto;
import it.trapanimafia.residents.model.Tinta;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The pictures of the citizens around, each put together from its layers the first time somebody is seen, and thrown away when many others have been seen
 * since. Only from the render thread.
 */
public final class Ritratti {
	/** How many are kept: more than the citizens that can be around at once. */
	private static final int KEPT = 320;

	/** The picture of somebody and what it was made from. */
	public record Ritratto(Identifier texture, Aspetto look, Picture picture) {
	}

	private static final Map<Long, Ritratto> MADE = new LinkedHashMap<>(64, 0.75f, true);
	private static final Map<String, int[]> LAYERS = new HashMap<>();
	private static int count;

	private Ritratti() {
	}

	/** How somebody looks ({@link Aspetto#number}). */
	public static Ritratto of(long number) {
		Ritratto there = MADE.get(number);
		if (there != null) {
			return there;
		}
		Aspetto look = Aspetto.of(number);
		int[] canvas = new int[Tinta.WIDTH * Tinta.HEIGHT];
		for (Aspetto.Strato layer : look.layers()) {
			Tinta.over(canvas, LAYERS.computeIfAbsent(layer.name(), Ritratti::read), look, layer);
		}
		Picture picture = new Picture("cittadino/" + count++, Tinta.WIDTH, Tinta.HEIGHT, false);
		picture.upload(canvas);
		Ritratto made = new Ritratto(picture.id(), look, picture);
		MADE.put(number, made);
		if (MADE.size() > KEPT) {
			var oldest = MADE.entrySet().iterator();
			oldest.next().getValue().picture().close();
			oldest.remove();
		}
		return made;
	}

	/** The resources have been read again: so must the layers be. */
	static void clear() {
		MADE.values().forEach(r -> r.picture().close());
		MADE.clear();
		LAYERS.clear();
	}

	/** A layer as it is in the file: no colour is mixed with its alpha, which says the material. */
	private static int[] read(String name) {
		Identifier file = TrapaniIds.id("textures/entity/cittadino/strati/" + name + ".png");
		int[] out = new int[Tinta.WIDTH * Tinta.HEIGHT];
		try (InputStream in = Minecraft.getInstance().getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
			for (int y = 0; y < Tinta.HEIGHT; y++) {
				for (int x = 0; x < Tinta.WIDTH; x++) {
					out[y * Tinta.WIDTH + x] = image.getPixel(x, y);
				}
			}
		} catch (IOException e) {
			TrapaniMafiaMod.LOGGER.error("Missing layer of the citizens: {}", file, e);
		}
		return out;
	}
}
