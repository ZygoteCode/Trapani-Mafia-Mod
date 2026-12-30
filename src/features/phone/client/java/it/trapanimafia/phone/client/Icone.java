package it.trapanimafia.phone.client;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The icon of an app, drawn by {@code tools/gen_icone_telefono.py}: a tile of its colour with a sign on it. An app without one keeps its square and its letters. */
final class Icone {
	private static final Map<String, Optional<Identifier>> KNOWN = new HashMap<>();

	private Icone() {
	}

	static Identifier di(String app) {
		return KNOWN.computeIfAbsent(app, a -> {
			Identifier at = TrapaniIds.id("textures/gui/telefono/app/" + a + ".png");
			return Minecraft.getInstance().getResourceManager().getResource(at).isPresent() ? Optional.of(at) : Optional.empty();
		}).orElse(null);
	}

	static void disegna(GuiGraphicsExtractor g, Identifier icon, int x, int y, int size) {
		g.blit(GuiPipeline.TEXTURED, icon, x, y, 0f, 0f, size, size, size, size);
	}
}
