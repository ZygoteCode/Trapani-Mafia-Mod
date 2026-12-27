package it.trapanimafia.quotidiano.client.sport;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.sport.Filo.Basta;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Mossa;
import it.trapanimafia.quotidiano.sport.Filo.Palla;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.quotidiano.sport.Filo.Tasto;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Who plays, on their screen (phase 32 [NC3-104]): one frame for every game, with the keys as this player has them, the count, a word on what went wrong; the ring that closes when the hand should move, so that one can play without seeing
 * green from red, and a tick that says the same to who listens. The keys go to the server with the place one is looking at. The view goes behind one's shoulders and comes back as it was.
 */
public final class GiocoClient {
	/** The match before one's eyes, or null; until when who only looks on is shown it. */
	private static Quadro ora;
	private static long fino;
	private static boolean preme, secondo, battuto;
	private static int tenuto;
	/** The view one had before, when we have changed it. */
	private static CameraType prima;

	private GiocoClient() {
	}

	public static void register() {
		CampiDisegnati.register();
		ClientPlayNetworking.registerGlobalReceiver(Palla.TYPE, (p, context) -> context.client().execute(() -> CampiDisegnati.palla(p)));
		ClientPlayNetworking.registerGlobalReceiver(Quadro.TYPE, (q, context) -> context.client().execute(() -> mostra(context.client(), q)));
		ClientPlayNetworking.registerGlobalReceiver(Basta.TYPE, (b, context) -> context.client().execute(() -> basta(context.client(), b.campo())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			torna(client);
			ora = null;
			CampiDisegnati.clear();
		}));
		ClientTickEvents.END_CLIENT_TICK.register(GiocoClient::tick);
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> gioca());
		// while one plays the other hand has something else to do than open doors
		UseItemCallback.EVENT.register((player, level, hand) -> level.isClientSide() && gioca() ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> level.isClientSide() && gioca() ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> level.isClientSide() && gioca() ? InteractionResult.FAIL : InteractionResult.PASS);
		HudElementRegistry.addLast(TrapaniIds.id("quotidiano_gioco"), GiocoClient::hud);
	}

	/** Whether the keys are those of a game now. */
	public static boolean gioca() {
		return ora != null && ora.posto() >= 0 && (!ora.campo().equals("solo") || ora.fare() != Fare.NIENTE);
	}

	private static void mostra(Minecraft mc, Quadro q) {
		boolean begins = q.posto() >= 0 && !q.campo().equals("solo") && (ora == null || ora.posto() < 0 || !ora.campo().equals(q.campo()));
		if (ora != null && ora.posto() >= 0 && q.posto() < 0) {
			return; // one is playing: what others do can wait
		}
		if (ora == null || q.quando() != ora.quando() || q.fare() != ora.fare()) {
			battuto = false;
		}
		ora = q;
		fino = mc.level == null ? 0 : mc.level.getGameTime() + 90;
		if (begins && !"occhi".equals(TrapaniConfig.get().everyday.view) && mc.options.getCameraType().isFirstPerson()) {
			prima = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
	}

	private static void basta(Minecraft mc, String pitch) {
		CampiDisegnati.via(pitch);
		if (ora != null && ora.campo().equals(pitch)) {
			torna(mc);
			ora = null;
		}
	}

	/** The view is one's own again, if nobody has touched it meanwhile. */
	private static void torna(Minecraft mc) {
		if (prima != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
			mc.options.setCameraType(prima);
		}
		prima = null;
	}

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.isPaused()) {
			return;
		}
		if (ora != null && ora.posto() < 0 && mc.level.getGameTime() > fino) {
			ora = null;
		}
		if (!gioca()) {
			preme = secondo = false;
			tenuto = 0;
			return;
		}
		boolean may = mc.gui.screen() == null, down = may && mc.options.keyAttack.isDown(), other = may && mc.options.keyUse.isDown();
		if (down && !preme) {
			tenuto = 0;
			manda(mc, Mossa.PREME, 0);
			if (ora.fare() == Fare.TIENI || ora.fare() == Fare.DIFENDI && ora.sport() == it.trapanimafia.quotidiano.sport.Sport.BASKET) {
				salta(mc.player);
			}
		} else if (!down && preme) {
			manda(mc, Mossa.LASCIA, tenuto);
		}
		if (down) {
			tenuto++;
		}
		if (other && !secondo) {
			manda(mc, Mossa.SECONDO, 0);
		}
		preme = down;
		secondo = other;
		if ((ora.fare() == Fare.COLPISCI || ora.fare() == Fare.BATTI) && !battuto && mc.level.getGameTime() >= ora.quando()) {
			battuto = true;
			mc.player.playSound(QuotidianoSuoni.ATTIMO, 0.5f, 1);
		}
		if (ora.fare() == Fare.TIENI && preme && tenuto == ora.quando()) {
			mc.player.playSound(QuotidianoSuoni.ATTIMO, 0.5f, 1.3f);
		}
	}

	/** The little jump of who shoots, and of who puts the hands before them. */
	private static void salta(LocalPlayer p) {
		if (p.onGround()) {
			Vec3 v = p.getDeltaMovement();
			p.setDeltaMovement(v.x * 0.6, 0.32, v.z * 0.6);
		}
	}

	private static void manda(Minecraft mc, Mossa what, int held) {
		double[] at = guarda(mc.player, ora.y());
		ClientPlayNetworking.send(new Tasto(what, at[0], at[1], held));
	}

	/** Where on the ground somebody is looking: far ahead when they look over it. */
	static double[] guarda(LocalPlayer p, double ground) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		double t = look.y < -0.02 ? Math.min(40, (ground - eye.y) / look.y) : 40;
		return new double[] {eye.x + look.x * t, eye.z + look.z * t};
	}

	// ------------------------------------------------------------------ the ring on the ground

	/** Two rings: one that stays, one that closes on it; when they meet it is the moment. */
	static void cerchio(Minecraft mc, ClientLevel level, PoseStack pose, SubmitNodeCollector nodes, Vec3 eye, double now) {
		Quadro q = ora;
		if (q == null || q.posto() < 0 || q.fare() != Fare.COLPISCI) {
			return;
		}
		double left = q.quando() - now;
		if (left < -14) {
			return;
		}
		double y = it.trapanimafia.world.CityTerrain.surfaceY(level, q.x(), q.z()) + 0.03;
		boolean good = Math.abs(left) <= q.largo() * 0.5;
		int[] ink = good ? new int[] {120, 226, 120} : left > 0 ? new int[] {250, 214, 90} : new int[] {226, 92, 74};
		int light = 0xF000F0;
		nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TrapaniIds.id("textures/entity/tinta_unita.png")), (last, out) -> {
			anello(last, out, q.x() - eye.x, y - eye.y, q.z() - eye.z, 0.62, good ? 0.16 : 0.08, light, ink);
			anello(last, out, q.x() - eye.x, y + 0.005 - eye.y, q.z() - eye.z, 0.62 + Math.max(0, left) * 0.075, 0.07, light, ink);
		});
	}

	private static void anello(PoseStack.Pose last, com.mojang.blaze3d.vertex.VertexConsumer out, double x, double y, double z, double r, double wide, int light, int[] ink) {
		int n = 28;
		for (int k = 0; k < n; k++) {
			double a = Math.PI * 2 * k / n, b = Math.PI * 2 * (k + 1) / n;
			float[] f = {(float) (r * Math.cos(a)), 0, (float) (r * Math.sin(a)), (float) ((r + wide) * Math.cos(a)), 0, (float) ((r + wide) * Math.sin(a)), (float) ((r + wide) * Math.cos(b)), 0, (float) ((r + wide) * Math.sin(b)),
					(float) (r * Math.cos(b)), 0, (float) (r * Math.sin(b))};
			CampiDisegnati.faccia(last, out, f, x, y, z, light, ink[0], ink[1], ink[2], 215);
		}
	}

	// ------------------------------------------------------------------ what is written

	/** For the previews. */
	static void quadro(Quadro q) {
		ora = q;
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (ora == null || mc.player == null || mc.gui.hud.isHidden() || mc.gui.screen() != null && !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)) {
			return;
		}
		if (mc.level != null && (ora.fare() == Fare.BATTI || ora.fare() == Fare.TIRA)) {
			double now = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			if (ora.fare() == Fare.BATTI) {
				battuta(g, g.guiWidth() / 2, g.guiHeight() / 2 + 38, ora.quando() - now, ora.largo());
			} else {
				segno(g, g.guiWidth() / 2, g.guiHeight() / 2 + 40, -Math.cos(Math.PI * 2 * (now - ora.quando()) / Math.max(1, ora.largo())));
			}
		}
		disegna(g, mc.font, g.guiWidth(), g.guiHeight(), ora, tasti(mc, ora), preme && ora.fare() == Fare.TIENI ? tenuto + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false) : -1);
	}

	/** What the keys do now, as this player has them: at the most three lines. */
	private static List<Component> tasti(Minecraft mc, Quadro q) {
		List<Component> out = new ArrayList<>();
		if (q.posto() < 0) {
			return out;
		}
		Component hit = mc.options.keyAttack.getTranslatedKeyMessage(), other = mc.options.keyUse.getTranslatedKeyMessage();
		String s = "trapani_mafia.sport.tasti.";
		boolean basket = q.sport() == it.trapanimafia.quotidiano.sport.Sport.BASKET;
		switch (q.fare()) {
			case TIENI -> out.add(Component.translatable(s + "tieni", hit));
			case LANCIA -> out.add(Component.translatable(s + "lancia", hit));
			case COLPISCI -> {
				out.add(Component.translatable(s + "colpisci", hit));
				out.add(Component.translatable(s + "alto", other));
			}
			case DIFENDI -> {
				if (q.sport() == it.trapanimafia.quotidiano.sport.Sport.CALCIO) {
					out.add(Component.translatable(s + "contrasta", other));
				} else if (basket) {
					out.add(Component.translatable(s + "stoppa", hit));
					out.add(Component.translatable(s + "ruba", other));
				} else {
					out.add(Component.translatable(s + "aspetta"));
				}
			}
			case CALCIA -> {
				out.add(Component.translatable(s + "passa", hit));
				out.add(Component.translatable(s + "tira", other));
			}
			case CHIAMA -> out.add(Component.translatable(s + "chiama", hit));
			case TIRA -> out.add(Component.translatable(s + "al_centro", hit));
			case BATTI -> out.add(Component.translatable(s + "batti", hit));
			default -> {
			}
		}
		return out;
	}

	/** The frame at the top, the word in the middle, the bar of who holds. */
	static void disegna(GuiGraphicsExtractor g, Font font, int w, int h, Quadro q, List<Component> keys, float held) {
		String a = q.nomi().isEmpty() ? "" : taglia(font, nome(q.nomi().get(0)), 96), b = q.nomi().size() < 2 ? "" : taglia(font, nome(q.nomi().get(1)), 96);
		String pa = q.punti().isEmpty() ? "" : q.punti().get(0), pb = q.punti().size() < 2 ? "" : q.punti().get(1);
		int mid = w / 2, half = Math.max(86, Math.max(font.width(a) + font.width(pa), font.width(b) + font.width(pb)) + 26), y = 6, high = 15 + (q.posto() < 0 ? 0 : 10 * Math.max(1, keys.size()) + 3);
		for (Component k : keys) {
			half = Math.max(half, font.width(k) / 2 + 8);
		}
		g.fill(mid - half, y, mid + half, y + high, 0xB4141A20);
		g.fill(mid - half, y, mid + half, y + 1, 0xFFE2B33A);
		boolean first = q.posto() >= 0 && parte(q) == 0, second = q.posto() >= 0 && !first;
		g.text(font, pa, mid - 6 - font.width(pa), y + 4, 0xFFFFFFFF, false);
		g.text(font, pb, mid + 6, y + 4, 0xFFFFFFFF, false);
		g.text(font, "-", mid - font.width("-") / 2, y + 4, 0xFF8E949A, false);
		g.text(font, a, mid - 14 - font.width(pa) - font.width(a), y + 4, first ? 0xFFF4D36B : 0xFFC9CED2, false);
		g.text(font, b, mid + 14 + font.width(pb), y + 4, second ? 0xFFF4D36B : 0xFFC9CED2, false);
		for (int k = 0; k < keys.size(); k++) {
			g.text(font, keys.get(k), mid - font.width(keys.get(k)) / 2, y + 16 + 10 * k, 0xFFDADFE3, false);
		}
		if (!q.parola().getString().isEmpty()) {
			g.text(font, q.parola(), mid - font.width(q.parola()) / 2, h / 2 + 22, 0xFFFFF2C4, true);
		}
		if (q.fare() == Fare.TIENI && held >= 0) {
			barra(g, mid + 14, h / 2 - 26, held, q.quando(), q.largo());
		}
	}

	/** Somebody's name, or that of a quarter in one's own language. */
	private static String nome(String s) {
		return s.startsWith("trapani_mafia.") ? Component.translatable(s).getString() : s;
	}

	/** Two bars that come together: when they meet it is the moment. */
	private static void battuta(GuiGraphicsExtractor g, int mid, int y, double left, float wide) {
		boolean good = Math.abs(left) <= wide * 0.45;
		int far = (int) Math.round(Math.clamp(left, 0, 40) * 2.2), ink = good ? 0xFF7FE08A : 0xFFF4D36B;
		g.fill(mid - 92, y + 9, mid + 92, y + 10, 0x70FFFFFF);
		g.fill(mid - 7, y, mid - 5, y + 19, 0xFFFFFFFF);
		g.fill(mid + 5, y, mid + 7, y + 19, 0xFFFFFFFF);
		g.fill(mid - 5 - far - 3, y + 2, mid - 5 - far, y + 17, ink);
		g.fill(mid + 5 + far, y + 2, mid + 5 + far + 3, y + 17, ink);
		if (good) {
			g.fill(mid - 4, y + 6, mid + 4, y + 13, ink);
		}
	}

	/** A mark that goes from side to side; the middle has two notches. */
	private static void segno(GuiGraphicsExtractor g, int mid, int y, double at) {
		int half = 70, x = mid + (int) Math.round(at * half);
		g.fill(mid - half - 2, y, mid + half + 2, y + 9, 0xC0101418);
		g.fill(mid - (int) (half * 0.24), y + 1, mid + (int) (half * 0.24), y + 8, 0xFF5A5A34);
		g.fill(mid - (int) (half * 0.10), y + 1, mid + (int) (half * 0.10), y + 8, 0xFF3F8F4E);
		g.fill(mid - 1, y - 4, mid + 1, y, 0xFFFFFFFF);
		g.fill(mid - 1, y + 9, mid + 1, y + 13, 0xFFFFFFFF);
		g.fill(x - 2, y - 2, x + 2, y + 11, 0xFFF4D36B);
	}

	/** Which side one is on: the first half of the places, or the other. */
	private static int parte(Quadro q) {
		return q.campo().equals("solo") || q.campo().equals("ritmo") ? 0 : q.posto() < q.sport().posti / 2 ? 0 : 1;
	}

	/** How long one has held, and where it is best to let go: a notch on both sides, not only a colour. */
	private static void barra(GuiGraphicsExtractor g, int x, int y, float held, long best, float wide) {
		int high = 52;
		float all = Math.max(16, best + wide + 1);
		g.fill(x, y, x + 8, y + high, 0xC0101418);
		int from = y + high - Math.round((best + wide * 0.45f) / all * high), to = y + high - Math.round((best - wide * 0.45f) / all * high), now = y + high - Math.round(Math.min(all, held) / all * high);
		g.fill(x + 1, from, x + 7, to, 0xFF3F8F4E);
		g.fill(x + 1, now, x + 7, y + high - 1, 0x90F4D36B);
		g.fill(x - 3, now, x + 11, now + 1, 0xFFFFFFFF);
		int notch = y + high - Math.round(best / all * high);
		g.fill(x - 5, notch - 1, x - 1, notch + 1, 0xFFFFFFFF);
		g.fill(x + 9, notch - 1, x + 13, notch + 1, 0xFFFFFFFF);
	}

	private static String taglia(Font font, String s, int wide) {
		return font.width(s) <= wide ? s : font.plainSubstrByWidth(s, wide - 6) + "…";
	}
}
