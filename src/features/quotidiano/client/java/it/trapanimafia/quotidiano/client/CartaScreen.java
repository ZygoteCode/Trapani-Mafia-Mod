package it.trapanimafia.quotidiano.client;

import it.trapanimafia.quotidiano.sportelli.Messaggi.Mostra;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;

/** An identity card in the hand (phase 32 [AD-9]): the face of whoever it belongs to, the name, the town, until when it is good, the chip. A card of the game: no coat of arms, no code that a machine could read. */
final class CartaScreen extends Screen {
	private static final int W = 214, H = 132, INK = 0xFF24303A, SMALL = 0xFF5E7486;
	private final Mostra carta;

	CartaScreen(Mostra carta) {
		super(Component.translatable("trapani_mafia.carta.titolo"));
		this.carta = carta;
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Mostra.TYPE, (p, context) -> context.client().execute(() -> context.client().gui.setScreen(new CartaScreen(p))));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		PlayerInfo info = minecraft == null || minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(carta.chi());
		disegna(g, font, (width - W) / 2, (height - H) / 2, carta, info == null ? DefaultPlayerSkin.get(carta.chi()) : info.getSkin());
		super.extractRenderState(g);
	}

	static void disegna(GuiGraphicsExtractor g, Font font, int x, int y, Mostra c, PlayerSkin skin) {
		g.fill(x + 3, y + 4, x + W + 3, y + H + 4, 0x50000000);
		g.fill(x + 2, y, x + W - 2, y + H, 0xFFE3EEF3);
		g.fill(x, y + 2, x + W, y + H - 2, 0xFFE3EEF3);
		for (int k = 0; k < 9; k++) { // waves, as on every paper one cannot copy: these are those of the salt pans
			for (int i = 0; i < W - 6; i += 3) {
				int up = (int) Math.round(3 * Math.sin((i + k * 23) / 17.0));
				g.fill(x + 3 + i, y + 24 + k * 12 + up, x + 5 + i, y + 25 + k * 12 + up, k % 3 == 0 ? 0x2EC2697E : 0x2E2C7C97);
			}
		}
		g.fill(x, y + 4, x + W, y + 19, 0xFF2C6E8C);
		g.text(font, Component.translatable("trapani_mafia.carta.titolo"), x + 8, y + 8, 0xFFFFFFFF, false);
		g.fill(x + 10, y + 27, x + 60, y + 89, 0xFFF6F2E8);
		PlayerFaceExtractor.extractRenderState(g, skin, x + 13, y + 34, 44);
		g.outline(x + 9, y + 26, 52, 64, 0xFF9DB4C0);
		riga(g, font, x + 70, y + 26, "nome", c.nome());
		riga(g, font, x + 70, y + 48, "comune", c.comune());
		riga(g, font, x + 70, y + 70, "emessa", c.emessa());
		riga(g, font, x + 70, y + 92, "scade", c.scade());
		g.text(font, c.numero(), x + 12, y + 96, INK, false);
		// the chip
		g.fill(x + W - 38, y + 88, x + W - 14, y + 106, 0xFFD9B85A);
		g.fill(x + W - 38, y + 94, x + W - 14, y + 95, 0xFF9C7F32);
		g.fill(x + W - 38, y + 100, x + W - 14, y + 101, 0xFF9C7F32);
		g.fill(x + W - 30, y + 88, x + W - 29, y + 106, 0xFF9C7F32);
		g.fill(x + W - 22, y + 88, x + W - 21, y + 106, 0xFF9C7F32);
		g.text(font, Component.translatable("trapani_mafia.carta.nota"), x + 8, y + H - 13, SMALL, false);
	}

	private static void riga(GuiGraphicsExtractor g, Font font, int x, int y, String what, String value) {
		Component name = Component.translatable("trapani_mafia.carta." + what);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75f, 0.75f);
		g.text(font, name, 0, 0, SMALL, false);
		g.pose().popMatrix();
		Component said = value.startsWith("trapani_mafia.") ? Component.translatable(value) : Component.literal(value);
		g.text(font, said, x, y + 8, INK, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		onClose();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		onClose();
		return true;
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
