package it.trapanimafia.events.corrieri;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.PropertyRegistry;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The couriers and the lockers (phase 19 [UL-9, UL-10]). From the «Pacchi» app of the phone one orders things that the shops of the town do not sell, from
 * far away; they travel one to three working days by where they come from, then a van of one of the three invented firms comes to the street of one's home
 * in the hours of the rounds, stops in double file, the courier gets out with the box and rings the intercom. Who is at home gets it by hand; who is not
 * finds it with a neighbour, who keeps it until asked, or in the locker (three of them in the town), with the code of four figures on the phone; seven
 * days, a reminder on the fifth, then back to the sender and the money back but the shipping. Who has no home has it sent straight to the locker. In the
 * hours of the rounds the vans of the couriers go about the streets near the players, double-parked a few minutes before a door.
 */
public final class Corrieri implements DialogueOptions.Provider {
	public static final SoundEvent CITOFONO = TrapaniSounds.register("citofono_corriere"), PORTELLONE = TrapaniSounds.register("portellone_corriere");
	static final long SHIPPING = 490;
	static final double HOME = 24, SPEED = 0.35, APPROACH = 40;
	static final int WALK = 420, BACK = 300;
	/** The places of the lockers: by the station, on Via Fardella, by the port. */
	static final String[] LOCKER_STREETS = {"Via Giovanbattista Fardella", "Via Ammiraglio Staiti"};

	/** What one may order: the thing, its price (cents), shipping apart. */
	record Offerta(String item, long cents) {
	}

	static final List<Offerta> CATALOGO = List.of(new Offerta("trapani_mafia:televisore", 24_900), new Offerta("trapani_mafia:ventilatore_piantana", 3_900),
			new Offerta("trapani_mafia:orologio_parete", 1_900), new Offerta("trapani_mafia:specchio_parete", 2_900), new Offerta("trapani_mafia:lampadario", 5_900),
			new Offerta("trapani_mafia:palma_vaso", 3_500), new Offerta("trapani_mafia:fotocamera", 18_900), new Offerta("trapani_mafia:guanti_lavoro", 900));

	/** A parcel: who for, what, which firm, when ordered and due, where it stands, the locker, cell and code, the last day there, the neighbour, what it cost. */
	public record Pacco(int id, UUID player, String item, int firm, long ordered, long due, String state, int locker, int cell, String code, long until,
						Optional<UUID> neighbour, long cents) {
		static final Codec<Pacco> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("id").forGetter(Pacco::id),
				UUIDUtil.CODEC.fieldOf("player").forGetter(Pacco::player),
				Codec.STRING.fieldOf("item").forGetter(Pacco::item),
				Codec.INT.optionalFieldOf("firm", 0).forGetter(Pacco::firm),
				Codec.LONG.fieldOf("ordered").forGetter(Pacco::ordered),
				Codec.LONG.fieldOf("due").forGetter(Pacco::due),
				Codec.STRING.fieldOf("state").forGetter(Pacco::state),
				Codec.INT.optionalFieldOf("locker", -1).forGetter(Pacco::locker),
				Codec.INT.optionalFieldOf("cell", -1).forGetter(Pacco::cell),
				Codec.STRING.optionalFieldOf("code", "").forGetter(Pacco::code),
				Codec.LONG.optionalFieldOf("until", -1L).forGetter(Pacco::until),
				UUIDUtil.CODEC.optionalFieldOf("neighbour").forGetter(Pacco::neighbour),
				Codec.LONG.optionalFieldOf("cents", 0L).forGetter(Pacco::cents)
		).apply(i, Pacco::new));

		Pacco with(String state) {
			return new Pacco(id, player, item, firm, ordered, due, state, locker, cell, code, until, neighbour, cents);
		}
	}

	/** The states of a parcel. */
	static final String VIAGGIO = "viaggio", CONSEGNA = "consegna", CONSEGNATO = "consegnato", VICINO = "vicino", ARMADIETTO = "armadietto", RITIRATO = "ritirato",
			RESO = "reso";

	record Data(List<Pacco> all, int next, List<Long> lockers, long checked) {
		static final Data NONE = new Data(List.of(), 1, List.of(), -1);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Pacco.CODEC.listOf().optionalFieldOf("pacchi", List.of()).forGetter(Data::all),
				Codec.INT.optionalFieldOf("next", 1).forGetter(Data::next),
				Codec.LONG.listOf().optionalFieldOf("armadietti", List.of()).forGetter(Data::lockers),
				Codec.LONG.optionalFieldOf("controllato", -1L).forGetter(Data::checked)
		).apply(i, Data::new));
	}

	static final AttachmentType<Data> PACCHI = AttachmentRegistry.create(TrapaniIds.id("pacchi"), b -> b.persistent(Data.CODEC));

	/** Client -> server: open the app («lista») or order something («ordina:id»). */
	public record Chiedi(String action) implements CustomPacketPayload {
		public static final Type<Chiedi> TYPE = new Type<>(TrapaniIds.id("pacchi_chiedi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiedi> CODEC = StreamCodec.of((buf, c) -> buf.writeUtf(c.action), buf -> new Chiedi(buf.readUtf()));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server -> client: the catalogue («item|cents») and the lines of one's parcels («key|arg|arg...»). */
	public record Stato(List<String> catalogo, List<String> righe) implements CustomPacketPayload {
		public static final Type<Stato> TYPE = new Type<>(TrapaniIds.id("pacchi_stato"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stato> CODEC = StreamCodec.of((buf, s) -> {
			buf.writeVarInt(s.catalogo.size());
			s.catalogo.forEach(buf::writeUtf);
			buf.writeVarInt(s.righe.size());
			s.righe.forEach(buf::writeUtf);
		}, buf -> {
			int n = Math.min(64, buf.readVarInt());
			List<String> c = new ArrayList<>();
			for (int k = 0; k < n; k++) {
				c.add(buf.readUtf());
			}
			int m = Math.min(64, buf.readVarInt());
			List<String> r = new ArrayList<>();
			for (int k = 0; k < m; k++) {
				r.add(buf.readUtf());
			}
			return new Stato(c, r);
		});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A van on its round: where it parks, the street, the door, its courier, the phase and since when; the parcel, or none for the vans of the town. */
	private static final class Giro {
		final Pacco parcel;
		final CorriereEntity van;
		final CityFeatures.Road road;
		final double px, pz, hx, hz;
		final float yaw;
		final int doorX, doorZ;
		UUID courier;
		int phase;
		long at;

		Giro(Pacco parcel, CorriereEntity van, CityFeatures.Road road, double[] park, int doorX, int doorZ, long at) {
			this.parcel = parcel;
			this.van = van;
			this.road = road;
			// in double file: a lane further from the kerb than the parked cars
			this.px = park[0] + park[4] * 2.0;
			this.pz = park[1] - park[3] * 2.0;
			this.yaw = (float) park[2];
			this.hx = park[3];
			this.hz = park[4];
			this.doorX = doorX;
			this.doorZ = doorZ;
			this.at = at;
		}
	}

	private static final List<Giro> ROUNDS = new CopyOnWriteArrayList<>();

	private Corrieri() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiedi.TYPE, Chiedi.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Stato.TYPE, Stato.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiedi.TYPE, (c, context) -> asked(context.player(), c.action()));
		DialogueOptions.register(new Corrieri());
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("pacco")
				.then(Commands.argument("cosa", StringArgumentType.word()).suggests((c, b) -> {
					CATALOGO.forEach(o -> b.suggest(o.item().substring(o.item().indexOf(':') + 1)));
					return b.buildFuture();
				}).executes(c -> {
					order(c.getSource().getPlayerOrException(), "trapani_mafia:" + StringArgumentType.getString(c, "cosa"));
					return 1;
				}))).then(Commands.literal("pacchi").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					for (String row : rows(p)) {
						p.sendSystemMessage(line(row));
					}
					return 1;
				})));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!ROUNDS.isEmpty()) {
				drive(server);
			}
			if (server.getTickCount() % 100 == 61) {
				tick(server);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& BuiltInRegistries.BLOCK.getKey(city.getBlockState(hit.getBlockPos()).getBlock()).getPath().equals("armadietto_ritiri") ? collect(city, p, hit.getBlockPos())
				: InteractionResult.PASS);
	}

	// ------------------------------------------------------------------ the record of the parcels

	private static Data data(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(PACCHI, Data.NONE);
	}

	private static void keep(MinecraftServer server, Data d) {
		server.overworld().setAttached(PACCHI, d);
	}

	private static void replace(MinecraftServer server, Pacco p) {
		Data d = data(server);
		List<Pacco> all = new ArrayList<>(d.all());
		all.replaceAll(x -> x.id() == p.id() ? p : x);
		// what is over is forgotten after a while
		all.removeIf(x -> (x.state().equals(RITIRATO) || x.state().equals(CONSEGNATO) || x.state().equals(RESO)) && x.id() < d.next() - 40);
		keep(server, new Data(List.copyOf(all), d.next(), d.lockers(), d.checked()));
	}

	private static Item item(String id) {
		Identifier key = Identifier.tryParse(id);
		return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
	}

	private static Component name(String id) {
		Item it = item(id);
		return it == null ? Component.literal(id) : new ItemStack(it).getHoverName();
	}

	// ------------------------------------------------------------------ ordering

	static void order(ServerPlayer p, String id) {
		Offerta offer = CATALOGO.stream().filter(o -> o.item().equals(id)).findFirst().orElse(null);
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (offer == null || item(id) == null || city == null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.corrieri.catalogo_vuoto").withStyle(ChatFormatting.GRAY));
			return;
		}
		long cost = offer.cents() + SHIPPING;
		int firm = (int) Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits() ^ id.hashCode()), (long) GiroCorrieri.FIRMS.length);
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.corriere", GiroCorrieri.FIRMS[firm])) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		Data d = data(city.getServer());
		GiroCorrieri.Origine from = GiroCorrieri.origine(CityHash.mix(d.next() * 31L + day));
		long due = GiroCorrieri.arrives(day, from, x -> CityCalendar.weekday(x) != 6 && !CityCalendar.holiday(x));
		List<Pacco> all = new ArrayList<>(d.all());
		all.add(new Pacco(d.next(), p.getUUID(), id, firm, day, due, VIAGGIO, -1, -1, "", -1, Optional.empty(), offer.cents()));
		keep(city.getServer(), new Data(List.copyOf(all), d.next() + 1, d.lockers(), d.checked()));
		PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[firm]), "comune", Component.translatable("trapani_mafia.corrieri.ordinato", name(id), Money.format(cost),
				Component.translatable("trapani_mafia.corrieri.origine." + from.name().toLowerCase(java.util.Locale.ROOT)), due - day));
	}

	/**
	 * A parcel sent from the post office by a player to another (phase 19 [UL-11]): it travels a working day, as from the province, and then goes the way of
	 * the parcels: the van, the neighbour or the locker. Nothing back if it goes back.
	 */
	public static void send(ServerPlayer from, UUID to, String item) {
		ServerLevel city = TrapaniWorld.level(from.level().getServer());
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		Data d = data(city.getServer());
		int firm = (int) Math.floorMod(CityHash.mix(d.next() * 13L), (long) GiroCorrieri.FIRMS.length);
		long due = GiroCorrieri.arrives(day, GiroCorrieri.Origine.PROVINCIA, x -> CityCalendar.weekday(x) != 6 && !CityCalendar.holiday(x));
		List<Pacco> all = new ArrayList<>(d.all());
		all.add(new Pacco(d.next(), to, item, firm, day, due, VIAGGIO, -1, -1, "", -1, Optional.empty(), 0));
		keep(city.getServer(), new Data(List.copyOf(all), d.next() + 1, d.lockers(), d.checked()));
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(to);
		if (p != null) {
			PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[firm]), "comune", Component.translatable("trapani_mafia.corrieri.da_giocatore", from.getName().getString(),
					name(item)));
		}
	}

	/** The lines of one's parcels for the app and the command: «key|arg|arg». */
	static List<String> rows(ServerPlayer p) {
		List<String> out = new ArrayList<>();
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		List<Long> lockers = data(p.level().getServer()).lockers();
		for (Pacco x : data(p.level().getServer()).all()) {
			if (!x.player().equals(p.getUUID()) || x.state().equals(RESO) && day - x.until() > 3 || (x.state().equals(RITIRATO) || x.state().equals(CONSEGNATO)) && day - x.due() > 3) {
				continue;
			}
			String what = name(x.item()).getString();
			switch (x.state()) {
				case VIAGGIO -> out.add("trapani_mafia.corrieri.riga.viaggio|" + what + "|" + GiroCorrieri.FIRMS[x.firm()] + "|" + Math.max(0, x.due() - day));
				case CONSEGNA -> out.add("trapani_mafia.corrieri.riga.consegna|" + what + "|" + GiroCorrieri.FIRMS[x.firm()]);
				case VICINO -> {
					Resident r = x.neighbour().map(ResidentsFeature::resident).orElse(null);
					out.add("trapani_mafia.corrieri.riga.vicino|" + what + "|" + (r == null ? "" : r.fullName()) + "|" + (r == null ? "" : r.home().street() + " " + r.home().number()));
				}
				case ARMADIETTO -> out.add("trapani_mafia.corrieri.riga.armadietto|" + what + "|" + lockerName(x.locker()) + "|" + ArmadiettoRitiri.typed(x.code()) + "|"
						+ Math.max(0, x.until() - day));
				case RESO -> out.add("trapani_mafia.corrieri.riga.reso|" + what);
				default -> out.add("trapani_mafia.corrieri.riga.consegnato|" + what);
			}
		}
		if (out.isEmpty()) {
			out.add("trapani_mafia.corrieri.riga.nessuno");
		}
		return out;
	}

	public static Component line(String row) {
		String[] parts = row.split("\\|", -1);
		return Component.translatable(parts[0], (Object[]) java.util.Arrays.copyOfRange(parts, 1, parts.length));
	}

	private static void asked(ServerPlayer p, String action) {
		if (action.startsWith("ordina:")) {
			order(p, action.substring("ordina:".length()));
		}
		List<String> catalogue = new ArrayList<>();
		for (Offerta o : CATALOGO) {
			if (item(o.item()) != null) {
				catalogue.add(o.item() + "|" + o.cents());
			}
		}
		ServerPlayNetworking.send(p, new Stato(catalogue, rows(p)));
	}

	// ------------------------------------------------------------------ the lockers

	/** Where the lockers stand: by the station, then a point of each locker street. */
	static List<int[]> lockerPoints() {
		CityRepository.Loaded city = CityRepository.get();
		List<int[]> out = new ArrayList<>();
		if (city == null) {
			return out;
		}
		for (Poi poi : city.data().pois()) {
			if (poi.kind() == PoiKind.TRAIN_STATION) {
				out.add(new int[] {poi.blockX(), poi.blockZ()});
				break;
			}
		}
		for (String s : LOCKER_STREETS) {
			int[] at = city.streetMidpoint(s);
			if (at != null) {
				out.add(at);
			}
		}
		return out;
	}

	private static String lockerName(int k) {
		List<int[]> points = lockerPoints();
		if (k < 0 || k >= points.size()) {
			return "";
		}
		CityRepository.Loaded city = CityRepository.get();
		CityLocator.StreetHit hit = city == null ? null : CityLocator.nearestStreet(city, points.get(k)[0], points.get(k)[1], 30);
		return hit == null ? "" : hit.name();
	}

	/** The lockers near the players, put on the pavement once, facing the street. */
	private static void placeLockers(ServerLevel city, Data d) {
		Block block = ArrediInterni.all().get("armadietto_ritiri");
		if (!(block instanceof MultiArredoBlock locker)) {
			return;
		}
		List<int[]> points = lockerPoints();
		List<Long> placed = new ArrayList<>(d.lockers());
		boolean changed = false;
		CityRepository.Loaded data = CityRepository.get();
		for (int k = 0; k < points.size(); k++) {
			int[] at = points.get(k);
			long key = BlockPos.asLong(at[0], 0, at[1]);
			if (placed.contains(key) || city.getChunkSource().getChunkNow(at[0] >> 4, at[1] >> 4) == null || city.getNearestPlayer(at[0], 64, at[1], 56, false) == null) {
				continue;
			}
			placed.add(key);
			changed = true;
			for (int r = 2; r <= 10; r++) {
				boolean done = false;
				for (int dx = -r; dx <= r && !done; dx++) {
					for (int dz = -r; dz <= r && !done; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						int x = at[0] + dx, z = at[1] + dz;
						CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 10);
						if (hit == null || hit.distance() < 3 || hit.distance() > 6) {
							continue;
						}
						Direction facing = Direction.getApproximateNearest(hit.x() - x, 0, hit.z() - z);
						if (!facing.getAxis().isHorizontal()) {
							continue;
						}
						BlockPos cell = new BlockPos(x, CityTerrain.standY(x, z) + 1, z);
						BlockPos side = cell.relative(facing.getClockWise());
						if (fits(city, cell) && fits(city, side) && CityTerrain.standY(side.getX(), side.getZ()) + 1 == cell.getY()) {
							locker.placeWhole(city, cell, facing, Block.UPDATE_ALL);
							done = true;
						}
					}
				}
				if (done) {
					break;
				}
			}
		}
		if (changed) {
			keep(city.getServer(), new Data(d.all(), d.next(), List.copyOf(placed), d.checked()));
		}
	}

	private static boolean fits(ServerLevel city, BlockPos cell) {
		String below = BuiltInRegistries.BLOCK.getKey(city.getBlockState(cell.below()).getBlock()).getPath();
		return city.getBlockState(cell).isAir() && city.getBlockState(cell.above()).isAir() && !below.contains("asfalto") && !below.contains("strada")
				&& city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP);
	}

	/** Into the nearest locker: a free cell and a code, on the phone. */
	private static Pacco toLocker(ServerLevel city, Pacco x, double nearX, double nearZ, long day) {
		List<int[]> points = lockerPoints();
		int best = 0;
		double d = Double.MAX_VALUE;
		for (int k = 0; k < points.size(); k++) {
			double e = Math.hypot(points.get(k)[0] - nearX, points.get(k)[1] - nearZ);
			if (e < d) {
				d = e;
				best = k;
			}
		}
		Set<Integer> cells = new HashSet<>();
		Set<String> codes = new HashSet<>();
		for (Pacco o : data(city.getServer()).all()) {
			if (o.state().equals(ARMADIETTO)) {
				codes.add(o.code());
				if (o.locker() == best) {
					cells.add(o.cell());
				}
			}
		}
		ArmadiettoRitiri.Cella c = ArmadiettoRitiri.assign(cells, codes, CityHash.mix(x.id() * 7919L + day), day);
		if (c == null) {
			return x;
		}
		return new Pacco(x.id(), x.player(), x.item(), x.firm(), x.ordered(), x.due(), ARMADIETTO, best, c.cell(), c.code(), c.until(), Optional.empty(), x.cents());
	}

	private static InteractionResult collect(ServerLevel city, ServerPlayer p, BlockPos at) {
		List<int[]> points = lockerPoints();
		Data d = data(city.getServer());
		for (Pacco x : d.all()) {
			if (!x.player().equals(p.getUUID()) || !x.state().equals(ARMADIETTO) || x.locker() < 0 || x.locker() >= points.size()
					|| Math.hypot(points.get(x.locker())[0] - at.getX(), points.get(x.locker())[1] - at.getZ()) > 16) {
				continue;
			}
			Item it = item(x.item());
			if (it != null) {
				give(p, new ItemStack(it));
			}
			replace(city.getServer(), x.with(RITIRATO));
			city.playSound(null, at, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6f, 1.8f);
			p.sendSystemMessage(Component.translatable("trapani_mafia.corrieri.cella", ArmadiettoRitiri.typed(x.code()), x.cell(), name(x.item())).withStyle(ChatFormatting.GREEN));
			return InteractionResult.SUCCESS;
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.corrieri.niente_qui"));
		return InteractionResult.SUCCESS;
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack) || !stack.isEmpty()) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	// ------------------------------------------------------------------ the rounds

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		Data d = data(server);
		placeLockers(city, d);
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		// once a day: the reminders and the parcels that go back
		if (d.checked() != day) {
			d = data(server);
			keep(server, new Data(d.all(), d.next(), d.lockers(), day));
			for (Pacco x : List.copyOf(d.all())) {
				ServerPlayer p = server.getPlayerList().getPlayer(x.player());
				if (!x.state().equals(ARMADIETTO)) {
					continue;
				}
				ArmadiettoRitiri.Cella c = new ArmadiettoRitiri.Cella(x.cell(), x.code(), x.until());
				if (ArmadiettoRitiri.expired(c, day) && p != null) {
					replace(server, x.with(RESO));
					EconomyService.earn(p, x.cents(), false, "trapani_mafia.ledger.corriere_reso", GiroCorrieri.FIRMS[x.firm()]);
					PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[x.firm()]), "comune", Component.translatable("trapani_mafia.corrieri.reso", name(x.item()), Money.format(x.cents())));
				} else if (ArmadiettoRitiri.remind(c, day) && p != null) {
					PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[x.firm()]), "comune", Component.translatable("trapani_mafia.corrieri.sollecito", name(x.item()),
							lockerName(x.locker()), ArmadiettoRitiri.typed(x.code())));
				}
			}
		}
		if (!GiroCorrieri.working(CityCalendar.weekday(day), CityCalendar.holiday(day), hour)) {
			return;
		}
		for (Pacco x : List.copyOf(data(server).all())) {
			if (!x.state().equals(VIAGGIO) || x.due() > day) {
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(x.player());
			if (p == null || p.level() != city || ROUNDS.stream().anyMatch(g -> g.parcel != null && g.parcel.player().equals(x.player()))) {
				continue;
			}
			int[] door = home(server, p);
			if (door == null) {
				Pacco locked = toLocker(city, x, p.getX(), p.getZ(), day);
				replace(server, locked);
				if (locked.state().equals(ARMADIETTO)) {
					PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[x.firm()]), "comune", Component.translatable("trapani_mafia.corrieri.armadietto", name(x.item()),
							lockerName(locked.locker()), ArmadiettoRitiri.typed(locked.code()), locked.cell(), ArmadiettoRitiri.DAYS));
				}
				continue;
			}
			if (start(city, x, door[0], door[1], x.firm())) {
				replace(server, x.with(CONSEGNA));
				PhoneService.notify(p, Component.literal(GiroCorrieri.FIRMS[x.firm()]), "comune", Component.translatable("trapani_mafia.corrieri.in_consegna", name(x.item())));
			}
		}
		// the vans of the town, now and then near a player
		if (server.getTickCount() % 1200 == 61 && ROUNDS.size() < 2) {
			ambient(city, day);
		}
	}

	/** The door of a player's home, or null when they have none. */
	private static int[] home(MinecraftServer server, ServerPlayer p) {
		for (Map.Entry<String, PropertyRegistry.Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
			if (!e.getValue().kind().equals(RealEstateService.BUSINESS) && !e.getValue().kind().equals(RealEstateService.CAPANNONE)) {
				return new int[] {e.getValue().x(), e.getValue().z()};
			}
		}
		return null;
	}

	/** A van comes to the street of a door: it starts behind, drives to the place in double file. */
	private static boolean start(ServerLevel city, Pacco parcel, int doorX, int doorZ, int firm) {
		CityRepository.Loaded loaded = CityRepository.get();
		CityLocator.StreetHit hit = loaded == null ? null : CityLocator.nearestStreet(loaded, doorX + 0.5, doorZ + 0.5, 30);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), doorX, doorZ);
		if (park == null || city.getChunkSource().getChunkNow(doorX >> 4, doorZ >> 4) == null) {
			return false;
		}
		CorriereEntity van = EventsFeature.CORRIERE.create(city, EntitySpawnReason.EVENT);
		if (van == null) {
			return false;
		}
		van.firm(firm);
		Giro g = new Giro(parcel, van, hit.road(), park, doorX, doorZ, city.getGameTime());
		double[] from = RoadWalk.along(g.road, g.px, g.pz, -g.hx, -g.hz, APPROACH);
		van.keep(from[0], CityTerrain.standY(from[0], from[1]), from[1], g.yaw);
		if (!city.addFreshEntity(van)) {
			return false;
		}
		ROUNDS.add(g);
		return true;
	}

	/** A van of the town before a door of the neighbourhood of a player, behind them. */
	private static void ambient(ServerLevel city, long day) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			Vec3 look = p.getLookAngle();
			long seed = CityHash.mix(city.getGameTime() ^ p.getUUID().getLeastSignificantBits());
			List<Resident> all = census.residents();
			for (int tries = 0; tries < 40; tries++) {
				Resident r = all.get((int) Math.floorMod(CityHash.mix(seed + tries), (long) all.size()));
				double dx = r.home().doorX() - p.getX(), dz = r.home().doorZ() - p.getZ(), d = Math.hypot(dx, dz);
				if (d >= 28 && d <= 60 && (dx * look.x + dz * look.z) / d < 0 && start(city, null, r.home().doorX(), r.home().doorZ(), (int) Math.floorMod(seed >> 5, 3L))) {
					return;
				}
			}
		}
	}

	/** Every tick: the vans along their phases. */
	private static void drive(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			ROUNDS.clear();
			return;
		}
		long now = city.getGameTime();
		for (Giro g : ROUNDS) {
			long t = now - g.at;
			switch (g.phase) {
				case 0 -> {
					double left = APPROACH - t * SPEED;
					if (left <= 0) {
						g.van.keep(g.px, CityTerrain.standY(g.px, g.pz), g.pz, g.yaw);
						g.van.open(true);
						city.playSound(null, g.van.blockPosition(), PORTELLONE, SoundSource.NEUTRAL, 0.8f, 1.1f);
						g.courier = courier(city, g, now);
						next(g, now);
					} else {
						double[] at = RoadWalk.along(g.road, g.px, g.pz, -g.hx, -g.hz, left);
						g.van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], g.yaw);
					}
				}
				case 1 -> {
					hold(g);
					CittadinoEntity c = g.courier == null ? null : ResidentsFeature.director().entityOf(g.courier);
					if (c == null || Math.hypot(c.getX() - g.doorX - 0.5, c.getZ() - g.doorZ - 0.5) < 2.5 || t > WALK) {
						city.playSound(null, new BlockPos(g.doorX, CityTerrain.standY(g.doorX, g.doorZ) + 1, g.doorZ), CITOFONO, SoundSource.NEUTRAL, 1f, 1f);
						if (g.parcel != null) {
							outcome(city, g);
						}
						next(g, now);
					}
				}
				case 2 -> {
					hold(g);
					if (t > 60) {
						CittadinoEntity c = g.courier == null ? null : ResidentsFeature.director().entityOf(g.courier);
						if (c != null) {
							c.setTarget((int) Math.floor(g.px), (int) Math.floor(g.pz), Activity.WORK, 1);
						}
						next(g, now);
					}
				}
				case 3 -> {
					hold(g);
					CittadinoEntity c = g.courier == null ? null : ResidentsFeature.director().entityOf(g.courier);
					if (c == null || c.distanceToSqr(g.van) < 9 || t > BACK) {
						if (c != null) {
							c.pinnedUntil = now;
							c.discard();
						}
						g.van.open(false);
						city.playSound(null, g.van.blockPosition(), PORTELLONE, SoundSource.NEUTRAL, 0.9f, 0.9f);
						next(g, now);
					}
				}
				default -> {
					if (t < 25) {
						hold(g);
						continue;
					}
					double[] at = RoadWalk.along(g.road, g.px, g.pz, g.hx, g.hz, (t - 25) * SPEED);
					g.van.keep(at[0], CityTerrain.standY(at[0], at[1]), at[1], (float) at[2]);
					if ((t - 25) * SPEED > APPROACH + 20) {
						g.van.discard();
						ROUNDS.remove(g);
					}
				}
			}
		}
	}

	private static void hold(Giro g) {
		g.van.keep(g.px, CityTerrain.standY(g.px, g.pz), g.pz, g.yaw);
	}

	private static void next(Giro g, long now) {
		g.phase++;
		g.at = now;
	}

	/** The courier out of the van with the box, walking to the door: a worker of the town, the same few for each firm. */
	private static UUID courier(ServerLevel city, Giro g, long now) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> fit = new ArrayList<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (r.alive && r.faction.isEmpty() && age >= 20 && age <= 55 && (r.profession() == Profession.OPERAIO || r.profession() == Profession.AUTISTA)
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				fit.add(r);
			}
		}
		if (fit.isEmpty()) {
			return null;
		}
		Resident r = fit.get((int) Math.floorMod(CityHash.mix(now ^ g.doorX * 31L ^ g.doorZ), (long) fit.size()));
		double rx = -g.hz * 1.8, rz = g.hx * 1.8;
		CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, BlockPos.containing(g.px + rx, 64, g.pz + rz), WALK + BACK + 200);
		if (e == null) {
			return null;
		}
		e.setTarget(g.doorX, g.doorZ, Activity.TRASLOCO, 1);
		return r.id();
	}

	/** At the door: by hand to the player at home, else to a neighbour who is in, else to the locker. */
	private static void outcome(ServerLevel city, Giro g) {
		MinecraftServer server = city.getServer();
		Pacco x = data(server).all().stream().filter(o -> o.id() == g.parcel.id()).findFirst().orElse(g.parcel);
		ServerPlayer p = server.getPlayerList().getPlayer(x.player());
		long day = CityCalendar.day(city.getOverworldClockTime());
		boolean home = p != null && p.level() == city && Math.hypot(p.getX() - g.doorX, p.getZ() - g.doorZ) <= HOME;
		Resident neighbour = home ? null : neighbour(g.doorX, g.doorZ, x.id());
		GiroCorrieri.Esito e = GiroCorrieri.esito(home, neighbour != null);
		Component firm = Component.literal(GiroCorrieri.FIRMS[x.firm()]);
		switch (e) {
			case CONSEGNATO -> {
				Item it = item(x.item());
				if (it != null) {
					give(p, new ItemStack(it));
				}
				replace(server, x.with(CONSEGNATO));
				p.sendSystemMessage(Component.translatable("trapani_mafia.corrieri.a_mano", firm, name(x.item())).withStyle(ChatFormatting.GREEN));
			}
			case VICINO -> {
				replace(server, new Pacco(x.id(), x.player(), x.item(), x.firm(), x.ordered(), x.due(), VICINO, -1, -1, "", -1, Optional.of(neighbour.id()), x.cents()));
				if (p != null) {
					PhoneService.notify(p, firm, "comune", Component.translatable("trapani_mafia.corrieri.dal_vicino", name(x.item()), neighbour.fullName(),
							neighbour.home().street() + " " + neighbour.home().number()));
				}
			}
			case GIACENZA -> {
				Pacco locked = toLocker(city, x, g.doorX, g.doorZ, day);
				replace(server, locked);
				if (p != null && locked.state().equals(ARMADIETTO)) {
					PhoneService.notify(p, firm, "comune", Component.translatable("trapani_mafia.corrieri.armadietto", name(x.item()), lockerName(locked.locker()),
							ArmadiettoRitiri.typed(locked.code()), locked.cell(), ArmadiettoRitiri.DAYS));
				}
			}
		}
	}

	/** A neighbour at home who keeps the parcel: somebody living within a few doors, grown up, the same for the same parcel; null when nobody fits. */
	private static Resident neighbour(int doorX, int doorZ, int parcel) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> near = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.identity().age() >= 25 && r.faction.isEmpty() && Math.hypot(r.home().doorX() - doorX, r.home().doorZ() - doorZ) < 14
					&& (r.profession() == Profession.PENSIONATO || r.profession() == Profession.CASALINGO)) {
				near.add(r);
			}
		}
		return near.isEmpty() ? null : near.get((int) Math.floorMod(CityHash.mix(parcel * 104_729L), (long) near.size()));
	}

	// ------------------------------------------------------------------ the neighbour who keeps it

	private static Pacco kept(ServerPlayer p, Resident r) {
		for (Pacco x : data(p.level().getServer()).all()) {
			if (x.player().equals(p.getUUID()) && x.state().equals(VICINO) && x.neighbour().map(r.id()::equals).orElse(false)) {
				return x;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) <= 8 && kept(p, r) != null) {
			out.add(new DialogueOptions.Option("pacco_vicino", Component.translatable("trapani_mafia.corrieri.opzione.vicino"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("pacco_vicino")) {
			return null;
		}
		Pacco x = kept(p, r);
		if (x == null) {
			return null;
		}
		Item it = item(x.item());
		if (it != null) {
			give(p, new ItemStack(it));
		}
		replace(p.level().getServer(), x.with(RITIRATO));
		r.relation(p.getUUID()).trust += 1;
		ResidentsFeature.markDirty();
		String key = "trapani_mafia.corrieri.dice.vicino";
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
