package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Mourning, with respect (phase 11 [24]; docs/studi/CULTURA_SICILIANA.md, 5 and 7.24). Once a cycle, on the 21st day, the oldest person of the town, if past
 * eighty-eight, dies in their sleep. The notices go up on the walls by their door, with the black band; the next morning at ten the funeral in the nearest church,
 * the bell tolling, the family and the neighbours; for three days the family stays at home and receives the <i>cunsolo</i>, the food the neighbours bring so
 * that the house of the dead does not have to cook. The player may bring it too, any food in the hand. No joke, no music, nothing to win.
 */
public final class Lutto implements DialogueOptions.Provider {
	static final int DAY = 21, MOURNING = 3, OLDEST = 85;
	static final double FUNERAL_FROM = 9.75, FUNERAL_TO = 11;
	/** The wake at home the evening before, the goodbyes in the churchyard afterwards, and the mass a while later, that in the real year is of the thirtieth day (phase 23 [CC-7]). */
	static final double WAKE_FROM = 19, WAKE_TO = 21.5, GOODBYE = 11.6;
	static final int REMEMBERED = 7;

	/** The register: who died and when, the notices on the walls, who brought the cunsolo. */
	record Data(String deceased, long day, List<Long> notices, List<String> consoled) {
		static final Data NONE = new Data("", Long.MIN_VALUE, List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.optionalFieldOf("deceased", "").forGetter(Data::deceased),
				Codec.LONG.optionalFieldOf("day", Long.MIN_VALUE).forGetter(Data::day),
				Codec.LONG.listOf().optionalFieldOf("notices", List.of()).forGetter(Data::notices),
				Codec.STRING.listOf().optionalFieldOf("consoled", List.of()).forGetter(Data::consoled)
		).apply(i, Data::new));

		boolean mourning(long today) {
			return !deceased.isEmpty() && today >= day && today <= day + MOURNING;
		}
	}

	private static volatile Data now = Data.NONE;

	static void register() {
		DialogueOptions.register(new Lutto());
		Programme.register(Lutto::duty);
		it.trapanimafia.world.live.SetUps.register(Lutto::corone);
		NewsDesk.addSpecial(day -> now.day() == day && !now.deceased().isEmpty() ? "trapani_mafia.news.special.lutto" : null);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	/** Somebody dear to a player has died in the night (the register of the town, {@link it.trapanimafia.events.vita.Vita}): they are mourned as the oldest is, when nobody else is. */
	public static boolean piange(ServerLevel city, Resident r, long day) {
		Data d = data(city);
		if (!d.deceased().isEmpty() && day <= d.day() + REMEMBERED || !d.notices().isEmpty() || CityCalendar.cycleDay(day) == DAY) {
			return false;
		}
		save(city, new Data(r.id().toString(), day, List.of(), List.of()));
		return true;
	}

	/** Who dies on the day: the oldest of the town past the age who has a family to mourn them; the same every time for the same census. */
	static Resident oldest(Census census) {
		Resident best = null;
		for (Resident r : census.residents()) {
			if (r.alive && r.identity().age() >= OLDEST && (best == null || r.identity().age() > best.identity().age()
					|| r.identity().age() == best.identity().age() && r.id().compareTo(best.id()) < 0) && mourned(census, r)) {
				best = r;
			}
		}
		return best;
	}

	private static boolean mourned(Census census, Resident dead) {
		for (Resident r : census.residents()) {
			if (r.alive && family(dead, r)) {
				return true;
			}
		}
		return false;
	}

	/** Whether somebody is of the family of the dead: the same home, or spouse, parents and children. */
	static boolean family(Resident dead, Resident r) {
		if (dead == null || r == dead) {
			return false;
		}
		Resident.Home a = dead.home(), b = r.home();
		boolean home = a.doorX() == b.doorX() && a.doorZ() == b.doorZ() && a.floor() == b.floor() && a.household() == b.household();
		return home || dead.family().isRelative(r.id());
	}

	/** The family of who has died in the night, on that day alone: nobody on the others (phase 27 [OS-45]). */
	public static List<Resident> famiglia(long day) {
		Data d = now;
		Resident gone = d.deceased().isEmpty() || d.day() != day ? null : dead();
		Census census = ResidentsFeature.census();
		return gone == null || census == null ? List.of() : census.residents().stream().filter(r -> r.alive && r.identity().age() >= 18 && family(gone, r)).limit(4).toList();
	}

	private static Resident dead() {
		try {
			return now.deceased().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(now.deceased()));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** What the sheet of the church of a funeral says (phase 23 [CC-48]): a name and an hour, and nothing on the others; null when nobody is mourned there. */
	public static Component annuncio(long church, long day) {
		Data d = now;
		boolean after = remembered(d, day);
		Resident dead = after || d.mourning(day) ? dead() : null;
		it.trapanimafia.events.chiesa.Parrocchie.Chiesa c = dead == null ? null : chiesa(dead);
		if (c == null || c.ref() != church) {
			return null;
		}
		return Component.translatable("trapani_mafia.parrocchia.foglio.lutto." + (after ? "messa" : day == d.day() ? "domani" : day == d.day() + 1 ? "oggi" : "famiglia"), dead.fullName());
	}

	/** The church of the funeral: the nearest to the home of the dead. */
	static Poi church(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		Poi best = null;
		double far = Double.MAX_VALUE;
		if (city != null) {
			for (Poi p : city.data().pois()) {
				if (p.kind() == PoiKind.PLACE_OF_WORSHIP && it.trapanimafia.events.chiesa.Parrocchie.di(city, p).comunita() == it.trapanimafia.world.guide.Messe.Comunita.PARROCCHIA) {
					double d = Math.hypot(p.blockX() - x, p.blockZ() - z);
					if (d < far) {
						far = d;
						best = p;
					}
				}
			}
		}
		return best;
	}

	/** The family at home in the days of mourning; at the funeral, the family and the neighbours in church. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		Data d = now;
		if (!d.mourning(day) && !remembered(d, day)) {
			return null;
		}
		Resident dead = dead();
		if (dead == null) {
			return null;
		}
		boolean ofFamily = family(dead, r);
		if (remembered(d, day)) {
			it.trapanimafia.events.chiesa.Parrocchie.Chiesa c = ofFamily ? chiesa(dead) : null;
			double[] hours = c == null ? new double[0] : it.trapanimafia.world.guide.Messe.ore(c.comunita(), c.ref(), day);
			double mass = hours.length == 0 ? 99 : hours[hours.length - 1];
			return hour >= mass - 0.2 && hour < mass + it.trapanimafia.world.guide.Messe.dura(day) ? new Programme.Duty(Activity.CHURCH, c.x(), c.z()) : null;
		}
		if (day == d.day() && hour >= WAKE_FROM && hour < WAKE_TO && !ofFamily && vicino(dead, r)) { // some at a time, they go up and sit down
			double mine = WAKE_FROM + Math.floorMod(r.id().getLeastSignificantBits() >>> 8, 14L) / 10.0;
			return hour >= mine && hour < mine + 1 ? new Programme.Duty(Activity.VISIT, dead.home().doorX(), dead.home().doorZ()) : null;
		}
		if (day == d.day() + 1 && hour >= FUNERAL_TO && hour < GOODBYE && (ofFamily || vicino(dead, r))) {
			it.trapanimafia.events.chiesa.Parrocchie.Chiesa c = chiesa(dead);
			int[] at = c == null ? null : it.trapanimafia.events.chiesa.Rione.posto(c, r.id().getLeastSignificantBits() >>> 3);
			return at == null ? null : new Programme.Duty(Activity.CHURCH, at[0], at[1]);
		}
		if (day == d.day() + 1 && hour >= FUNERAL_FROM && hour < FUNERAL_TO) {
			Resident.Home h = dead.home();
			boolean neighbour = !ofFamily && vicino(dead, r);
			Poi church = (ofFamily || neighbour) ? church(h.doorX(), h.doorZ()) : null;
			return church == null ? null : new Programme.Duty(Activity.CHURCH, church.blockX(), church.blockZ());
		}
		if (ofFamily && hour >= 9 && hour < 21) {
			return new Programme.Duty(Activity.HOME, r.home().doorX(), r.home().doorZ());
		}
		return null;
	}

	/** The church of a funeral that is on now, from a quarter of an hour before to the goodbyes: {x, z}; null when there is none. For the Polizia Municipale (phase 19 [UL-44]). */
	public static int[] funerale(long day, double hour) {
		Data d = now;
		Resident dead = d.deceased().isEmpty() || day != d.day() + 1 || hour < FUNERAL_FROM - 0.25 || hour >= GOODBYE ? null : dead();
		Poi church = dead == null ? null : church(dead.home().doorX(), dead.home().doorZ());
		return church == null ? null : new int[] {church.blockX(), church.blockZ()};
	}

	private static boolean remembered(Data d, long day) {
		return !d.deceased().isEmpty() && day == d.day() + REMEMBERED;
	}

	private static boolean vicino(Resident dead, Resident r) {
		return r.identity().age() >= 30 && Math.hypot(r.home().doorX() - dead.home().doorX(), r.home().doorZ() - dead.home().doorZ()) < 70 && Math.floorMod(r.id().getLeastSignificantBits(), 3L) == 0;
	}

	private static it.trapanimafia.events.chiesa.Parrocchie.Chiesa chiesa(Resident dead) {
		Poi p = church(dead.home().doorX(), dead.home().doorZ());
		return p == null ? null : it.trapanimafia.events.chiesa.Parrocchie.di(p.blockX(), p.blockZ());
	}

	/** The wreaths by the door of the church on the morning of the funeral. */
	private static List<it.trapanimafia.world.live.SetUps.SetUp> corone(long day) {
		Data d = now;
		Resident dead = d.deceased().isEmpty() || day != d.day() + 1 ? null : dead();
		return dead == null ? List.of() : corone(chiesa(dead));
	}

	static List<it.trapanimafia.world.live.SetUps.SetUp> corone(it.trapanimafia.events.chiesa.Parrocchie.Chiesa c) {
		List<it.trapanimafia.world.live.SetUps.SetUp> out = new ArrayList<>();
		for (int n = 0; c != null && n < 3; n++) {
			out.add(it.trapanimafia.events.processioni.FestaPaese.vicino(it.trapanimafia.world.live.SetUps.FAR + "corona/" + n, "corona_fiori", new double[] {c.sagrato()[0] + 0.5, c.sagrato()[1] + 0.5}, 3 + n, 24, 8, 12.5));
		}
		return out;
	}

	private static Data data(ServerLevel city) {
		Data d = city.getServer().overworld().getAttached(EventsFeature.LUTTO);
		return now = d == null ? Data.NONE : d;
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(EventsFeature.LUTTO, d);
		now = d;
	}

	private static void tick(ServerLevel city) {
		long gameTime = city.getGameTime();
		if (gameTime % 100 != 37) {
			if (now.mourning(CityCalendar.day(city.getOverworldClockTime())) && gameTime % 80 == 0) {
				toll(city);
			}
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = data(city);
		Census census = ResidentsFeature.census();
		if (census != null && CityCalendar.cycleDay(day) == DAY && hour >= 6 && d.day() != day && census.size() > 400) {
			Resident r = oldest(census);
			if (r != null) {
				r.alive = false;
				ResidentsFeature.markDirty();
				save(city, d = new Data(r.id().toString(), day, List.of(), List.of()));
			}
		}
		if (d.mourning(day)) {
			notices(city, d);
		} else if (!d.notices().isEmpty()) {
			// the notices come down after the days of mourning
			Block notice = it.trapanimafia.arredi.ArrediInterni.all().get("manifesto_funebre");
			List<Long> left = new ArrayList<>();
			for (long at : d.notices()) {
				BlockPos pos = BlockPos.of(at);
				if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
					left.add(at);
				} else if (notice != null && city.getBlockState(pos).is(notice)) {
					city.removeBlock(pos, false);
				}
			}
			save(city, new Data(d.deceased(), d.day(), List.copyOf(left), d.consoled()));
		}
	}

	/** The bell of the dead before the funeral: slow, low strokes. */
	private static void toll(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Resident dead = dead();
		if (dead == null || day != now.day() + 1 || hour < FUNERAL_FROM - 0.25 || hour >= FUNERAL_FROM + 0.25) {
			return;
		}
		Poi church = church(dead.home().doorX(), dead.home().doorZ());
		if (church != null) {
			city.playSound(null, church.blockX(), CityTerrain.standY(church.blockX(), church.blockZ()) + 12, church.blockZ(), SoundEvents.BELL_BLOCK,
					SoundSource.BLOCKS, 2.4f, 0.5f);
		}
	}

	/** What the notice says: the dead, the age, the funeral. */
	static List<String> words(Resident dead) {
		boolean she = dead.identity().female();
		return List.of(she ? "è mancata all'affetto dei suoi cari" : "è mancato all'affetto dei suoi cari", dead.fullName().toUpperCase(Locale.ITALIAN),
				"di anni " + dead.identity().age(), "funerali domani alle ore 10");
	}

	/** Three notices on the walls by the door of the dead, when somebody is about to see them. */
	private static void notices(ServerLevel city, Data d) {
		Resident dead = dead();
		if (dead == null || d.notices().size() >= 3) {
			return;
		}
		int x = dead.home().doorX(), z = dead.home().doorZ();
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return;
		}
		Block notice = it.trapanimafia.arredi.ArrediInterni.all().get("manifesto_funebre");
		if (notice == null) {
			return;
		}
		List<Long> placed = new ArrayList<>(d.notices());
		int y = CityTerrain.standY(x, z);
		for (int r = 2; r <= 9 && placed.size() < 3; r++) {
			for (int dx = -r; dx <= r && placed.size() < 3; dx++) {
				for (int dz = -r; dz <= r && placed.size() < 3; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					BlockPos cell = new BlockPos(x + dx, y + 1, z + dz);
					if (!city.getBlockState(cell).isAir() || placed.stream().anyMatch(p -> BlockPos.of(p).distManhattan(cell) < 4)) {
						continue;
					}
					for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
						BlockPos wall = cell.relative(side.getOpposite());
						if (city.getBlockState(wall).isCollisionShapeFullBlock(city, wall) && city.getBlockState(cell.relative(side)).isAir()
								&& !city.getBlockState(cell.below()).isAir()) {
							city.setBlock(cell, notice.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, side), Block.UPDATE_ALL);
							if (city.getBlockEntity(cell) instanceof it.trapanimafia.arredi.ScrittaEntity paper) {
								paper.write(words(dead), 0, "");
							}
							placed.add(cell.asLong());
							break;
						}
					}
				}
			}
		}
		if (placed.size() != d.notices().size()) {
			save(city, new Data(d.deceased(), d.day(), List.copyOf(placed), d.consoled()));
		}
	}

	// ------------------------------------------------------------------ the cunsolo

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (!now.mourning(day) || npc.distanceTo(p) > 8 || !family(dead(), r)) {
			return;
		}
		boolean food = p.getMainHandItem().has(DataComponents.FOOD);
		if (food && !now.consoled().contains(p.getUUID().toString())) {
			out.add(new DialogueOptions.Option("cunsolo", Component.translatable("trapani_mafia.lutto.opzione_cunsolo", p.getMainHandItem().getHoverName()), 10));
		}
		out.add(new DialogueOptions.Option("condoglianze", Component.translatable("trapani_mafia.lutto.opzione_condoglianze"), 11));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Resident dead = dead();
		if (dead == null) {
			return null;
		}
		switch (id) {
			case "condoglianze" -> {
				r.relation(p.getUUID()).changeAffinity(2);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "lutto_condoglianze", null).orElse(null));
			}
			case "cunsolo" -> {
				ItemStack hand = p.getMainHandItem();
				if (!hand.has(DataComponents.FOOD) || now.consoled().contains(p.getUUID().toString())) {
					return null;
				}
				hand.shrink(1);
				List<String> consoled = new ArrayList<>(now.consoled());
				consoled.add(p.getUUID().toString());
				save((ServerLevel) p.level(), new Data(now.deceased(), now.day(), now.notices(), List.copyOf(consoled)));
				// the whole family remembers who came
				Census census = ResidentsFeature.census();
				for (Resident other : census == null ? List.<Resident>of() : census.residents()) {
					if (other.alive && family(dead, other)) {
						other.relation(p.getUUID()).changeAffinity(8);
						other.relation(p.getUUID()).remember("cunsolo");
					}
				}
				ResidentsFeature.markDirty();
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
				p.sendSystemMessage(Component.translatable("trapani_mafia.lutto.cunsolo_portato", dead.fullName()).withStyle(ChatFormatting.GRAY));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "lutto_cunsolo", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
