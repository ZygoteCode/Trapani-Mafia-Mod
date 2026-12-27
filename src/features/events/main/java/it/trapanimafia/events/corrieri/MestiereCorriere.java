package it.trapanimafia.events.corrieri;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The player as a courier (phase 19 [UL-40], GiroGiocatore): at the depot of «Spedizioni Ponente» (invented) the clerk gives a round of ten parcels for the
 * doors of the town and a motocarro of the firm for the day; at each door, crouching by it, one rings the intercom: who is at home takes it and says thanks,
 * who is out has it left with a neighbour or sends word to take it to the locker; every parcel is paid at once, up to the ceiling of the day. The doors left
 * are pins on the map of the phone. At the end of the hours of the rounds what is left goes back to the depot.
 */
public final class MestiereCorriere implements DialogueOptions.Provider {
	public static final String DEPOT = "Spedizioni Ponente";
	public static Item PACCO;

	/** A stop: the door, its street and number, its household, how it went ("" while to do). */
	record Fermata(int x, int z, String street, String number, int household, String state) {
		static final Codec<Fermata> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("x").forGetter(Fermata::x), Codec.INT.fieldOf("z").forGetter(Fermata::z),
				Codec.STRING.fieldOf("street").forGetter(Fermata::street), Codec.STRING.fieldOf("number").forGetter(Fermata::number),
				Codec.INT.fieldOf("household").forGetter(Fermata::household), Codec.STRING.fieldOf("state").forGetter(Fermata::state)
		).apply(i, Fermata::new));

		Fermata with(String state) {
			return new Fermata(x, z, street, number, household, state);
		}
	}

	/** A player's round of a day: its stops, what it has earned, the motocarro. */
	record Turno(long day, List<Fermata> stops, long earned, Optional<UUID> van) {
		static final Codec<Turno> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("day").forGetter(Turno::day), Fermata.CODEC.listOf().fieldOf("stops").forGetter(Turno::stops),
				Codec.LONG.fieldOf("earned").forGetter(Turno::earned), UUIDUtil.CODEC.optionalFieldOf("van").forGetter(Turno::van)
		).apply(i, Turno::new));

		List<Fermata> left() {
			return stops.stream().filter(s -> s.state().isEmpty()).toList();
		}
	}

	static final AttachmentType<Turno> TURNO = AttachmentRegistry.create(TrapaniIds.id("giro_corriere"), b -> b.persistent(Turno.CODEC));

	/** Server -> client: the doors still to do, as x, z pairs, for the pins of the map. */
	public record Segni(List<Integer> coords) implements CustomPacketPayload {
		public static final Type<Segni> TYPE = new Type<>(TrapaniIds.id("giro_segni"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Segni> CODEC = StreamCodec.of((buf, s) -> {
			buf.writeVarInt(s.coords.size());
			s.coords.forEach(buf::writeVarInt);
		}, buf -> {
			int n = Math.min(64, buf.readVarInt());
			List<Integer> c = new ArrayList<>();
			for (int k = 0; k < n; k++) {
				c.add(buf.readVarInt());
			}
			return new Segni(c);
		});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private static UUID clerk;
	private static Object clerkOf;
	private static final Set<UUID> RUNG = new HashSet<>();

	private MestiereCorriere() {
	}

	public static void register() {
		PACCO = TrapaniItems.register("pacco_consegna", Item::new, new Item.Properties().stacksTo(16));
		PayloadTypeRegistry.clientboundPlay().register(Segni.TYPE, Segni.CODEC);
		DialogueOptions.register(new MestiereCorriere());
		Programme.register(MestiereCorriere::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 6) {
				tick(server);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> pins(handler.player)));
	}

	static OurPlaces.Place depot() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
			if (DEPOT.equals(p.name())) {
				return p;
			}
		}
		return null;
	}

	static synchronized UUID clerk() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (clerkOf != census) {
			clerkOf = census;
			clerk = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 24 && r.identity().age() <= 58
					&& r.profession() == Profession.IMPIEGATO).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x40C0L))).map(Resident::id)
					.orElse(null);
		}
		return clerk;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		OurPlaces.Place depot = r.id().equals(clerk()) ? depot() : null;
		return depot != null && GiroCorrieri.working(CityCalendar.weekday(day), CityCalendar.holiday(day), hour)
				? new Programme.Duty(Activity.WORK, depot.doorX(), depot.doorZ()) : null;
	}

	// ------------------------------------------------------------------ the round

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Turno t = p.getAttached(TURNO);
		if (r.id().equals(clerk()) && r.activity == Activity.WORK && (t == null || t.day() != day)) {
			out.add(new DialogueOptions.Option("giro_corriere", Component.translatable("trapani_mafia.giro.opzione", GiroGiocatore.STOPS), 10));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("giro_corriere") || !r.id().equals(clerk()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return null;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!GiroCorrieri.working(CityCalendar.weekday(day), CityCalendar.holiday(day), hour + 1.5)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.giro.dice.chiuso"));
		}
		OurPlaces.Place depot = depot();
		Census census = ResidentsFeature.census();
		if (depot == null || census == null) {
			return null;
		}
		// the doors of the town, one to a household
		List<int[]> doors = new ArrayList<>();
		Set<Integer> households = new HashSet<>();
		for (Resident o : census.residents()) {
			if (o.alive && households.add(o.home().household())) {
				doors.add(new int[] {o.home().doorX(), o.home().doorZ(), o.home().household()});
			}
		}
		List<int[]> round = GiroGiocatore.round(doors, day * 31 + p.getUUID().getLeastSignificantBits(), depot.doorX(), depot.doorZ());
		List<Fermata> stops = new ArrayList<>();
		for (int[] d : round) {
			Resident o = census.residents().stream().filter(x -> x.home().household() == d[2]).findFirst().orElse(null);
			stops.add(new Fermata(d[0], d[1], o == null ? "" : o.home().street(), o == null ? "" : o.home().number(), d[2], ""));
		}
		if (stops.isEmpty()) {
			return null;
		}
		// the motocarro of the firm, on the street before the depot
		Optional<UUID> van = Optional.empty();
		CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), depot.doorX() + 0.5, depot.doorZ() + 0.5, 30);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), depot.doorX(), depot.doorZ());
		VehicleEntity v = park == null ? null : VehiclesFeature.type(VehicleType.MOTOCARRO).create(city, EntitySpawnReason.EVENT);
		if (v != null) {
			v.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
			v.setYBodyRot((float) park[2]);
			v.setYHeadRot((float) park[2]);
			v.setColor(0);
			VehiclesFeature.affida(v, p.getUUID());
			if (city.addFreshEntity(v)) {
				van = Optional.of(v.getUUID());
			}
		}
		p.setAttached(TURNO, new Turno(day, List.copyOf(stops), 0, van));
		ItemStack parcels = new ItemStack(PACCO, stops.size());
		if (!p.getInventory().add(parcels) || !parcels.isEmpty()) {
			p.drop(parcels, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		pins(p);
		Fermata first = stops.getFirst();
		PhoneService.notify(p, Component.literal(DEPOT), "comune", Component.translatable("trapani_mafia.giro.assegnato", stops.size(), first.street(), first.number()));
		return DialogueOptions.Reply.of(say("trapani_mafia.giro.dice.ecco", stops.size()));
	}

	private static void pins(ServerPlayer p) {
		Turno t = p.getAttached(TURNO);
		List<Integer> coords = new ArrayList<>();
		if (t != null && t.day() == CityCalendar.day(p.level().getOverworldClockTime())) {
			for (Fermata s : t.left()) {
				coords.add(s.x());
				coords.add(s.z());
			}
		}
		if (ServerPlayNetworking.canSend(p, Segni.TYPE)) {
			ServerPlayNetworking.send(p, new Segni(coords));
		}
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		boolean open = GiroCorrieri.working(CityCalendar.weekday(day), CityCalendar.holiday(day), CityCalendar.hour(clock));
		for (ServerPlayer p : city.players()) {
			Turno t = p.getAttached(TURNO);
			if (t == null) {
				continue;
			}
			if (t.day() != day || !open && !t.left().isEmpty()) {
				end(p, t);
				continue;
			}
			t.van().ifPresent(VehiclesFeature::ancora); // the round is saved with the player: the motocarro stays theirs until it is over
			if (!p.isShiftKeyDown()) {
				RUNG.remove(p.getUUID());
				continue;
			}
			for (int k = 0; k < t.stops().size(); k++) {
				Fermata s = t.stops().get(k);
				if (!s.state().isEmpty() || Math.hypot(p.getX() - (s.x() + 0.5), p.getZ() - (s.z() + 0.5)) > GiroGiocatore.RING || !RUNG.add(p.getUUID())) {
					continue;
				}
				if (p.getInventory().countItem(PACCO) <= 0) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.giro.senza_pacco"));
					break;
				}
				ring(city, p, t, k, day);
				break;
			}
		}
	}

	/** At a door: the intercom, who answers, what comes of the parcel. */
	private static void ring(ServerLevel city, ServerPlayer p, Turno t, int k, long day) {
		Fermata s = t.stops().get(k);
		city.playSound(null, s.x() + 0.5, CityTerrain.standY(s.x(), s.z()) + 1, s.z() + 0.5, Corrieri.CITOFONO, SoundSource.BLOCKS, 1f, 1f);
		Census census = ResidentsFeature.census();
		boolean home = census != null && census.residents().stream().anyMatch(o -> o.alive && o.home().household() == s.household()
				&& (o.activity == Activity.HOME || o.activity == Activity.SLEEP || o.activity == Activity.LUNCH));
		long seed = CityHash.mix(day * 977 + s.household());
		boolean neighbour = Math.floorMod(seed, 2L) == 0;
		GiroCorrieri.Esito e = GiroCorrieri.esito(home, neighbour);
		removeOne(p);
		long earned = GiroGiocatore.earns(e, t.earned());
		List<Fermata> stops = new ArrayList<>(t.stops());
		stops.set(k, s.with(e.name()));
		Turno now = new Turno(t.day(), List.copyOf(stops), t.earned() + earned, t.van());
		p.setAttached(TURNO, now);
		if (earned > 0) {
			EconomyService.earn(p, earned, false, "trapani_mafia.ledger.consegna_pacco", DEPOT);
		}
		p.sendSystemMessage(Component.translatable(GiroGiocatore.reaction(e, seed)).withStyle(e == GiroCorrieri.Esito.CONSEGNATO ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.giro.esito." + e.name().toLowerCase(java.util.Locale.ROOT), Money.format(earned)));
		pins(p);
		if (now.left().isEmpty()) {
			long byHand = now.stops().stream().filter(x -> x.state().equals(GiroCorrieri.Esito.CONSEGNATO.name())).count();
			PhoneService.notify(p, Component.literal(DEPOT), "comune", Component.translatable("trapani_mafia.giro.finito", byHand, now.stops().size(), Money.format(now.earned())));
		} else {
			Fermata next = now.left().getFirst();
			p.sendSystemMessage(Component.translatable("trapani_mafia.giro.prossima", next.street(), next.number(), now.left().size()).withStyle(ChatFormatting.GRAY));
		}
	}

	private static void removeOne(ServerPlayer p) {
		for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
			ItemStack stack = p.getInventory().getItem(slot);
			if (stack.is(PACCO)) {
				stack.shrink(1);
				return;
			}
		}
	}

	/** The end of a round: the parcels left go back to the depot, the motocarro too. */
	private static void end(ServerPlayer p, Turno t) {
		int left = 0;
		for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
			ItemStack stack = p.getInventory().getItem(slot);
			if (stack.is(PACCO)) {
				left += stack.getCount();
				stack.setCount(0);
			}
		}
		t.van().ifPresent(VehiclesFeature::ritira);
		p.removeAttached(TURNO);
		pins(p);
		if (left > 0) {
			PhoneService.notify(p, Component.literal(DEPOT), "comune", Component.translatable("trapani_mafia.giro.rientro", left));
		}
	}
}
