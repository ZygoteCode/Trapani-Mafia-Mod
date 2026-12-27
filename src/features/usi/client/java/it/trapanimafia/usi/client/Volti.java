package it.trapanimafia.usi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

/** The face of a friend on the other side of a table (phase 32 [NC3-113]). */
final class Volti {
	private Volti() {
	}

	/** As large as one says, in a frame; nothing but the frame when they have just gone. */
	static void amico(GuiGraphicsExtractor g, String name, int x, int y, int size, int frame) {
		g.fill(x - 1, y - 1, x + size + 1, y + size + 1, frame);
		var connection = Minecraft.getInstance().getConnection();
		PlayerInfo who = connection == null ? null : connection.getPlayerInfo(name);
		if (who != null) {
			PlayerFaceExtractor.extractRenderState(g, who.getSkin(), x, y, size);
		}
	}
}
