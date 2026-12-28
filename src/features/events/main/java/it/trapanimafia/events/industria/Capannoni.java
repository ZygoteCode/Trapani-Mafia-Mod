package it.trapanimafia.events.industria;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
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
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The warehouses of the industrial zone of Via Culcasi and its wholesaler (phase 19 [UL-29, UL-30]). The big sheds inside the «Zona Industriale» of the map
 * are for rent: before those near a player stands the white board «AFFITTO»; a click on it says the square metres, the rent with the cut of the special
 * economic zone and the deposit, and lets one rent the shed for an activity (depot, joinery, workshop, cold store). The rent goes out every day with the
 * homes' ({@link RealEstateService}), what the activity makes comes in, with the cut of the ZES in the first two weeks; one gives it back with the deposit.
 * One shed of the zone is the depot of the wholesaler of fruit and vegetables: from five to nine its clerk sells by the crate what the season brings.
 */
public final class Capannoni implements DialogueOptions.Provider {
	static final String STREET = "Via Francesco Culcasi";
	static final AttachmentType<List<Long>> CARTELLI = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("cartelli_capannoni_a_terra"), b -> b.persistent(Codec.LONG.listOf())));
	static final int NEAR = 72;

	/** A shed for rent: its building, the square metres, the middle and the point by the street where its board stands. */
	record Capannone(long osm, int area, int x, int z) {
		String key(ZonaIndustriale.Attivita a, long since) {
			return "capannone/" + osm + "/" + a.key() + "/" + since;
		}
	}

	private static Object knownOf;
	private static List<Capannone> sheds = List.of();
	private static Capannone wholesaler;
	private static UUID clerk;
	private static Object clerkOf;
	/** The server running, for the income of the sheds asked by the property registry. */
	private static volatile MinecraftServer running;

	private Capannoni() {
	}

	public static void register() {
		DialogueOptions.register(new Capannoni());
		Programme.register(Capannoni::duty);
		RealEstateService.warehouseIncome = Capannoni::income;
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> running = server);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> running = null);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel
				&& BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock()).getPath().equals("cartello_affitto") ? info(p, hit.getBlockPos()) : InteractionResult.PASS);
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("capannone")
				.then(Commands.literal("affitta").then(Commands.argument("osm", StringArgumentType.word()).then(Commands.argument("attivita", StringArgumentType.word())
						.executes(c -> {
							rent(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "osm"), StringArgumentType.getString(c, "attivita"));
							return 1;
						}))))
				.then(Commands.literal("lascia").executes(c -> {
					leave(c.getSource().getPlayerOrException());
					return 1;
				}))));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 131) {
				boards(server);
			}
		});
	}

	// ------------------------------------------------------------------ the sheds

	static synchronized List<Capannone> sheds() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		if (knownOf != city.data()) {
			knownOf = city.data();
			Area zone = null;
			for (Area a : city.data().areas()) {
				if (a.kind() == AreaKind.INDUSTRIAL && "Zona Industriale".equals(city.data().string(a.name()))) {
					zone = a;
				}
			}
			List<Capannone> out = new ArrayList<>();
			if (zone != null) {
				for (Building b : city.data().buildings()) {
					double cx = (b.shape().minX + b.shape().maxX) / 2.0, cz = (b.shape().minZ + b.shape().maxZ) / 2.0;
					int area = (int) Math.round(b.shape().areaSquareMetres());
					if (!ZonaIndustriale.warehouse(area) || !zone.shape().contains(cx, cz)) {
						continue;
					}
					CityLocator.StreetHit hit = CityLocator.nearestStreet(city, cx / 10.0, cz / 10.0, 60);
					if (hit == null) {
						continue;
					}
					out.add(new Capannone(b.osmRef(), area, (int) Math.floor(cx / 10.0), (int) Math.floor(cz / 10.0)));
				}
			}
			out.sort(Comparator.comparingLong(Capannone::osm));
			sheds = List.copyOf(out);
			// the depot of the wholesaler: the biggest shed by the street of the zone
			wholesaler = out.stream().max(Comparator.comparingInt(Capannone::area)).orElse(null);
		}
		return sheds;
	}

	/** Where the depot of the wholesaler is, {x, z}, or null: the lorries of the islands load there (phase 19 [UL-42]). */
	public static synchronized int[] grossista() {
		sheds();
		return wholesaler == null ? null : new int[] {wholesaler.x(), wholesaler.z()};
	}

	private static Capannone shed(long osm) {
		return sheds().stream().filter(s -> s.osm() == osm).findFirst().orElse(null);
	}

	/** The shed a player rents, with its key, or null. */
	private static Map.Entry<String, PropertyRegistry.Ownership> mine(ServerPlayer p) {
		for (Map.Entry<String, PropertyRegistry.Ownership> e : RealEstateService.holdings(p.level().getServer(), p.getUUID())) {
			if (e.getValue().kind().equals(RealEstateService.CAPANNONE)) {
				return e;
			}
		}
		return null;
	}

	private static boolean rented(MinecraftServer server, long osm) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Map.Entry<String, PropertyRegistry.Ownership> e = mine(p);
			if (e != null && e.getKey().startsWith("capannone/" + osm + "/")) {
				return true;
			}
		}
		return false;
	}

	/** What the activity of a rented shed made today, with the cut of the ZES given back in the first two weeks. */
	static long income(String key) {
		String[] parts = key.split("/");
		if (parts.length < 4) {
			return 0;
		}
		Capannone s;
		ZonaIndustriale.Attivita a;
		long since;
		try {
			s = shed(Long.parseLong(parts[1]));
			a = ZonaIndustriale.Attivita.valueOf(parts[2].toUpperCase(java.util.Locale.ROOT));
			since = Long.parseLong(parts[3]);
		} catch (IllegalArgumentException bad) {
			return 0;
		}
		MinecraftServer server = running;
		ServerLevel city = server == null ? null : TrapaniWorld.level(server);
		if (s == null || city == null) {
			return 0;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		long zes = ZonaIndustriale.rent(s.area()) - ZonaIndustriale.rent(s.area(), since, day);
		return ZonaIndustriale.income(a, s.area(), CityCalendar.weekday(day)) + zes;
	}

	// ------------------------------------------------------------------ the boards

	/** The board «AFFITTO» before the sheds near the players that nobody rents, once. */
	private static void boards(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		Block block = ArrediInterni.all().get("cartello_affitto");
		CityRepository.Loaded data = CityRepository.get();
		if (city == null || data == null || !(block instanceof MultiArredoBlock sign)) {
			return;
		}
		List<Long> placed = new ArrayList<>(city.getServer().overworld().getAttachedOrElse(CARTELLI, List.of()));
		boolean changed = false;
		for (Capannone s : sheds()) {
			if (s == wholesaler || placed.contains(s.osm()) || city.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4) == null
					|| city.getNearestPlayer(s.x(), 64, s.z(), NEAR, false) == null) {
				continue;
			}
			placed.add(s.osm());
			changed = true;
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, s.x() + 0.5, s.z() + 0.5, 60);
			if (hit == null) {
				continue;
			}
			// on the way from the shed to its street, just before the street
			double dx = hit.x() - s.x(), dz = hit.z() - s.z(), d = Math.max(1, Math.hypot(dx, dz));
			for (double back = 3; back <= 10; back += 1) {
				int x = (int) Math.floor(hit.x() - dx / d * back), z = (int) Math.floor(hit.z() - dz / d * back);
				BlockPos cell = new BlockPos(x, CityTerrain.standY(x, z), z);
				Direction facing = Direction.getApproximateNearest(dx, 0, dz);
				if (!facing.getAxis().isHorizontal()) {
					continue;
				}
				BlockPos side = cell.relative(facing.getClockWise());
				if (fits(city, cell) && fits(city, side)) {
					sign.placeWhole(city, cell, facing, Block.UPDATE_ALL);
					break;
				}
			}
		}
		if (changed) {
			city.getServer().overworld().setAttached(CARTELLI, List.copyOf(placed));
		}
	}

	private static boolean fits(ServerLevel city, BlockPos cell) {
		return city.getBlockState(cell).isAir() && city.getBlockState(cell.above()).isAir() && city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP);
	}

	/** A click on a board: the shed behind it, its rent and the choice of the activity. */
	private static InteractionResult info(ServerPlayer p, BlockPos at) {
		Capannone s = sheds().stream().min(Comparator.comparingDouble(c -> Math.hypot(c.x() - at.getX(), c.z() - at.getZ()))).orElse(null);
		if (s == null || Math.hypot(s.x() - at.getX(), s.z() - at.getZ()) > 80) {
			return InteractionResult.PASS;
		}
		if (rented(p.level().getServer(), s.osm())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.capannoni.gia").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		p.sendSystemMessage(Component.translatable("trapani_mafia.capannoni.info", s.area(), Money.format(ZonaIndustriale.rent(s.area())),
				Money.format(ZonaIndustriale.rent(s.area(), day, day)), ZonaIndustriale.ZES_DAYS, Money.format(ZonaIndustriale.deposit(s.area()))).withStyle(ChatFormatting.AQUA));
		MutableComponent choices = Component.translatable("trapani_mafia.capannoni.scegli").withStyle(ChatFormatting.GRAY);
		for (ZonaIndustriale.Attivita a : ZonaIndustriale.Attivita.values()) {
			choices.append(" ").append(Component.translatable("trapani_mafia.capannoni.attivita." + a.key(), Money.format(ZonaIndustriale.income(a, s.area(), 1)))
					.withStyle(st -> st.withColor(ChatFormatting.GOLD).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/trapani capannone affitta " + s.osm() + " " + a.key()))));
		}
		p.sendSystemMessage(choices);
		return InteractionResult.SUCCESS;
	}

	private static void rent(ServerPlayer p, String osmText, String activity) {
		Capannone s;
		ZonaIndustriale.Attivita a;
		try {
			s = shed(Long.parseLong(osmText));
			a = ZonaIndustriale.Attivita.valueOf(activity.toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException bad) {
			return;
		}
		if (s == null || s == wholesaler) {
			return;
		}
		if (mine(p) != null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.capannoni.ne_hai_uno").withStyle(ChatFormatting.RED));
			return;
		}
		if (rented(p.level().getServer(), s.osm())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.capannoni.gia").withStyle(ChatFormatting.GRAY));
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		String label = ModLang.text(ModLang.code(p), "trapani_mafia.capannoni.etichetta." + a.key(), STREET);
		if (RealEstateService.rentWarehouse(p, s.key(a, day), label, s.x(), s.z(), ZonaIndustriale.rent(s.area()), ZonaIndustriale.deposit(s.area()))) {
			PhoneService.notify(p, Component.literal("IRSAP"), "comune", Component.translatable("trapani_mafia.capannoni.affittato", label, s.area(),
					Money.format(ZonaIndustriale.rent(s.area(), day, day)), ZonaIndustriale.ZES_DAYS));
		}
	}

	private static void leave(ServerPlayer p) {
		Map.Entry<String, PropertyRegistry.Ownership> e = mine(p);
		if (e != null && RealEstateService.leaveWarehouse(p, e.getKey())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.capannoni.lasciato", e.getValue().label(), Money.format(e.getValue().debt())).withStyle(ChatFormatting.GOLD));
		}
	}

	// ------------------------------------------------------------------ the wholesaler

	static synchronized UUID clerk() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (clerkOf != census) {
			clerkOf = census;
			clerk = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 25 && r.identity().age() <= 60
					&& (r.profession() == Profession.COMMERCIANTE || r.profession() == Profession.OPERAIO))
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x0F70L))).map(Resident::id).orElse(null);
		}
		return clerk;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		sheds();
		if (wholesaler == null || !r.id().equals(clerk()) || !Grossista.open(CityCalendar.weekday(day), CityCalendar.holiday(day), hour)) {
			return null;
		}
		return new Programme.Duty(Activity.WORK, wholesaler.x(), wholesaler.z());
	}

	private static Item item(String id) {
		Identifier key = Identifier.tryParse(id);
		return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!r.id().equals(clerk()) || r.activity != Activity.WORK || npc.distanceTo(p) > 8) {
			return;
		}
		int cycle = CityCalendar.cycleDay(CityCalendar.day(p.level().getOverworldClockTime()));
		int k = 0;
		for (Grossista.Cassetta c : Grossista.today(cycle)) {
			Item it = item(c.item());
			if (it != null) {
				out.add(new DialogueOptions.Option("grossista:" + c.item(), Component.translatable("trapani_mafia.grossista.opzione", c.count(), new ItemStack(it).getHoverName(),
						Money.format(c.cents())), 20 + k++));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("grossista:") || !r.id().equals(clerk())) {
			return null;
		}
		String itemId = id.substring("grossista:".length());
		int cycle = CityCalendar.cycleDay(CityCalendar.day(p.level().getOverworldClockTime()));
		Grossista.Cassetta c = Grossista.today(cycle).stream().filter(x -> x.item().equals(itemId)).findFirst().orElse(null);
		Item it = c == null ? null : item(c.item());
		if (it == null) {
			return null;
		}
		if (!EconomyService.pay(p, c.cents(), "trapani_mafia.ledger.grossista", "Ortofrutta all'ingrosso")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return null;
		}
		ItemStack stack = new ItemStack(it, c.count());
		if (!p.getInventory().add(stack) || !stack.isEmpty()) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		String key = "trapani_mafia.grossista.dice";
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
