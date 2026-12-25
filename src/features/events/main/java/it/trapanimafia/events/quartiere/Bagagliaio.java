package it.trapanimafia.events.quartiere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.dialogue.Voci;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.traslochi.FurgoneEntity;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The van of the things without a receipt (leftover of the fifth phase): some evenings, in a side street, two doors open and a table with a velvet cloth. It is the market one is never told about:
 * watches with thirteen hours, sunglasses of nearly the right name, headphones that play on one side. It costs little and lasts three days; whoever buys risks a fine, as the law has it; the money
 * goes to an organisation, and the shops round about feel it. Nothing dangerous is ever sold there. Whoever wants can call the Finanza, and for a month there is no van.
 */
public final class Bagagliaio {
	private static final String K = "trapani_mafia.robba.";
	/** The hours of the evening, how many days what is sold there lasts at the least and how many more at the most, the fine for who buys (the least the law asks for), how long the van stays away. */
	static final double DALLE = 18.6, ALLE = 22;
	static final int DURA = 2, PIU = 3, VIA = 28;
	static final long MULTA = 10_000;
	/** From how much taken in a month the shops round about say something. */
	static final long SI_SENTE = 12_000;

	/** What is on the table: the thing, its price, what the same thing costs in a shop. */
	enum Robba {
		OROLOGIO(Accessorio.OROLOGIO_TAROCCO, 2_500, 14_000), OCCHIALI(Accessorio.OCCHIALI_TAROCCHI, 1_200, 9_000), BORSA(Accessorio.BORSA_TAROCCA, 2_800, 16_000),
		CUFFIE(Accessorio.CUFFIE_TAROCCHE, 1_500, 7_900), PROFUMO(Accessorio.PROFUMO_TAROCCO, 1_000, 6_500);

		final Accessorio cosa;
		final long prezzo, vero;

		Robba(Accessorio cosa, long prezzo, long vero) {
			this.cosa = cosa;
			this.prezzo = prezzo;
			this.vero = vero;
		}

		String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What is kept: until when the van stays away, what it has taken this month, the month. */
	record Dati(long via, long incasso, long mese) {
		static final Dati VUOTO = new Dati(Long.MIN_VALUE / 2, 0, -1);
		static final Codec<Dati> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("via").forGetter(Dati::via), Codec.LONG.fieldOf("incasso").forGetter(Dati::incasso),
				Codec.LONG.fieldOf("mese").forGetter(Dati::mese)).apply(i, Dati::new));
	}

	/** Where it is on an evening: the van and which way it looks, where the table can stand (x, z, which way), the first that will do, the quarter. */
	record Posto(double x, double z, float yaw, List<int[]> tavoli, Faction chi) {
		int tx() {
			return tavoli.getFirst()[0];
		}

		int tz() {
			return tavoli.getFirst()[1];
		}

		int way() {
			return tavoli.getFirst()[2];
		}
	}

	private static DelMondo<Dati> dati;
	private static long giorno = Long.MIN_VALUE;
	private static Posto oggi;
	private static UUID venditore;
	private static FurgoneEntity furgone;
	private static final Map<UUID, Long> CONTROLLATO = new HashMap<>();

	private Bagagliaio() {
	}

	public static void register() {
		dati = new DelMondo<>("robba_senza_scontrino", Dati.CODEC, Dati.VUOTO);
		SetUps.register(Bagagliaio::banco);
		Programme.register((r, day, hour) -> r.id().equals(venditore) && oggi != null && day == giorno && hour >= DALLE - 0.3 && hour < ALLE ? new Programme.Duty(Activity.VISIT, dietro(oggi)[0], dietro(oggi)[1]) : null);
		Usi.on((p, city, pos, state) -> {
			if (aperto(city)) {
				Pagine.mostra(p, "robba:");
			} else {
				p.sendOverlayMessage(Component.translatable(K + "vuoto"));
			}
			return true;
		}, "banco_robba");
		Pagine.register("robba", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return aperto(p.level()) ? Bagagliaio.pagina(giorno) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Bagagliaio.tasto(p, action);
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && usa(p, p.getItemInHand(hand)) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS);
		DialogueOptions.register(new Dialoghi());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			giorno = Long.MIN_VALUE;
			oggi = null;
			venditore = null;
			furgone = null;
			CONTROLLATO.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 14) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ where it is

	/** Whether there is one on an evening: three in a week, never on the days of memory and of prayer. Pure. */
	static boolean sera(long day, long away) {
		return day >= away && !CityCalendar.quiet(day) && !CityCalendar.solemn(day) && CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY && Math.floorMod(CityHash.mix(day * 0x51ED27L + 5), 7L) < 3;
	}

	/** The place of an evening: a side street of the quarter of one of the four, with room for a van at the kerb and for a table beside it. Pure but for the city. */
	static Posto posto(CityRepository.Loaded city, long day) {
		List<Road> roads = city.data().roads();
		for (int k = 0; k < 600; k++) {
			long h = CityHash.mix(day * 0x9E3779B97F4A7C15L ^ k * 0x51ED27L);
			Road r = roads.get((int) Math.floorMod(h, (long) roads.size()));
			Polyline2 l = r.line();
			if (r.kind() != it.trapanimafia.world.city.CityEnums.RoadKind.RESIDENTIAL || l.size() < 2) {
				continue;
			}
			int at = 1 + (int) Math.floorMod(h >>> 13, (long) Math.max(1, l.size() - 1));
			int x = Math.floorDiv(l.x(Math.min(at, l.size() - 1)) + l.x(at - 1), 20), z = Math.floorDiv(l.z(Math.min(at, l.size() - 1)) + l.z(at - 1), 20);
			if (Math.hypot(x - 900, z - 100) > 2_600 || !city.data().city()) {
				continue;
			}
			double[] p = RoadWalk.park(r, x, z);
			if (p == null) {
				continue;
			}
			// the table: on the pavement behind the van, looking at the street
			List<int[]> tables = new ArrayList<>();
			for (int far = 5; far <= 10; far++) {
				for (int side = -6; side <= 6; side++) {
					int tx = (int) Math.floor(p[0] - p[3] * far - p[4] * side), tz = (int) Math.floor(p[1] - p[4] * far + p[3] * side);
					int way = Math.abs(p[3]) > Math.abs(p[4]) ? side > 0 ? 0 : 2 : side > 0 ? 1 : 3;
					if (libero(city, tx, tz, way)) {
						tables.add(new int[] {tx, tz, way});
					}
				}
			}
			if (tables.size() >= 3) {
				return new Posto(p[0], p[1], (float) p[2], List.copyOf(tables), FactionWorld.district(x, z));
			}
		}
		return null;
	}

	private static boolean libero(CityRepository.Loaded city, int x, int z, int way) {
		net.minecraft.core.Direction front = Pieces.way(way), right = front.getClockWise();
		for (int along = 0; along < 2; along++) {
			for (int far = -1; far <= 2; far++) { // who sells behind it, who buys before it
				if (!OpenGround.free(city.data(), city.index(), x + right.getStepX() * along + front.getStepX() * far, z + right.getStepZ() * along + front.getStepZ() * far, OpenGround.Where.PEOPLE)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Where the seller stands: behind the table, wherever it has found its room. */
	static int[] dietro(Posto p) {
		net.minecraft.core.BlockPos up = SetUps.posto("robba");
		int[] at = up == null ? p.tavoli().getFirst() : p.tavoli().stream().filter(t -> t[0] == up.getX() && t[1] == up.getZ()).findFirst().orElse(p.tavoli().getFirst());
		net.minecraft.core.Direction front = Pieces.way(at[2]);
		return new int[] {at[0] - front.getStepX(), at[1] - front.getStepZ()};
	}

	/** The table, at the first of its places where it stands. */
	private static SetUps.SetUp tavolo(Posto p) {
		List<java.util.function.Supplier<Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>>> places = new ArrayList<>();
		for (int[] t : p.tavoli()) {
			places.add(() -> new Pieces().add("banco_robba", t[0], CityTerrain.streetY(t[0], t[1]) + 1, t[1], t[2]).blocks());
		}
		return new SetUps.SetUp("robba", p.tx(), p.tz(), DALLE, ALLE, places.getFirst(), places.subList(1, places.size()));
	}

	private static List<SetUps.SetUp> banco(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || TrapaniConfig.get().gameplay.schoolMode || dati == null || !sera(day, dati.noto().via())) {
			oggi = null;
			giorno = day;
			return List.of();
		}
		Posto p = posto(city, day);
		oggi = p;
		giorno = day;
		return p == null ? List.of() : List.of(tavolo(p));
	}

	private static boolean aperto(net.minecraft.world.level.Level level) {
		double hour = CityCalendar.hour(level.getOverworldClockTime());
		return oggi != null && CityCalendar.day(level.getOverworldClockTime()) == giorno && hour >= DALLE && hour < ALLE;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Census census = ResidentsFeature.census();
		if (oggi != null && day == giorno && venditore == null && census != null) {
			venditore = census.residents().stream().filter(r -> r.alive && oggi.chi().id().equals(r.faction) && r.factionRank == 0 && r.identity().age() < 60).map(Resident::id).min(UUID::compareTo).orElse(null);
		}
		if (day != giorno) {
			venditore = null;
		}
		boolean on = aperto(city);
		if (on && (furgone == null || furgone.isRemoved()) && city.getNearestPlayer(oggi.x(), 64, oggi.z(), 110, false) != null
				&& city.getChunkSource().getChunkNow((int) Math.floor(oggi.x()) >> 4, (int) Math.floor(oggi.z()) >> 4) != null) {
			furgone = EventsFeature.FURGONE.create(city, EntitySpawnReason.EVENT);
			if (furgone != null) {
				furgone.keep(oggi.x(), CityTerrain.standY(oggi.x(), oggi.z()), oggi.z(), oggi.yaw());
				city.addFreshEntity(furgone);
			}
		}
		if (furgone != null && !furgone.isRemoved()) {
			if (on) {
				furgone.keep(oggi.x(), CityTerrain.standY(oggi.x(), oggi.z()), oggi.z(), oggi.yaw());
				furgone.open(true);
			} else {
				furgone.discard();
				furgone = null;
			}
		}
		CittadinoEntity seller = on && venditore != null && ResidentsFeature.director() != null ? ResidentsFeature.director().entityOf(venditore) : null;
		if (seller != null && seller.arrived()) {
			boolean shows = Math.floorMod(city.getGameTime() / 400, 3L) == 0;
			CitizenAccessories.part(seller, null, Accessorio.OCCHIALI_TAROCCHI, shows ? Accessorio.OROLOGIO_TAROCCO : null, null, null);
			if (city.getRandom().nextInt(18) == 0 && city.getNearestPlayer(seller, 14) != null) {
				seller.gesture(city.getRandom().nextBoolean() ? Gesto.SILENZIO : Gesto.MOSTRA);
				Spoken.key(K + "grida." + city.getRandom().nextInt(5)).aloud(seller, 80);
			}
		}
		if (city.getGameTime() % 100 == 14) {
			for (ServerPlayer p : city.players()) {
				addosso(city, p, day);
			}
		}
	}

	// ------------------------------------------------------------------ the table

	/** What is there on an evening: three of the five. Pure. */
	static List<Robba> merce(long day) {
		List<Robba> all = new ArrayList<>(List.of(Robba.values()));
		all.sort(java.util.Comparator.comparingLong(r -> CityHash.mix(day * 131L + r.ordinal())));
		return all.subList(0, 3);
	}

	static Pagina pagina(long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).piccolo(Component.translatable(K + "sotto"));
		for (Robba r : merce(day)) {
			w.riga().dato(Component.translatable("item.trapani_mafia." + r.cosa.id()), Component.literal(Money.format(r.prezzo))).piccolo(Component.translatable(K + "dice." + r.key(), Money.format(r.vero)));
			w.tasto(Component.translatable(K + "tasto.compra"), "robba:compra/" + r.key());
		}
		return w.riga().avviso(Component.translatable(K + "legge", Money.format(MULTA))).tasto(Component.translatable(K + "tasto.finanza"), "robba:finanza").pagina("robba");
	}

	private static void tasto(ServerPlayer p, String action) {
		if (!aperto(p.level())) {
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (action.equals("finanza")) {
			chiama(p, day);
			Pagine.chiudi(p);
			return;
		}
		Robba r = merce(day).stream().filter(o -> action.equals("compra/" + o.key())).findFirst().orElse(null);
		if (r == null) {
			return;
		}
		if (!EconomyService.pay(p, r.prezzo, "trapani_mafia.ledger.robba", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(r.prezzo)).withStyle(ChatFormatting.RED));
			return;
		}
		ItemStack stack = new ItemStack(PersonaggiFeature.item(r.cosa));
		CompoundTag tag = new CompoundTag();
		tag.putLong("finisce", day + DURA + p.getRandom().nextInt(PIU));
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		Dati d = dati.di(p.level().getServer());
		long month = Math.floorDiv(day, (long) CityCalendar.CYCLE), before = d.mese() == month ? d.incasso() : 0, now = before + r.prezzo;
		dati.salva(p.level().getServer(), new Dati(d.via(), now, month));
		p.sendSystemMessage(Component.translatable(K + "comprato." + p.getRandom().nextInt(3)).withStyle(ChatFormatting.GRAY));
		if (before < SI_SENTE && now >= SI_SENTE) {
			bottegaio(p);
		}
	}

	/** Who has a shop round there says what it costs them. */
	private static void bottegaio(ServerPlayer p) {
		Census c = ResidentsFeature.census();
		Resident keeper = c == null || oggi == null ? null : c.residents().stream().filter(r -> r.alive && r.profession() == Profession.COMMERCIANTE && r.work().hasPlace())
				.min(java.util.Comparator.comparingDouble(r -> Math.hypot(r.work().x() - oggi.x(), r.work().z() - oggi.z()))).orElse(null);
		if (keeper != null) {
			PhoneService.notify(p, Component.literal(keeper.displayName()), "bottega", Component.translatable(K + "bottegaio"));
			keeper.relation(p.getUUID()).changeAffinity(-6);
			ResidentsFeature.markDirty();
		}
	}

	/** One calls the Finanza: the doors shut in a hurry, and there is no van for a month. */
	private static void chiama(ServerPlayer p, long day) {
		Dati d = dati.di(p.level().getServer());
		dati.salva(p.level().getServer(), new Dati(day + VIA, d.incasso(), d.mese()));
		CittadinoEntity seller = venditore == null || ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(venditore);
		if (seller != null) {
			Spoken.key(K + "scappa").aloud(seller, 90);
		}
		if (oggi != null) {
			Voci.nasce("trapani_mafia.voce.robba", oggi.x(), oggi.z(), day, Voci.street(oggi.x(), oggi.z()));
		}
		SetUps.toglie("robba");
		oggi = null;
		venditore = null;
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3).withReputation(Profile.JUSTICE, 4));
		p.sendSystemMessage(Component.translatable(K + "chiamata").withStyle(ChatFormatting.GREEN));
	}

	// ------------------------------------------------------------------ what one has bought

	private static Robba di(ItemStack stack) {
		for (Robba r : Robba.values()) {
			if (!stack.isEmpty() && stack.is(PersonaggiFeature.item(r.cosa))) {
				return r;
			}
		}
		return null;
	}

	/** Looks at what one has bought: the watch says an hour that is not there. */
	private static boolean usa(ServerPlayer p, ItemStack stack) {
		Robba r = di(stack);
		if (r == null || r == Robba.OCCHIALI || r == Robba.CUFFIE) {
			return false; // these are worn
		}
		p.sendOverlayMessage(r == Robba.OROLOGIO ? Component.translatable(K + "usa.orologio", 24 + p.getRandom().nextInt(9), 60 + p.getRandom().nextInt(30)) : Component.translatable(K + "usa." + r.key()));
		return true;
	}

	/** What is without a receipt does not last; and whoever wears a uniform and stands near can ask where it comes from. */
	private static void addosso(ServerLevel city, ServerPlayer p, long day) {
		int found = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			Robba r = di(s);
			if (r == null) {
				continue;
			}
			long end = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr("finisce", Long.MAX_VALUE);
			if (day >= end) {
				p.getInventory().setItem(k, ItemStack.EMPTY);
				p.sendSystemMessage(Component.translatable(K + "rotto." + r.key()).withStyle(ChatFormatting.GRAY));
			} else {
				found++;
			}
		}
		if (found == 0 || CONTROLLATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return;
		}
		CittadinoEntity officer = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(7), e -> e.resident() != null && e.activity() == Activity.WORK
				&& (e.resident().profession() == Profession.FINANZIERE || e.resident().profession() == Profession.VIGILE)).stream().findFirst().orElse(null);
		if (officer == null || city.getRandom().nextInt(4) != 0) {
			return;
		}
		CONTROLLATO.put(p.getUUID(), day);
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (di(p.getInventory().getItem(k)) != null) {
				p.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		long due = Math.min(MULTA, EconomyService.wallet(p).total());
		if (due > 0) {
			EconomyService.pay(p, due, "trapani_mafia.ledger.robba_multa", officer.resident().fullName());
		}
		officer.gesture(Gesto.ALT);
		Spoken.key(K + "controllo").aloud(officer, 110);
		p.sendSystemMessage(Component.translatable(K + "multa", Money.format(due)).withStyle(ChatFormatting.RED));
	}

	/** What the shopkeepers of the quarter say when it goes well for the van. */
	private static final class Dialoghi implements DialogueOptions.Provider {
		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			if (dati.noto().incasso() >= SI_SENTE && dati.noto().mese() == Math.floorDiv(CityCalendar.day(p.level().getOverworldClockTime()), (long) CityCalendar.CYCLE) && r.profession() == Profession.COMMERCIANTE) {
				out.add(new DialogueOptions.Option("robba_affari", Component.translatable(K + "affari"), 45));
			}
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			return "robba_affari".equals(id) ? DialogueOptions.Reply.of(Spoken.key(K + "affari." + Math.floorMod(r.id().getLeastSignificantBits(), 2L))) : null;
		}
	}

	/** For the previews: the table of an evening; the van is written in its name. */
	public static SetUps.SetUp sera(CityRepository.Loaded city, long day) {
		Posto p = posto(city, day);
		SetUps.SetUp s = tavolo(p);
		return new SetUps.SetUp(String.format(java.util.Locale.ROOT, "furgone %.2f,%.2f yaw %.1f", p.x(), p.z(), p.yaw()), s.x(), s.z(), 0, 24, s.blocks(), s.others());
	}
}
