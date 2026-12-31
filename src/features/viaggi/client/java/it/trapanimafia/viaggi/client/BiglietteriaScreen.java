package it.trapanimafia.viaggi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.viaggi.Biglietteria;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The ticket machine of the cableway: whether it runs, the hours of today, the next cabins, and the two tickets with their prices. */
public final class BiglietteriaScreen extends Screen {
	private static final int W = 236, H = 178, BLUE = 0xFF1E5AA0, INK = 0xFF20262E, PALE = 0xFFF2F2EE, DIM = 0xFF6A7480, GREEN = 0xFF1E7A3C, RED = 0xFFB8322C;

	private final Biglietteria.Vista view;
	private int left, top;
	private long bought;

	public BiglietteriaScreen(Biglietteria.Vista view) {
		super(Component.translatable("trapani_mafia.biglietteria." + view.line()));
		this.view = view;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
	}

	/** The two buttons: 0 one way, 1 there and back; -1 none. A line that sells only one ticket has only the second. */
	private int button(double mx, double my) {
		for (int k = view.oneWay() > 0 ? 0 : 1; k < 2; k++) {
			int x = left + 14 + k * 108, y = top + 128;
			if (mx >= x && mx < x + 100 && my >= y && my < y + 34) {
				return k;
			}
		}
		return -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = button(event.x(), event.y());
		if (k >= 0 && ClientPlayNetworking.canSend(Biglietteria.Compra.TYPE)) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.NOTE_BLOCK_BIT.value()), 1.4f, 0.3f));
			ClientPlayNetworking.send(new Biglietteria.Compra(view.line(), k == 1));
			bought = System.currentTimeMillis();
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF0E2A4C);
		g.fill(left, top, left + W, top + H, PALE);
		g.fill(left, top, left + W, top + 24, BLUE);
		g.centeredText(font, getTitle().copy().withStyle(ChatFormatting.BOLD), left + W / 2, top + 8, 0xFFFFFFFF);
		boolean open = view.state().equals("aperta");
		g.text(font, Component.translatable("trapani_mafia." + view.line() + ".stato." + view.state()), left + 14, top + 34, open ? GREEN : RED, false);
		if (!view.hours().isEmpty()) {
			g.text(font, Component.translatable("trapani_mafia.funivia.orario_oggi", view.hours()), left + 14, top + 48, INK, false);
		}
		if (!view.next().isEmpty()) {
			g.text(font, Component.translatable("trapani_mafia.funivia.prossime", String.join("  ", view.next())), left + 14, top + 62, INK, false);
		}
		g.text(font, Component.translatable("trapani_mafia." + view.line() + ".tariffa"), left + 14, top + 82, DIM, false);
		var player = Minecraft.getInstance().player;
		Wallet w = player == null ? null : player.getAttached(EconomyFeature.WALLET);
		if (w != null) {
			g.text(font, Component.translatable("trapani_mafia.funivia.in_tasca", Money.format(w.cash()), Money.format(w.bank())), left + 14, top + 96, DIM, false);
		}
		int over = button(g.mouseX(), g.mouseY());
		for (int k = view.oneWay() > 0 ? 0 : 1; k < 2; k++) {
			int x = left + 14 + k * 108, y = top + 128;
			g.fill(x, y, x + 100, y + 34, k == over ? 0xFF2C70BC : BLUE);
			g.centeredText(font, Component.translatable(k == 0 ? "trapani_mafia.funivia.corsa_semplice" : "trapani_mafia." + view.line() + ".andata_ritorno"), x + 50, y + 7, 0xFFFFFFFF);
			g.centeredText(font, Component.literal(Money.format(k == 0 ? view.oneWay() : view.both())), x + 50, y + 20, 0xFFFFE9A8);
		}
		if (System.currentTimeMillis() - bought < 1800) {
			Component said = Component.translatable("trapani_mafia.funivia.stampa");
			g.text(font, said, left + (W - font.width(said)) / 2, top + 112, GREEN, false);
		}
		super.extractRenderState(g);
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
