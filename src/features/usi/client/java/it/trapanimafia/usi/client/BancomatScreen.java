package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.usi.Apri;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** The cash machine: four buttons a side, each for what is written beside it on the glass. */
public final class BancomatScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/avvisi/bancomat.png");
	private static final int W = 260, H = 212, GLOW = 0xFF8CF0D0, DIM = 0xFF4C9A8A, WARN = 0xFFF0C070;
	private static final long[] SUMS = {2000, 5000, 10000};

	private int left, top;
	/** "menu", "prelievo", "versamento", "attendere", "fatto", "no". */
	private String page = "menu";
	private long since, pending;
	private boolean toBank;

	public BancomatScreen() {
		super(Component.translatable("trapani_mafia.bancomat.title"));
	}

	private static Wallet wallet() {
		var player = Minecraft.getInstance().player;
		return player == null ? null : player.getAttached(EconomyFeature.WALLET);
	}

	private void go(String next) {
		page = next;
		since = System.currentTimeMillis();
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
	}

	/** What the eight buttons say now, from the top, the left ones first; null for those that do nothing. */
	private Component[] choices() {
		Wallet w = wallet();
		return switch (page) {
			case "menu" -> new Component[] {Component.translatable("trapani_mafia.bancomat.prelievo"), Component.translatable("trapani_mafia.bancomat.versamento"), null, null, null, null, null, Component.translatable("trapani_mafia.bancomat.esci")};
			case "prelievo", "versamento" -> new Component[] {sum(0), sum(1), sum(2), Component.translatable("trapani_mafia.bancomat.indietro"), Component.literal(Money.format(25000)), Component.literal(Money.format(50000)),
					w == null ? null : Component.translatable("trapani_mafia.bancomat.tutto"), Component.translatable("trapani_mafia.bancomat.esci")};
			default -> new Component[8];
		};
	}

	private static Component sum(int k) {
		return Component.literal(Money.format(SUMS[k]));
	}

	private void press(int k) {
		if (choices()[k] == null) {
			return;
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.NOTE_BLOCK_BIT.value()), 1.6f, 0.25f));
		if (k == 7) {
			onClose();
		} else if (page.equals("menu")) {
			go(k == 0 ? "prelievo" : "versamento");
		} else if (k == 3) {
			go("menu");
		} else {
			Wallet w = wallet();
			toBank = page.equals("versamento");
			long has = w == null ? 0 : toBank ? w.cash() : w.bank();
			pending = k < 3 ? SUMS[k] : k == 4 ? 25000 : k == 5 ? 50000 : has;
			if (pending <= 0 || pending > has) {
				go("no");
			} else {
				go("attendere");
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		long now = System.currentTimeMillis() - since;
		if (page.equals("attendere") && now > 1600) {
			if (ClientPlayNetworking.canSend(Apri.Operazione.TYPE)) {
				ClientPlayNetworking.send(new Apri.Operazione(pending, toBank));
			}
			go("fatto");
		} else if ((page.equals("fatto") || page.equals("no")) && now > 2200) {
			go("menu");
		}
	}

	private int button(double mx, double my) {
		for (int k = 0; k < 8; k++) {
			int x = left + (k < 4 ? 18 : 220), y = top + 38 + k % 4 * 24;
			if (mx >= x && mx < x + 22 && my >= y && my < y + 14 || k < 4 && mx >= left + 46 && mx < left + 128 && my >= y && my < y + 14 || k >= 4 && mx >= left + 132 && mx < left + 214 && my >= y && my < y + 14) {
				return k;
			}
		}
		return -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		int k = button(event.x(), event.y());
		if (k >= 0) {
			press(k);
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	private void middle(GuiGraphicsExtractor g, String key, int y, int colour, Object... args) {
		for (var line : font.split(Component.translatable("trapani_mafia.bancomat." + key, args), 156)) {
			g.text(font, line, left + 130 - font.width(line) / 2, y, colour, false);
			y += 10;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0f, 0f, 264, 216, 264, 216, 264, 216, 0xFFFFFFFF);
		g.centeredText(font, getTitle(), left + W / 2, top + 7, 0xFFF0F4F0);
		Component[] choices = choices();
		int over = button(g.mouseX(), g.mouseY());
		for (int k = 0; k < 8; k++) {
			int y = top + 41 + k % 4 * 24;
			if (choices[k] != null) {
				if (k == over) {
					g.fill(left + (k < 4 ? 47 : 131), y - 3, left + (k < 4 ? 129 : 213), y + 11, 0x3080F0D0);
				}
				g.text(font, choices[k], k < 4 ? left + 51 : left + 209 - font.width(choices[k]), y, GLOW, false);
			}
		}
		Wallet w = wallet();
		switch (page) {
			case "menu" -> {
				if (w != null) {
					g.text(font, Component.translatable("trapani_mafia.bancomat.conto", Money.format(w.bank())), left + 51, top + 92, DIM, false);
					g.text(font, Component.translatable("trapani_mafia.bancomat.tasca", Money.format(w.cash())), left + 51, top + 103, DIM, false);
				}
			}
			case "attendere" -> {
				middle(g, "attendere", top + 60, GLOW);
				int done = (int) Math.min(120, (System.currentTimeMillis() - since) * 120 / 1600);
				g.fill(left + 70, top + 92, left + 190, top + 98, 0xFF12363C);
				g.fill(left + 70, top + 92, left + 70 + done, top + 98, GLOW);
			}
			case "fatto" -> middle(g, toBank ? "versato" : "prelevato", top + 62, GLOW, Money.format(pending));
			case "no" -> middle(g, "no", top + 62, WARN);
			default -> {
			}
		}
		if (page.equals("fatto") && !toBank) { // the notes come out
			int out = (int) Math.min(12, (System.currentTimeMillis() - since) / 40);
			for (int k = 0; k < 3; k++) {
				g.fill(left + 156 + k * 3, top + 182, left + 214 - k * 3, top + 182 + out - k, k == 0 ? 0xFF6A9A84 : k == 1 ? 0xFF8ABAA0 : 0xFFA8D0B8);
			}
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
