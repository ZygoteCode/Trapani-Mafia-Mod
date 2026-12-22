package it.trapanimafia.events.pesce;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The fish auction at dawn (phase 19 [UL-28]). On the mornings the boats go out, from half past four to six, the white crates of the night's catch stand in a
 * row on the quay of Via Carolina by the trawlers; the auctioneer, a fishmonger of the town, calls one lot after the other ({@link AstaPesce}) and the
 * fishmongers and the restaurateurs of the town bid. The player bids too, talking to him: each offer five in a hundred over the last, the buyer of the town
 * answers until his limit; who passes it takes the crate, with the knock of the gavel. A crate sells to a fishmonger or a restaurant of the morning for more
 * than at the auction, the day after for less.
 * <p>
 * In Mazara del Vallo the same is done in the afternoon, when the trawlers of the deep sea come in (phase 20 [PV-22], {@link Flotta}).
 */
public final class Asta implements DialogueOptions.Provider {
	public static final SoundEvent MARTELLETTO = TrapaniSounds.register("martelletto_asta");
	static final int BUYERS = 4;

	/** What a player has offered for the lot under the hammer, and the last bid of the town. */
	private record Offerta(int lot, long mine, long town) {
	}

	private static final Map<UUID, Offerta> OFFERS = new HashMap<>();
	/** The lots of the morning that went to a player. */
	private static final Map<Integer, UUID> SOLD = new HashMap<>();
	private static long soldDay = -1;
	private static List<UUID> people = List.of();
	private static Object peopleOf;

	private Asta() {
	}

	public static void register() {
		DialogueOptions.register(new Asta());
		Programme.register(Asta::duty);
		Paesani.register(Asta::paese);
		SetUps.register(day -> {
			SetUps.SetUp here = Banchine.crates(Banchine.TRAPANI, day);
			return here == null ? List.of() : List.of(here);
		});
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			SetUps.SetUp there = Banchine.crates(Banchine.MAZARA, day);
			return there == null || there.x() < x0 || there.x() >= x0 + side || there.z() < z0 || there.z() >= z0 + side ? List.of() : List.of(there);
		});
	}

	static List<AstaPesce.Lotto> lots(Banchine.Sito at, long day) {
		boolean rough = CityWeather.of(day) != CityWeather.Wind.CALMO && !(at == Banchine.MAZARA && Flotta.rientro(day) >= 0);
		return AstaPesce.lots(day + at.numero() * 100_003L, CityCalendar.cycleDay(day), rough, Math.floorMod(CityHash.mix(day / 7), 100L) / 100.0);
	}

	// ------------------------------------------------------------------ the crates and the people

	/** The auctioneer first, then the buyers: fishmongers and restaurateurs of the town, the same every time. */
	static synchronized List<UUID> people() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (peopleOf != census) {
			peopleOf = census;
			people = scelti(census.residents().stream().filter(r -> r.faction.isEmpty()).toList());
		}
		return people;
	}

	private static List<UUID> scelti(List<Resident> from) {
		return from.stream().filter(r -> r.alive && r.identity().age() >= 30 && r.identity().age() <= 72 && (r.profession() == Profession.PESCIVENDOLO || r.profession() == Profession.RISTORATORE))
				.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xA57AL))).limit(BUYERS + 1).map(Resident::id).toList();
	}

	private static List<UUID> mazaresi = List.of();
	private static Object mazaresiOf;

	/** Those of an auction. */
	private static List<UUID> people(Banchine.Sito at) {
		return at == Banchine.TRAPANI ? people() : mazaresi;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		return duty(Banchine.TRAPANI, r, day, hour);
	}

	/** Those of Mazara are known once the people of the town are. */
	private static Programme.Duty paese(Resident r, long day, double hour) {
		if (hour < Banchine.MAZARA.from() - 0.2 || hour >= Banchine.MAZARA.to() + 0.1 || !Banchine.MAZARA.comune().equals(Paesani.town(r.id()))) {
			return null;
		}
		Paesani.Gente of = Paesani.of(r.id());
		if (of != null && of != mazaresiOf && Math.hypot(r.home().doorX() - Banchine.MAZARA.caller()[0], r.home().doorZ() - Banchine.MAZARA.caller()[1]) < 3_000) {
			mazaresiOf = of;
			mazaresi = scelti(of.census().residents().stream().filter(q -> Banchine.MAZARA.comune().equals(Paesani.town(q.id()))).toList());
		}
		return duty(Banchine.MAZARA, r, day, hour);
	}

	private static Programme.Duty duty(Banchine.Sito at, Resident r, long day, double hour) {
		int k = people(at).indexOf(r.id());
		if (k < 0 || !at.on(day) || hour < at.from() - 0.2 || hour >= at.to() + 0.1) {
			return null;
		}
		return k == 0 ? new Programme.Duty(Activity.WORK, at.caller()[0], at.caller()[1]) : new Programme.Duty(Activity.WORK, at.buyers()[0] + at.buyers()[2] * (k - 1), at.buyers()[1] + at.buyers()[3] * (k - 1));
	}

	/** The auction a player is at: the nearer of the two. */
	private static Banchine.Sito sito(ServerPlayer p) {
		return Math.hypot(p.getX() - Banchine.MAZARA.caller()[0], p.getZ() - Banchine.MAZARA.caller()[1]) < 2_000 ? Banchine.MAZARA : Banchine.TRAPANI;
	}

	// ------------------------------------------------------------------ the bidding

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	private static String specie(String code, AstaPesce.Specie s) {
		return ModLang.text(code, "trapani_mafia.asta.specie." + s.key());
	}

	private static Spoken lotLine(String key, AstaPesce.Lotto l, long price) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, l.number(), specie(ModLang.SICILIAN, l.specie()), l.kilos(), Money.format(price)),
				ModLang.text(ModLang.ITALIAN, key, l.number(), specie(ModLang.ITALIAN, l.specie()), l.kilos(), Money.format(price)),
				ModLang.text(ModLang.ENGLISH, key, l.number(), specie(ModLang.ENGLISH, l.specie()), l.kilos(), Money.format(price)), "comune");
	}

	private static boolean calling(CittadinoEntity npc, Resident r, ServerPlayer p) {
		List<UUID> who = people(sito(p));
		return !who.isEmpty() && r.id().equals(who.getFirst()) && r.activity == Activity.WORK && npc.distanceTo(p) <= 8;
	}

	private static AstaPesce.Lotto now(ServerPlayer p) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (day != soldDay) {
			soldDay = day;
			SOLD.clear();
			OFFERS.clear();
		}
		Banchine.Sito at = sito(p);
		if (!at.on(day)) {
			return null;
		}
		List<AstaPesce.Lotto> lots = lots(at, day);
		int k = AstaPesce.current(lots.size(), CityCalendar.hour(clock) - at.shift());
		return k < 0 || SOLD.containsKey(at.numero() * 100 + k) ? null : lots.get(k);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (calling(npc, r, p)) {
			AstaPesce.Lotto l = now(p);
			if (l != null) {
				Offerta o = OFFERS.get(p.getUUID());
				long base = o != null && o.lot() == l.number() ? Math.max(o.mine(), o.town()) : l.start();
				out.add(new DialogueOptions.Option("asta_offro", Component.translatable("trapani_mafia.asta.opzione.offro", Money.format(AstaPesce.raise(base))), 1));
				out.add(new DialogueOptions.Option("asta_lotto", Component.translatable("trapani_mafia.asta.opzione.lotto"), 2));
			}
			return;
		}
		// a fishmonger or a restaurateur at work buys a crate
		ItemStack crate = crate(p);
		if (crate != null && npc.distanceTo(p) <= 8 && r.activity == Activity.WORK && buyer(r)) {
			CompoundTag tag = crate.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			long price = AstaPesce.resale(tag.getLongOr("start", 0), tag.getLongOr("day", 0), CityCalendar.day(p.level().getOverworldClockTime()));
			out.add(new DialogueOptions.Option("asta_vendo", Component.translatable("trapani_mafia.asta.opzione.vendo", crate.getHoverName(), Money.format(price)), 30));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("asta_")) {
			return null;
		}
		if (id.equals("asta_vendo")) {
			ItemStack crate = crate(p);
			if (crate == null || !buyer(r)) {
				return null;
			}
			CompoundTag tag = crate.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			long price = AstaPesce.resale(tag.getLongOr("start", 0), tag.getLongOr("day", 0), CityCalendar.day(p.level().getOverworldClockTime()));
			crate.shrink(1);
			EconomyService.earn(p, price, false, "trapani_mafia.ledger.asta_vendita", r.fullName());
			return DialogueOptions.Reply.of(say("trapani_mafia.asta.dice.compro", Money.format(price)));
		}
		AstaPesce.Lotto l = now(p);
		if (l == null || !calling(npc, r, p)) {
			return new DialogueOptions.Reply(null, true);
		}
		if (id.equals("asta_lotto")) {
			return DialogueOptions.Reply.of(lotLine("trapani_mafia.asta.dice.lotto", l, l.start()));
		}
		Offerta o = OFFERS.get(p.getUUID());
		long base = o != null && o.lot() == l.number() ? Math.max(o.mine(), o.town()) : l.start();
		long bid = AstaPesce.raise(base);
		if (AstaPesce.wins(l, bid)) {
			if (!EconomyService.pay(p, bid, "trapani_mafia.ledger.asta_pesce", r.fullName())) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return null;
			}
			List<AstaPesce.Lotto> lots = lots(sito(p), CityCalendar.day(p.level().getOverworldClockTime()));
			SOLD.put(sito(p).numero() * 100 + lots.indexOf(l), p.getUUID());
			OFFERS.remove(p.getUUID());
			give(p, crateOf(p, l, bid));
			p.level().playSound(null, npc.blockPosition(), MARTELLETTO, SoundSource.NEUTRAL, 1f, 1f);
			return DialogueOptions.Reply.of(lotLine("trapani_mafia.asta.dice.aggiudicato", l, bid));
		}
		// the buyer of the town answers, up to his limit
		long town = Math.min(l.limit(), AstaPesce.raise(bid));
		OFFERS.put(p.getUUID(), new Offerta(l.number(), bid, town));
		List<UUID> who = people(sito(p));
		Resident rival = who.size() > 1 ? ResidentsFeature.resident(who.get(1 + Math.floorMod(l.number(), who.size() - 1))) : null;
		return DialogueOptions.Reply.of(say("trapani_mafia.asta.dice.rilancio", rival == null ? "" : rival.fullName(), Money.format(town)));
	}

	/** The crate of a lot, with what it is and what it cost on its paper. */
	private static ItemStack crateOf(ServerPlayer p, AstaPesce.Lotto l, long paid) {
		Block block = it.trapanimafia.arredi.ArrediFeature.CASSETTA_PESCE;
		ItemStack stack = new ItemStack(block == null ? net.minecraft.world.item.Items.COD : block.asItem());
		CompoundTag tag = new CompoundTag();
		tag.putString("specie", l.specie().key());
		tag.putInt("kilos", l.kilos());
		tag.putLong("start", l.start());
		tag.putLong("paid", paid);
		tag.putLong("day", CityCalendar.day(p.level().getOverworldClockTime()));
		tag.putBoolean("asta", true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		stack.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.asta.cassetta", Component.translatable("trapani_mafia.asta.specie." + l.specie().key()), l.kilos()));
		stack.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trapani_mafia.asta.cassetta.pagata", Money.format(paid)).withStyle(ChatFormatting.GRAY))));
		return stack;
	}

	/** The first crate of the auction in the pockets, or null. */
	private static ItemStack crate(ServerPlayer p) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.isEmpty() && s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("asta", false)) {
				return s;
			}
		}
		return null;
	}

	/** Whether a resident works at a fishmonger or a restaurant, who buy the fish of the morning. */
	private static boolean buyer(Resident r) {
		if (r.work() == null || r.work().poiRef() == 0) {
			return false;
		}
		Poi poi = it.trapanimafia.world.guide.Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		return poi != null && (poi.kind() == PoiKind.FISHMONGER || poi.kind() == PoiKind.RESTAURANT);
	}

	private static void give(ServerPlayer p, ItemStack stack) {
		if (!p.getInventory().add(stack) || !stack.isEmpty()) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
