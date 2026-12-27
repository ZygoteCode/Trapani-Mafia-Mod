package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.client.Ritratti;
import it.trapanimafia.usi.Panno;
import it.trapanimafia.usi.Tavolo;
import it.trapanimafia.usi.biliardo.Biliardo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The billiard table from above, a pixel a centimetre. One points with the mouse, holds the button down while the strength comes and goes, and lets go. The shots run on the client from the numbers
 * the server has played them with ({@link Biliardo}).
 */
public final class BiliardoScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/biliardo/panno.png");
	private static final int TABLE_W = 312, TABLE_H = 170, EDGE = 14, SHEET_W = 320, SHEET_H = 200, H = 234;
	private static final int LIGHT = 0xFFF4EBD2, MUTED = 0xFFB9C4CC, GOLD = 0xFFFFD27A, BACK = 0xE0182026, FRAME = 0xFF3D4552;
	/** One picture of a rolling shot every so many steps of it: sixty a second. */
	private static final int EVERY = 4;
	/** How long the strength takes to go up and come down, in milliseconds. */
	private static final double SWING = 2200;

	/** The balls and the pins at a moment of a shot. */
	private record Foto(double[] balls, int down) {
	}

	private Panno view;
	private List<Foto> film = List.of();
	private long started, held = -1;
	private int left, top;

	public BiliardoScreen(Panno view) {
		super(Component.translatable("trapani_mafia.biliardo.title"));
		this.view = view;
	}

	public Panno view() {
		return view;
	}

	/** A new state of the same table: what has just been played is run again. */
	public void update(Panno next) {
		boolean shot = next.shots() != view.shots() && next.shots() > 0, buttons = next.winner() != view.winner();
		view = next;
		held = -1;
		if (shot) {
			List<Foto> pictures = new ArrayList<>();
			int[] n = {0};
			Biliardo.play(view.before(), (int) view.shot()[0], view.shot()[1], view.shot()[2], (time, balls, down) -> {
				if (n[0]++ % EVERY == 0) {
					pictures.add(new Foto(balls.clone(), down));
				}
			});
			film = pictures;
			started = System.currentTimeMillis();
		}
		if (buttons) {
			rebuildWidgets();
		}
	}

	/** Whether the balls are still rolling. */
	public boolean rolling() {
		return (System.currentTimeMillis() - started) * 60 / 1000 < film.size();
	}

	private static void send(double angle, double power) {
		if (ClientPlayNetworking.canSend(Panno.Colpo.TYPE)) {
			ClientPlayNetworking.send(new Panno.Colpo(angle, power));
		}
	}

	private boolean mine() {
		return view.turn() == 0 && !rolling();
	}

	@Override
	protected void init() {
		left = (width - TABLE_W) / 2;
		top = Math.max(2, (height - H) / 2) + 28;
		if (view.winner() > -2) {
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.biliardo.rivincita"), b -> send(0, -2)).bounds(left + TABLE_W / 2 - 104, top + 98, 100, 20).build()));
			addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.carte.lascia"), b -> onClose()).bounds(left + TABLE_W / 2 + 4, top + 98, 100, 20).build()));
		}
	}

	@Override
	public void onClose() {
		send(0, 0);
		super.onClose();
	}

	// ------------------------------------------------------------------ the shot

	private double px(double x) {
		return left + EDGE + x * 100;
	}

	private double py(double z) {
		return top + EDGE + z * 100;
	}

	private double angle(double mx, double my) {
		return Math.atan2(my - py(view.after()[1]), mx - px(view.after()[0]));
	}

	private double power() {
		double t = (System.currentTimeMillis() - held) % SWING / SWING;
		return t < 0.5 ? t * 2 : 2 - t * 2;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		if (mine() && event.button() == 0) {
			held = System.currentTimeMillis();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (held > 0 && mine() && event.button() == 0) {
			double power = power();
			held = -1;
			if (power > 0.04) {
				send(angle(event.x(), event.y()), power);
			}
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	// ------------------------------------------------------------------ drawing

	private static void sprite(GuiGraphicsExtractor g, double x, double y, int u, int v, int w, int h) {
		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.blit(GuiPipeline.TEXTURED, SHEET, 0, 0, (float) u, (float) v, w, h, w, h, SHEET_W, SHEET_H, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	private void score(GuiGraphicsExtractor g) {
		g.fill(left, top - 28, left + TABLE_W, top - 2, FRAME);
		g.fill(left + 1, top - 27, left + TABLE_W - 1, top - 3, BACK);
		int x = left + TABLE_W - 23, y = top - 25;
		if (view.look() == Tavolo.AMICO) { // a friend: their own face
			Volti.amico(g, view.name(), x, y, 20, FRAME);
		} else {
			Identifier skin = Ritratti.of(view.look()).texture();
			g.blit(skin, x, y, x + 20, y + 20, 8 / 128f, 16 / 128f, 8 / 64f, 16 / 64f);
			g.blit(skin, x, y, x + 20, y + 20, 40 / 128f, 48 / 128f, 8 / 64f, 16 / 64f);
		}
		sprite(g, left + 6, top - 19, 2, 176, 8, 8);
		g.text(font, Component.translatable("trapani_mafia.carte.conto.tu"), left + 18, top - 24, MUTED, false);
		g.text(font, Component.literal(view.points()[0] + " / " + Biliardo.GAME).withStyle(ChatFormatting.BOLD), left + 18, top - 13, view.turn() == 0 ? GOLD : LIGHT, false);
		Component who = view.name().isEmpty() ? Component.translatable("trapani_mafia.carte.rivale") : Component.literal(view.name()), his = Component.literal(view.points()[1] + " / " + Biliardo.GAME).withStyle(ChatFormatting.BOLD);
		g.text(font, who, x - 16 - font.width(who), top - 24, MUTED, false);
		g.text(font, his, x - 16 - font.width(his), top - 13, view.turn() == 1 ? GOLD : LIGHT, false);
		sprite(g, x - 12, top - 19, 14, 176, 8, 8);
		Component middle = view.winner() > -2 && !rolling() ? Component.translatable("trapani_mafia.carte.fine." + (view.winner() == 0 ? "vinto" : "perso"))
				: rolling() ? Component.empty() : Component.translatable(view.turn() == 0 ? "trapani_mafia.carte.tocca_a_te" : "trapani_mafia.carte.pensa");
		g.centeredText(font, middle, left + TABLE_W / 2, top - 13, GOLD);
	}

	private void balls(GuiGraphicsExtractor g, double[] balls, int down) {
		for (int k = 0; k < Biliardo.PINS.length; k++) {
			boolean red = k == 0, lies = (down >> k & 1) == 1;
			double x = px(Biliardo.PINS[k][0]), y = py(Biliardo.PINS[k][1]);
			if (lies) {
				sprite(g, x - 4.5, y - 1.5, red ? 66 : 78, 176, 9, 3);
			} else {
				sprite(g, x - 2.5, y - 2.5, red ? 50 : 58, 176, 5, 5);
			}
		}
		for (int b = 0; b < 3; b++) {
			sprite(g, px(balls[b * 2]) - 3, py(balls[b * 2 + 1]) - 2.4, 38, 176, 8, 8);
		}
		for (int b = 0; b < 3; b++) {
			sprite(g, px(balls[b * 2]) - 4, py(balls[b * 2 + 1]) - 4, 2 + b * 12, 176, 8, 8);
		}
	}

	/** The way the ball will go until it meets something, where it will be then, and where the ball it meets will start for. */
	private void aim(GuiGraphicsExtractor g) {
		double[] b = view.after();
		double a = angle(g.mouseX(), g.mouseY()), dx = Math.cos(a), dz = Math.sin(a), x = b[0], z = b[1], r = Biliardo.R;
		double far = Math.min(dx > 0 ? (Biliardo.LONG - r - x) / dx : dx < 0 ? (r - x) / dx : 9, dz > 0 ? (Biliardo.WIDE - r - z) / dz : dz < 0 ? (r - z) / dz : 9);
		int hit = -1;
		for (int k = 1; k < 3; k++) {
			double ox = b[k * 2] - x, oz = b[k * 2 + 1] - z, along = ox * dx + oz * dz, off2 = ox * ox + oz * oz - along * along;
			if (along > 0 && off2 < 4 * r * r) {
				double t = along - Math.sqrt(4 * r * r - off2);
				if (t < far) {
					far = t;
					hit = k;
				}
			}
		}
		for (double t = 0.07; t < far; t += 0.05) {
			int sx = (int) Math.round(px(x + dx * t)), sy = (int) Math.round(py(z + dz * t));
			g.fill(sx, sy, sx + 1, sy + 1, 0xC0FFFFFF);
		}
		double gx = x + dx * far, gz = z + dz * far;
		for (int k = 0; k < 16; k++) {
			int sx = (int) Math.round(px(gx) + Math.cos(k * Math.PI / 8) * 3.6), sy = (int) Math.round(py(gz) + Math.sin(k * Math.PI / 8) * 3.6);
			g.fill(sx, sy, sx + 1, sy + 1, 0x90FFFFFF);
		}
		if (hit > 0) {
			double nx = b[hit * 2] - gx, nz = b[hit * 2 + 1] - gz, n = Math.hypot(nx, nz);
			for (double t = 0.05; t < 0.36; t += 0.035) {
				int sx = (int) Math.round(px(b[hit * 2] + nx / n * t)), sy = (int) Math.round(py(b[hit * 2 + 1] + nz / n * t));
				g.fill(sx, sy, sx + 1, sy + 1, hit == 1 ? 0xC0FFD84A : 0xC0FF6A5A);
			}
		}
		// the cue, drawn back as the strength grows
		double back = 0.06 + (held > 0 ? power() * 0.22 : 0.02);
		for (double t = back; t < back + 0.9; t += 0.01) {
			int sx = (int) Math.round(px(x - dx * t)), sy = (int) Math.round(py(z - dz * t));
			g.fill(sx, sy, sx + 1 + (t > back + 0.5 ? 1 : 0), sy + 1 + (t > back + 0.5 ? 1 : 0), t < back + 0.02 ? 0xFF5C96D4 : t > back + 0.6 ? 0xFF4A241C : 0xFFE2C48C);
		}
	}

	private void strength(GuiGraphicsExtractor g) {
		int y = top + TABLE_H + 4, x = left + 60, w = TABLE_W - 120;
		g.fill(x - 1, y - 1, x + w + 1, y + 8, FRAME);
		g.fill(x, y, x + w, y + 7, 0xFF10161B);
		if (held > 0) {
			double p = power();
			g.fill(x, y, x + (int) (w * p), y + 7, p < 0.4 ? 0xFF5CC46E : p < 0.75 ? 0xFFE8C048 : 0xFFE0605A);
		}
		g.centeredText(font, Component.translatable("trapani_mafia.biliardo.aiuto"), left + TABLE_W / 2, y + 11, MUTED);
		g.centeredText(font, Component.translatable("trapani_mafia.biliardo.aiuto2"), left + TABLE_W / 2, y + 21, MUTED);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		sprite(g, left, top, 0, 0, TABLE_W, TABLE_H);
		score(g);
		boolean rolling = rolling();
		if (rolling) {
			Foto now = film.get((int) Math.clamp((System.currentTimeMillis() - started) * 60 / 1000, 0, film.size() - 1));
			balls(g, now.balls, now.down);
		} else {
			balls(g, view.after(), 0);
			if (mine()) {
				aim(g);
				strength(g);
			}
		}
		// what the last shot was worth
		long since = System.currentTimeMillis() - started - film.size() * 1000L / 60;
		if (!rolling && view.shots() > 0 && since < 2600) {
			int who = (int) view.shot()[0];
			String event = view.event().isEmpty() ? "niente" : view.event();
			Component said = Component.translatable("trapani_mafia.biliardo.evento." + event).withStyle(ChatFormatting.BOLD);
			g.centeredText(font, said, left + TABLE_W / 2, top + 22, GOLD);
			Component points = Component.translatable(who == 0 ? "trapani_mafia.biliardo.guadagno" : "trapani_mafia.biliardo.guadagno_suo", view.gained()[who], view.gained()[1 - who]);
			g.centeredText(font, points, left + TABLE_W / 2, top + 33, LIGHT);
		}
		if (view.winner() > -2 && !rolling) {
			g.fill(left + TABLE_W / 2 - 112, top + 70, left + TABLE_W / 2 + 112, top + 126, 0xE0102018);
			g.centeredText(font, Component.translatable("trapani_mafia.carte.fine." + (view.winner() == 0 ? "vinto" : "perso")).withStyle(ChatFormatting.BOLD), left + TABLE_W / 2, top + 80, GOLD);
		}
		for (var child : children()) {
			if (child instanceof Button b) {
				b.setVisible(!rolling);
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
