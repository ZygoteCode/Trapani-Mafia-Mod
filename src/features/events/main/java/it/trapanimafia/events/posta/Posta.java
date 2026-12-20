package it.trapanimafia.events.posta;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.corrieri.Corrieri;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.PropertyRegistry;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The post (phase 19 [UL-11]). In the mornings of the working days the postman of the town goes round with the yellow bag from the central post office,
 * from letterbox to letterbox of the doors about it, and one hears the letters fall in; to who has a home in the town he brings the bills every seven days
 * of the game (electricity, water, the waste tax), which are paid at the counters of any post office with the commission of the slip, a late fee after
 * ten days. At the counter one also sends a parcel to another player (it travels with the couriers) and a registered letter. By the post offices stand
 * the red letterboxes of the street. The queue of Monday, the day of the pensions, is in {@link SportelloPosta#queue}.
 */
public final class Posta implements DialogueOptions.Provider {
	public static final SoundEvent CASSETTA = TrapaniSounds.register("cassetta_posta");

	/** A bill: its kind, the amount, the day it came, whether the postman has brought it yet. */
	public record Bolletta(String kind, long amount, long issued, boolean brought) {
		static final Codec<Bolletta> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("kind").forGetter(Bolletta::kind),
				Codec.LONG.fieldOf("amount").forGetter(Bolletta::amount),
				Codec.LONG.fieldOf("issued").forGetter(Bolletta::issued),
				Codec.BOOL.optionalFieldOf("brought", false).forGetter(Bolletta::brought)
		).apply(i, Bolletta::new));
	}

	static final AttachmentType<List<Bolletta>> BOLLETTE = AttachmentRegistry.create(TrapaniIds.id("bollette"), b -> b.persistent(Bolletta.CODEC.listOf()).copyOnDeath());
	static final AttachmentType<List<Long>> CASSETTE = AttachmentRegistry.create(TrapaniIds.id("cassette_postali"), b -> b.persistent(Codec.LONG.listOf()));

	private static UUID postman;
	private static Object postmanOf;
	private static List<int[]> round = List.of();
	private static Object roundOf;
	private static long servedDay = -1;
	private static final Set<Integer> SERVED = new HashSet<>();
	private static long billedDay = -1;

	private Posta() {
	}

	public static void register() {
		DialogueOptions.register(new Posta());
		Programme.register(Posta::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 29) {
				tick(server);
			}
		});
	}

	// ------------------------------------------------------------------ the office and the postman

	/** The central post office: the one nearest to the Palazzo del Governo, in Piazza Vittorio Veneto. */
	static Poi office() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		Poi best = null;
		double d = Double.MAX_VALUE;
		for (Poi p : city.data().pois()) {
			if (p.kind() == PoiKind.POST_OFFICE) {
				double e = Math.hypot(p.blockX() - 140, p.blockZ() + 60);
				if (e < d) {
					d = e;
					best = p;
				}
			}
		}
		return best;
	}

	/** The postman: a clerk of the town between thirty and sixty, the same every time. */
	static synchronized UUID postman() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (postmanOf != census) {
			postmanOf = census;
			postman = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.IMPIEGATO && r.identity().age() >= 30 && r.identity().age() <= 60
					&& r.faction.isEmpty()).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x9057A1L))).map(Resident::id).orElse(null);
		}
		return postman;
	}

	/** The round: the doors about the central office, the homes of the players among them. */
	static synchronized List<int[]> round(MinecraftServer server) {
		Census census = ResidentsFeature.census();
		Poi office = office();
		if (census == null || office == null) {
			return List.of();
		}
		if (roundOf != census) {
			roundOf = census;
			List<int[]> doors = new ArrayList<>();
			Set<Long> seen = new HashSet<>();
			for (Resident r : census.residents()) {
				if (Math.hypot(r.home().doorX() - office.blockX(), r.home().doorZ() - office.blockZ()) < 160 && seen.add(BlockPos.asLong(r.home().doorX(), 0, r.home().doorZ()))) {
					doors.add(new int[] {r.home().doorX(), r.home().doorZ()});
				}
			}
			round = SportelloPosta.giro(doors, office.blockX(), office.blockZ());
		}
		return round;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!r.id().equals(postman())) {
			return null;
		}
		int w = CityCalendar.weekday(day);
		if (!SportelloPosta.round(w, CityCalendar.holiday(day), hour)) {
			return null;
		}
		List<int[]> doors = roundOf == null ? List.of() : round;
		double start = w == 5 ? SportelloPosta.ROUND_SATURDAY[0] : SportelloPosta.ROUND_WEEKDAY[0];
		int k = SportelloPosta.at(doors.size(), start, hour);
		Poi office = office();
		if (k < 0 || k >= doors.size()) {
			return office == null ? null : new Programme.Duty(Activity.POSTA, office.blockX(), office.blockZ());
		}
		return new Programme.Duty(Activity.POSTA, doors.get(k)[0], doors.get(k)[1]);
	}

	// ------------------------------------------------------------------ the bills of who has a home

	private static int[] home(MinecraftServer server, UUID player) {
		for (Map.Entry<String, PropertyRegistry.Ownership> e : RealEstateService.holdings(server, player)) {
			if (!e.getValue().kind().equals(RealEstateService.BUSINESS) && !e.getValue().kind().equals(RealEstateService.CAPANNONE)) {
				return new int[] {e.getValue().x(), e.getValue().z()};
			}
		}
		return null;
	}

	static List<Bolletta> bills(ServerPlayer p) {
		return p.getAttachedOrElse(BOLLETTE, List.of());
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		placeBoxes(city);
		// the bills come on their day, for who has a home
		if (billedDay != day) {
			billedDay = day;
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (home(server, p.getUUID()) == null || !SportelloPosta.billsDay(day, (int) Math.floorMod(p.getUUID().getLeastSignificantBits(), 7L))) {
					continue;
				}
				List<Bolletta> list = new ArrayList<>(bills(p));
				if (list.stream().noneMatch(b -> b.issued() == day)) {
					for (String kind : SportelloPosta.KINDS) {
						list.add(new Bolletta(kind, SportelloPosta.amount(kind), day, false));
					}
					p.setAttached(BOLLETTE, List.copyOf(list));
				}
			}
		}
		if (servedDay != day) {
			servedDay = day;
			SERVED.clear();
		}
		List<int[]> doors = round(server);
		UUID who = postman();
		CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
		if (e != null) {
			for (int k = 0; k < doors.size(); k++) {
				int[] door = doors.get(k);
				if (!SERVED.contains(k) && Math.hypot(e.getX() - door[0] - 0.5, e.getZ() - door[1] - 0.5) < 2.5) {
					SERVED.add(k);
					city.playSound(null, BlockPos.containing(door[0], CityTerrain.standY(door[0], door[1]) + 1, door[1]), CASSETTA, SoundSource.NEUTRAL, 0.8f, 1f);
					bring(server, door[0], door[1], false);
				}
			}
		}
		// after the round, the bills of the homes off it come all the same
		boolean over = !SportelloPosta.round(CityCalendar.weekday(day), CityCalendar.holiday(day), hour) && hour >= 12;
		if (over) {
			bring(server, 0, 0, true);
		}
	}

	/** The postman at a door: the bills of the player who lives there, said on the phone; {@code all} for every home at once. */
	private static void bring(MinecraftServer server, int x, int z, boolean all) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			List<Bolletta> list = bills(p);
			if (list.stream().allMatch(Bolletta::brought)) {
				continue;
			}
			int[] home = home(server, p.getUUID());
			if (home == null || !all && Math.hypot(home[0] - x, home[1] - z) > 3) {
				continue;
			}
			long total = 0;
			List<Bolletta> out = new ArrayList<>();
			for (Bolletta b : list) {
				if (!b.brought()) {
					total += b.amount();
				}
				out.add(new Bolletta(b.kind(), b.amount(), b.issued(), true));
			}
			p.setAttached(BOLLETTE, List.copyOf(out));
			PhoneService.notify(p, Component.translatable("trapani_mafia.posta.postino"), "comune", Component.translatable("trapani_mafia.posta.bollette", Money.format(total),
					SportelloPosta.WITHIN));
		}
	}

	// ------------------------------------------------------------------ the letterboxes of the street

	private static void placeBoxes(ServerLevel city) {
		Block block = ArrediInterni.all().get("cassetta_postale");
		CityRepository.Loaded data = CityRepository.get();
		if (!(block instanceof MultiArredoBlock box) || data == null) {
			return;
		}
		List<Long> placed = new ArrayList<>(city.getServer().overworld().getAttachedOrElse(CASSETTE, List.of()));
		boolean changed = false;
		for (Poi poi : data.data().pois()) {
			if (poi.kind() != PoiKind.POST_OFFICE || placed.contains(poi.osmRef()) || city.getChunkSource().getChunkNow(poi.blockX() >> 4, poi.blockZ() >> 4) == null
					|| city.getNearestPlayer(poi.blockX(), 64, poi.blockZ(), 56, false) == null) {
				continue;
			}
			placed.add(poi.osmRef());
			changed = true;
			outer:
			for (int r = 2; r <= 9; r++) {
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						int x = poi.blockX() + dx, z = poi.blockZ() + dz;
						CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 10);
						if (hit == null || hit.distance() < 2.5 || hit.distance() > 5) {
							continue;
						}
						BlockPos cell = new BlockPos(x, CityTerrain.standY(x, z) + 1, z);
						String below = BuiltInRegistries.BLOCK.getKey(city.getBlockState(cell.below()).getBlock()).getPath();
						if (!city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir() || below.contains("asfalto") || below.contains("strada")
								|| !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
							continue;
						}
						Direction facing = Direction.getApproximateNearest(hit.x() - x, 0, hit.z() - z);
						box.placeWhole(city, cell, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
						break outer;
					}
				}
			}
		}
		if (changed) {
			city.getServer().overworld().setAttached(CASSETTE, List.copyOf(placed));
		}
	}

	// ------------------------------------------------------------------ the counter

	/** Whether a resident works at the counters of a post office. */
	private static boolean clerk(Resident r) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || r.work() == null || r.work().poiRef() == 0) {
			return false;
		}
		for (Poi p : city.data().pois()) {
			if (p.osmRef() == r.work().poiRef()) {
				return p.kind() == PoiKind.POST_OFFICE;
			}
		}
		return false;
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) > 6 || r.activity != Activity.WORK || !clerk(r)) {
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		List<Bolletta> list = bills(p);
		if (!list.isEmpty()) {
			long total = list.stream().mapToLong(b -> SportelloPosta.due(b.amount(), b.issued(), day)).sum();
			out.add(new DialogueOptions.Option("posta_bollettini", Component.translatable("trapani_mafia.posta.opzione.bollettini", list.size(), Money.format(total)), 40));
		}
		ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
		if (!held.isEmpty()) {
			int k = 0;
			for (ServerPlayer other : p.level().getServer().getPlayerList().getPlayers()) {
				if (other != p && k < 4) {
					out.add(new DialogueOptions.Option("posta_pacco:" + other.getUUID(), Component.translatable("trapani_mafia.posta.opzione.pacco", held.getHoverName(),
							other.getName().getString(), Money.format(SportelloPosta.PACCO)), 41 + k));
					k++;
				}
			}
		}
		out.add(new DialogueOptions.Option("posta_raccomandata", Component.translatable("trapani_mafia.posta.opzione.raccomandata", Money.format(SportelloPosta.RACCOMANDATA)), 46));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("posta_")) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (id.equals("posta_bollettini")) {
			List<Bolletta> left = new ArrayList<>(bills(p));
			long paid = 0;
			int n = 0;
			for (Bolletta b : List.copyOf(left)) {
				long due = SportelloPosta.due(b.amount(), b.issued(), day);
				if (!EconomyService.pay(p, due, "trapani_mafia.ledger.bolletta." + b.kind(), "trapani_mafia.controparte.poste")) {
					break;
				}
				left.remove(b);
				paid += due;
				n++;
			}
			p.setAttached(BOLLETTE, List.copyOf(left));
			return DialogueOptions.Reply.of(say(n == 0 ? "trapani_mafia.posta.dice.niente_soldi" : left.isEmpty() ? "trapani_mafia.posta.dice.pagato" : "trapani_mafia.posta.dice.pagato_parte",
					n, Money.format(paid)));
		}
		if (id.equals("posta_raccomandata")) {
			if (!EconomyService.pay(p, SportelloPosta.RACCOMANDATA, "trapani_mafia.ledger.raccomandata", "trapani_mafia.controparte.poste")) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return null;
			}
			return DialogueOptions.Reply.of(say("trapani_mafia.posta.dice.raccomandata"));
		}
		if (id.startsWith("posta_pacco:")) {
			UUID to;
			try {
				to = UUID.fromString(id.substring("posta_pacco:".length()));
			} catch (IllegalArgumentException bad) {
				return null;
			}
			ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
			if (held.isEmpty() || p.level().getServer().getPlayerList().getPlayer(to) == null) {
				return null;
			}
			if (!EconomyService.pay(p, SportelloPosta.PACCO, "trapani_mafia.ledger.pacco_posta", "trapani_mafia.controparte.poste")) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return null;
			}
			String item = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
			held.shrink(1);
			Corrieri.send(p, to, item);
			p.sendSystemMessage(Component.translatable("trapani_mafia.posta.pacco_partito").withStyle(ChatFormatting.GREEN));
			return DialogueOptions.Reply.of(say("trapani_mafia.posta.dice.pacco"));
		}
		return null;
	}
}
