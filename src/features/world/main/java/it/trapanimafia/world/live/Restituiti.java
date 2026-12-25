package it.trapanimafia.world.live;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The ground floors that the town has been given back (I-88…I-90): a property confiscated from an organisation becomes a place for homework, a library, a club, and its rooms with it. The house
 * stays the same, its fronts, its doors, its stairs: only the rooms of the ground storey are cut and furnished again, as the generator would have done had it been so from the beginning
 * ({@link House#turned}). What a player has built there is left as it is. Who is given what is said by the feature of the confiscations.
 */
public final class Restituiti {
	/** A ground floor with its new use: the lot of its door. */
	public record Bene(int building, int lot, int doorX, int doorZ, Trade trade) {
		String key() {
			return building + ":" + lot + ":" + trade.name();
		}
	}

	/** A cell that changes: as the generator made it, and as it is to be; a null is air. */
	public record Cella(int x, int y, int z, String before, String after) {
	}

	/** What changes in the rooms, and who has a place in them now. */
	public record Piano(List<Cella> cells, Premises.Place people) {
	}

	private static final class Saved {
		/** Those that have been furnished: once and for all. */
		static final AttachmentType<List<String>> DONE = AttachmentRegistry.create(TrapaniIds.id("restituiti"), b -> b.persistent(Codec.STRING.listOf()));
	}

	/** How near a player must be for the rooms to be done: near enough to come and see. */
	private static final double NEAR = 90;

	private static volatile List<Bene> given = List.of();
	private static final Map<String, CompletableFuture<Piano>> PLANS = new HashMap<>();

	private Restituiti() {
	}

	public static void init() {
		Saved.DONE.identifier();
		Premises.open(Restituiti::people);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 13 && !given.isEmpty()) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			given = List.of();
			PLANS.clear();
		});
	}

	/** The ground floors that are the town's now: all of them, every time one is added. Server thread. */
	public static void set(List<Bene> all) {
		if (!all.equals(given)) {
			given = List.copyOf(all);
		}
	}

	public static List<Bene> all() {
		return given;
	}

	/** What is done on the ground floor of a lot that was given back, or null. */
	public static Trade at(int building, int lot) {
		for (Bene b : given) {
			if (b.building == building && b.lot == lot) {
				return b.trade;
			}
		}
		return null;
	}

	/** The lot whose door is at a column, as a property with a use; null where there is none. Pure. */
	public static Bene of(CityData data, CityIndex index, int doorX, int doorZ, Trade trade) {
		for (int b : index.buildings(doorX, doorZ, doorX, doorZ)) {
			Building bd = data.buildings().get(b);
			for (int li = 0; li < bd.lots().size(); li++) {
				Lot l = bd.lots().get(li);
				if (l.doorX() == doorX && l.doorZ() == doorZ) {
					return new Bene(b, li, doorX, doorZ, trade);
				}
			}
		}
		return null;
	}

	/** What is to change for a property to have its new rooms. Pure, whatever the thread. */
	public static Piano plan(CityData data, CityIndex index, Bene b) {
		House house = Houses.of(data, index, b.building);
		if (house == null) {
			return new Piano(List.of(), Premises.NOWHERE);
		}
		Interior[] before = house.lot(b.lot).inside(), after = house.turned(b.lot, b.trade);
		int ground = CityTerrain.lotY(data, index, b.building, b.lot);
		List<Cella> cells = new ArrayList<>();
		List<Premises.Spot> posts = new ArrayList<>(), guests = new ArrayList<>();
		for (int k = 0; k < before.length; k++) {
			Interior was = before[k], is = after[k];
			int top = was.plot.floors.length > 1 ? was.plot.floors[1] - 1 : was.plot.height - 1;
			for (int z = was.plot.z0; z < was.plot.z0 + was.plot.h; z++) {
				for (int x = was.plot.x0; x < was.plot.x0 + was.plot.w; x++) {
					if (!was.plot.room(x, z)) {
						continue;
					}
					int column = was.column(x, z);
					for (int y = 0; y <= top; y++) {
						String old = was.blocks.get(column, y), now = is.blocks.get(column, y);
						if (!java.util.Objects.equals(old, now) && !stuff(old) && !stuff(now)) {
							cells.add(new Cella(x, ground + y, z, old, now));
						}
					}
				}
			}
			for (int[] p : is.posts) {
				if (p[3] == 0) {
					posts.add(new Premises.Spot(p[0], ground + 1, p[1], p[2], false));
				}
			}
			for (int[] p : is.customers) {
				if (p[4] == 0) {
					guests.add(new Premises.Spot(p[0], ground + 1, p[1], p[2], p[3] == 1));
				}
			}
		}
		return new Piano(List.copyOf(cells), new Premises.Place(0, List.copyOf(posts), List.copyOf(guests)));
	}

	/** The stuffs of the house that only the generator knows ("@wall"). */
	private static boolean stuff(String name) {
		return name != null && name.startsWith("@");
	}

	private static Piano plan(Bene b) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		CompletableFuture<Piano> plan = PLANS.computeIfAbsent(b.key(), k -> CompletableFuture.supplyAsync(() -> plan(city.data(), city.index(), b), Util.backgroundExecutor()).exceptionally(error -> {
			TrapaniMafiaMod.LOGGER.error("Il bene restituito {} non si arreda", b, error);
			return new Piano(List.of(), Premises.NOWHERE);
		}));
		return plan.isDone() ? plan.join() : null;
	}

	/** Who works there and who goes there, for the citizens: the place is known by its door. */
	private static Premises.Place people(int x, int z) {
		for (Bene b : given) {
			if (b.doorX == x && b.doorZ == z) {
				Piano plan = plan(b);
				return plan == null || plan.people.empty() ? null : plan.people;
			}
		}
		return null;
	}

	private static void tick(ServerLevel city) {
		List<String> done = city.getAttachedOrElse(Saved.DONE, List.of());
		for (Bene b : given) {
			if (done.contains(b.key()) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - b.doorX, p.getZ() - b.doorZ) < NEAR)) {
				continue;
			}
			Piano plan = plan(b);
			if (plan == null || plan.cells.stream().anyMatch(c -> city.getChunkSource().getChunkNow(c.x >> 4, c.z >> 4) == null)) {
				continue;
			}
			int changed = furnish(city, plan);
			List<String> more = new ArrayList<>(done);
			more.add(b.key());
			city.setAttached(Saved.DONE, List.copyOf(more));
			TrapaniMafiaMod.LOGGER.info("Bene restituito arredato: {} in {},{} ({} blocchi)", b.trade, b.doorX, b.doorZ, changed);
			return; // one at a time
		}
	}

	/** Whether all the rooms of a plan can be looked at now. */
	public static boolean vicino(ServerLevel city, Piano plan) {
		return plan.cells.stream().noneMatch(c -> city.getChunkSource().getChunkNow(c.x >> 4, c.z >> 4) == null);
	}

	/** The rooms as they were before: for who gives them back (the offices of the enterprises, phase 25 [IT-38]). */
	public static int riporta(ServerLevel city, Piano plan) {
		return furnish(city, new Piano(plan.cells.stream().map(c -> new Cella(c.x, c.y, c.z, c.after, c.before)).toList(), plan.people));
	}

	/** Empties the rooms of what the generator had put there, and furnishes them again; what is no longer as it was is somebody's, and stays. */
	public static int furnish(ServerLevel city, Piano plan) {
		int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
		List<Cella> ours = new ArrayList<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (Cella c : plan.cells) {
			BlockState now = city.getBlockState(at.set(c.x, c.y, c.z)), was = state(c.before);
			if (now.is(was.getBlock()) || now.isAir() && was.isAir()) {
				ours.add(c);
			}
		}
		for (Cella c : ours) {
			if (c.before != null) {
				city.setBlock(at.set(c.x, c.y, c.z), Blocks.AIR.defaultBlockState(), flags);
			}
		}
		for (Cella c : ours) {
			if (c.after != null) {
				city.setBlock(at.set(c.x, c.y, c.z), state(c.after), flags);
			}
		}
		return ours.size();
	}

	/** The block of a name as the plans write it; a null is air. */
	public static BlockState stato(String name) {
		return state(name);
	}

	private static BlockState state(String name) {
		if (name == null) {
			return Blocks.AIR.defaultBlockState();
		}
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, name, false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException("no block " + name, e);
		}
	}
}
