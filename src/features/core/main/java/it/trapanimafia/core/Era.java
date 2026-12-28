package it.trapanimafia.core;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * The change of era (phase 32-bis [NC2-29], after [NC-7]). Whatever is kept that holds a place of the ground, a bin at the kerb, a notice on a wall, says so here. As long as the pieces of world where it
 * stands are there it is there too, and nothing is touched: the lists are what will take it away. When the ground of the city has been thrown away to be made again, those places hold nothing any more:
 * only they are cleared, and home, money and friends stay. Before that, and whenever the map of the mod has moved its ground or its houses, a copy of the files of the players is put aside. The sign «done»
 * is always the last thing to be written: a computer that goes off in the middle finds the work to do again, and the copy as it was.
 */
public final class Era {
	/** The era of this mod: one more when the ground or the houses of the map move (EraTest notices that their files have changed). */
	public static final int ADESSO = 1;
	static final String FATTO = "fatto.txt";
	private static final ResourceKey<Level> CITTA = ResourceKey.create(Registries.DIMENSION, TrapaniIds.id("trapani"));
	/** Of a world: the era it has been opened in last. */
	private static final AttachmentType<Integer> SEGNO = AttachmentRegistry.create(TrapaniIds.id("era"), b -> b.persistent(Codec.INT));
	/** Of a world: how many times its city has been thrown away and made again; of a player: how many they know of. */
	private static final AttachmentType<Integer> TERRA = AttachmentRegistry.create(TrapaniIds.id("era_terra"), b -> b.persistent(Codec.INT).copyOnDeath());

	/** Something that is kept and holds places of the ground, and what is left of it when they are gone: null for nothing. */
	private record Legato<A>(AttachmentType<A> cosa, UnaryOperator<A> pulisci) {
		boolean azzera(AttachmentTarget who, boolean really) {
			A was = who.getAttached(cosa);
			if (was == null) {
				return false;
			}
			A now = pulisci.apply(was);
			if (was.equals(now)) {
				return false;
			}
			if (!really) {
				return true;
			}
			if (now == null) {
				who.removeAttached(cosa);
			} else {
				who.setAttached(cosa, now);
			}
			return true;
		}
	}

	private static final Map<Identifier, Legato<?>> LEGATI = new ConcurrentHashMap<>();

	private Era() {
	}

	/** Declares that something kept holds places of the ground, and nothing else: when the ground is made again it starts from nothing. */
	public static <A> AttachmentType<A> luogo(AttachmentType<A> what) {
		return luogo(what, a -> null);
	}

	/** The same for what holds something else too: {@code clean} gives it back without its places. */
	public static <A> AttachmentType<A> luogo(AttachmentType<A> what, UnaryOperator<A> clean) {
		LEGATI.put(what.identifier(), new Legato<>(what, clean));
		return what;
	}

	/** Told of each player who comes in after the city has been made again: the world looks whether they are standing in the ground. */
	public static final List<java.util.function.Consumer<ServerPlayer>> DOPO = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** What has been declared. */
	public static Set<Identifier> legati() {
		return Set.copyOf(LEGATI.keySet());
	}

	/** Clears what a level or a player keeps of a ground that is no more; how many things that was. */
	public static int azzera(AttachmentTarget who) {
		return conta(who, true);
	}

	private static int conta(AttachmentTarget who, boolean really) {
		int n = 0;
		for (Legato<?> l : LEGATI.values()) {
			n += l.azzera(who, really) ? 1 : 0;
		}
		return n;
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(Era::apre);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> entra(handler.player, server));
	}

	/** Whether a folder has a file in it: the regions of a city that is there, whatever writes them; the players of a world that is lived in. */
	static boolean qualcosa(Path dir) {
		if (!Files.isDirectory(dir)) {
			return false;
		}
		try (Stream<Path> all = Files.list(dir)) {
			return all.anyMatch(Files::isRegularFile);
		} catch (IOException e) {
			return true; // whoever cannot look does not say that there is nothing
		}
	}

	/** A world opens: one of another era is put aside and signed; one whose city is gone loses what was left in its streets. */
	private static void apre(MinecraftServer server) {
		ServerLevel world = server.overworld();
		Path root = server.getWorldPath(LevelResource.ROOT);
		int was = world.getAttachedOrElse(SEGNO, 0), left = 0;
		if (!qualcosa(DimensionType.getStorageFolder(CITTA, root).resolve("region"))) {
			for (ServerLevel l : server.getAllLevels()) {
				left += conta(l, false);
			}
		}
		if (was == ADESSO && left == 0) {
			return;
		}
		int times = world.getAttachedOrElse(TERRA, 0) + (left > 0 ? 1 : 0);
		if (qualcosa(server.getWorldPath(LevelResource.PLAYER_DATA_DIR))) {
			Map<String, Path> from = new LinkedHashMap<>();
			from.put("giocatori", server.getWorldPath(LevelResource.PLAYER_DATA_DIR));
			from.put("statistiche", server.getWorldPath(LevelResource.PLAYER_STATS_DIR));
			from.put("progressi", server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR));
			from.put("mondo", server.getWorldPath(LevelResource.DATA));
			Path to = root.resolve("trapani_mafia/ere/" + (left > 0 ? "terra-" + times : was + "-" + ADESSO));
			try {
				copia(from, to, () -> { });
			} catch (IOException e) {
				TrapaniMafiaMod.LOGGER.error("Copia di riserva in {} non riuscita: il mondo resta com'e', si riprova alla prossima apertura", to, e);
				return;
			}
		}
		if (left > 0) {
			for (ServerLevel l : server.getAllLevels()) {
				azzera(l);
			}
			world.setAttached(TERRA, times);
			TrapaniMafiaMod.LOGGER.info("Il terreno della citta' non c'e' piu' e si rifa': {} registri di cose lasciate per strada azzerati, copia dei giocatori messa da parte", left);
		}
		world.setAttached(SEGNO, ADESSO); // the last thing, in the same file as what has been cleared
	}

	/** Who comes in after the city has been made again: their own things of the old one go, and they are told. */
	private static void entra(ServerPlayer p, MinecraftServer server) {
		int now = server.overworld().getAttachedOrElse(TERRA, 0);
		if (p.getAttachedOrElse(TERRA, 0) == now) {
			return;
		}
		boolean known = p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) > 20 * 60; // a minute: who has just come has nothing to miss
		azzera(p);
		p.setAttached(TERRA, now);
		DOPO.forEach(d -> d.accept(p));
		if (known) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.era.cambiata"));
		}
	}

	/** Something to be called after each file: the tests stop the work half way with it. */
	@FunctionalInterface
	interface Passo {
		void fatto() throws IOException;
	}

	/** When the last of the files of some folders was written, in milliseconds. */
	private static long ultimo(Map<String, Path> from) throws IOException {
		long last = 0;
		for (Path dir : from.values()) {
			if (Files.isDirectory(dir)) {
				try (Stream<Path> all = Files.walk(dir)) {
					for (Path f : all.filter(Files::isRegularFile).toList()) {
						last = Math.max(last, Files.getLastModifiedTime(f).toMillis());
					}
				}
			}
		}
		return last;
	}

	/**
	 * Copies some folders into another. With the sign «done» in it there is nothing to do, unless what is to be copied has been written after that: a world brought back from an older copy of its owner,
	 * and then the new one goes beside the old. Without the sign, what a copy cut short has left is done again from the beginning.
	 *
	 * @return whether it has copied something
	 */
	static boolean copia(Map<String, Path> from, Path where, Passo each) throws IOException {
		Path to = where;
		for (int k = 2; Files.exists(to.resolve(FATTO)); k++) {
			if (ultimo(from) <= Files.getLastModifiedTime(to.resolve(FATTO)).toMillis()) {
				return false;
			}
			to = where.resolveSibling(where.getFileName() + "-" + k);
		}
		Path sign = to.resolve(FATTO);
		int n = 0;
		for (Map.Entry<String, Path> one : from.entrySet()) {
			if (!Files.isDirectory(one.getValue())) {
				continue;
			}
			List<Path> files;
			try (Stream<Path> all = Files.walk(one.getValue())) {
				files = all.filter(Files::isRegularFile).toList();
			}
			for (Path f : files) {
				Path there = to.resolve(one.getKey()).resolve(one.getValue().relativize(f).toString());
				Files.createDirectories(there.getParent());
				Files.copy(f, there, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
				n++;
				each.fatto();
			}
		}
		Scrittura.testo(sign, n + " file\n");
		return true;
	}
}
