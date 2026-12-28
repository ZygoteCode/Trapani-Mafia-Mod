package it.trapanimafia.arredi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityChunkBuilder;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The generator at work without the game: it builds real chunks of the city with the blocks of the mod and writes them to
 * {@code build/anteprime-citta}, where tools/preview_citta.py draws them with their textures. The places are those of the
 * environment variable {@code TRAPANI_ANTEPRIMA} ({@code name:x0,z0,x1,z1;...}, in blocks), else a few streets that show
 * every kind of house. {@code TRAPANI_ORA} ({@code 21.5}, {@code day:hour}, or {@code day:hour:concerto}) shows the houses as the town lives at that hour: the lamps
 * that are on, the shutters, the washing (LotLife), and what is put up in the streets that day (SetUps). {@code TRAPANI_BENI} ({@code x,z,BIBLIOTECA;...}, the column of a door) gives some ground
 * floors back to the town (Restituiti). {@code TRAPANI_CAMPETTI} (any value) puts the goals of the pitches given back on every pitch of the place (Campetti).
 */
class CityPreviewTest {
	private static final String PLACES = "corso:-560,130,-470,190;garibaldi:-190,20,-120,80;giudecca:0,220,60,270;fardella:560,-190,640,-130;"
			+ "casasanta:2640,-640,2720,-580;paceco:3800,4100,3860,4150;erice:6500,-2120,6560,-2070;cappuccinelli:1430,-1230,1500,-1170";

	private static PalettedContainerFactory containers;

	@BeforeAll
	static void register() throws Exception {
		containers = GameBlocks.containers();
		CityRepository.Loaded city = CityRepository.get();
		var census = it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2000);
		it.trapanimafia.residents.sim.Programme.census(() -> census);
		it.trapanimafia.world.live.Fairs.register();
		it.trapanimafia.world.live.Fresco.register();
		it.trapanimafia.world.live.RoadWorks.register();
		it.trapanimafia.world.live.SensiAlternati.register();
		it.trapanimafia.world.live.Concert.register();
		it.trapanimafia.world.live.Opening.register();
		it.trapanimafia.world.live.Crates.register();
		it.trapanimafia.world.live.SaltYear.register();
		// what the features after this one put up in the streets, where it can be had without the game
		for (String other : new String[] {"it.trapanimafia.events.Crociera"}) {
			java.lang.reflect.Method m = Class.forName(other).getDeclaredMethod("register");
			m.setAccessible(true);
			m.invoke(null);
		}
		for (String other : new String[] {"it.trapanimafia.provincia.Allagamenti"}) {
			java.lang.reflect.Method m = Class.forName(other).getDeclaredMethod("register");
			m.setAccessible(true);
			m.invoke(null);
		}
		it.trapanimafia.world.live.Mastelli.register();
		it.trapanimafia.world.live.Lidi.register();
		it.trapanimafia.residents.sim.Programme.register();
	}

	@org.junit.jupiter.api.AfterEach
	void asItWas() {
		it.trapanimafia.world.signals.Righe.cycle = false;
	}

	/** What becomes of the blocks of the askew walls: [x, y, z, the eight numbers of the corners or null, the bare sides]. */
	private static String pieghe(Town town, java.util.Collection<ProtoChunk> chunks, int low, int high) {
		StringBuilder out = new StringBuilder("[");
		int n = 0, gone = 0;
		long t0 = System.nanoTime();
		for (ProtoChunk c : chunks) {
			for (int k = 0; k < 256; k++) {
				int x = c.getPos().getMinBlockX() + (k & 15), z = c.getPos().getMinBlockZ() + (k >> 4);
				CityRepository.Loaded l = CityRepository.at(x, z);
				if (l == null || it.trapanimafia.world.gen.Linea.di(l.data(), l.index(), x, z) == null) {
					continue;
				}
				for (int y = low; y <= high; y++) {
					BlockState s = c.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
					var p = s.isAir() ? null : it.trapanimafia.world.gen.Pieghe.di(town, x, y, z, s);
					if (p != null) {
						out.append(n++ == 0 ? "" : ",\n").append('[').append(x).append(',').append(y).append(',').append(z).append(',').append(p.nascosto() ? "null" : java.util.Arrays.toString(p.angoli())).append(',')
								.append(p.scoperte()).append(',').append(p.come() == null ? "null" : "\"" + net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(p.come()) + "\"").append(']');
						gone += p.nascosto() ? 1 : 0;
					}
				}
			}
		}
		System.out.printf("pieghe: %d blocchi, di cui %d cunei nascosti, %.1f ms%n", n, gone, (System.nanoTime() - t0) / 1e6);
		return out.append(']').toString();
	}

	/** The pavings that lean: [x, y, z, how high the block is, the four corners], or with a height of 0 what lies on them and by how much it goes up at the corners. */
	private static String pendii(Town town, java.util.Collection<ProtoChunk> chunks, int low, int high) {
		it.trapanimafia.world.Pendio.dove(it.trapanimafia.world.gen.Linea.Dove.TUTTO);
		StringBuilder out = new StringBuilder("[");
		int n = 0;
		for (ProtoChunk c : chunks) {
			for (int k = 0; k < 256; k++) {
				int x = c.getPos().getMinBlockX() + (k & 15), z = c.getPos().getMinBlockZ() + (k >> 4);
				for (int y = low; y <= high; y++) {
					BlockState s = c.getBlockState(new net.minecraft.core.BlockPos(x, y, z));
					boolean flat = it.trapanimafia.world.Pendio.steso(s);
					float[] h = s.isAir() ? null : flat ? it.trapanimafia.world.Pendio.scarti(town, x, y, z) : it.trapanimafia.world.Pendio.angoli(town, x, y, z, s);
					if (h != null) {
						out.append(n++ == 0 ? "" : ",\n").append('[').append(x).append(',').append(y).append(',').append(z).append(',').append(flat ? 0 : it.trapanimafia.world.Pendio.alto(s)).append(',')
								.append(java.util.Arrays.toString(h)).append(']');
					}
				}
			}
		}
		System.out.println("pendii: " + n + " blocchi inclinati");
		return out.append(']').toString();
	}

	private static ProtoChunk chunk(ChunkPos pos) {
		return new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 960), containers, null);
	}

	private static String heights(ProtoChunk chunk) {
		StringBuilder out = new StringBuilder();
		for (Heightmap.Types type : new Heightmap.Types[] {Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG}) {
			Heightmap map = chunk.getOrCreateHeightmapUnprimed(type);
			for (int c = 0; c < 256; c++) {
				out.append(map.getFirstAvailable(c & 15, c >> 4)).append(c % 16 == 15 ? '\n' : ' ');
			}
		}
		return out.toString();
	}

	/** The same as the game works them out, looking at every column from the top. */
	private static String gameHeights(ProtoChunk chunk) {
		Heightmap.primeHeightmaps(chunk, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
		return heights(chunk);
	}

	/** Puts the houses as they are at the hour asked for. */
	private static void live(CityRepository.Loaded city, Map<Long, ProtoChunk> chunks, int x0, int z0, int x1, int z1) {
		String asked = System.getenv("TRAPANI_ORA");
		if (asked == null || asked.isBlank()) {
			return;
		}
		String[] when = asked.split(":");
		LotLife.Moment now = new LotLife.Moment(when.length > 1 ? Long.parseLong(when[0]) : 8, Double.parseDouble(when[when.length > 1 ? 1 : 0]), false);
		if (when.length > 2) {
			it.trapanimafia.core.DailyEvents.force(now.day(), it.trapanimafia.core.DailyEvents.Event.valueOf(when[2].toUpperCase(java.util.Locale.ROOT)));
		}
		java.util.function.Function<net.minecraft.core.BlockPos, BlockState> world = p -> {
			ProtoChunk chunk = chunks.get(((long) (p.getX() >> 4) << 32) | ((p.getZ() >> 4) & 0xFFFFFFFFL));
			return chunk == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : chunk.getBlockState(p);
		};
		int changed = 0;
		LotLife.armeriaChiusa = (where, day) -> System.getenv("TRAPANI_ARMERIE_CHIUSE") != null; // the module of weapons is not here to say so
		// in the towns of the province many houses are shut (phase 20 [PV-16])
		var people = it.trapanimafia.provincia.StatoProvincia.nuovo(now.day());
		if (System.getenv("TRAPANI_EURO") != null) { // the houses of the calls have their own boards
			it.trapanimafia.core.provincia.Comuni.all().forEach(c -> people.rinascita.uscite.put(c.id(), it.trapanimafia.provincia.Rinascita.VECCHIE));
		}
		LotLife.vuoti = it.trapanimafia.provincia.CaseVuote.di(people);
		for (int b : city.index().buildings(x0, z0, x1, z1)) {
			for (int li = 0; li < Math.max(1, city.data().buildings().get(b).lots().size()); li++) {
				LotLife life = LotLife.of(city.data(), city.index(), b, li);
				for (LotLife.Piece piece : life.pieces) {
					var changes = it.trapanimafia.world.live.TownLife.changes(world, piece, life.wanted(piece, now, null, false));
					if (changes != null) {
						for (var e : changes.entrySet()) {
							ProtoChunk chunk = chunks.get(((long) (e.getKey().getX() >> 4) << 32) | ((e.getKey().getZ() >> 4) & 0xFFFFFFFFL));
							if (chunk != null) {
								chunk.setBlockState(e.getKey(), e.getValue(), 0);
								changed++;
							}
						}
					}
				}
			}
		}
		// the traffic lights, some seconds into their cycle
		for (var s : it.trapanimafia.world.signals.SignalPlan.of(city.data(), city.index())) {
			for (int k = 0; k < 3; k++) {
				net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(s.poleX(), it.trapanimafia.world.CityTerrain.streetY(s.poleX(), s.poleZ()) + 1 + k, s.poleZ());
				BlockState state = world.apply(at);
				if (state.getBlock() instanceof SemaforoBlock) {
					chunks.get(((long) (at.getX() >> 4) << 32) | ((at.getZ() >> 4) & 0xFFFFFFFFL)).setBlockState(at, state.setValue(SemaforoBlock.LUCE, switch (it.trapanimafia.world.signals.SignalPlan.lamp(s, 5)) {
						case RED -> SemaforoBlock.Luce.ROSSO;
						case AMBER -> SemaforoBlock.Luce.GIALLO;
						case GREEN -> SemaforoBlock.Luce.VERDE;
					}), 0);
				}
			}
		}
		// what is put up in the streets that day: the market, the stands, the chairs before the doors
		Town town = new Town(chunks);
		int up = 0;
		if (!city.data().city()) { // the beaches of the towns are looked for aside: here one waits for them
			it.trapanimafia.world.live.Lidi.all(city.data(), city.index());
		}
		for (var s : it.trapanimafia.world.live.SetUps.of(now.day())) {
			if (s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && now.hour() >= s.from() && now.hour() < s.to()) {
				up += town.raise(s) ? 1 : 0;
			}
		}
		// what is asked for square by square, and the closed roads one wants to see: TRAPANI_CHIUSURE="SP33#2/FRANA/true;..."
		for (var s : it.trapanimafia.world.live.SetUps.around(now.day(), x0, z0, x1, z1)) {
			if (s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && now.hour() >= s.from() && now.hour() < s.to()) {
				up += town.raise(s) ? 1 : 0;
			}
		}
		for (var s : it.trapanimafia.silvestro.SilvestroCose.di(now.day(), x0, z0, x1, z1)) { // the last night of the year (phase 31)
			if (now.hour() >= s.from() && now.hour() < s.to()) {
				up += town.raise(s) ? 1 : 0;
			}
		}
		for (var s : it.trapanimafia.forze.CerimoniaGente.cose(now.day())) { // the ceremonies and the open yard (phase 28)
			if (s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && now.hour() >= s.from() && now.hour() < s.to()) {
				up += town.raise(s) ? 1 : 0;
			}
		}
		if (city.data().city()) {
			var windows = it.trapanimafia.realestate.compra.Agenzie.Elenco.cerca(city);
			var shops = it.trapanimafia.usi.quartiere.Negozio.cerca(city);
			for (int n = 0; n < shops.size(); n++) {
				var at = shops.get(n).ingresso();
				if (at.x() >= x0 && at.x() < x1 && at.z() >= z0 && at.z() < z1) {
					for (var s : it.trapanimafia.usi.quartiere.Negozio.tutti().get(n).cose(shops.get(n), Long.parseLong(when.length > 1 ? when[0] : "8"))) {
						up += town.raise(s) ? 1 : 0;
					}
				}
			}
			for (int n = 0; n < windows.size(); n++) {
				var at = windows.get(n).ingresso();
				up += at.x() >= x0 && at.x() < x1 && at.z() >= z0 && at.z() < z1 && town.raise(it.trapanimafia.realestate.compra.Agenzie.Elenco.vetrina(n, windows.get(n))) ? 1 : 0;
			}
			for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
				for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
					for (var f : it.trapanimafia.realestate.uso.CentroStorico.Quartiere.fronti(city, x, z, 128)) {
						up += f.ingresso().x() >= x0 && f.ingresso().x() < x1 && f.ingresso().z() >= z0 && f.ingresso().z() < z1
								&& town.raise(f.allestisce("centro/chiavi/" + f.id(), 1, (at, y) -> new it.trapanimafia.world.live.Pieces().add("cassetta_chiavi", at.x(), y + 1, at.z(), f.verso()))) ? 1 : 0;
					}
				}
			}
		}
		if (city.data().city()) {
			java.util.Map<String, it.trapanimafia.realestate.bottega.Serrande.Ore> kept = new java.util.HashMap<>();
			it.trapanimafia.usi.quartiere.Negozio.cerca(city).forEach(f -> kept.put(f.id(), (d, h) -> true));
			for (var p : it.trapanimafia.usi.sera.Posti.cerca(city, java.util.Set.copyOf(kept.keySet()))) { // the places of the evening
				if (p.fronte() != null) {
					kept.put(p.fronte().id(), (d, h) -> true);
				}
				if (p.x() >= x0 && p.x() < x1 && p.z() >= z0 && p.z() < z1) {
					for (var s : it.trapanimafia.usi.sera.Posti.cose(city, p, now.day(), java.util.Set.of(), false)) {
						up += now.hour() >= s.from() && now.hour() < s.to() && town.raise(s) ? 1 : 0;
					}
				}
			}
			it.trapanimafia.realestate.bottega.Serrande.occupa(kept);
		}
		for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) { // the shops behind the shutters nobody has a name for
			for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
				for (var s : it.trapanimafia.realestate.bottega.Serrande.cose(it.trapanimafia.realestate.bottega.Serrande.vetrine(city, x, z, 128), now.day())) {
					up += s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && now.hour() >= s.from() && now.hour() < s.to() && town.raise(s) ? 1 : 0;
				}
			}
		}
		for (var s : it.trapanimafia.provincia.PescaEgadi.cartelli()) {
			up += s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && town.raise(s) ? 1 : 0;
		}
		for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
			for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
				for (var s : it.trapanimafia.provincia.CaseVuote.cose(people, city, now.day(), x, z, 128)) {
					up += s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && town.raise(s) ? 1 : 0;
				}
			}
		}
		LotLife.vuoti = null;
		// the houses for one euro one wants to see: TRAPANI_EURO="salemi/0/LIBERA/2;..." (town, which one, stage, colour of the plaster)
		String euro = System.getenv("TRAPANI_EURO");
		for (String one : euro == null || euro.isBlank() ? new String[0] : euro.split(";")) {
			String[] v = one.split("/");
			var old = it.trapanimafia.provincia.CaseAntiche.trova(v[0]).get(Integer.parseInt(v[1]));
			var stage = it.trapanimafia.provincia.Rinascita.Fase.valueOf(v[2]);
			var blocks = new it.trapanimafia.provincia.Restauro.Mondo() {
				@Override
				public BlockState guarda(net.minecraft.core.BlockPos at) {
					return world.apply(at);
				}

				@Override
				public void metti(net.minecraft.core.BlockPos at, BlockState state) {
					ProtoChunk chunk = chunks.get(((long) (at.getX() >> 4) << 32) | ((at.getZ() >> 4) & 0xFFFFFFFFL));
					if (chunk != null) {
						chunk.setBlockState(at, state, 0);
					}
				}
			};
			var state = it.trapanimafia.provincia.Restauro.rovina(blocks, it.trapanimafia.provincia.CaseAntiche.dati(v[0], true), old);
			it.trapanimafia.provincia.Restauro.porta(blocks, state, stage.ordinal() < 3 ? 0 : stage.ordinal() - 2, v.length > 3 ? Integer.parseInt(v[3]) : 2);
			for (var s : it.trapanimafia.provincia.Cantiere.cose(old, stage)) {
				up += town.raise(s) ? 1 : 0;
			}
			if (stage == it.trapanimafia.provincia.Rinascita.Fase.FINITA && System.getenv("TRAPANI_CENA") != null) { // the dinner with the neighbours
				java.util.List<it.trapanimafia.world.signals.Premises.Spot> chairs = new java.util.ArrayList<>();
				var table = it.trapanimafia.provincia.CenaVicini.posto(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())), old, chairs);
				if (table != null) {
					town.raise(new it.trapanimafia.world.live.SetUps.SetUp("cena", old.x(), old.z(), 0, 24, () -> table));
					System.out.println("SEDIE " + chairs.stream().map(c -> c.x() + "," + c.y() + "," + c.z() + "," + c.way()).toList());
				}
			}
			System.out.println("casa a un euro: " + old.via() + " a " + old.x() + "," + old.z() + " verso " + old.fronte().verso() + ", " + stage);
		}
		if (System.getenv("TRAPANI_BUCHE") != null) { // the holes of the worn roads, as if every stretch had that surface
			var province = it.trapanimafia.provincia.StatoProvincia.nuovo(now.day());
			province.fondo.replaceAll((id, v) -> Integer.parseInt(System.getenv("TRAPANI_BUCHE")));
			for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
				for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
					for (var s : it.trapanimafia.provincia.AsfaltoConsumato.buche(province, city, x, z, 128)) {
						up += town.raise(s) ? 1 : 0;
					}
				}
			}
		}
		// the sheet before a school, the crates on the quay of an island: TRAPANI_PAESE="scuola/santa_ninfa;molo/favignana"
		String towns = System.getenv("TRAPANI_PAESE");
		for (String one : towns == null || towns.isBlank() ? new String[0] : towns.split(";")) {
			String[] v = one.split("/");
			if (v[0].equals("estate")) { // the shuttle, the full car parks, the beach with no places left
				people.turismo.misure.put(v[1], "navetta chiuso");
				it.trapanimafia.provincia.NavettaPlan.di(v[1]);
				for (int wait = 0; wait < 200 && it.trapanimafia.provincia.NavettaPlan.di(v[1]) == null; wait++) {
					try {
						Thread.sleep(50);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
					}
				}
				var line = it.trapanimafia.provincia.NavettaPlan.di(v[1]);
				System.out.println("navetta di " + v[1] + ": " + (line == null ? "nessuna" : line.fermate()));
				for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
					for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
						java.util.List<it.trapanimafia.world.live.SetUps.SetUp> boards = new java.util.ArrayList<>(it.trapanimafia.provincia.Navetta.cartelli(people, now.day(), x, z, 128));
						var full = it.trapanimafia.provincia.AlMare.cartelli(people, now.day(), x, z, 128);
						boards.addAll(full == null ? java.util.List.of() : full);
						for (var s : boards) {
							boolean raised = s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1 && town.raise(s);
							up += raised ? 1 : 0;
							if (raised) {
								System.out.println("cartello " + s.id() + " a " + s.x() + "," + s.z());
							}
						}
					}
				}
			} else if (v[0].equals("bosco")) { // the command post of a great fire, or what stands by the road days later: bosco/posto/<x>/<z>/<way>, bosco/dopo/<days>
				java.util.List<Object[]> things = new java.util.ArrayList<>(); // piece, x, z, way
				if (v[1].equals("posto")) {
					int x = Integer.parseInt(v[2]), z = Integer.parseInt(v[3]), way = Integer.parseInt(v[4]);
					int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 0 ? -1 : way == 2 ? 1 : 0;
					things.add(new Object[] {"gazebo_comando", x, z, way});
					things.add(new Object[] {"vasca_elicottero", x - 4 * dx - 5 * dz, z - 4 * dz + 5 * dx, way});
				} else if (burnt != null) {
					int days = Integer.parseInt(v[2]);
					things.add(new Object[] {"cartello_bosco", burnt.px(), burnt.pz(), burnt.way()});
					for (int k = 0; k < 5 && days < 3; k++) {
						int[] c = it.trapanimafia.provincia.fuoco.DopoIncendio.cartellino(burnt, k);
						things.add(new Object[] {"reperto_" + (k + 1), c[0], c[1], k % 4});
					}
					int n = 0;
					for (int[] s : it.trapanimafia.provincia.fuoco.DopoIncendio.paletti(burnt)) {
						things.add(new Object[] {n % 4 == 3 ? "paletto_bosco" : it.trapanimafia.provincia.fuoco.DopoIncendio.albero(Math.max(0, days - 3 - n % 5)), s[0], s[1], n % 4});
						n++;
					}
				}
				for (Object[] t : things) {
					int x = (int) t[1], z = (int) t[2];
					boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("bosco/" + up, x, z, 0, 24, () -> new it.trapanimafia.world.live.Pieces().add((String) t[0], x, it.trapanimafia.world.CityTerrain.standY(x, z), z, (int) t[3]).blocks()));
					up += raised ? 1 : 0;
					System.out.println("  " + t[0] + " " + x + "," + it.trapanimafia.world.CityTerrain.standY(x, z) + "," + z + " " + raised);
				}
			} else if (v[0].equals("fiera")) { // the fair of the oil and of the wine: fiera/<town>
				java.util.List<String> kinds = new java.util.ArrayList<>();
				for (int k = 0; k < it.trapanimafia.provincia.fiera.Fiera.posti(v[1]).size(); k++) {
					kinds.add(it.trapanimafia.provincia.fiera.Fiera.GENERI.get(k % 3));
				}
				for (var s : it.trapanimafia.provincia.fiera.Fiera.allestimenti(v[1], kinds)) {
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println("fiera " + s.id() + " " + s.x() + "," + s.z() + " " + raised);
				}
			} else if (v[0].equals("gozzo")) { // the yard, with the boat of somebody on the stocks: gozzo/<scafo_...>
				var yard = it.trapanimafia.personaggi.vita.Scalo.posto();
				int[] bench = yard.cella(4, 1), pot = yard.cella(4, 4), pile = yard.cella(-3, 4), sea = yard.cella(0, 12);
				Object[][] things = {{v[1], yard.x(), yard.z(), yard.way()}, {"banco_ascia", bench[0], bench[1], yard.way() + 3 & 3}, {"catasta_tavole", pile[0], pile[1], yard.way() + 1 & 3}, {"pentola_pece", pot[0], pot[1], yard.way() + 3 & 3}};
				for (Object[] t : things) {
					up += town.raise(new it.trapanimafia.world.live.SetUps.SetUp("gozzo/" + t[0], (int) t[1], (int) t[2], 0, 24, () -> new it.trapanimafia.world.live.Pieces().add((String) t[0], (int) t[1], yard.y(), (int) t[2], (int) t[3]).blocks())) ? 1 : 0;
				}
				System.out.println("scalo " + yard + ", acqua verso " + sea[0] + "," + sea[1]);
			} else if (v[0].equals("salita")) { // the straw at the bends of the hill climb
				for (var straw : it.trapanimafia.provincia.Cronoscalata.balle()) {
					up += town.raise(straw) ? 1 : 0;
				}
			} else if (v[0].equals("giornata")) { // one of the days of the province: giornata/<id>
				var day2 = it.trapanimafia.provincia.giornate.Momento.di(v[1]);
				for (var s : it.trapanimafia.provincia.giornate.Giornate.allestimento(day2)) {
					if (s.x() >= x0 && s.x() < x1 && s.z() >= z0 && s.z() < z1) {
						System.out.println("  cosa " + s.id() + " " + s.x() + "," + s.z() + ": " + town.raise(s));
					}
				}
			} else if (v[0].equals("officina")) { // the garage of a town that has none on the map: officina/<comune>
				var shed = it.trapanimafia.provincia.Officine.di(v[1]);
				if (shed != null && shed.x() >= x0 && shed.x() < x1 && shed.z() >= z0 && shed.z() < z1) {
					boolean put = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("officina", shed.x(), shed.z(), 0, 24, () -> it.trapanimafia.provincia.Officine.blocchi(shed)));
					System.out.println("  officina " + shed + ": " + put);
				}
			} else if (v[0].equals("cosa")) { // something of the town that depends on its people, at a place: cosa/<what>/<x>/<z>
				int x = Integer.parseInt(v[2]), z = Integer.parseInt(v[3]);
				var s = switch (v[1]) {
					case "compleanno" -> it.trapanimafia.events.vita.Festicciola.tavolo("compleanno", x, z);
					case "robba" -> it.trapanimafia.events.quartiere.Bagagliaio.sera(city, x);
					default -> throw new IllegalArgumentException(one);
				};
				var there = s.fitting(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())));
				boolean raised = there != null && town.raise(new it.trapanimafia.world.live.SetUps.SetUp("cosa", x, z, 0, 24, () -> there));
				up += raised ? 1 : 0;
				System.out.println("cosa " + v[1] + " " + s.id() + " " + raised + (there == null ? "" : " " + there.size() + " pezzi da " + there.entrySet().iterator().next()));
			} else if (v[0].equals("sanita") && v[1].equals("ingressi")) { // the canopies and the boards of a hospital: sanita/ingressi/<id>
				for (var s : it.trapanimafia.sanita.Ingressi.tutti()) {
					if (s.id().endsWith("/" + v[2]) || v[2].equals("paolo_borsellino") && s.id().startsWith("118/cantiere/")) {
						System.out.println("  sanita " + s.id() + ": " + (town.raise(s) ? "su" : "NON CI STA"));
					}
				}
			} else if (v[0].equals("sanita") && java.util.List.of("vento", "serd", "sangue", "piazza").contains(v[1])) { // the seats of the care near home, the table of the donors on a day: sanita/sangue/<day>
				long that = v.length > 2 ? Long.parseLong(v[2]) : 3;
				for (var s : v[1].equals("vento") ? it.trapanimafia.sanita.VentoAmicoSede.di(that) : v[1].equals("serd") ? it.trapanimafia.sanita.VentoAmicoSede.serd(that) : v[1].equals("piazza") ? it.trapanimafia.sanita.VentoAmicoSede.piazza(that) : it.trapanimafia.sanita.VentoAmicoSede.sangue(that)) {
					System.out.println("  sanita " + s.id() + ": " + (town.raise(s) ? "su" : "NON CI STA"));
				}
			} else if (v[0].equals("sanita") && v[1].equals("piazzola")) { // the pad of the helicopter: sanita/piazzola/<id>/<day>
				for (var s : it.trapanimafia.sanita.Piste.tutte(v.length > 3 ? Long.parseLong(v[3]) : 3)) {
					if (s.id().endsWith("/" + v[2])) {
						System.out.println("  sanita " + s.id() + ": " + (town.raise(s) ? "su" : "NON CI STA"));
					}
				}
			} else if (v[0].equals("sanita") && v[1].equals("cabina")) { // the cabin of a post of the 118: sanita/cabina/<id>
				var post = it.trapanimafia.sanita.Postazione.di(v[2]);
				boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("sanita/" + up, post.x(), post.z(), 0, 24, () -> it.trapanimafia.sanita.Cabina118.blocchi(post.x(), post.z(), post.way())));
				System.out.println("  sanita " + up + " a " + post.x() + "," + post.z() + " way " + post.way() + ", sosta " + java.util.Arrays.toString(post.sosta()) + ": " + (raised ? "su" : "NON CI STA"));
			} else if (v[0].equals("vvf") && v[1].equals("pezzo")) { // a piece of theirs by itself: vvf/pezzo/<name>/<x>/<z>/<way>
				int x = Integer.parseInt(v[3]), z = Integer.parseInt(v[4]), way = Integer.parseInt(v[5]);
				boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("vvf/pezzo/" + up, x, z, 0, 24, () -> new it.trapanimafia.world.live.Pieces().add(v[2], x, it.trapanimafia.world.CityTerrain.standY(x, z), z, way).blocks()));
				up += raised ? 1 : 0;
				System.out.println("vvf pezzo " + v[2] + " " + x + "," + it.trapanimafia.world.CityTerrain.standY(x, z) + "," + z + " " + raised);
			} else if (v[0].equals("vvf") && v[1].equals("festa")) { // what is up on a day of theirs: vvf/festa/<day>
				for (var s : it.trapanimafia.provincia.pompieri.InFesta.cose(Long.parseLong(v[2]))) {
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println("vvf " + s.id() + " " + s.x() + "," + s.z() + " " + raised);
				}
			} else if (v[0].equals("vvf") && v[1].equals("percorso")) { // the course at the tower of Milo
				var course = new java.util.ArrayList<>(it.trapanimafia.provincia.pompieri.CampoProve.cose());
				course.addAll(it.trapanimafia.provincia.pompieri.CalataTorre.cose());
				for (var s : course) {
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println("vvf " + s.id() + " " + s.x() + "," + s.z() + " " + raised);
				}
			} else if (v[0].equals("vvf") && v[1].equals("scuola")) { // the drill of a school: vvf/scuola/<comune>
				var at = it.trapanimafia.provincia.pompieri.ProvaScuola.trova(v[2]);
				boolean raised = false;
				for (var s : it.trapanimafia.provincia.pompieri.InScuola.cose(at)) {
					raised |= town.raise(s);
				}
				up += raised ? 1 : 0;
				System.out.println("vvf scuola " + at.x() + "," + at.z() + " cartello " + at.mx() + "," + at.mz() + " y " + it.trapanimafia.world.CityTerrain.standY(at.mx(), at.mz()) + " verso " + at.verso() + " uscita " + at.uscita() + " " + raised);
				for (int k = 0; k < 12; k++) {
					double[] end = at.fila(k, 100_000), half = at.fila(k, at.tutti() / 2);
					System.out.printf(java.util.Locale.ROOT, "  bimbo %d %.1f,%.1f a meta %.1f,%.1f%n", k, end[0], end[1], half[0], half[1]);
				}
			} else if (v[0].equals("vvf") && v[1].equals("capannone")) { // the carpenter's shed: vvf/capannone/<comune>/<FASE>/<step>
				var c = it.trapanimafia.provincia.pompieri.Capannoni.tutti().stream().filter(o -> o.comune().equals(v[2])).findFirst().orElseThrow();
				boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("vvf/capannone", c.x(), c.z(), 0, 24, () -> c.blocchi(it.trapanimafia.provincia.pompieri.Ricostruzione.Fase.valueOf(v[3]), Integer.parseInt(v[4]))));
				up += raised ? 1 : 0;
				System.out.println("vvf capannone " + c + " y " + (it.trapanimafia.world.CityTerrain.streetY(c.x(), c.z()) + 1) + " " + raised);
			} else if (v[0].equals("vvf") && v[1].equals("sede")) { // the board of a station: vvf/sede/<id>
				var s = it.trapanimafia.provincia.pompieri.Sedi.di(v[2]);
				boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("vvf/bacheca", s.bx(), s.bz(), 0, 24,
						() -> new it.trapanimafia.world.live.Pieces().add("bacheca_pompieri", s.bx(), it.trapanimafia.world.CityTerrain.standY(s.bx(), s.bz()), s.bz(), s.way()).blocks()));
				up += raised ? 1 : 0;
				System.out.println("vvf sede " + s + " y " + it.trapanimafia.world.CityTerrain.standY(s.mx(), s.mz()) + " bacheca " + raised);
				var cabin = it.trapanimafia.provincia.pompieri.Modulo.di(s);
				if (cabin != null) {
					boolean put = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("vvf/modulo", cabin.x(), cabin.z(), 0, 24, () -> it.trapanimafia.provincia.pompieri.Modulo.blocchi(cabin)));
					up += put ? 1 : 0;
					System.out.println("vvf modulo " + cabin + " y " + it.trapanimafia.world.CityTerrain.standY(cabin.x(), cabin.z()) + " " + put);
				}
			} else if (v[0].equals("vvf")) { // the fire brigade at work: vvf/<what>/<x>/<z>/<seed>[/<step>]
				double px = Double.parseDouble(v[2]), pz = Double.parseDouble(v[3]);
				var station = it.trapanimafia.provincia.pompieri.Sedi.vicina(px, pz);
				var at = it.trapanimafia.provincia.pompieri.Posto.cerca(city, it.trapanimafia.provincia.pompieri.Caso.di(v[1]), px, pz, new int[] {station.x(), station.z()}, Long.parseLong(v[4]));
				if (at == null) {
					System.out.println("vvf " + v[1] + ": nessun posto");
					continue;
				}
				System.out.printf(java.util.Locale.ROOT, "vvf %s %d,%d fuori %d,%d mezzo %.1f,%.1f yaw %.0f via %s", v[1], at.x(), at.z(), at.wx(), at.wz(), at.stop()[0] - at.stop()[3] * at.corsia(), at.stop()[1] + at.stop()[2] * at.corsia(),
						Math.toDegrees(Math.atan2(-at.stop()[2], at.stop()[3])), at.via());
				for (int k = 0; k < Math.min(5, 1 + 2 * at.caso().mezzi.size()); k++) {
					System.out.print(" uomo " + java.util.Arrays.toString(it.trapanimafia.provincia.pompieri.Scena.squadra(at, k)));
				}
				System.out.println(" vicino " + java.util.Arrays.toString(it.trapanimafia.provincia.pompieri.Scena.vicino(at)) + " y " + it.trapanimafia.world.CityTerrain.standY(at.x() + at.wx(), at.z() + at.wz()));
				if (v[1].equals("gatto")) {
					int branch = it.trapanimafia.provincia.pompieri.Scena.ramo(town, at);
					System.out.println("  vvf ramo a " + branch);
					if (branch < 0) {
						continue;
					}
					at = at.alto(branch);
				}
				for (int k = 0; k < at.caso().mezzi.size(); k++) { // the trucks, and where the ladder or the crane points
					var kind = at.caso().mezzi.get(k);
					double[] stop = it.trapanimafia.provincia.pompieri.Convoglio.sosta(at, k), to = it.trapanimafia.provincia.pompieri.Scena.mira(at);
					double road = it.trapanimafia.world.CityTerrain.streetY((int) Math.floor(stop[0]), (int) Math.floor(stop[1]));
					var o = to == null || it.trapanimafia.vehicles.Opera.braccio(kind) == null ? null : it.trapanimafia.vehicles.Opera.verso(kind, stop[0], road, stop[1], (float) stop[2], to[0], to[1], to[2], 0);
					System.out.printf(java.util.Locale.ROOT, "  mezzo %s %.2f,%.2f y %.2f yaw %.1f %s%n", kind.id(), stop[0], stop[1], road, stop[2], o == null ? "" : o);
				}
				int step = v.length > 5 ? Integer.parseInt(v[5]) : at.caso().passi.size() - 1;
				double before = 0;
				for (int k = 0; k < step; k++) {
					before += at.caso().passi.get(k).secondi();
				}
				double part = (before + at.caso().passi.get(step).secondi() * 0.3) / at.caso().secondi;
				var all = it.trapanimafia.provincia.pompieri.Scena.tutte(at);
				for (var s : it.trapanimafia.provincia.pompieri.Scena.cose("vvf", all)) {
					if (!all.get(Integer.parseInt(s.id().substring(s.id().lastIndexOf('/') + 1))).ci(true, false, step, part)) {
						continue;
					}
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println("  " + s.id() + " " + s.x() + "," + s.z() + " " + raised);
				}
			} else if (v[0].equals("lavagne")) { // the blackboards before the shops
				for (var f : it.trapanimafia.world.live.Lavagnette.botteghe(city, x0, z0, Math.max(x1 - x0, z1 - z0))) {
					for (var s : it.trapanimafia.world.live.Lavagnette.cose(java.util.List.of(f), now.day())) {
						boolean raised = town.raise(s);
						up += raised ? 1 : 0;
						System.out.println("lavagna " + f.luogo().kind() + " " + f.via() + " a " + s.x() + "," + s.z() + " verso " + f.verso() + " " + s.id().substring(s.id().indexOf('/')) + " " + raised);
					}
				}
			} else if (v[0].equals("chiese")) { // the boards of the parishes, the arches of the weddings
				for (var q : city.data().pois()) {
					if (q.kind() != it.trapanimafia.world.city.CityEnums.PoiKind.PLACE_OF_WORSHIP || q.blockX() < x0 || q.blockX() >= x1 || q.blockZ() < z0 || q.blockZ() >= z1) {
						continue;
					}
					var c = it.trapanimafia.events.chiesa.Parrocchie.di(city, q);
					var x = it.trapanimafia.world.guide.Messe.cerimonia(c.comunita(), c.ref(), now.day());
					boolean board = c.comunita() == it.trapanimafia.world.guide.Messe.Comunita.PARROCCHIA && town.raise(it.trapanimafia.events.chiesa.Parrocchie.bacheca(c));
					boolean arch = x != null && x.tipo() == it.trapanimafia.world.guide.Messe.Tipo.MATRIMONIO && town.raise(it.trapanimafia.events.chiesa.Parrocchie.arco(c, x.ora()));
					boolean table = it.trapanimafia.events.chiesa.Dispensa.distribuisce(now.day()) && it.trapanimafia.events.chiesa.Banco.tavolo(c) && town.raise(it.trapanimafia.events.chiesa.Banco.banco(c));
					up += (board ? 1 : 0) + (arch ? 1 : 0) + (table ? 1 : 0);
					for (int k = 0; k < it.trapanimafia.events.chiesa.Sacrestia.MUCCHI && c.comunita() == it.trapanimafia.world.guide.Messe.Comunita.PARROCCHIA; k++) {
						up += town.raise(it.trapanimafia.events.chiesa.Banco.mucchio(c, k)) ? 1 : 0;
					}
					var crib = it.trapanimafia.events.chiesa.Appuntamenti.presepi(now.day()) ? it.trapanimafia.events.chiesa.Appuntamenti.presepe(c) : null;
					if (crib != null) {
						System.out.println("presepe di " + c.nome() + " " + town.raise(crib));
					}
					for (var game : it.trapanimafia.events.chiesa.Oratorio.allestimenti(c, now.day())) {
						if (now.hour() < game.from() || now.hour() >= game.to()) {
							continue;
						}
						boolean raised = town.raise(game);
						up += raised ? 1 : 0;
						System.out.println("oratorio di " + c.nome() + " " + game.id() + " " + raised);
					}
					for (var feast : it.trapanimafia.events.chiesa.Rione.allestimenti(city, c, now.day())) {
						boolean raised = town.raise(feast);
						up += raised ? 1 : 0;
						System.out.println("festa di " + c.nome() + " " + feast.id() + " " + raised);
					}
					if (table) {
						StringBuilder at = new StringBuilder();
						for (int k = 0; k < 7; k++) {
							int[] spot = it.trapanimafia.events.chiesa.Banco.posto(c, k);
							at.append(' ').append(spot[0]).append(',').append(spot[1]);
						}
						System.out.println("banco di " + c.nome() + " verso " + c.verso() + at);
					}
					System.out.println("chiesa " + c.nome() + " sagrato " + c.sagrato()[0] + "," + c.sagrato()[1] + " bacheca " + board + " arco " + arch + " " + x);
				}
			} else if (v[0].equals("politica")) { // politica/comune/0: the table of the signatures; /1 the boards and the platform
				var comune = it.trapanimafia.core.provincia.Comuni.of(v[1]);
				var vote = it.trapanimafia.provincia.Elezioni.prossima(comune, 28);
				// politica/comune/2: the polling station and the board of the count; politica/comune/g47: what a day has of its own, the circle, the box, the ribbon
				long when2 = v[2].startsWith("g") ? Long.parseLong(v[2].substring(1)) : vote - (v[2].equals("0") ? 10 : v[2].equals("1") ? 4 : 0);
				var state = it.trapanimafia.provincia.StatoProvincia.nuovo(when2);
				state.paesi.get(v[1]).attesa = Long.MIN_VALUE;
				state.paesi.get(v[1]).corse.add(it.trapanimafia.provincia.politica.Corsa.nuova("x", "Peppe", 0.5));
				state.paesi.get(v[1]).corse.getFirst().cena = when2;
				state.paesi.get(v[1]).partecipato.vinto = it.trapanimafia.provincia.politica.Partecipato.Cosa.LIBRI.ordinal();
				state.paesi.get(v[1]).partecipato.votato = when2 - 6;
				int[] mid = it.trapanimafia.provincia.Piazze.centro(v[1]);
				var hall = it.trapanimafia.world.guide.Luoghi.vicini(city, mid[0], mid[1], 2_500, k -> k == it.trapanimafia.world.city.CityEnums.PoiKind.TOWNHALL).stream().findFirst().orElse(null);
				for (var u : it.trapanimafia.provincia.politica.Allestimenti.di(state, comune, when2, hall == null ? mid : it.trapanimafia.world.guide.Luoghi.davanti(hall, mid[0], mid[1]))) {
					if (u.x() >= x0 && u.x() < x1 && u.z() >= z0 && u.z() < z1) {
						var there = u.fitting(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())));
						System.out.println("politica " + u.id() + " a " + (there == null || there.isEmpty() ? u.x() + "," + u.z() : there.keySet().iterator().next().toShortString()) + " " + town.raise(u));
					} else {
						System.out.println("politica fuori " + u.id() + " a " + u.x() + "," + u.z());
					}
				}
			} else if (v[0].equals("poderi")) { // poderi/comune/n[/libero]: the edge of a farm, at work or as it is offered
				var land = it.trapanimafia.provincia.podere.Particella.di(v[1] + "/" + v[2]);
				var farm = v.length > 3 ? null : it.trapanimafia.provincia.podere.Podere.nuovo("x", "Pina", land, "proprieta", now.day());
				if (farm != null) {
					farm.cassette = 2_600;
					farm.pozzo = farm.consorzio = true;
					farm.cantina = land.coltura() == it.trapanimafia.provincia.podere.Coltura.VITE ? new it.trapanimafia.provincia.podere.Cantina() : null;
					farm.frantoio = land.coltura() == it.trapanimafia.provincia.podere.Coltura.OLIVO ? new it.trapanimafia.provincia.podere.Frantoio() : null;
					farm.minaccia.che = System.getenv("TRAPANI_FUOCO") == null ? "" : it.trapanimafia.provincia.podere.Minaccia.FUOCO;
					farm.minaccia.quando = now.day();
				}
				for (var thing : it.trapanimafia.provincia.podere.Fondo.cose(land, farm, now.day())) {
					System.out.println("podere " + thing.id() + " " + town.raise(thing));
				}
			} else if (v[0].equals("ufficio")) { // ufficio/x/z: the first empty shop or garage of the square becomes the office of an enterprise, rooms and all
				int px = Integer.parseInt(v[1]), pz = Integer.parseInt(v[2]);
				var data = it.trapanimafia.world.CityRepository.at(px + 64, pz + 64);
				var fronts = new java.util.ArrayList<>(it.trapanimafia.realestate.bottega.Serrande.garage(data, px, pz, 128));
				fronts.addAll(it.trapanimafia.realestate.bottega.Serrande.vetrine(data, px, pz, 128));
				for (var f : fronts) {
					if (it.trapanimafia.realestate.bottega.Serrande.chi(f, now.day()) != null || f.saracinesche().isEmpty()) {
						continue;
					}
					var office = it.trapanimafia.provincia.impresa.Ufficio.di(f, 60, 900, now.day());
					var lot = data.data().buildings().get(office.edificio).lots().get(office.lotto);
					var plan = it.trapanimafia.world.live.Restituiti.plan(data.data(), data.index(), new it.trapanimafia.world.live.Restituiti.Bene(office.edificio, office.lotto, lot.doorX(), lot.doorZ(), it.trapanimafia.world.gen.interior.Trade.OFFICE));
					if (plan.people().posts().isEmpty()) {
						continue;
					}
					for (var c : plan.cells()) {
						town.mette(java.util.Map.of(new net.minecraft.core.BlockPos(c.x(), c.y(), c.z()), it.trapanimafia.world.live.Restituiti.stato(c.after())));
					}
					for (var thing : office.cose(now.day())) {
						up += now.hour() >= thing.from() && now.hour() < thing.to() && town.raise(thing) ? 1 : 0;
					}
					var desk = plan.people().posts().getFirst();
					System.out.println("ufficio in " + office.via + " a " + office.sx + "," + office.livello + "," + office.sz + " verso " + office.verso + ", scrivanie " + plan.people().posts().size() + ", la prima a " + desk.x() + "," + desk.y() + "," + desk.z() + " porta " + office.x + "," + office.z);
					break;
				}
			} else if (v[0].equals("casa")) { // casa/comune/n/rooms[/lavori]: the farmhouse with the rooms to let
				var house = it.trapanimafia.provincia.vendita.CasaColonica.cosa(v[1] + "/" + v[2], new it.trapanimafia.provincia.vendita.CasaColonica.Aspetto(Integer.parseInt(v[3]), v.length < 5, v.length < 5));
				var stands = house.fitting(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())));
				System.out.println("casa colonica a " + (stands == null ? "niente" : stands.keySet().iterator().next().toShortString()) + " " + town.raise(house));
			} else if (v[0].equals("banchetto")) { // banchetto/podere/comune/n/level: the stand at the gate
				System.out.println("banchetto " + town.raise(it.trapanimafia.provincia.vendita.Posa.banchetto(v[1] + "/" + v[2] + "/" + v[3], "banchetto_podere_" + v[4])));
			} else if (v[0].equals("assemblea")) { // assemblea/comune: the chairs of the cooperative near the shop of the consortium
				var chairs = it.trapanimafia.provincia.vendita.Posa.assemblea(v[1]);
				var stands = chairs.fitting(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())));
				System.out.println("assemblea a " + (stands == null ? "niente" : stands.keySet().iterator().next().toShortString()) + " " + town.raise(chairs));
			} else if (v[0].equals("orti")) { // orti/comune: the garden plots of a town on the day
				var comune = it.trapanimafia.core.provincia.Comuni.of(v[1]);
				for (int n = 2; n < v.length; n++) { // orti/comune/conserve/pesce...: with the workshops beside them; or with the shop of the consortium
					var shop = v[n].equals("consorzio") ? it.trapanimafia.provincia.attrezzi.ConsorzioAgrario.di(v[1]) : it.trapanimafia.provincia.impresa.Laboratorio.di(v[1], it.trapanimafia.provincia.impresa.Settore.di(v[n]));
					var stands = shop.fitting(town, m -> m.keySet().stream().allMatch(p -> town.has(p.getX(), p.getZ())));
					System.out.println("laboratorio " + v[n] + " a " + (stands == null || stands.isEmpty() ? "niente" : stands.keySet().iterator().next().toShortString()) + " " + town.raise(shop));
				}
				for (var thing : it.trapanimafia.provincia.orto.Lotti.diTutti(comune, now.day())) {
					System.out.println("orto " + thing.id() + " a " + thing.x() + "," + thing.z() + " " + (thing.x() >= x0 && thing.x() < x1 && thing.z() >= z0 && thing.z() < z1 ? town.raise(thing) : "fuori"));
				}
			} else if (v[0].equals("frutteto")) { // frutteto/comune/n/years: an orchard with all the trees there are, on the day
				var land = it.trapanimafia.provincia.podere.Appezzamento.di(v[1] + "/" + v[2]);
				System.out.println("frutteto a " + land.x() + "," + land.z());
				for (var thing : it.trapanimafia.provincia.podere.Campo.frutteto(land, now.day(), Integer.parseInt(v[3]))) {
					boolean raised = town.raise(thing);
					up += raised ? 1 : 0;
					if (!raised) {
						System.out.println("  non sta: " + thing.id());
					}
				}
				for (var thing : it.trapanimafia.provincia.podere.Campo.erbe(land, now.day())) {
					up += thing.x() >= x0 && thing.x() < x1 && thing.z() >= z0 && thing.z() < z1 && town.raise(thing) ? 1 : 0;
				}
			} else if (v[0].equals("cortile")) { // cortile/x/z: the garden of who has a home, in its planters
				int px = Integer.parseInt(v[1]), pz = Integer.parseInt(v[2]), py = it.trapanimafia.world.CityTerrain.groundY(px, pz) + 1;
				String[] beds = {"cassone_pomodori_4", "cassone_pomodori_3", "cassone_basilico_4", "cassone_terra", "cassone_zucchine_4", "cassone_melanzane_4", "cassone_lattuga_4", "cassone_erbacce"};
				up += town.raise(new it.trapanimafia.world.live.SetUps.SetUp("cortile", px, pz, 0, 24, () -> {
					var all = new it.trapanimafia.world.live.Pieces();
					for (int k = 0; k < beds.length; k++) {
						all.add(beds[k], px + k % 4, py, pz + k / 4 * 2, 0);
					}
					return all.add("cisterna_orto", px + 5, py, pz, 3).add("compostiera", px + 5, py, pz + 1, 3).add("capanno_orto", px + 5, py, pz + 2, 3).blocks();
				})) ? 1 : 0;
			} else if (v[0].equals("ricorrenze")) { // the supper in the square, the flags of the boats
				for (var a : it.trapanimafia.events.chiesa.Appuntamenti.di(now.day())) {
					for (var thing : it.trapanimafia.events.chiesa.Appuntamenti.allestimenti(a)) {
						System.out.println("ricorrenza " + thing.id() + " " + town.raise(thing));
					}
				}
			} else if (v[0].equals("vendesi")) { // the boards of the homes for sale in the city
				for (var f : it.trapanimafia.realestate.compra.Vendesi.fronti(city, now.day(), x0, z0, Math.max(x1 - x0, z1 - z0))) {
					var s = it.trapanimafia.realestate.compra.Vendesi.cartello(city, f, now.day());
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println("vendesi " + f.id() + " " + f.via() + " a " + s.x() + "," + s.z() + " verso " + f.verso() + " " + raised);
				}
			} else if (v[0].equals("portone")) { // the cabinet of the meters beside a door: portone/lot-ref-n/x/z/over
				String key = v[1].replace('-', '/');
				var f = it.trapanimafia.realestate.abitare.AlPortone.fronte(city, key, Integer.parseInt(v[2]), Integer.parseInt(v[3]));
				boolean raised = f != null && town.raise(it.trapanimafia.realestate.abitare.AlPortone.cose(f, v[4]));
				up += raised ? 1 : 0;
				System.out.println("portone " + key + " " + (f == null ? "niente" : f.via() + " verso " + f.verso()) + " " + raised);
			} else if (v[0].equals("banco")) { // the stall one has rented at the market of a town, with goods on it
				int[] my = it.trapanimafia.world.live.Mercati.di(v[1]).mio();
				up += town.raise(new it.trapanimafia.world.live.SetUps.SetUp("banco", my[0], my[2], 0, 24, () -> new it.trapanimafia.world.live.Pieces().add("banco_mio_pieno", my[0], my[1] + 1, my[2], my[3]).blocks())) ? 1 : 0;
			} else if (v[0].equals("festa")) { // the lights and the stands of the feast of the patron
				var rito = it.trapanimafia.events.processioni.Rito.paese(v[1]);
				var way = it.trapanimafia.events.processioni.Percorso.paese(v[1]);
				for (var s : it.trapanimafia.events.processioni.FestaPaese.allestimenti(rito, city, 28 + rito.paese.patrono().ciclo())) {
					if (s.x() < x0 || s.x() >= x1 || s.z() < z0 || s.z() >= z1) {
						continue;
					}
					var where = s.fitting(town, m -> true);
					System.out.println("festa " + s.id() + " " + town.raise(s) + " a " + (where == null || where.isEmpty() ? "-" : where.keySet().iterator().next()));
				}
				for (double w = 0; w < way.length(); w += 20) {
					System.out.printf(java.util.Locale.ROOT, "giro %.0f: %.1f,%.1f verso %.0f%n", w, way.point(w, 0)[0], way.point(w, 0)[1], way.yaw(w));
				}
			} else if (v[0].equals("partita")) { // the goals and the lines of the pitch of a town
				var pitch = it.trapanimafia.provincia.Partita.campo(v[1], city);
				for (var s : it.trapanimafia.provincia.Partita.allestimenti(v[1], pitch)) {
					up += town.raise(s) ? 1 : 0;
				}
				System.out.println("partita: " + pitch);
			} else if (v[0].equals("sagra")) { // the pot, the tables, the bandstand of the food feast
				for (var s : it.trapanimafia.provincia.Sagre.allestimenti(it.trapanimafia.provincia.Sagre.di(v[1]))) {
					var where = s.fitting(town, m -> true);
					System.out.println("sagra " + s.id() + " " + town.raise(s) + " a " + (where == null || where.isEmpty() ? "-" : where.keySet().iterator().next()));
				}
			} else if (v[0].equals("asta")) { // the crates of the fish auction
				var crates = it.trapanimafia.events.pesce.Banchine.cassette(v[1], now.day());
				System.out.println("asta " + v[1] + ": " + (crates == null ? "oggi no" : town.raise(crates)));
			} else if (v[0].equals("raccolta")) { // the bin of a day in the fields: raccolta/vino/x/z
				up += town.raise(it.trapanimafia.provincia.Raccolta.cassone(java.util.UUID.randomUUID(), v[1], Integer.parseInt(v[2]), Integer.parseInt(v[3]), now.hour())) ? 1 : 0;
			} else if (v[0].equals("cantina") || v[0].equals("frantoio") || v[0].equals("segheria")) { // the yard of the winery or of the mill, and the tractors in the queue
				var works = it.trapanimafia.provincia.Opificio.di(v[1], v[0]);
				for (var s : it.trapanimafia.provincia.Opifici.cortile(works, now.day())) {
					var where = s.fitting(town, m -> true);
					boolean raised = town.raise(s);
					up += raised ? 1 : 0;
					System.out.println(v[0] + " " + s.id() + " " + raised + " a " + (where == null || where.isEmpty() ? "-" : where.keySet().iterator().next()));
					if (v.length > 2 && raised && s.id().endsWith("segheria/4")) { // a slab to look at: segheria/custonaci/venata
						var slab = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("trapani_mafia", "cavalletto_lastra_" + v[2]));
						where.forEach((at, state) -> chunks.get(((long) (at.getX() >> 4) << 32) | ((at.getZ() >> 4) & 0xFFFFFFFFL)).setBlockState(at, it.trapanimafia.world.live.SetUps.come(slab, state), 0));
					}
				}
				for (var s : it.trapanimafia.provincia.Opifici.coda(now.day())) {
					if (Math.hypot(s.x() - works.x(), s.z() - works.z()) < 90) {
						System.out.println("sosta " + s);
					}
				}
			} else if (v[0].equals("scuola")) {
				var round = it.trapanimafia.provincia.ScuolaPlan.trova(v[1]);
				System.out.println("scuola di " + v[1] + ": bus " + round.scuola() + ", muri " + round.muri().stream().limit(3).toList() + ", fermate " + round.fermate());
				var sheet = it.trapanimafia.provincia.ScuolaInStrada.cosa(round);
				var where = sheet.fitting(town, m -> true);
				up += town.raise(sheet) ? 1 : 0;
				System.out.println("striscione a " + (where == null ? "nessun posto" : where.keySet()));
			} else {
				var quay = it.trapanimafia.core.provincia.Fermate.all().stream().filter(f -> f.comune().equals(v[1]) && f.mezzo() == it.trapanimafia.core.provincia.Fermate.Mezzo.NAVE).findFirst().orElseThrow();
				for (var s : it.trapanimafia.provincia.Isole.casse(v[1], quay.x(), quay.z())) {
					up += town.raise(s) ? 1 : 0;
				}
			}
		}
		String shut = System.getenv("TRAPANI_CHIUSURE");
		for (String one : shut == null || shut.isBlank() ? new String[0] : shut.split(";")) {
			String[] v = one.split("/");
			var p = it.trapanimafia.provincia.ChiusureInStrada.trova(it.trapanimafia.provincia.Tratte.of(v[0]), it.trapanimafia.provincia.Strade.Causa.valueOf(v[1]), Boolean.parseBoolean(v[2]), now.day());
			for (var s : it.trapanimafia.provincia.ChiusureInStrada.cose(p)) {
				up += town.raise(s) ? 1 : 0;
			}
			System.out.printf("%s a %.0f,%.0f, la strada va %.2f,%.2f, mezza %.1f, lato %d%n", one, p.x(), p.z(), p.point(0, 0)[2], p.point(0, 0)[3], p.half(), p.side());
		}
		// the lights on wheels of the road works, five seconds into their turns
		for (var s : it.trapanimafia.world.live.SensiAlternati.today(now.day())) {
			for (int way = 1; way >= -1; way -= 2) {
				long seconds = 5 - s.tratto().road() * 7L;
				for (int k = 0; k < 30; k++) {
					int[] foot = it.trapanimafia.world.live.SensiAlternati.lights(s, way).get(k / 3);
					net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(foot[0], it.trapanimafia.world.CityTerrain.streetY(foot[0], foot[1]) + 1 + k % 3, foot[1]);
					BlockState state = world.apply(at);
					if (state.getBlock() instanceof SemaforoBlock) {
						chunks.get(((long) (at.getX() >> 4) << 32) | ((at.getZ() >> 4) & 0xFFFFFFFFL)).setBlockState(at, state.setValue(SemaforoBlock.LUCE,
								it.trapanimafia.world.live.SensiAlternati.lamp(s, way, seconds) == it.trapanimafia.world.live.SensiAlternati.Luce.VERDE ? SemaforoBlock.Luce.VERDE : SemaforoBlock.Luce.ROSSO), 0);
					}
				}
			}
		}
		System.out.println("at " + asked + ": " + changed + " blocks changed, " + up + " things put up");
	}

	/** The goals of the pitches given back, on the pitches whose middle is in the place. */
	private static void pitches(CityRepository.Loaded city, Map<Long, ProtoChunk> chunks, int x0, int z0, int x1, int z1) {
		if (System.getenv("TRAPANI_CAMPETTI") == null) {
			return;
		}
		int goals = 0;
		for (var a : city.data().areas()) {
			if (a.kind() != it.trapanimafia.world.city.CityEnums.AreaKind.PITCH) {
				continue;
			}
			double[] m = a.shape().centroid();
			int mx = (int) Math.floor(m[0] / 10), mz = (int) Math.floor(m[1] / 10);
			if (mx < x0 || mx >= x1 || mz < z0 || mz >= z1) {
				continue;
			}
			var field = it.trapanimafia.world.live.Campetti.campo(city.data(), city.index(), mx, mz);
			if (field == null) {
				continue;
			}
			System.out.println("campetto " + field);
			for (var e : it.trapanimafia.world.live.Campetti.blocks(field, it.trapanimafia.world.CityTerrain::standY).entrySet()) {
				ProtoChunk chunk = chunks.get(((long) (e.getKey().getX() >> 4) << 32) | ((e.getKey().getZ() >> 4) & 0xFFFFFFFFL));
				if (chunk != null) {
					chunk.setBlockState(e.getKey(), e.getValue(), 0);
					goals++;
				}
			}
		}
		System.out.println("porte da calcetto: " + goals + " blocchi");
	}

	/** Furnishes the ground floors that have been given back to the town. */
	private static void given(CityRepository.Loaded city, Map<Long, ProtoChunk> chunks) throws Exception {
		String asked = System.getenv("TRAPANI_BENI");
		for (String one : asked == null || asked.isBlank() ? new String[0] : asked.split(";")) {
			String[] v = one.split(",");
			var bene = it.trapanimafia.world.live.Restituiti.of(city.data(), city.index(), Integer.parseInt(v[0]), Integer.parseInt(v[1]), it.trapanimafia.world.gen.interior.Trade.valueOf(v[2]));
			assertNotNull(bene, one);
			var plan = it.trapanimafia.world.live.Restituiti.plan(city.data(), city.index(), bene);
			// where one works and where one sits, for who wants to put somebody there (tools/preview_figure.py)
			StringBuilder people = new StringBuilder();
			plan.people().posts().forEach(q -> people.append("lavora ").append(q.x()).append(' ').append(q.y()).append(' ').append(q.z()).append(' ').append(q.yaw()).append('\n'));
			plan.people().guests().forEach(q -> people.append(q.seat() ? "siede " : "in piedi ").append(q.x()).append(' ').append(q.y()).append(' ').append(q.z()).append(' ').append(q.yaw()).append('\n'));
			Files.writeString(Path.of("build/anteprime-citta/bene_" + v[0] + "_" + v[1] + ".txt"), people.toString());
			for (var c : plan.cells()) {
				ProtoChunk chunk = chunks.get(((long) (c.x() >> 4) << 32) | ((c.z() >> 4) & 0xFFFFFFFFL));
				if (chunk != null) {
					chunk.setBlockState(new net.minecraft.core.BlockPos(c.x(), c.y(), c.z()), c.after() == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
							: net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, c.after(), false).blockState(), 0);
				}
			}
		}
	}

	/** What is for sale behind the panes of the shops on a morning when nobody has bought yet, as VetrinaRenderer lays it out. */
	private static com.google.gson.JsonArray goods(Map<Long, ProtoChunk> chunks) {
		com.google.gson.JsonArray all = new com.google.gson.JsonArray();
		for (ProtoChunk chunk : chunks.values()) {
			for (Map.Entry<net.minecraft.core.BlockPos, net.minecraft.nbt.CompoundTag> e : chunk.getBlockEntityNbts().entrySet()) {
				BlockState state = chunk.getBlockState(e.getKey());
				if (!e.getValue().getStringOr("id", "").equals(VetrinaEntity.ID)) {
					continue;
				}
				assertTrue(state.getBlock() instanceof VetrinaBlock, "goods on " + state + " at " + e.getKey());
				var offers = it.trapanimafia.economy.shop.ShopCatalog.offers(it.trapanimafia.world.city.CityEnums.PoiKind.valueOf(e.getValue().getStringOr(VetrinaEntity.KIND, "")));
				assertFalse(offers.isEmpty(), "a window with nothing to sell at " + e.getKey());
				com.google.gson.JsonObject o = new com.google.gson.JsonObject();
				o.addProperty("x", e.getKey().getX());
				o.addProperty("y", e.getKey().getY());
				o.addProperty("z", e.getKey().getZ());
				o.addProperty("facing", state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getSerializedName());
				com.google.gson.JsonArray shelves = new com.google.gson.JsonArray();
				for (int k = 0; k < 2; k++) {
					var offer = offers.get(it.trapanimafia.usi.Scaffale.thing(e.getValue().getIntOr(VetrinaEntity.PLACE, 0), k, offers.size()));
					com.google.gson.JsonObject shelf = new com.google.gson.JsonObject();
					shelf.addProperty("item", offer.itemId());
					shelf.addProperty("copies", it.trapanimafia.usi.Scaffale.shown(offer.dailyStock(), offer.dailyStock()));
					shelf.addProperty("price", it.trapanimafia.economy.Money.format(offer.priceCents()));
					shelves.add(shelf);
				}
				o.add("shelves", shelves);
				all.add(o);
			}
		}
		return all;
	}

	/** The portals of the palaces, for the tool that draws them: which, where their foot is, how they are turned. */
	private static com.google.gson.JsonArray portals(Map<Long, ProtoChunk> chunks) {
		com.google.gson.JsonArray all = new com.google.gson.JsonArray();
		for (ProtoChunk chunk : chunks.values()) {
			for (Map.Entry<net.minecraft.core.BlockPos, net.minecraft.nbt.CompoundTag> e : chunk.getBlockEntityNbts().entrySet()) {
				net.minecraft.nbt.CompoundTag tag = e.getValue();
				if (!tag.contains("gradi")) {
					continue;
				}
				com.google.gson.JsonObject o = new com.google.gson.JsonObject();
				o.addProperty("what", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(e.getKey()).getBlock()).getPath());
				o.addProperty("x", e.getKey().getX() + tag.getFloatOr("dx", 0));
				o.addProperty("y", e.getKey().getY() + tag.getFloatOr("dy", 0));
				o.addProperty("z", e.getKey().getZ() + tag.getFloatOr("dz", 0));
				o.addProperty("degrees", tag.getFloatOr("gradi", 0));
				all.add(o);
			}
		}
		return all;
	}

	/** The words on the boards, the plaques and the poles, for the tool that draws them: where, on what, how. */
	private static com.google.gson.JsonArray words(Map<Long, ProtoChunk> chunks) {
		com.google.gson.JsonArray all = new com.google.gson.JsonArray();
		for (ProtoChunk chunk : chunks.values()) {
			for (Map.Entry<net.minecraft.core.BlockPos, net.minecraft.nbt.CompoundTag> e : chunk.getBlockEntityNbts().entrySet()) {
				BlockState state = chunk.getBlockState(e.getKey());
				if (!e.getValue().getStringOr("id", "").equals(ScrittaEntity.ID)) {
					continue;
				}
				assertTrue(state.getBlock() instanceof Scritto piece && piece.written(state), "words on " + state + " at " + e.getKey());
				Scritto.Strip s = ((Scritto) state.getBlock()).strip();
				com.google.gson.JsonObject o = new com.google.gson.JsonObject();
				o.addProperty("x", e.getKey().getX());
				o.addProperty("y", e.getKey().getY());
				o.addProperty("z", e.getKey().getZ());
				o.addProperty("facing", state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getSerializedName());
				com.google.gson.JsonArray strip = new com.google.gson.JsonArray();
				for (double v : new double[] {s.x(), s.y(), s.z(), s.wide(), s.high(), Double.isNaN(s.back()) ? -1 : s.back()}) {
					strip.add(v);
				}
				o.add("strip", strip);
				com.google.gson.JsonArray lines = new com.google.gson.JsonArray();
				e.getValue().getListOrEmpty(ScrittaEntity.LINES).forEach(l -> lines.add(l.asString().orElse("")));
				o.add("lines", lines);
				int ink = e.getValue().getIntOr(ScrittaEntity.INK, 0);
				o.addProperty("ink", ink == 0 ? s.ink() : ink);
				String font = e.getValue().getStringOr(ScrittaEntity.FONT, "");
				o.addProperty("font", font.isEmpty() ? s.font() : font);
				int length = 1;
				if (state.getBlock() instanceof InsegnaBlock) {
					net.minecraft.core.Direction right = state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getClockWise();
					BlockState here = state;
					while (!here.getValue(InsegnaBlock.EST) && length < InsegnaBlock.LONGEST) {
						net.minecraft.core.BlockPos at = e.getKey().relative(right, length);
						ProtoChunk there = chunks.get(((long) (at.getX() >> 4) << 32) | ((at.getZ() >> 4) & 0xFFFFFFFFL));
						if (there == null) {
							break;
						}
						here = there.getBlockState(at);
						if (here.getBlock() != state.getBlock()) {
							System.out.println("a board cut short at " + at + ": " + here); // the house next door has something there
							break;
						}
						length++;
					}
				}
				o.addProperty("length", length);
				o.addProperty("lit", state.hasProperty(InsegnaBlock.LIT) && state.getValue(InsegnaBlock.LIT));
				all.add(o);
			}
		}
		return all;
	}

	/** The ground a great fire has left, for the pictures of the days after. */
	private static it.trapanimafia.provincia.fuoco.Catasto.Area burnt;

	private static it.trapanimafia.provincia.fuoco.Catasto.Area area(it.trapanimafia.provincia.fuoco.Incendio f, long day) {
		double[] heart = f.cuore();
		double most = 0;
		for (int i = 0; i < f.state.length; i++) {
			if (f.state[i] == it.trapanimafia.provincia.fuoco.Incendio.BRUCIATA) {
				double[] m = f.middle(i);
				most = Math.max(most, Math.hypot(m[0] - heart[0], m[1] - heart[1]));
			}
		}
		int[] by = it.trapanimafia.provincia.fuoco.DopoIncendio.strada((int) heart[0], (int) heart[1], (int) most);
		return new it.trapanimafia.provincia.fuoco.Catasto.Area(1, f.comune, "", (int) heart[0], (int) heart[1], (int) most, by[0], by[1], by[2], f.ox, f.oz, day, 15, f.ettari(), 4, true);
	}

	/** The cells of a fire, for tools/preview_strada.py. */
	private static String celle(it.trapanimafia.provincia.fuoco.Incendio fire) {
		com.google.gson.JsonObject o = new com.google.gson.JsonObject();
		o.addProperty("x0", fire.x0);
		o.addProperty("z0", fire.z0);
		o.addProperty("wx", fire.wx());
		o.addProperty("wz", fire.wz());
		com.google.gson.JsonArray cells = new com.google.gson.JsonArray();
		for (byte b : fire.state) {
			cells.add(b);
		}
		o.add("cells", cells);
		return o.toString();
	}

	@Test
	void buildsTheStreets() throws Exception {
		it.trapanimafia.provincia.Allagamenti.attesa = true;
		CityRepository.Loaded city = CityRepository.get();
		assertNotNull(city, "city data");
		String asked = System.getenv("TRAPANI_ANTEPRIMA");
		Path dir = Path.of("build/anteprime-citta");
		Files.createDirectories(dir);
		// the cycle lane of the traffic plan on the avenue (phase 19 [UL-46])
		it.trapanimafia.world.signals.Righe.cycle = System.getenv("TRAPANI_CICLABILE") != null;
		if (System.getenv("TRAPANI_PIEGHE") != null) {
			it.trapanimafia.world.gen.Linea.dove(it.trapanimafia.world.gen.Linea.Dove.TUTTO);
		}
		String hour = System.getenv("TRAPANI_ORA");
		if (hour != null && hour.contains(":")) {
			it.trapanimafia.world.Colture.day(Long.parseLong(hour.split(":")[0])); // the fields in their month
			if (System.getenv("TRAPANI_PIOGGIA") != null) { // so many millimetres of rain that day
				it.trapanimafia.core.provincia.Tempo.forza(Long.parseLong(hour.split(":")[0]), Integer.parseInt(System.getenv("TRAPANI_PIOGGIA")));
			}
		}
		for (String place : (asked == null || asked.isBlank() ? PLACES : asked).split(";")) {
			String[] named = place.split(":"), at = named[1].split(",");
			it.trapanimafia.provincia.fuoco.Incendio fire = null;
			boolean great = named[1].startsWith("grande"); // "name:grande,wood,steps,half the side,posto|fronte|dopo": a great fire seen from its command post, from its first front, or some days later from the road
			if (great) {
				var wood = it.trapanimafia.provincia.fuoco.Bosco.di(at[1]);
				long day = Long.parseLong(hour.split(":")[0]);
				double[] wind = it.trapanimafia.provincia.fuoco.Rischio.vento(day);
				var camp = it.trapanimafia.provincia.fuoco.GrandeIncendio.campo(CityRepository.at(wood.x(), wood.z()), wood, 3, wind[0], wind[1], 7);
				int half = Integer.parseInt(at[3]);
				int[] from = camp.inneschi().getFirst();
				fire = it.trapanimafia.provincia.fuoco.Terreno.prepara(1, wood.comune(), from[0], from[1], day, 50, it.trapanimafia.provincia.fuoco.GrandeIncendio.FORTE);
				fire.accendi(fire.cell(from[0], from[1]));
				for (int k = 0; k < Integer.parseInt(at[2]) && !fire.finito(); k++) {
					fire.passo(false);
				}
				double[] mid = at[4].equals("posto") ? new double[] {camp.x(), camp.z()} : fire.testa();
				if (at[4].equals("dopo") || at[4].equals("paletti") || at[4].equals("indagine")) {
					while (!fire.finito()) {
						fire.passo(false);
					}
					burnt = area(fire, day);
					int[] stake = it.trapanimafia.provincia.fuoco.DopoIncendio.paletti(burnt).get(5);
					mid = at[4].equals("paletti") ? new double[] {stake[0], stake[1]} : at[4].equals("indagine") ? new double[] {burnt.ox(), burnt.oz()} : new double[] {burnt.px(), burnt.pz()};
				}
				System.out.printf("bosco %s: posto %d,%d verso %d, mezzi %s, vedetta %d,%d, testa %.0f,%.0f%n", wood.id(), camp.x(), camp.z(), camp.way(), camp.mezzi().stream().map(java.util.Arrays::toString).toList(), camp.vedetta()[0], camp.vedetta()[1], fire.testa()[0], fire.testa()[1]);
				if (burnt != null) {
					System.out.println("bosco dopo: cartello " + burnt.px() + "," + burnt.pz() + " verso " + burnt.way() + " inizio " + burnt.ox() + "," + burnt.oz() + " raggio " + burnt.raggio() + " paletti " + it.trapanimafia.provincia.fuoco.DopoIncendio.paletti(burnt).stream().map(java.util.Arrays::toString).toList());
				}
				at = new String[] {String.valueOf((int) mid[0] - half), String.valueOf((int) mid[1] - half), String.valueOf((int) mid[0] + half), String.valueOf((int) mid[1] + half)};
				Files.writeString(dir.resolve(named[0] + "-fuoco.json"), celle(fire));
			}
			if (named[1].startsWith("fuoco")) { // "name:fuoco,town,seed,steps,half the side": a fire of the country after so many steps, on the day of TRAPANI_ORA
				int seed = Integer.parseInt(at[2]), half = Integer.parseInt(at[4]);
				long day = Long.parseLong(hour.split(":")[0]);
				int[] where = it.trapanimafia.provincia.fuoco.Terreno.luogo(it.trapanimafia.core.provincia.Comuni.of(at[1]), new java.util.SplittableRandom(seed), 0, 0, 0);
				fire = it.trapanimafia.provincia.fuoco.Terreno.prepara(1, at[1], where[0], where[1], day, seed);
				fire.accendi(fire.cell(where[0], where[1]));
				for (int k = 0; k < Integer.parseInt(at[3]) && !fire.finito(); k++) {
					fire.passo(false);
				}
				double[] head = fire.testa();
				at = new String[] {String.valueOf((int) head[0] - half), String.valueOf((int) head[1] - half), String.valueOf((int) head[0] + half), String.valueOf((int) head[1] + half)};
				Files.writeString(dir.resolve(named[0] + "-fuoco.json"), celle(fire));
				System.out.printf("fuoco %s: comincia a %d,%d, testa a %.0f,%.0f, vento %.2f,%.2f, accese %d, bruciate %d%n", named[0], where[0], where[1], head[0], head[1], fire.wx(), fire.wz(), fire.accese(), fire.bruciate());
			}
			int x0 = Integer.parseInt(at[0]), z0 = Integer.parseInt(at[1]), x1 = Integer.parseInt(at[2]), z1 = Integer.parseInt(at[3]);
			city = java.util.Objects.requireNonNullElse(CityRepository.over(x0, z0, x1, z1), CityRepository.get());
			long t0 = System.nanoTime();
			Map<Long, ProtoChunk> chunks = new HashMap<>();
			int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
			for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
				for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
					ProtoChunk chunk = chunk(new ChunkPos(cx, cz));
					int bx = cx << 4, bz = cz << 4;
					CityChunkBuilder.build(chunk, CityRepository.over(bx - 4, bz - 4, bx + 19, bz + 19));
					assertEquals(heights(chunk), gameHeights(chunk), "height maps of the chunk " + cx + "," + cz);
					chunks.put(((long) cx << 32) | (cz & 0xFFFFFFFFL), chunk);
				}
			}
			double ms = (System.nanoTime() - t0) / 1e6 / chunks.size();
			live(city, chunks, x0, z0, x1, z1);
			given(city, chunks);
			pitches(city, chunks, x0, z0, x1, z1);
			net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
			for (int z = z0; z < z1; z++) {
				for (int x = x0; x < x1; x++) {
					ProtoChunk chunk = chunks.get(((long) (x >> 4) << 32) | ((z >> 4) & 0xFFFFFFFFL));
					int top = 895;
					while (top > 40 && chunk.getBlockState(p.set(x, top, z)).isAir()) {
						top--;
					}
					high = Math.max(high, top);
					low = Math.min(low, it.trapanimafia.world.CityTerrain.groundY(x, z) - 3);
				}
			}
			low = Math.max(low, 55);
			Map<BlockState, Integer> palette = new LinkedHashMap<>();
			palette.put(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 0);
			Files.createDirectories(dir.resolve(named[0] + ".bin.gz").getParent());
			try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(new java.util.zip.GZIPOutputStream(
					Files.newOutputStream(dir.resolve(named[0] + ".bin.gz")))))) {
				for (int v : new int[] {x0, low, z0, x1 - x0, high - low + 1, z1 - z0}) {
					out.writeInt(v);
				}
				for (int y = low; y <= high; y++) {
					for (int z = z0; z < z1; z++) {
						for (int x = x0; x < x1; x++) {
							BlockState state = chunks.get(((long) (x >> 4) << 32) | ((z >> 4) & 0xFFFFFFFFL)).getBlockState(p.set(x, y, z));
							out.writeShort(palette.computeIfAbsent(state, s -> palette.size()));
						}
					}
				}
			}
			StringBuilder names = new StringBuilder();
			for (BlockState state : palette.keySet()) {
				names.append(net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(state)).append('\n');
			}
			Files.writeString(dir.resolve(named[0] + ".blocchi.txt"), names);
			Files.writeString(dir.resolve(named[0] + ".scritte.json"), words(chunks).toString());
			Files.writeString(dir.resolve(named[0] + ".vetrine.json"), goods(chunks).toString());
			Files.writeString(dir.resolve(named[0] + ".portali.json"), portals(chunks).toString());
			if (System.getenv("TRAPANI_PIEGHE") != null) { // the walls that run askew, as the game draws them on their true line (phase 32-bis)
				Files.writeString(dir.resolve(named[0] + ".pieghe.json"), pieghe(new Town(chunks), chunks.values(), low, high));
				Files.writeString(dir.resolve(named[0] + ".pendii.json"), pendii(new Town(chunks), chunks.values(), low, high));
			}
			System.out.printf("anteprima %s: %d chunks, %.1f ms each, %d kinds of block, from %d to %d%n", named[0], chunks.size(), ms, palette.size(), low, high);
			assertEquals(0, palette.keySet().stream().filter(s -> s.is(net.minecraft.world.level.block.Blocks.STRUCTURE_VOID)).count());
		}
	}
}
