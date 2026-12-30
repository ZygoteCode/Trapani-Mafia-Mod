package it.trapanimafia.world.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Context;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Viste;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The director of the tests in the game (phase 33): with {@code -Dtrapani.autotest=city -Dtrapani.autotest.regia=<file>} the game stays on and does what the lines of that file say, one after the
 * other, reading on as more are written. So one start of the game is enough for a hundred looks at it. What it finds goes in the log after {@code [REGIA]}. The lines are in {@code tools/gioco.py}.
 */
final class Regia {
	private static final String FILE = System.getProperty("trapani.autotest.regia"), TAG = "[REGIA] ";
	private static final List<String> LINES = new ArrayList<>();
	/** Which line comes next, how many characters of the file have been read, how long the line that is being done has taken. */
	private static int next, read, ticks, still;
	/** A line that takes more than a moment; true when it is done. */
	private static Step doing;
	private static final List<Long> FRAMES = new ArrayList<>();
	private static boolean counting;

	private Regia() {
	}

	static void register() {
		if (FILE == null || !ClientAutotest.active()) {
			return;
		}
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			if (counting) {
				FRAMES.add(System.nanoTime());
			}
		});
		ClientAutotest.regista(Regia::tick, Regia::basta);
	}

	/** Whether what comes next in the file is «basta» or «fine»: the steps that are going on are left there. */
	private static boolean basta() {
		read();
		for (int k = next; k < LINES.size(); k++) {
			if (LINES.get(k).strip().equals("basta") || LINES.get(k).strip().equals("fine")) {
				next = k;
				return true;
			}
		}
		return false;
	}

	private static boolean tick(Context ctx) {
		if (doing != null) {
			ticks++;
			if (!doing.run(ctx) && !(ticks % 20 == 0 && basta())) { // «basta» and «fine» do not wait for their turn
				return false;
			}
			doing = null;
		}
		if (next >= LINES.size() && ctx.mc.level.getGameTime() % 5 == 0) {
			read();
		}
		while (doing == null && next < LINES.size()) {
			String line = LINES.get(next++).strip();
			ticks = still = 0;
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			if (line.equals("basta")) {
				continue;
			}
			if (line.equals("fine")) {
				ctx.log(TAG + "fine");
				return true;
			}
			try {
				doing = fa(ctx, line, line.split("\\s+"));
			} catch (RuntimeException e) {
				ctx.log(TAG + "ERRORE in «" + line + "»: " + e);
			}
			if (line.startsWith("parte ")) {
				return false; // its steps come before the next line
			}
		}
		return false;
	}

	private static void read() {
		try {
			String all = Files.readString(Path.of(FILE));
			int end = all.lastIndexOf('\n') + 1; // a line that is still being written waits
			if (end > read) {
				LINES.addAll(all.substring(read, end).lines().toList());
				read = end;
			}
		} catch (IOException e) {
			// not there yet
		}
	}

	private static void say(Context ctx, String what) {
		ctx.log(TAG + what);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static boolean dubbia(net.minecraft.core.Registry registry, net.minecraft.resources.ResourceKey key) {
		java.util.Optional<net.minecraft.core.RegistrationInfo> info = registry.registrationInfo(key);
		return info.isEmpty() || info.get().lifecycle() != com.mojang.serialization.Lifecycle.stable();
	}

	/** A height as it is written in a line: a number, or {@code ~2} for two blocks over the ground of a place. */
	private static double quota(String y, double x, double z) {
		return y.startsWith("~") ? it.trapanimafia.world.CityTerrain.standY(x, z) + (y.length() > 1 ? Double.parseDouble(y.substring(1)) : 0) : Double.parseDouble(y);
	}

	/** Does a line; what it gives back goes on doing it at each tick, null if it is done. */
	private static Step fa(Context ctx, String line, String[] w) {
		Minecraft mc = ctx.mc;
		String rest = line.substring(w[0].length()).strip();
		switch (w[0]) {
			case "segno" -> say(ctx, "segno " + rest);
			case "attendi" -> {
				int n = Integer.parseInt(w[1]);
				return c -> ticks >= n;
			}
			case "vai" -> // vai x y|~|~2 z [yaw pitch]: on foot if y is ~, in the air otherwise
				vai(ctx, Double.parseDouble(w[1]), w[2], Double.parseDouble(w[3]), w.length > 4 ? Float.parseFloat(w[4]) : mc.player.getYRot(), w.length > 5 ? Float.parseFloat(w[5]) : 0);
			case "guarda" -> { // guarda x y z x2 y2 z2: the eyes at the first, looking at the second; ~3 is three blocks over the ground there
				double[] n = {Double.parseDouble(w[1]), 0, Double.parseDouble(w[3]), Double.parseDouble(w[4]), 0, Double.parseDouble(w[6])};
				n[1] = quota(w[2], n[0], n[2]);
				n[4] = quota(w[5], n[3], n[5]);
				double dx = n[3] - n[0], dy = n[4] - n[1], dz = n[5] - n[2];
				vai(ctx, n[0], Double.toString(n[1] - 1.62), n[2], (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			}
			case "vista" -> {
				Viste.Vista v = Viste.di(w[1]);
				vai(ctx, v.x(), Double.toString(v.y() - 1.62), v.z(), v.yaw(), v.pitch());
			}
			case "cmd" -> ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.getPlayerList().getPlayers().getFirst().createCommandSourceStack(), rest));
			case "profilo" -> { // profilo 10: where the time goes for so many seconds
				int secs = Integer.parseInt(w[1]);
				it.trapanimafia.client.test.Inceppi.profilo(secs);
				return c -> ticks > secs * 20 + 20;
			}
			case "viaggio" -> { // a command that carries one elsewhere, as soon as the place is there: how long it took
				net.minecraft.world.phys.Vec3 from = mc.player.position();
				long began = System.nanoTime();
				ctx.onServer(s -> s.getCommands().performPrefixedCommand(s.getPlayerList().getPlayers().getFirst().createCommandSourceStack(), rest));
				return c -> {
					boolean there = c.mc.player.position().distanceTo(from) > 40;
					if (there || ticks > 1200) {
						say(c, "viaggio " + (there ? "arrivato" : "NO") + " in " + (System.nanoTime() - began) / 1_000_000 + " ms: " + rest);
					}
					return there || ticks > 1200;
				};
			}
			case "pronto" -> { // the pieces of world around have come and are drawn
				int most = w.length > 1 ? Integer.parseInt(w[1]) * 20 : 900, r = Math.min(8, mc.options.renderDistance().get() - 1);
				return c -> {
					int cx = c.mc.player.chunkPosition().x(), cz = c.mc.player.chunkPosition().z(), missing = 0;
					for (int x = cx - r; x <= cx + r; x++) {
						for (int z = cz - r; z <= cz + r; z++) {
							missing += c.mc.level.getChunkSource().hasChunk(x, z) ? 0 : 1;
						}
					}
					still = missing == 0 && c.mc.levelRenderer.hasRenderedAllSections() ? still + 1 : 0;
					if (ticks >= most) {
						say(c, "pronto NO: dopo " + ticks / 20 + " s mancano " + missing + " chunk");
					}
					return still >= 15 || ticks >= most;
				};
			}
			case "foto" -> {
				Screenshot.grab(mc.gameDirectory, w[1] + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> say(ctx, "foto " + w[1]));
				return c -> ticks >= 3;
			}
			case "hud" -> {
				if (mc.gui.hud.isHidden() == w[1].equals("si")) {
					mc.gui.hud.toggle();
				}
			}
			case "fps" -> {
				int secs = Integer.parseInt(w[1]), limit = mc.options.framerateLimit().get();
				mc.options.framerateLimit().set(260);
				return c -> {
					if (ticks == 20) {
						FRAMES.clear();
						counting = true;
					}
					if (ticks < 20 + secs * 20) {
						return false;
					}
					counting = false;
					c.mc.options.framerateLimit().set(limit);
					say(c, "fps " + frames() + String.format(Locale.ROOT, "; server %.1f ms; memoria %d MB; sezioni in vista %d; entità %d", c.server().getAverageTickTimeNanos() / 1e6,
							(Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20, c.mc.levelRenderer.visibleSections().size(), c.mc.level.getEntityCount()));
					return true;
				};
			}
			case "chi" -> {
				double r = Double.parseDouble(w[1]);
				List<Entity> all = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(r));
				say(ctx, "chi " + all.size() + " entro " + w[1]);
				ctx.onServer(s -> say(ctx, "comparse: " + it.trapanimafia.residents.ResidentsFeature.director().comparse()));
				all.stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player))).limit(w.length > 2 ? Integer.parseInt(w[2]) : 40).forEach(e -> say(ctx, String.format(Locale.ROOT, "  %s «%s» %.1f %.1f %.1f",
						BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()), e.getName().getString(), e.getX(), e.getY(), e.getZ())));
			}
			case "presso" -> { // presso regex [far] [high]: before the nearest creature whose kind or name answers, from a place with nothing in between
				java.util.regex.Pattern who = java.util.regex.Pattern.compile(w[1]);
				Entity it = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(260)).stream()
						.filter(e -> who.matcher(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + " " + e.getName().getString()).find())
						.min(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player))).orElse(null);
				if (it == null) {
					say(ctx, "ERRORE: presso, nessuno come " + w[1]);
				} else {
					say(ctx, String.format(Locale.ROOT, "presso %s «%s» %.1f %.1f %.1f", BuiltInRegistries.ENTITY_TYPE.getKey(it.getType()).getPath(), it.getName().getString(), it.getX(), it.getY(), it.getZ()));
					davanti(ctx, it.getX(), it.getY() + it.getBbHeight() * 0.55, it.getZ(), it.getYRot(), w.length > 2 ? Double.parseDouble(w[2]) : 6, w.length > 3 ? Double.parseDouble(w[3]) : 1.2);
				}
			}
			case "cosa" -> { // cosa regex [far] [high]: the same for what is put up in the streets
				java.util.regex.Pattern which = java.util.regex.Pattern.compile(w[1]);
				String id = SetUps.nomi().stream().filter(n -> which.matcher(n).find() && SetUps.dove(n) != null).min(Comparator.comparingDouble(n -> SetUps.dove(n).distToCenterSqr(mc.player.position()))).orElse(null);
				if (id == null) {
					say(ctx, "ERRORE: cosa, niente come " + w[1]);
				} else {
					BlockPos p = SetUps.dove(id);
					say(ctx, "cosa " + id + " " + p.toShortString());
					davanti(ctx, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, 0, w.length > 2 ? Double.parseDouble(w[2]) : 6, w.length > 3 ? Double.parseDouble(w[3]) : 1.4);
				}
			}
			case "dove" -> {
				var hit = mc.hitResult;
				BlockPos at = mc.player.blockPosition();
				say(ctx, String.format(Locale.ROOT, "dove %.2f %.2f %.2f yaw %.0f pitch %.0f, %s, luce %d, sotto %s, mira %s", mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot(),
						mc.level.dimension().identifier(), mc.level.getMaxLocalRawBrightness(at), mc.level.getBlockState(at.below()),
						hit instanceof EntityHitResult e ? e.getEntity().getName().getString() : hit instanceof BlockHitResult b ? b.getBlockPos().toShortString() + " " + mc.level.getBlockState(b.getBlockPos()) : "niente"));
			}
			case "stabile" -> // why the game calls a world experimental, and asks about it each time it is opened: which registries, and what in them
				ctx.onServer(s -> {
					say(ctx, "il mondo: " + s.getWorldData().worldGenSettingsLifecycle());
					s.registryAccess().registries().forEach(r -> {
						if (r.value().registryLifecycle() != com.mojang.serialization.Lifecycle.stable()) {
							say(ctx, "  " + r.key().identifier() + ": " + r.value().registryLifecycle() + " " + r.value().registryKeySet().stream()
									.filter(k -> dubbia(r.value(), k)).limit(6).map(k -> k.identifier().toString()).toList());
						}
					});
				});
			case "blocco" -> {
				BlockPos p = new BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]));
				say(ctx, "blocco " + p.toShortString() + " " + mc.level.getBlockState(p));
			}
			case "tasto" -> { // tasto key.inventory: a key of the options, by its name
				KeyMapping key = KeyMapping.get(w[1]);
				if (key == null) {
					say(ctx, "ERRORE: nessun tasto " + w[1]);
				} else if (w.length > 2) { // held for some ticks
					int n = Integer.parseInt(w[2]);
					key.setDown(true);
					return c -> {
						key.setDown(ticks < n);
						return ticks >= n;
					};
				} else {
					KeyMapping.click(InputConstants.getKey(key.saveString()));
				}
			}
			case "schermo" -> schermo(ctx);
			case "premi" -> {
				AbstractWidget b = mc.gui.screen() == null ? null : widgets(mc.gui.screen()).stream().filter(x -> x.getMessage().getString().toLowerCase(Locale.ROOT).contains(rest.toLowerCase(Locale.ROOT)))
						.filter(AbstractWidget::isActive).findFirst().orElse(null);
				if (b == null) {
					say(ctx, "ERRORE: nessun pulsante «" + rest + "»");
				} else {
					clic(mc, b.getX() + b.getWidth() / 2.0, b.getY() + b.getHeight() / 2.0, 0);
				}
			}
			case "clic" -> clic(mc, Double.parseDouble(w[1]), Double.parseDouble(w[2]), w.length > 3 ? Integer.parseInt(w[3]) : 0);
			case "scrivi" -> rest.codePoints().forEach(c -> mc.gui.screen().charTyped(new CharacterEvent(c)));
			case "batti" -> mc.gui.screen().keyPressed(new KeyEvent(Integer.parseInt(w[1]), 0, 0, false)); // by the number of the key: 257 enter, 256 esc
			case "chiudi" -> mc.gui.setScreen(null);
			case "cose" -> { // cose 0 7 [which]: what is put up in the streets on those days of the cycle, one of each kind
				return Rassegna.cose(ctx, Integer.parseInt(w[1]), Integer.parseInt(w[2]), w.length > 3 ? w[3] : null);
			}
			case "blocchi" -> {
				return Rassegna.blocchi(ctx, w.length > 1 ? Integer.parseInt(w[1]) : 0, w.length > 2 ? Integer.parseInt(w[2]) : Integer.MAX_VALUE);
			}
			case "creature" -> {
				return Rassegna.creature(ctx);
			}
			case "distanza" -> mc.options.renderDistance().set(Integer.parseInt(w[1]));
			case "parte" -> {
				if (!ClientAutotest.part(w[1])) {
					say(ctx, "ERRORE: nessuna parte " + w[1] + " fra " + ClientAutotest.parts());
				}
			}
			default -> say(ctx, "ERRORE: non so fare «" + line + "»");
		}
		return null;
	}

	private static void vai(Context ctx, double x, String y, double z, float yaw, float pitch) {
		ctx.onServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			boolean foot = y.startsWith("~");
			double at = foot ? CityTerrain.standY(x, z) + (y.length() > 1 ? Double.parseDouble(y.substring(1)) : 0) : Double.parseDouble(y);
			p.getAbilities().flying = p.getAbilities().mayfly && !y.equals("~");
			p.onUpdateAbilities();
			p.teleportTo(TrapaniWorld.level(s), x, at, z, Set.of(), yaw, pitch, true);
		});
	}

	/** The eyes at some blocks from a point, where they see it: first from the front of it, then all round; from above when everything is in the way. */
	private static void davanti(Context ctx, double x, double y, double z, float front, double far, double high) {
		Minecraft mc = ctx.mc;
		net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(x, y, z), eye = at.add(0, far, 0.1);
		for (int k = 0; k < 24; k++) {
			double a = Math.toRadians(front + 90 + 25 + (k % 2 == 0 ? k / 2 : -k / 2 - 1) * 15);
			net.minecraft.world.phys.Vec3 from = at.add(Math.cos(a) * far, high, Math.sin(a) * far);
			BlockPos head = BlockPos.containing(from);
			var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(from, at, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
			if (mc.level.getBlockState(head).isAir() && mc.level.getBlockState(head.below()).getCollisionShape(mc.level, head.below()).isEmpty() && hit.getLocation().distanceTo(at) < 1.6) {
				eye = from;
				break;
			}
		}
		double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
		vai(ctx, eye.x, Double.toString(eye.y - 1.62), eye.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
	}

	/** The frames of the time that was counted: how many a second, and how long the slowest one in a hundred takes. */
	private static String frames() {
		if (FRAMES.size() < 3) {
			return "nessun fotogramma";
		}
		List<Long> each = new ArrayList<>();
		for (int k = 1; k < FRAMES.size(); k++) {
			each.add(FRAMES.get(k) - FRAMES.get(k - 1));
		}
		each.sort(null);
		double secs = (FRAMES.getLast() - FRAMES.getFirst()) / 1e9;
		return String.format(Locale.ROOT, "%.0f al secondo in media, mediano %.1f ms, uno su cento oltre %.1f ms, il peggiore %.0f ms", each.size() / secs, each.get(each.size() / 2) / 1e6,
				each.get(each.size() * 99 / 100) / 1e6, each.getLast() / 1e6);
	}

	private static List<AbstractWidget> widgets(ContainerEventHandler in) {
		List<AbstractWidget> out = new ArrayList<>();
		for (GuiEventListener l : in.children()) {
			if (l instanceof AbstractWidget w) {
				out.add(w);
			}
			if (l instanceof ContainerEventHandler c) {
				out.addAll(widgets(c));
			}
		}
		return out;
	}

	private static void schermo(Context ctx) {
		Screen s = ctx.mc.gui.screen();
		say(ctx, "schermo " + (s == null ? "nessuno" : s.getClass().getSimpleName() + " «" + s.getTitle().getString() + "» " + s.width + "x" + s.height));
		if (s != null) {
			widgets(s).forEach(w -> say(ctx, "  [" + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight() + (w.isActive() ? "" : " spento") + "] " + w.getMessage().getString()));
		}
	}

	private static void clic(Minecraft mc, double x, double y, int button) {
		Screen s = mc.gui.screen();
		if (s != null) {
			MouseButtonEvent e = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
			s.mouseClicked(e, false);
			s.mouseReleased(e);
		}
	}
}
