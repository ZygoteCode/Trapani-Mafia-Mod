package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StradaBlock;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The potholes in the game (phase 19 [UL-20]): near the players, on the streets BucheStradali picks for this cycle, the asphalt opens on its day — a
 * block a little lower, broken, at a point of the lane; whoever drives over it hears the thud of the wheel; whoever tells a vigile has it patched two days
 * later; on its day the crew lays the hot asphalt and the patch stays darker.
 */
final class Buche implements DialogueOptions.Provider {
	/** A pothole opened: where, its street and its index, the day, the day it was told, the height of the asphalt it broke. */
	record Buca(long pos, int road, String street, long day, long told, int height) {
		static final Codec<Buca> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("pos").forGetter(Buca::pos),
				Codec.INT.fieldOf("road").forGetter(Buca::road),
				Codec.STRING.optionalFieldOf("street", "").forGetter(Buca::street),
				Codec.LONG.fieldOf("day").forGetter(Buca::day),
				Codec.LONG.optionalFieldOf("told", Long.MIN_VALUE).forGetter(Buca::told),
				Codec.INT.optionalFieldOf("height", 3).forGetter(Buca::height)
		).apply(i, Buca::new));

		Buca told(long d) {
			return new Buca(pos, road, street, day, d, height);
		}
	}

	record Data(List<Buca> open, List<Long> done) {
		static final Data NONE = new Data(List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Buca.CODEC.listOf().optionalFieldOf("open", List.of()).forGetter(Data::open),
				Codec.LONG.listOf().optionalFieldOf("done", List.of()).forGetter(Data::done)
		).apply(i, Data::new));
	}

	static final int NEAR = 48;
	private static final Map<UUID, Long> THUD = new HashMap<>();
	private static volatile Data now = Data.NONE;

	private Buche() {
	}

	static void register() {
		DialogueOptions.register(new Buche());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 10 == 3) {
				thud(level);
			}
			if (level.getGameTime() % 200 == 83) {
				tick(level);
			}
		});
	}

	private static Data data(ServerLevel city) {
		Data d = city.getServer().overworld().getAttachedOrElse(CivicFeature.BUCHE, Data.NONE);
		now = d;
		return d;
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(CivicFeature.BUCHE, d);
		now = d;
	}

	/** The point of a street a fraction along its line, a block and a half to the right of its middle. */
	private static int[] point(Road r, double along) {
		Polyline2 l = r.line();
		double total = 0;
		for (int i = 1; i < l.size(); i++) {
			total += Math.hypot(l.x(i) - l.x(i - 1), l.z(i) - l.z(i - 1)) / 10.0;
		}
		double goal = total * along, gone = 0;
		for (int i = 1; i < l.size(); i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0, len = Math.hypot(bx - ax, bz - az);
			if (gone + len >= goal && len > 1e-6) {
				double t = (goal - gone) / len, ux = (bx - ax) / len, uz = (bz - az) / len;
				return new int[] {(int) Math.floor(ax + (bx - ax) * t - uz * 1.5), (int) Math.floor(az + (bz - az) * t + ux * 1.5)};
			}
			gone += len;
		}
		return new int[] {l.x(0) / 10, l.z(0) / 10};
	}

	private static void tick(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		Data d = data(city);
		List<Buca> open = new ArrayList<>(d.open());
		List<Long> done = new ArrayList<>(d.done());
		boolean changed = false;
		// new potholes on the streets near the players, on their day
		for (ServerPlayer p : city.players()) {
			for (int k = 0; k < data.data().roads().size(); k++) {
				Road r = data.data().roads().get(k);
				Polyline2 l = r.line();
				if (!r.kind().carriesCars() || l.maxX / 10 < p.getX() - NEAR || l.minX / 10 > p.getX() + NEAR || l.maxZ / 10 < p.getZ() - NEAR || l.minZ / 10 > p.getZ() + NEAR
						|| !BucheStradali.has(k, day) || BucheStradali.opens(k, day) > day) {
					continue;
				}
				long key = (long) k << 20 | Math.floorDiv(day, CityCalendar.CYCLE);
				final int road = k;
				if (done.contains(key) || open.stream().anyMatch(b -> b.road() == road && b.day() >= day - CityCalendar.CYCLE)) {
					continue;
				}
				int[] at = point(r, BucheStradali.along(k, day));
				if (city.getChunkSource().getChunkNow(at[0] >> 4, at[1] >> 4) == null) {
					continue;
				}
				BlockPos top = surface(city, at[0], at[1]);
				if (top == null) {
					continue;
				}
				int height = city.getBlockState(top).getValue(StradaBlock.ALTEZZA);
				city.setBlock(top, Materiali.ASFALTO_BUCA.defaultBlockState().setValue(StradaBlock.ALTEZZA, Math.max(0, height - 1)), Block.UPDATE_ALL);
				open.add(new Buca(top.asLong(), k, r.name() < 0 ? "" : data.data().string(r.name()), day, Long.MIN_VALUE, height));
				done.add(key);
				changed = true;
			}
		}
		// the patch, on its day, when the place is there
		for (int i = open.size() - 1; i >= 0; i--) {
			Buca b = open.get(i);
			BlockPos at = BlockPos.of(b.pos());
			if (BucheStradali.patched(b.road(), b.day(), b.told()) <= day && city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null) {
				if (city.getBlockState(at).is(Materiali.ASFALTO_BUCA)) {
					city.setBlock(at, Materiali.ASFALTO_RATTOPPO.defaultBlockState().setValue(StradaBlock.ALTEZZA, b.height()), Block.UPDATE_ALL);
				}
				open.remove(i);
				changed = true;
			}
		}
		if (done.size() > 4000) {
			done.subList(0, done.size() - 4000).clear();
		}
		if (changed) {
			save(city, new Data(List.copyOf(open), List.copyOf(done)));
		}
	}

	/** The asphalt on top of a column, or null where the street is of something else. */
	private static BlockPos surface(ServerLevel city, int x, int z) {
		for (int y = 80; y > 50; y--) {
			BlockState s = city.getBlockState(new BlockPos(x, y, z));
			if (s.is(Materiali.ASFALTO)) {
				return new BlockPos(x, y, z);
			}
			if (!s.isAir() && !s.is(Materiali.ASFALTO)) {
				if (s.getBlock() instanceof StradaBlock || s.isSolid()) {
					return null;
				}
			}
		}
		return null;
	}

	/** Who drives over a pothole hears the thud of the wheel. */
	private static void thud(ServerLevel city) {
		if (now.open().isEmpty()) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v) || city.getGameTime() - THUD.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < 60) {
				continue;
			}
			for (Buca b : now.open()) {
				BlockPos at = BlockPos.of(b.pos());
				if (Math.abs(at.getX() + 0.5 - v.getX()) < 1.1 && Math.abs(at.getZ() + 0.5 - v.getZ()) < 1.1) {
					THUD.put(p.getUUID(), city.getGameTime());
					city.playSound(null, at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.5f, 0.6f);
					p.sendOverlayMessage(Component.translatable("trapani_mafia.buche.tonfo").withStyle(ChatFormatting.GOLD));
					break;
				}
			}
		}
	}

	/** The potholes open now, as far as the town knows (for the road crew, SquadraStrade). */
	static List<Buca> open(ServerLevel city) {
		return data(city).open();
	}

	/** Mended before its day by the crew: the patch at the height of the asphalt it broke; false where it is no longer open. */
	static boolean patch(ServerLevel city, long pos) {
		Data d = data(city);
		for (Buca b : d.open()) {
			if (b.pos() == pos) {
				BlockPos at = BlockPos.of(pos);
				if (city.getBlockState(at).is(Materiali.ASFALTO_BUCA) || city.getBlockState(at).is(Materiali.ASFALTO_RATTOPPO)) {
					city.setBlock(at, Materiali.ASFALTO_RATTOPPO.defaultBlockState().setValue(StradaBlock.ALTEZZA, b.height()), Block.UPDATE_ALL);
				}
				List<Buca> open = new ArrayList<>(d.open());
				open.remove(b);
				save(city, new Data(List.copyOf(open), d.done()));
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ telling a vigile

	private static Buca untold(ServerPlayer p) {
		for (Buca b : now.open()) {
			BlockPos at = BlockPos.of(b.pos());
			if (b.told() == Long.MIN_VALUE && Math.hypot(at.getX() - p.getX(), at.getZ() - p.getZ()) < 400) {
				return b;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Buca b = r.profession() == Profession.VIGILE ? untold(p) : null;
		if (b != null) {
			out.add(new DialogueOptions.Option("buca_segnala", Component.translatable("trapani_mafia.buche.segnala", b.street().isEmpty() ? "Trapani" : b.street()), 57));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"buca_segnala".equals(id)) {
			return null;
		}
		Buca b = untold(p);
		if (b == null) {
			return null;
		}
		ServerLevel city = (ServerLevel) p.level();
		long day = CityCalendar.day(city.getOverworldClockTime());
		List<Buca> open = new ArrayList<>(data(city).open());
		open.set(open.indexOf(b), b.told(day));
		save(city, new Data(List.copyOf(open), data(city).done()));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		String key = "trapani_mafia.buche.risposta";
		String ital = ModLang.text("it_it", key), eng = ModLang.text("en_us", key), sic = ModLang.text("scn_it", key);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
