package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.usi.corallo.Bottega;
import it.trapanimafia.usi.corallo.Retroincastro;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Arrays;

/**
 * The bench of the coral maker (phase 11 [20]): the plate of gilded copper with its seven holes, the bead of coral in the fingers, the file. Hold the left button
 * (or the space bar) to file the bead; let go to try it in its hole from behind. Too big, it does not go in: file again; too small, it wobbles and is lost, and a
 * spare one is taken from the branch. The holes are the same on the server, which judges the pendant.
 */
public final class RetroincastroScreen extends Screen {
	private static final int W = 300, H = 204;
	private static final int LIGHT = 0xFFF4EBD2, MUTED = 0xFFB9C4CC, GOLD = 0xFFE2B54A, GOLD_DARK = 0xFFA87C24, CORAL = 0xFFD2353C, CORAL_LIGHT = 0xFFF06A62,
			BACK = 0xE0182026, FRAME = 0xFF3D4552, GOOD = 0xFF5CC46E, BAD = 0xFFE0605A, HOLE = 0xFF2A1A10;

	private final Bottega.Banco bench;
	private final float[] holes, errors = new float[Retroincastro.HOLES];
	private int left, top, at, spare = Retroincastro.SPARE, ticks, saidTicks;
	private float bead = 1f;
	private boolean filing, sent;
	private String said = "inizio";

	public RetroincastroScreen(Bottega.Banco bench) {
		super(Component.translatable("trapani_mafia.corallo.titolo"));
		this.bench = bench;
		this.holes = Retroincastro.holes(bench.seed());
		Arrays.fill(errors, Float.NaN);
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.corallo.chiudi"), b -> onClose()).bounds(left + W - 108, top + H - 26, 100, 20).build()));
	}

	private boolean over() {
		return at >= Retroincastro.HOLES;
	}

	@Override
	public void tick() {
		super.tick();
		ticks++;
		saidTicks++;
		if (filing && !over()) {
			bead = Math.max(0.2f, bead - Retroincastro.filed(ticks));
			if (ticks % 4 == 0) {
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.GRINDSTONE_USE), 2.2f, 0.12f));
			}
		}
	}

	/** Let go over the hole: in, too big, or lost. */
	private void tryIt() {
		if (over() || bead >= 0.999f) {
			return;
		}
		int fit = Retroincastro.fit(bead, holes[at]);
		if (fit == 1) {
			errors[at] = bead - holes[at];
			said = Math.abs(errors[at]) <= 0.012f ? "perfetto" : "dentro";
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.NOTE_BLOCK_BELL.value()), 1.3f, 0.6f));
			next();
		} else if (fit == 0) {
			said = "grande";
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.NOTE_BLOCK_BASEDRUM.value()), 1.2f, 0.5f));
		} else {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value()), 0.7f, 0.6f));
			if (spare > 0) {
				spare--;
				said = "piccolo";
				bead = 1f;
			} else {
				said = "vuoto";
				next();
			}
		}
		saidTicks = 0;
	}

	private void next() {
		at++;
		bead = 1f;
		if (over()) {
			send();
		}
	}

	private void send() {
		if (!sent) {
			sent = true;
			ClientPlayNetworking.send(new Bottega.Lavoro(bench.seed(), errors.clone()));
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		if (event.button() == 0 && !over()) {
			filing = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == 0 && filing) {
			filing = false;
			tryIt();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 32 && !over()) {
			filing = true;
			return true;
		}
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (event.key() == 32 && filing) {
			filing = false;
			tryIt();
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public void onClose() {
		// leaving early, what is in holds; what is not stays empty
		send();
		super.onClose();
	}

	// ------------------------------------------------------------------ drawing

	private static void disc(GuiGraphicsExtractor g, int cx, int cy, double r, int colour) {
		int ri = (int) Math.ceil(r);
		for (int dy = -ri; dy <= ri; dy++) {
			double w = Math.sqrt(Math.max(0, r * r - dy * dy));
			if (w > 0.3) {
				g.fill((int) Math.round(cx - w), cy + dy, (int) Math.round(cx + w), cy + dy + 1, colour);
			}
		}
	}

	private int[] holeAt(int k) {
		int cx = left + 86, cy = top + 112;
		if (k == 0) {
			return new int[] {cx, cy};
		}
		double a = (k - 1) * Math.PI / 3 - Math.PI / 2;
		return new int[] {(int) Math.round(cx + Math.cos(a) * 38), (int) Math.round(cy + Math.sin(a) * 38)};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 2, top, left + W + 2, top + H + 2, FRAME);
		g.fill(left - 1, top + 1, left + W + 1, top + H + 1, BACK);
		g.fill(left - 1, top + 1, left + W + 1, top + 24, 0xFF6A1E22);
		g.text(font, getTitle().copy().withStyle(ChatFormatting.BOLD), left + 8, top + 9, LIGHT, true);
		Component who = Component.literal(bench.master());
		g.text(font, who, left + W - 8 - font.width(who), top + 9, GOLD, true);
		// the plate of gilded copper, a flower of seven holes
		int cx = left + 86, cy = top + 112;
		disc(g, cx, cy, 66, GOLD_DARK);
		disc(g, cx, cy, 63, GOLD);
		disc(g, cx - 12, cy - 14, 30, 0x22FFFFFF);
		for (int k = 0; k < Retroincastro.HOLES; k++) {
			int[] h = holeAt(k);
			double r = 13 * holes[k];
			disc(g, h[0], h[1], r + 1.5, GOLD_DARK);
			if (!Float.isNaN(errors[k])) {
				disc(g, h[0], h[1], r + Math.max(0, errors[k]) * 13, CORAL);
				disc(g, h[0] - 2, h[1] - 2, r * 0.35, CORAL_LIGHT);
			} else {
				disc(g, h[0], h[1], r, HOLE);
				if (k == at) {
					disc(g, h[0], h[1], r * 0.4, 0x66FFE8A0);
				}
			}
		}
		// the bead in the fingers beside its hole, the same scale three times over
		int px = left + 222, py = top + 78;
		if (!over()) {
			double hole = 30 * holes[at], b = 30 * bead;
			disc(g, px, py, hole + 2, GOLD_DARK);
			disc(g, px, py, hole, HOLE);
			disc(g, px, py, b, (b > hole + 30 * Retroincastro.TIGHT) ? 0xCCD2353C : 0xEED2353C);
			disc(g, px - (int) (b * 0.3), py - (int) (b * 0.3), b * 0.3, CORAL_LIGHT);
			if (filing) {
				int sway = (int) (Math.sin(ticks * 0.9) * 10);
				g.fill(px - 26 + sway, py + (int) b + 4, px + 26 + sway, py + (int) b + 8, 0xFF8E949C);
				g.fill(px - 30 + sway, py + (int) b + 4, px - 26 + sway, py + (int) b + 8, 0xFF5A3A22);
			}
			Component count = Component.translatable("trapani_mafia.corallo.foro", at + 1, Retroincastro.HOLES, spare);
			g.centeredText(font, count, px, top + 128, MUTED);
		}
		int ty = top + 142;
		int colour = said.equals("perfetto") || said.equals("dentro") ? GOOD : said.equals("inizio") ? LIGHT : said.equals("grande") ? GOLD : BAD;
		for (var line : font.split(Component.translatable("trapani_mafia.corallo.aiuto." + (over() ? "fine" : said)), 140)) {
			g.text(font, line, left + 158, ty, colour, false);
			ty += 10;
		}
		if (over()) {
			int grade = Retroincastro.grade(errors);
			g.centeredText(font, Component.translatable("trapani_mafia.corallo.grado." + grade).withStyle(ChatFormatting.BOLD), left + 222, top + 116, grade == 0 ? BAD : GOLD);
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
