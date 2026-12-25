package it.trapanimafia.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.Scrittura;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityChunkBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * What makes an old world look like the city of today, without touching anybody's hands (phase 14 [NC-7, NC-8, TF-26, NC3-342, NC3-349]).
 * <p>
 * Every chunk keeps the version of the generator it was made with and, for each section, the mark of what the generator put there. What players place or break is written down, with what was there before. When
 * the city is made again (the command, or by itself where the configuration says so) the chunk is built aside with the generator of today and put beside the one in the world: a section that still has its mark,
 * but for the hands that are written down, is as the generator left it, and gets what is new; one that has not is left alone, and so is all of a building where somebody, a player or the life of the town, has
 * changed something. What is taken away is kept in a file, so that it can be put back.
 */
public final class Rifinitura {
	/** The version of the city: raised whenever what the generator builds changes. */
	public static final int VERSIONE = 1;
	/** How near a chunk being made again may be to a player, how often one is taken, how long one may take before the next: in chunks, ticks, milliseconds. */
	private static final int LONTANO = 3, OGNI = 4;
	/** What changes by itself in a block and says nothing of who built it. */
	private static final Set<String> VIVE = Set.of("open", "lit", "powered", "occupied", "persistent", "distance", "age", "moisture", "triggered", "enabled", "luce", "turni", "decine", "centinaia", "fase");

	/** A block somebody placed or broke, and what was there before. */
	public record Mano(long pos, String prima) {
		static final Codec<Mano> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("p").forGetter(Mano::pos), Codec.STRING.fieldOf("s").forGetter(Mano::prima)).apply(i, Mano::new));
	}

	/** One block to change: where, in the world, and into what. */
	public record Cambio(int x, int y, int z, BlockState nuovo) {
	}

	/** What a chunk has to change; how many of its sections were as the generator had left them, how many were not. */
	public record Esito(List<Cambio> cambi, int intatte, int toccate, int edificiLasciati) {
	}

	/** What is saved: apart, for who only wants to compare. */
	static final class Salvati {
		static final AttachmentType<Integer> FATTO_CON = AttachmentRegistry.create(TrapaniIds.id("fatto_con"), b -> b.persistent(Codec.INT));
		static final AttachmentType<List<Long>> IMPRONTE = AttachmentRegistry.create(TrapaniIds.id("impronte"), b -> b.persistent(Codec.LONG.listOf()));
		static final AttachmentType<List<Mano>> MANI = AttachmentRegistry.create(TrapaniIds.id("mani"), b -> b.persistent(Mano.CODEC.listOf()));
		static final AttachmentType<List<Long>> EDIFICI = AttachmentRegistry.create(TrapaniIds.id("edifici_toccati"), b -> b.persistent(Codec.LONG.listOf()));
		static final AttachmentType<Integer> CITTA = AttachmentRegistry.create(TrapaniIds.id("versione_citta"), b -> b.persistent(Codec.INT));

		static void init() {
		}
	}

	private static final Set<Long> IN_ATTESA = new LinkedHashSet<>();
	private static CompletableFuture<ProtoChunk> pronto;
	private static long quale;
	private static int fatti, saltati, blocchi;

	private Rifinitura() {
	}

	static void register() {
		Salvati.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (server.overworld().getAttached(Salvati.CITTA) == null) {
				// a city that is already on the disk is older than the marks: it is told, and it stays as it is
				Path region = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(TrapaniWorld.LEVEL, server.getWorldPath(LevelResource.ROOT)).resolve("region");
				boolean old = false;
				try (var files = Files.list(region)) {
					old = files.anyMatch(p -> p.getFileName().toString().endsWith(".mca"));
				} catch (IOException e) {
					// no folder: never generated
				}
				server.overworld().setAttached(Salvati.CITTA, old ? 0 : VERSIONE);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			IN_ATTESA.clear();
			pronto = null;
			fatti = saltati = blocchi = 0;
		});
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> {
			if (!fresh && level.dimension() == TrapaniWorld.LEVEL && TrapaniConfig.get().gameplay.refreshOldCity && vecchio(chunk) && TerrainEra.of(level.getServer()) == TerrainEra.TERRAIN) {
				IN_ATTESA.add(chunk.getPos().pack());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % OGNI == 1 && (pronto != null || !IN_ATTESA.isEmpty())) {
				ServerLevel city = server.getLevel(TrapaniWorld.LEVEL);
				if (city != null) {
					lavora(city);
				}
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Integer made = server.overworld().getAttached(Salvati.CITTA);
			if (made != null && made < VERSIONE && TrapaniCommands.ADMIN.test(handler.player.createCommandSourceStack())) {
				handler.player.sendSystemMessage(Component.translatable("trapani_mafia.rifinitura.vecchia", made, VERSIONE).append(" ")
						.append(Component.translatable("trapani_mafia.rifinitura.prova").withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.SuggestCommand("/trapani rifinisci 6")))));
			}
		});
	}

	// ------------------------------------------------------------------ the marks

	private static final Map<BlockState, Long> SEGNI = new ConcurrentHashMap<>();

	/** What a block is, in a number that stays the same from one version of the game to another; a door is the same open or shut. */
	static long segno(BlockState s) {
		Long known = SEGNI.get(s);
		if (known != null) {
			return known;
		}
		StringBuilder t = new StringBuilder(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString());
		for (Property<?> p : s.getProperties()) {
			if (!VIVE.contains(p.getName())) {
				t.append(',').append(p.getName()).append('=').append(valore(s, p));
			}
		}
		long h = 0xcbf29ce484222325L;
		for (int i = 0; i < t.length(); i++) {
			h = (h ^ t.charAt(i)) * 0x100000001b3L;
		}
		SEGNI.put(s, h);
		return h;
	}

	private static <T extends Comparable<T>> String valore(BlockState s, Property<T> p) {
		return p.getName(s.getValue(p));
	}

	/** The mark of a section, as it was before the hands that are written down; 0 for one of air alone. Pure. */
	static long impronta(LevelChunkSection s, Map<Integer, BlockState> before) {
		if (s.hasOnlyAir() && before.isEmpty()) {
			return 0;
		}
		long h = 0xcbf29ce484222325L, mark = 0;
		BlockState last = null;
		boolean hands = !before.isEmpty(), air = true;
		for (int y = 0; y < 16; y++) {
			for (int z = 0; z < 16; z++) {
				for (int x = 0; x < 16; x++) {
					BlockState b = s.getBlockState(x, y, z);
					if (hands) {
						BlockState was = before.get(y << 8 | z << 4 | x);
						b = was == null ? b : was;
					}
					if (b != last) {
						last = b;
						mark = segno(b);
						air &= b.isAir();
					}
					h = (h ^ mark) * 0x100000001b3L;
					h ^= h >>> 31;
				}
			}
		}
		return air ? 0 : h == 0 ? 1 : h;
	}

	/** A section deep in the rock, that nobody looks at. */
	private static final long ROCCIA = Long.MIN_VALUE;
	/** How far under the lowest ground of a chunk the sections are still looked at. */
	private static final int SOTTO = 12;

	/** The marks of the sections of a chunk just made, from a little under the ground up. */
	static List<Long> impronte(ChunkAccess chunk) {
		int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ(), low = Integer.MAX_VALUE;
		for (int k = 0; k < 9; k++) {
			low = Math.min(low, CityTerrain.groundY(x + k % 3 * 7, z + k / 3 * 7));
		}
		int first = Math.max(0, low - SOTTO - chunk.getMinY() >> 4);
		List<Long> out = new ArrayList<>();
		LevelChunkSection[] all = chunk.getSections();
		for (int s = 0; s < all.length; s++) {
			out.add(s < first ? ROCCIA : impronta(all[s], Map.of()));
		}
		return out;
	}

	/** The generator has just built a chunk: its version and its marks go with it. Worker thread. */
	public static void nuovo(ChunkAccess chunk) {
		chunk.setAttached(Salvati.FATTO_CON, VERSIONE);
		chunk.setAttached(Salvati.IMPRONTE, impronte(chunk));
	}

	private static boolean vecchio(LevelChunk chunk) {
		Integer v = chunk.getAttached(Salvati.FATTO_CON);
		return v != null && v < VERSIONE && chunk.getAttached(Salvati.IMPRONTE) != null;
	}

	// ------------------------------------------------------------------ the hands

	/** A player has placed or broken a block: what was there before is written down, and the building it belongs to is left as it is from now on. Server thread. */
	public static void mano(ServerLevel city, BlockPos pos, BlockState before) {
		LevelChunk chunk = city.getChunkAt(pos);
		List<Mano> l = chunk.getAttached(Salvati.MANI);
		long key = pos.asLong();
		Mano old = l == null ? null : l.stream().filter(m -> m.pos == key).findFirst().orElse(null);
		String now = testo(city.getBlockState(pos));
		if (old == null) {
			List<Mano> next = l == null ? new ArrayList<>() : new ArrayList<>(l);
			next.add(new Mano(key, testo(before)));
			chunk.setAttached(Salvati.MANI, List.copyOf(next));
			chunk.markUnsaved();
		} else if (old.prima.equals(now)) { // put back as it was
			List<Mano> next = new ArrayList<>(l);
			next.remove(old);
			chunk.setAttached(Salvati.MANI, next.isEmpty() ? null : List.copyOf(next));
			chunk.markUnsaved();
			return;
		}
		long ref = edificio(pos.getX(), pos.getZ());
		ServerLevel keeper = city.getServer().overworld();
		List<Long> touched = keeper.getAttached(Salvati.EDIFICI);
		if (ref != 0 && (touched == null || !touched.contains(ref))) {
			List<Long> next = touched == null ? new ArrayList<>() : new ArrayList<>(touched);
			next.add(ref);
			keeper.setAttached(Salvati.EDIFICI, List.copyOf(next));
		}
	}

	private static long edificio(int x, int z) {
		CityRepository.Loaded data = CityRepository.at(x, z);
		if (data != null) {
			for (int b : data.index().buildings(x, z, x, z)) {
				Building q = data.data().buildings().get(b);
				if (q.shape().containsBlock(x, z)) {
					return q.osmRef();
				}
			}
		}
		return 0;
	}

	private static String testo(BlockState s) {
		return BlockStateParser.serialize(s);
	}

	private static BlockState stato(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			return null; // a block that is no more
		}
	}

	// ------------------------------------------------------------------ the comparison

	/**
	 * What a chunk has to change to be as the generator makes it today. A section goes ahead only when it has its mark; a column of a building only when all that building has here above the ground is as it was
	 * made, and no player has touched it anywhere. Pure.
	 *
	 * @param house  for each column (z * 16 + x) the number of the building over it, or -1
	 * @param street for each column the height of the ground
	 * @param shut   the numbers of the buildings players have touched
	 */
	public static Esito confronta(LevelChunkSection[] now, LevelChunkSection[] fresh, List<Long> marks, Map<Integer, Map<Integer, BlockState>> hands, int[] house, int[] street, Set<Integer> shut, int minX, int minY, int minZ) {
		boolean[] same = new boolean[now.length];
		int good = 0, bad = 0;
		for (int s = 0; s < now.length; s++) {
			Map<Integer, BlockState> before = hands.getOrDefault(s, Map.of());
			long mark = s < marks.size() ? marks.get(s) : 0;
			if (mark == ROCCIA) {
				continue;
			}
			if (mark == 0 && now[s].hasOnlyAir() && before.isEmpty()) {
				same[s] = true;
				continue;
			}
			same[s] = impronta(now[s], before) == mark;
			good += same[s] ? 1 : 0;
			bad += same[s] ? 0 : 1;
		}
		Set<Integer> left = new java.util.HashSet<>(shut);
		for (int c = 0; c < 256; c++) {
			if (house[c] < 0 || left.contains(house[c])) {
				continue;
			}
			for (int s = Math.max(0, street[c] - 1 - minY >> 4); s < now.length; s++) {
				if (!same[s] && (tall(now[s], c) || tall(fresh[s], c))) {
					left.add(house[c]);
					break;
				}
			}
		}
		List<Cambio> out = new ArrayList<>();
		for (int s = 0; s < now.length; s++) {
			if (!same[s] || now[s].hasOnlyAir() && fresh[s].hasOnlyAir()) {
				continue;
			}
			Map<Integer, BlockState> before = hands.getOrDefault(s, Map.of());
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState a = now[s].getBlockState(x, y, z), b = fresh[s].getBlockState(x, y, z);
						if (a == b || before.containsKey(y << 8 | z << 4 | x) || segno(a) == segno(b) || house[z << 4 | x] >= 0 && left.contains(house[z << 4 | x])) {
							continue;
						}
						out.add(new Cambio(minX + x, minY + s * 16 + y, minZ + z, b));
					}
				}
			}
		}
		return new Esito(out, good, bad, left.size());
	}

	private static boolean tall(LevelChunkSection s, int column) {
		if (s.hasOnlyAir()) {
			return false;
		}
		for (int y = 0; y < 16; y++) {
			if (!s.getBlockState(column & 15, y, column >> 4).isAir()) {
				return true;
			}
		}
		return false;
	}

	/** The chunk as the generator makes it today, aside. Any thread. */
	static ProtoChunk rifatto(ChunkPos pos, net.minecraft.world.level.LevelHeightAccessor height, PalettedContainerFactory containers) {
		ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, height, containers, null);
		int x = pos.getMinBlockX(), z = pos.getMinBlockZ(), m = CityChunkBuilder.MARGIN;
		CityChunkBuilder.build(chunk, CityRepository.over(x - m, z - m, x + 15 + m, z + 15 + m));
		return chunk;
	}

	// ------------------------------------------------------------------ the work

	/** One chunk at a time: built aside, then compared and changed here, never under somebody's eyes. */
	private static void lavora(ServerLevel city) {
		if (pronto != null) {
			if (!pronto.isDone()) {
				return;
			}
			ProtoChunk fresh = pronto.isCompletedExceptionally() ? null : pronto.join();
			pronto = null;
			LevelChunk chunk = city.getChunkSource().getChunkNow(ChunkPos.getX(quale), ChunkPos.getZ(quale));
			if (fresh != null && chunk != null) {
				applica(city, chunk, fresh);
			}
			return;
		}
		for (long key : IN_ATTESA) {
			int cx = ChunkPos.getX(key), cz = ChunkPos.getZ(key);
			LevelChunk chunk = city.getChunkSource().getChunkNow(cx, cz);
			if (chunk == null) {
				continue;
			}
			if (!vecchio(chunk)) {
				IN_ATTESA.remove(key);
				return;
			}
			boolean near = false;
			for (ServerPlayer p : city.players()) {
				near |= Math.max(Math.abs((p.getBlockX() >> 4) - cx), Math.abs((p.getBlockZ() >> 4) - cz)) < LONTANO;
			}
			if (near) {
				continue;
			}
			IN_ATTESA.remove(key);
			quale = key;
			PalettedContainerFactory containers = PalettedContainerFactory.create(city.registryAccess());
			pronto = CompletableFuture.supplyAsync(() -> rifatto(new ChunkPos(cx, cz), city, containers), Util.backgroundExecutor());
			return;
		}
	}

	private static void applica(ServerLevel city, LevelChunk chunk, ProtoChunk fresh) {
		int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), minY = city.getMinY();
		Map<Integer, Map<Integer, BlockState>> hands = new HashMap<>();
		for (Mano m : chunk.getAttachedOrElse(Salvati.MANI, List.of())) {
			BlockPos p = BlockPos.of(m.pos);
			BlockState was = stato(m.prima);
			if (was != null) {
				hands.computeIfAbsent(p.getY() - minY >> 4, k -> new HashMap<>()).put((p.getY() - minY & 15) << 8 | (p.getZ() & 15) << 4 | p.getX() & 15, was);
			}
		}
		int[] house = new int[256], street = new int[256];
		Set<Integer> shut = new java.util.HashSet<>();
		List<Long> touched = city.getServer().overworld().getAttachedOrElse(Salvati.EDIFICI, List.of());
		CityRepository.Loaded data = CityRepository.at(x0 + 8, z0 + 8);
		java.util.Arrays.fill(house, -1);
		for (int c = 0; c < 256; c++) {
			street[c] = CityTerrain.groundY(x0 + (c & 15), z0 + (c >> 4));
		}
		if (data != null) {
			for (int b : data.index().buildings(x0, z0, x0 + 15, z0 + 15)) {
				Building q = data.data().buildings().get(b);
				if (touched.contains(q.osmRef())) {
					shut.add(b);
				}
				for (int c = 0; c < 256; c++) {
					if (q.shape().containsBlock(x0 + (c & 15), z0 + (c >> 4))) {
						house[c] = b;
					}
				}
			}
		}
		Esito e = confronta(chunk.getSections(), fresh.getSections(), chunk.getAttachedOrElse(Salvati.IMPRONTE, List.of()), hands, house, street, shut, x0, minY, z0);
		StringBuilder kept = new StringBuilder();
		for (Cambio c : e.cambi) {
			BlockPos at = new BlockPos(c.x, c.y, c.z);
			kept.append(c.x).append(' ').append(c.y).append(' ').append(c.z).append('\t').append(testo(chunk.getBlockState(at))).append('\t').append(testo(c.nuovo)).append('\n');
		}
		try { // first what was there goes on the disk, then the blocks change: the other way round nobody could put them back
			if (!kept.isEmpty()) {
				aggiungi(file(city.getServer(), chunk.getPos()), kept.toString());
			}
		} catch (IOException x) {
			TrapaniMafiaMod.LOGGER.error("Rifinitura: non riesco a tenere la copia di {}: lascio tutto com'e'", chunk.getPos(), x);
			saltati++;
			return;
		}
		for (Cambio c : e.cambi) {
			BlockPos at = new BlockPos(c.x, c.y, c.z);
			city.removeBlockEntity(at);
			city.setBlock(at, c.nuovo, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			var tag = c.nuovo.hasBlockEntity() ? fresh.getBlockEntityNbt(at) : null;
			if (tag != null) {
				var entity = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at, c.nuovo, tag, city.registryAccess());
				if (entity != null) {
					city.setBlockEntity(entity);
				}
			}
		}
		// the sections that went ahead have a new mark; the others keep theirs, and will never go ahead by themselves
		List<Long> marks = new ArrayList<>(chunk.getAttachedOrElse(Salvati.IMPRONTE, List.of())), made = impronte(fresh);
		for (int s = 0; s < marks.size() && s < made.size(); s++) {
			if (e.edificiLasciati == 0 && marks.get(s) != ROCCIA && impronta(chunk.getSection(s), hands.getOrDefault(s, Map.of())) == made.get(s)) {
				marks.set(s, made.get(s));
			}
		}
		chunk.setAttached(Salvati.IMPRONTE, List.copyOf(marks));
		chunk.setAttached(Salvati.FATTO_CON, VERSIONE);
		chunk.markUnsaved();
		fatti++;
		blocchi += e.cambi.size();
	}

	private static Path file(MinecraftServer server, ChunkPos pos) {
		return server.getWorldPath(LevelResource.ROOT).resolve("trapani_mafia").resolve("rifiniture").resolve(pos.x() + "." + pos.z() + ".txt.gz");
	}

	private static String leggi(Path file) throws IOException {
		if (!Files.exists(file)) {
			return "";
		}
		try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(Files.readAllBytes(file)))) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static void aggiungi(Path file, String more) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPOutputStream z = new GZIPOutputStream(out)) {
			z.write((leggi(file) + more).getBytes(StandardCharsets.UTF_8));
		}
		Scrittura.dati(file, out.toByteArray());
	}

	// ------------------------------------------------------------------ the command

	/** The chunks around somebody that are older than the city of today, to be made again; how many. */
	static int intorno(ServerPlayer p, int radius) {
		ServerLevel city = (ServerLevel) p.level();
		if (TerrainEra.of(city.getServer()) != TerrainEra.TERRAIN) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.rifinitura.piatta").withStyle(ChatFormatting.GRAY));
			return 0;
		}
		int n = 0, unknown = 0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				LevelChunk chunk = city.getChunkSource().getChunkNow((p.getBlockX() >> 4) + dx, (p.getBlockZ() >> 4) + dz);
				if (chunk == null) {
					continue;
				}
				if (vecchio(chunk)) {
					IN_ATTESA.add(chunk.getPos().pack());
					n++;
				} else if (chunk.getAttached(Salvati.FATTO_CON) == null) {
					unknown++;
				}
			}
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.rifinitura.comincia", n, unknown).withStyle(ChatFormatting.AQUA));
		return n;
	}

	static Component stato(MinecraftServer server) {
		Integer made = server.overworld().getAttached(Salvati.CITTA);
		return Component.translatable("trapani_mafia.rifinitura.stato", made == null ? VERSIONE : made, VERSIONE, fatti, blocchi, IN_ATTESA.size() + (pronto == null ? 0 : 1));
	}

	/** Puts back what was there before, in the chunks around somebody, where nobody has changed it since; how many blocks. */
	static int annulla(ServerPlayer p, int radius) {
		ServerLevel city = (ServerLevel) p.level();
		int n = 0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				LevelChunk chunk = city.getChunkSource().getChunkNow((p.getBlockX() >> 4) + dx, (p.getBlockZ() >> 4) + dz);
				if (chunk == null) {
					continue;
				}
				try {
					Path file = file(city.getServer(), chunk.getPos());
					String[] lines = leggi(file).split("\n");
					for (int k = lines.length - 1; k >= 0; k--) {
						String[] v = lines[k].split("\t");
						if (v.length != 3) {
							continue;
						}
						String[] at = v[0].split(" ");
						BlockPos pos = new BlockPos(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2]));
						BlockState was = stato(v[1]);
						if (was != null && testo(city.getBlockState(pos)).equals(v[2])) {
							city.setBlock(pos, was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
							n++;
						}
					}
					Files.deleteIfExists(file);
				} catch (IOException e) {
					TrapaniMafiaMod.LOGGER.error("Rifinitura: non riesco a leggere la copia di {}", chunk.getPos(), e);
				}
			}
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.rifinitura.annullata", n).withStyle(ChatFormatting.AQUA));
		return n;
	}
}
