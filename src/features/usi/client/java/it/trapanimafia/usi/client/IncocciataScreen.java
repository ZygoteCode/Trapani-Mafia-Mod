package it.trapanimafia.usi.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.client.Ritratti;
import it.trapanimafia.usi.Madia;
import it.trapanimafia.usi.cucina.Incocciata;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Random;

/**
 * The bowl from above: the hand goes where the mouse goes, round and round with the left button down; the right button, or the space bar, throws some water. What it does is written down tick by tick and
 * the semolina is worked here and on the server from the same notes ({@link Incocciata}).
 */
public final class IncocciataScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/cucina/mafaradda.png");
	private static final int SHEET_W = 320, SHEET_H = 256, W = 312, H = 206, BOWL = 82, HEAP = 64, GRAINS = 210, LUMPS = 12;
	private static final int LIGHT = 0xFFF4EBD2, MUTED = 0xFFB9C4CC, GOLD = 0xFFFFD27A, BACK = 0xE0182026, FRAME = 0xFF3D4552, GOOD = 0xFF5CC46E, BAD = 0xFFE0605A;

	private final Madia view;
	private final Incocciata work = new Incocciata();
	private final byte[] hands = new byte[Incocciata.TICKS];
	/** The loose grains and the lumps, from the middle of the bowl, and how fast they go. */
	private final float[] x = new float[GRAINS + LUMPS], y = new float[GRAINS + LUMPS], vx = new float[GRAINS + LUMPS], vy = new float[GRAINS + LUMPS];
	/** Where the last drops have fallen, and when. */
	private final float[][] drops = new float[10][];
	private final Random random = new Random(7);
	private int left, top, ticks, dropped, sinceWater = 20;
	private double turned, spin, lastAngle = Double.NaN, lastX, lastY;
	private boolean held, water, sent;

	public IncocciataScreen(Madia view) {
		super(Component.translatable("trapani_mafia.cuscusu.title"));
		this.view = view;
		for (int k = 0; k < x.length; k++) {
			double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * (k < GRAINS ? 55 : 46);
			x[k] = (float) (Math.cos(a) * r);
			y[k] = (float) (Math.sin(a) * r);
		}
	}

	public Incocciata work() {
		return work;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
		if (work.over()) {
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.cuscusu.fatto"), b -> onClose()).bounds(left + BOWL + 4 - 50, top + 134, 100, 20).build()));
		}
	}

	// ------------------------------------------------------------------ the work

	private int middleX() {
		return left + 4 + BOWL;
	}

	private int middleY() {
		return top + 34 + BOWL;
	}

	@Override
	public void tick() {
		super.tick();
		sinceWater++;
		if (work.over() || ticks == 0 && !held) {
			return; // it begins when the hand goes down
		}
		byte b = Incocciata.tick(turned * 20, water);
		turned = 0;
		water = false;
		hands[ticks++] = b;
		work.step(b);
		if (held && work.hand() > 0.35 && ticks % Math.max(7, (int) (16 - work.hand() * 5)) == 0) {
			noise(SoundEvents.BRUSH_SAND, 0.9f + (float) work.hand() * 0.25f, 0.5f); // the semolina under the fingers
		}
		if (work.over()) {
			send();
			rebuildWidgets();
		}
	}

	private static void noise(SoundEvent sound, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume));
	}

	private void send() {
		if (!sent && ClientPlayNetworking.canSend(Madia.Mani.TYPE)) {
			sent = true;
			ClientPlayNetworking.send(new Madia.Mani(Arrays.copyOf(hands, ticks)));
		}
	}

	private void sprinkle(double mx, double my) {
		if (!work.over() && ticks > 0 && sinceWater > 6) {
			water = true;
			sinceWater = 0;
			float at = System.currentTimeMillis() % 1_000_000;
			noise(SoundEvents.GENERIC_SPLASH, 1.8f, 0.12f);
			drops[dropped++ % drops.length] = new float[] {(float) Math.clamp(mx - middleX(), -44, 44), (float) Math.clamp(my - middleY(), -44, 44), at};
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		if (event.button() == 0) {
			held = true;
			lastAngle = Double.NaN;
		} else if (event.button() == 1) {
			sprinkle(event.x(), event.y());
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == 0) {
			held = false;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_SPACE && !work.over()) {
			sprinkle(lastX, lastY);
			return true;
		}
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void onClose() {
		send();
		super.onClose();
	}

	/** Follows the hand: how much it has turned about the middle, and what it drags along. */
	private void follow(double mx, double my) {
		double dx = mx - middleX(), dy = my - middleY(), r = Math.hypot(dx, dy), speedX = mx - lastX, speedY = my - lastY;
		if (held && r > 7 && r < 78 && !work.over()) {
			double a = Math.atan2(dy, dx);
			if (!Double.isNaN(lastAngle)) {
				double d = Mth.wrapDegrees((a - lastAngle) * Mth.RAD_TO_DEG) / 360;
				turned += Math.abs(d);
				spin += d;
			}
			lastAngle = a;
			for (int k = 0; k < x.length; k++) {
				double off = Math.hypot(x[k] - dx, y[k] - dy);
				if (off < 20) {
					vx[k] += (float) (speedX * 0.16 * (1.2 - off / 20) + random.nextGaussian() * 0.1);
					vy[k] += (float) (speedY * 0.16 * (1.2 - off / 20) + random.nextGaussian() * 0.1);
				}
			}
		} else {
			lastAngle = Double.NaN;
		}
		for (int k = 0; k < x.length; k++) {
			x[k] += vx[k];
			y[k] += vy[k];
			vx[k] *= 0.8f;
			vy[k] *= 0.8f;
			float far = (float) Math.hypot(x[k], y[k]), most = k < GRAINS ? 57 : 50;
			if (far > most) {
				x[k] *= most / far;
				y[k] *= most / far;
			}
		}
		lastX = mx;
		lastY = my;
	}

	// ------------------------------------------------------------------ drawing

	private static void sheet(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, int tint) {
		g.blit(GuiPipeline.TEXTURED, SHEET, x, y, (float) u, (float) v, w, h, w, h, SHEET_W, SHEET_H, tint);
	}

	/** The colour of the semolina as it drinks. */
	private static int damp(double water, double alpha) {
		double t = Math.clamp((water - 0.15) / 0.75, 0, 1);
		return (int) (alpha * 255) << 24 | (int) (255 - 50 * t) << 16 | (int) (255 - 72 * t) << 8 | (int) (255 - 100 * t);
	}

	private void heap(GuiGraphicsExtractor g) {
		int cx = middleX(), cy = middleY();
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) (spin * Math.PI * 2 * 0.22)); // the furrows go round with the hand
		sheet(g, -HEAP, -HEAP, 168, 0, 128, 128, damp(work.water(), 1));
		if (work.grain() > 0.01) {
			sheet(g, -HEAP, -HEAP, 168, 128, 128, 128, damp(work.water(), Math.min(1, work.grain() * 1.05)));
		}
		g.pose().popMatrix();
		float now = System.currentTimeMillis() % 1_000_000;
		for (float[] d : drops) {
			float age = d == null ? -1 : (now - d[2]) / 1000;
			if (age > 0.25f && age < 3) { // the wet spots, until the hand has spread them
				int alpha = (int) (110 * (1 - age / 3)) << 24;
				for (int k = 0; k < 9; k++) {
					int sx = (int) (cx + d[0] + Math.cos(k * 2.4) * k * 1.9), sy = (int) (cy + d[1] + Math.sin(k * 2.4) * k * 1.9);
					g.fill(sx - 1, sy - 1, sx + 2, sy + 2, alpha | 0x7A5A2C);
				}
			}
		}
		// the loose grains: dust at first, then beads
		boolean beads = work.grain() > 0.3, big = work.grain() > 0.65;
		int[] tones = {0xFFFCE8B0, 0xFFE8C470, 0xFFF4D890, 0xFFD0A450};
		for (int k = 0; k < GRAINS; k++) {
			int sx = Math.round(cx + x[k]), sy = Math.round(cy + y[k]), tone = tones[k & 3];
			if (beads) {
				g.fill(sx, sy + 1, sx + 2, sy + 2, 0x70604010);
			}
			g.fill(sx, sy, sx + (big || beads && k % 2 == 0 ? 2 : 1), sy + (big && k % 3 == 0 ? 2 : 1), tone);
		}
		int lumps = (int) Math.ceil(work.lumps() * LUMPS * 1.6 - 0.3);
		for (int k = 0; k < Math.min(LUMPS, lumps); k++) {
			int kind = k % 3, w = new int[] {10, 8, 6}[kind], h = new int[] {9, 7, 6}[kind], sx = Math.round(cx + x[GRAINS + k] - w / 2f), sy = Math.round(cy + y[GRAINS + k] - h / 2f);
			g.fill(sx + 1, sy + 2, sx + w + 1, sy + h + 1, 0x50402808);
			sheet(g, sx, sy, new int[] {48, 60, 70}[kind], 168, w, h, damp(work.water(), 1));
		}
		for (float[] d : drops) {
			float age = d == null ? -1 : (now - d[2]) / 1000;
			if (age >= 0 && age <= 0.25f) {
				for (int k = 0; k < 9; k++) {
					int sx = (int) (cx + d[0] + Math.cos(k * 2.4) * k * 1.9 * age * 4), sy = (int) (cy + d[1] - 16 * (1 - age * 4) + Math.sin(k * 2.4) * k * 1.9 * age * 4);
					g.fill(sx, sy, sx + 1, sy + 2, 0xFFB8E0F0);
				}
			}
		}
	}

	private void hand(GuiGraphicsExtractor g, int mx, int my) {
		double dx = mx - middleX(), dy = my - middleY();
		if (work.over() || Math.hypot(dx, dy) > 96) {
			return;
		}
		for (int shadow = 1; shadow >= 0; shadow--) {
			g.pose().pushMatrix();
			g.pose().translate(mx + shadow * (held ? 2 : 5), my + shadow * (held ? 3 : 8));
			g.pose().rotate((float) (dx / 82 * 0.5));
			sheet(g, -22, -22, 0, 168, 44, 60, shadow == 1 ? 0x50301C00 : 0xFFFFFFFF);
			g.pose().popMatrix();
		}
	}

	/** A bar with the good part marked on it and where one is now. */
	private void gauge(GuiGraphicsExtractor g, String what, int gy, double now, double from, double to, boolean good) {
		int gx = left + 180, w = 124;
		g.text(font, Component.translatable("trapani_mafia.cuscusu." + what), gx, gy, MUTED, false);
		g.fill(gx - 1, gy + 10, gx + w + 1, gy + 18, FRAME);
		g.fill(gx, gy + 11, gx + w, gy + 17, 0xFF10161B);
		g.fill(gx + (int) (w * from), gy + 11, gx + (int) (w * to), gy + 17, 0xFF27523A);
		int at = gx + (int) ((w - 3) * Math.clamp(now, 0, 1));
		g.fill(at, gy + 9, at + 3, gy + 19, good ? GOOD : BAD);
	}

	private void progress(GuiGraphicsExtractor g, String what, int gy, double now, int colour) {
		int gx = left + 180, w = 124;
		g.text(font, Component.translatable("trapani_mafia.cuscusu." + what), gx, gy, MUTED, false);
		g.fill(gx - 1, gy + 10, gx + w + 1, gy + 18, FRAME);
		g.fill(gx, gy + 11, gx + w, gy + 17, 0xFF10161B);
		g.fill(gx, gy + 11, gx + (int) (w * Math.clamp(now, 0, 1)), gy + 17, colour);
	}

	private String hint() {
		return ticks == 0 ? "inizio" : work.water() >= Incocciata.WET ? "bagnata" : work.water() <= Incocciata.DRY + 0.04 ? "asciutta" : work.hand() >= Incocciata.FAST ? "in_fretta" : work.hand() <= Incocciata.SLOW ? "piano" : "cosi";
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		follow(mx, my);
		g.fill(left - 2, top, left + W + 2, top + H + 2, FRAME);
		g.fill(left - 1, top + 1, left + W + 1, top + H + 1, BACK);
		g.fill(left - 1, top + 1, left + W + 1, top + 24, 0xFF5A2A22);
		g.text(font, getTitle().copy().withStyle(ChatFormatting.BOLD), left + 8, top + 9, GOLD, true);
		Component time = Component.literal((Incocciata.TICKS - work.ticks() + 19) / 20 + "″");
		g.text(font, time, left + W - 8 - font.width(time), top + 9, LIGHT, true);
		sheet(g, left + 4, top + 34, 0, 0, 164, 164, 0xFFFFFFFF);
		heap(g);
		gauge(g, "mano", top + 32, work.hand() / 3, Incocciata.SLOW / 3, Incocciata.FAST / 3, work.pace());
		gauge(g, "acqua", top + 56, work.water(), Incocciata.DRY, Incocciata.WET, work.damp());
		progress(g, "cocci", top + 80, work.grain(), GOLD);
		progress(g, "grumi", top + 104, work.lumps(), BAD);
		int hy = top + 130;
		if (view.lesson()) {
			Identifier skin = Ritratti.of(view.look()).texture();
			g.fill(left + 179, hy - 1, left + 205, hy + 25, FRAME);
			g.blit(skin, left + 180, hy, left + 204, hy + 24, 8 / 128f, 16 / 128f, 8 / 64f, 16 / 64f);
			g.blit(skin, left + 180, hy, left + 204, hy + 24, 40 / 128f, 48 / 128f, 8 / 64f, 16 / 64f);
			g.text(font, view.name().isEmpty() ? Component.translatable("trapani_mafia.cuscusu.maestra") : Component.literal(view.name()), left + 210, hy + 8, LIGHT, true);
			hy += 32;
		}
		if (!work.over()) {
			String hint = hint();
			int colour = hint.equals("cosi") ? GOOD : hint.equals("inizio") ? LIGHT : GOLD;
			for (var line : font.split(Component.translatable("trapani_mafia.cuscusu.aiuto." + hint), 126)) {
				g.text(font, line, left + 180, hy, colour, false);
				hy += 10;
			}
			sheet(g, left + 138, top + 168, 84, 168, 34, 34, 0xFFFFFFFF);
		}
		hand(g, mx, my);
		if (work.over()) {
			int portions = work.portions(), cx = middleX();
			g.fill(cx - 76, top + 84, cx + 76, top + 160, 0xE8141A1E);
			Component said = Component.translatable("trapani_mafia.cuscusu.fine." + portions).withStyle(ChatFormatting.BOLD);
			g.centeredText(font, said, cx, top + 91, portions == 0 ? BAD : GOLD);
			ItemStack bowl = new ItemStack(FoodFeature.CUSCUSU_CRUDO);
			for (int k = 0; k < portions; k++) {
				g.fakeItem(bowl, cx - portions * 10 + k * 20 + 2, top + 107);
			}
			if (portions == 0) {
				g.centeredText(font, Component.translatable("trapani_mafia.cuscusu.galline"), cx, top + 111, LIGHT);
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
