package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Orari;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * What one does for others in the towns (phase 20 [PV-30, PV-36]): the medicines of an old person from the chemist on duty, that may be two towns away; their shopping up the stairs; the
 * bread for an island whose boat has stayed in the harbour. One at a time, with the thing really in the bag; at the end petrol money at most, something from the larder, and a town
 * where it is a little easier to stay.
 */
public final class Commissioni implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.commissioni.";
	/** What it may be, by its name in the texts. */
	public static final String MEDICINE = "medicine", SPESA = "spesa", PANE = "pane", PACCO = "pacco", GIU = "giu";
	/** How near a door counts as there. */
	private static final double PORTA = 6.5;

	/**
	 * One of them.
	 *
	 * @param chi    who it is for, by name; {@code persona} who they are, empty when it is for a whole town
	 * @param daX    where the thing is taken, {@code daDove} the name of the place; {@code aX} where it goes, {@code aDove} the same
	 * @param presa  whether it is in the bag already; {@code scade} the last day it is of use
	 */
	public record Commissione(String tipo, String comune, String chi, String persona, int daX, int daZ, String daDove, int aX, int aZ, String aDove, boolean presa, long scade) {
		static final Codec<Commissione> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("tipo").forGetter(Commissione::tipo), Codec.STRING.fieldOf("comune").forGetter(Commissione::comune),
				Codec.STRING.fieldOf("chi").forGetter(Commissione::chi), Codec.STRING.optionalFieldOf("persona", "").forGetter(Commissione::persona), Codec.INT.fieldOf("da_x").forGetter(Commissione::daX),
				Codec.INT.fieldOf("da_z").forGetter(Commissione::daZ), Codec.STRING.fieldOf("da").forGetter(Commissione::daDove), Codec.INT.fieldOf("a_x").forGetter(Commissione::aX), Codec.INT.fieldOf("a_z").forGetter(Commissione::aZ),
				Codec.STRING.fieldOf("a").forGetter(Commissione::aDove), Codec.BOOL.fieldOf("presa").forGetter(Commissione::presa), Codec.LONG.fieldOf("scade").forGetter(Commissione::scade)).apply(i, Commissione::new));

		Commissione in(int x, int z, String where) {
			return new Commissione(tipo, comune, chi, persona, x, z, where, aX, aZ, aDove, presa, scade);
		}

		/** The door of who waits for it, once one is near enough to know it. */
		Commissione aPorta(int x, int z, String where) {
			return new Commissione(tipo, comune, chi, persona, daX, daZ, daDove, x, z, where, presa, scade);
		}

		Commissione conLaRoba() {
			return new Commissione(tipo, comune, chi, persona, daX, daZ, daDove, aX, aZ, aDove, true, scade);
		}

		/** Where one has to go now. */
		public int x() {
			return presa ? aX : daX;
		}

		public int z() {
			return presa ? aZ : daZ;
		}

		public String dove() {
			return presa ? aDove : daDove;
		}
	}

	/** On the player, who sees it on the phone. */
	public static final AttachmentType<Commissione> IN_CORSO = AttachmentRegistry.create(TrapaniIds.id("commissione"),
			b -> b.persistent(Commissione.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodecTrusted(Commissione.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** Client -> server: from the phone, «pane» with an island to bring it there, «basta» to give up. */
	public record Chiedi(String che, String comune) implements CustomPacketPayload {
		public static final Type<Chiedi> TYPE = new Type<>(TrapaniIds.id("commissione_chiedi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiedi> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Chiedi::che, ByteBufCodecs.stringUtf8(40), Chiedi::comune, Chiedi::new);

		@Override
		public Type<Chiedi> type() {
			return TYPE;
		}
	}

	/** When the last box of somebody left: not another one for a week. */
	private static final it.trapanimafia.core.Oggi FATTI_GIU = new it.trapanimafia.core.Oggi("commissione_giu");
	/** Who has been helped today, whoever did it: they need nothing else until tomorrow. */
	private static final it.trapanimafia.core.Oggi AIUTATI = new it.trapanimafia.core.Oggi("commissione_fatta");

	static boolean spedito(UUID mother, long day) {
		return day - FATTI_GIU.getOrDefault(mother.toString(), Long.MIN_VALUE / 2) < 7;
	}

	private Commissioni() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiedi.TYPE, Chiedi.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiedi.TYPE, (c, context) -> chiede(context.player(), c));
		DialogueOptions.register(new Commissioni());
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 9) {
				for (ServerPlayer p : List.copyOf(level.players())) {
					Commissione c = p.getAttached(IN_CORSO);
					if (c != null) {
						segue(level, p, c);
					}
				}
			}
		});
	}

	static Item roba(String kind) {
		return kind.equals(PACCO) ? it.trapanimafia.events.corrieri.MestiereCorriere.PACCO : PersonaggiFeature.item(switch (kind) {
			case MEDICINE -> Accessorio.SACCHETTO_FARMACIA;
			case SPESA -> Accessorio.BORSA_SPESA;
			case GIU -> Accessorio.SCATOLA_TRASLOCO;
			default -> Accessorio.CASSETTA_PANE;
		});
	}

	// ------------------------------------------------------------------ who asks

	/** Whether an old person of a town needs something on a day, and what: the medicines when it is late or a feast or there is no doctor, else the shopping. Null for most, most days. */
	static String bisogno(StatoProvincia s, Comuni.Profilo c, Resident r, long day, double hour) {
		if (r.identity().age() < 66 || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x5E1L), 100L) >= 42) {
			return null;
		}
		boolean shut = !Orari.open(PoiKind.PHARMACY, day, hour) || Demografia.di(s, c.id()).medici == 0;
		return shut || Math.floorMod(r.id().getMostSignificantBits() ^ day, 3L) == 0 ? MEDICINE : SPESA;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null || npc.distanceTo(p) > 8 || p.getAttached(IN_CORSO) != null) {
			return;
		}
		long clock = npc.level().getOverworldClockTime();
		if (AIUTATI.getOrDefault(r.id(), -1) != CityCalendar.day(clock) && bisogno(s, Comuni.of(town), r, CityCalendar.day(clock), CityCalendar.hour(clock)) != null) {
			out.add(new DialogueOptions.Option("commissione", Component.translatable(KEY + "opzione"), 27));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String town = id.equals("commissione") ? Paesani.town(r.id()) : null;
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null || p.getAttached(IN_CORSO) != null) {
			return null;
		}
		Comuni.Profilo c = Comuni.of(town);
		long clock = npc.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		String kind = AIUTATI.getOrDefault(r.id(), -1) == day ? null : bisogno(s, c, r, day, CityCalendar.hour(clock));
		if (kind == null) {
			return null;
		}
		String name = r.fullName(), home = (r.home().street() + " " + r.home().number()).trim();
		int hx = r.home().doorX(), hz = r.home().doorZ();
		if (kind.equals(SPESA)) {
			Poi shop = Luoghi.vicini(hx, hz, 1_400, k -> k == PoiKind.CONVENIENCE || k == PoiKind.SUPERMARKET || k == PoiKind.GREENGROCER || k == PoiKind.BAKERY).stream().findFirst().orElse(null);
			if (shop == null) {
				kind = MEDICINE; // there is no shop left in the town: the chemist of another
			} else {
				int[] door = Luoghi.davanti(shop, hx, hz);
				comincia(p, new Commissione(SPESA, town, name, r.id().toString(), door[0], door[1], c.nome(), hx, hz, home, false, day));
				return dice(SPESA, r, c.nome());
			}
		}
		Comuni.Profilo duty = Demografia.farmacia(c.zona(), day);
		int[] at = Piazze.centro(duty.id());
		comincia(p, new Commissione(MEDICINE, town, name, r.id().toString(), at[0], at[1], duty.nome(), hx, hz, home, false, day + 1));
		return dice(duty == c ? "medicine_qui" : MEDICINE, r, duty.nome());
	}

	private static DialogueOptions.Reply dice(String what, Resident r, String where) {
		String key = KEY + "chiede." + what + "." + r.identity().index() % 2;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key, where), ModLang.text(ModLang.ITALIAN, key, where), ModLang.text(ModLang.ENGLISH, key, where), "comune"));
	}

	private static void comincia(ServerPlayer p, Commissione c) {
		p.setAttached(IN_CORSO, c);
		meta(p, c);
		p.sendSystemMessage(Component.translatable(KEY + "prendi." + c.tipo(), c.chi(), c.daDove()).withStyle(ChatFormatting.YELLOW));
	}

	/** The box of good things a mother sends to a child who lives far away (phase 20 [PV-42]): from her hands to the post office of the town. False when the hands are full or one is on an errand already. */
	static boolean daGiu(ServerPlayer p, Resident mother, String town, String child) {
		int hx = mother.home().doorX(), hz = mother.home().doorZ();
		if (p.getAttached(IN_CORSO) != null || !p.getInventory().add(new ItemStack(roba(GIU)))) {
			return false;
		}
		Poi post = Luoghi.vicini(hx, hz, 2_200, k -> k == PoiKind.POST_OFFICE || k == PoiKind.TOBACCO).stream().findFirst().orElse(null);
		int[] to = post == null ? Piazze.centro(town) : Luoghi.davanti(post, hx, hz);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Commissione c = new Commissione(GIU, town, mother.fullName(), mother.id().toString(), hx, hz, Comuni.of(town).nome(), to[0], to[1], Comuni.of(town).nome(), true, day + 1);
		p.setAttached(IN_CORSO, c);
		meta(p, c);
		p.sendSystemMessage(Component.translatable(KEY + "presa.giu", child, c.aDove()).withStyle(ChatFormatting.YELLOW));
		return true;
	}

	private static void meta(ServerPlayer p, Commissione c) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, c == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta(c.x(), c.z(), c.dove(), 0xFF2E9A5B));
		}
	}

	// ------------------------------------------------------------------ the bread of the island

	/** Whether an island waits for bread today: its shelves have been without for two days, and the boat goes. Both sides. */
	public static boolean pane(StatoProvincia s, String comune, long day) {
		return Comuni.of(comune).isola() && s.pane.getOrDefault(comune, Long.MIN_VALUE) >= day - 1 && Mari.oggi(Mari.of(comune.equals("favignana") ? "egadi" : "pantelleria"), day) == Mari.Esito.PARTE;
	}

	private static void chiede(ServerPlayer p, Chiedi q) {
		Commissione now = p.getAttached(IN_CORSO);
		if (q.che().equals("basta")) {
			if (now != null) {
				togli(p, now);
				p.removeAttached(IN_CORSO);
				meta(p, null);
				p.sendSystemMessage(Component.translatable(KEY + "basta").withStyle(ChatFormatting.GRAY));
			}
			return;
		}
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (now == null && q.che().equals(PACCO) && Comuni.IDS.contains(q.comune())) {
			pacco(p, s, q.comune(), day, CityCalendar.hour(p.level().getOverworldClockTime()));
			return;
		}
		if (now != null || !q.che().equals(PANE) || !Comuni.IDS.contains(q.comune()) || !pane(s, q.comune(), day)) {
			p.sendSystemMessage(Component.translatable(KEY + (now != null ? "gia" : "non_serve")).withStyle(ChatFormatting.GRAY));
			return;
		}
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.comune().equals(q.comune()) && f.mezzo() == Fermate.Mezzo.NAVE) {
				comincia(p, new Commissione(PANE, q.comune(), Comuni.of(q.comune()).nome(), "", MOLO[0], MOLO[1], "Trapani", f.x(), f.z(), f.nome(), false, day + 1));
				return;
			}
		}
	}

	/** The quay of the hydrofoils in Trapani (viaggi/Rotte). */
	static final int[] MOLO = {-110, 488};

	// ------------------------------------------------------------------ the parcels from one town to another [PV-34]

	private static void pacco(ServerPlayer p, StatoProvincia s, String da, long day, double hour) {
		Comuni.Profilo to = PacchiPaesi.destinazione(da, day, hour);
		int[] from = Piazze.centro(da);
		if (to == null || Math.hypot(p.getX() - from[0], p.getZ() - from[1]) > 2_500) {
			p.sendSystemMessage(Component.translatable(KEY + "pacco_non_ora", Comuni.of(da).nome()).withStyle(ChatFormatting.GRAY));
			return;
		}
		Poi counter = Luoghi.vicini(from[0], from[1], 1_500, k -> k == PoiKind.POST_OFFICE || k == PoiKind.TOBACCO || k == PoiKind.NEWSAGENT).stream().findFirst().orElse(null);
		int[] at = counter == null ? from : Luoghi.davanti(counter, from[0], from[1]), square = Piazze.centro(to.id());
		comincia(p, new Commissione(PACCO, to.id(), to.nome(), da, at[0], at[1], Comuni.of(da).nome(), square[0], square[1], to.nome(), false, day));
	}

	/** Who waits for it: one of the shops of the town, always the same for the same day. */
	private static Poi negozio(Commissione c) {
		List<Poi> shops = Luoghi.vicini(c.aX(), c.aZ(), 1_300, k -> k == PoiKind.HARDWARE || k == PoiKind.CLOTHES || k == PoiKind.SHOES || k == PoiKind.PHARMACY || k == PoiKind.CONVENIENCE || k == PoiKind.GIFT || k == PoiKind.BAR || k == PoiKind.HAIRDRESSER);
		return shops.isEmpty() ? null : shops.get((int) Math.floorMod(CityHash.mix(c.scade() * 31 + c.daX()), (long) Math.min(12, shops.size())));
	}

	// ------------------------------------------------------------------ on the way

	private static void segue(ServerLevel city, ServerPlayer p, Commissione c) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (day > c.scade()) {
			togli(p, c);
			p.removeAttached(IN_CORSO);
			meta(p, null);
			p.sendSystemMessage(Component.translatable(KEY + "scaduta", c.chi()).withStyle(ChatFormatting.GRAY));
			return;
		}
		if (!c.presa() && c.tipo().equals(MEDICINE) && c.daDove().equals(comune(c.daDove())) && Math.hypot(p.getX() - c.daX(), p.getZ() - c.daZ()) < 1_100) {
			// now that the town is near, the door of its chemist
			Poi green = Luoghi.vicini(c.daX(), c.daZ(), 1_700, k -> k == PoiKind.PHARMACY).stream().findFirst().orElse(null);
			if (green != null) {
				int[] door = Luoghi.davanti(green, c.daX(), c.daZ());
				c = c.in(door[0], door[1], "Farmacia, " + c.daDove());
				p.setAttached(IN_CORSO, c);
				meta(p, c);
			}
		}
		if (c.presa() && c.tipo().equals(PACCO) && c.aDove().equals(comune(c.aDove())) && Math.hypot(p.getX() - c.aX(), p.getZ() - c.aZ()) < 1_000) {
			Poi shop = negozio(c);
			if (shop != null) {
				int[] door = Luoghi.davanti(shop, c.aX(), c.aZ());
				c = c.aPorta(door[0], door[1], ModLang.text(ModLang.ITALIAN, KEY + "destinatario." + shop.kind().name().toLowerCase(java.util.Locale.ROOT)) + ", " + c.aDove());
				p.setAttached(IN_CORSO, c);
				meta(p, c);
			}
		}
		if (city.getGameTime() % 600 == 9) {
			meta(p, c); // whoever has just come back finds the pin again
		}
		if (Math.hypot(p.getX() - c.x() - 0.5, p.getZ() - c.z() - 0.5) > PORTA + (c.tipo().equals(PANE) ? 8 : 0) || p.isPassenger()) {
			return;
		}
		if (!c.presa()) {
			if (c.tipo().equals(SPESA) && !Orari.open(PoiKind.CONVENIENCE, day, CityCalendar.hour(clock))) {
				p.sendOverlayMessage(Component.translatable(KEY + "negozio_chiuso").withStyle(ChatFormatting.GRAY));
				return;
			}
			if (!p.getInventory().add(new ItemStack(roba(c.tipo())))) {
				p.sendOverlayMessage(Component.translatable(KEY + "mani_piene").withStyle(ChatFormatting.RED));
				return;
			}
			c = c.conLaRoba();
			p.setAttached(IN_CORSO, c);
			meta(p, c);
			city.playSound(null, p.blockPosition(), c.tipo().equals(MEDICINE) ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
			p.sendSystemMessage(Component.translatable(KEY + "presa." + c.tipo(), c.chi(), c.aDove()).withStyle(ChatFormatting.YELLOW));
			return;
		}
		Item thing = roba(c.tipo());
		if (!p.getInventory().contains(q -> q.is(thing))) {
			p.sendOverlayMessage(Component.translatable(KEY + "dove_l_hai_messa").withStyle(ChatFormatting.RED));
			return;
		}
		consegna(city, p, c, day);
	}

	/** The name of a comune when a place is only that, and not yet a door. */
	private static String comune(String where) {
		return Comuni.all().stream().map(Comuni.Profilo::nome).filter(n -> n.equals(where)).findFirst().orElse("");
	}

	private static void togli(ServerPlayer p, Commissione c) {
		if (c.presa()) {
			p.getInventory().clearOrCountMatchingItems(q -> q.is(roba(c.tipo())), false, 1, p.inventoryMenu.getCraftSlots());
		}
	}

	private static void consegna(ServerLevel city, ServerPlayer p, Commissione c, long day) {
		togli(p, c);
		p.removeAttached(IN_CORSO);
		meta(p, null);
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		Resident r = c.persona().isEmpty() || c.tipo().equals(PACCO) ? null : Paesani.get(UUID.fromString(c.persona()));
		int k = r == null ? 0 : r.identity().index() % 3;
		if (c.tipo().equals(GIU)) {
			FATTI_GIU.put(c.persona(), day);
		} else if (r != null) {
			AIUTATI.put(r.id(), day);
		}
		if (r != null) {
			r.relation(p.getUUID()).changeAffinity(14);
			r.relation(p.getUUID()).remember("commissione");
			CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
			if (e != null && e.distanceTo(p) < 14) {
				String key = KEY + "grazie." + c.tipo() + "." + k;
				e.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 140);
			}
		}
		long petrol = switch (c.tipo()) {
			case MEDICINE -> 200 + (long) Math.min(1_800, Math.hypot(c.daX() - c.aX(), c.daZ() - c.aZ()) / 10);
			case PANE -> 3_000;
			case PACCO -> PacchiPaesi.compenso(s, c.persona(), c.comune()); // of a parcel one keeps the town it comes from
			default -> 0;
		};
		if (petrol > 0) {
			EconomyService.earn(p, petrol, c.tipo().equals(PACCO), c.tipo().equals(PACCO) ? "trapani_mafia.ledger.pacco_paesi" : "trapani_mafia.ledger.commissione", c.chi());
		}
		// and something from the larder, that cannot be refused
		String[] gifts = {"trapani_mafia:olive_condite", "trapani_mafia:pecorino", "trapani_mafia:mandorle"};
		if (c.tipo().equals(PACCO)) {
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6f, 1.5f);
		} else if (!c.tipo().equals(PANE)) {
			p.getInventory().add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(gifts[k])), 2));
		} else {
			s.scorte.put(c.comune(), Mari.PIENO);
			s.pane.remove(c.comune());
			Isole.riempi(city.getServer(), c.comune());
			s.nota(day, c.comune(), "isola_pane_volontario");
		}
		s.muovi(c.comune(), Problema.SPOPOLAMENTO, c.tipo().equals(PANE) ? 1.2 : c.tipo().equals(PACCO) ? 0.2 : 0.7);
		ProvinciaServer.save(city.getServer());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, c.tipo().equals(PACCO) ? 1 : 2));
		city.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7f, 0.9f);
		p.sendSystemMessage(Component.translatable(KEY + "fatta." + c.tipo(), c.chi(), Money.format(petrol)).withStyle(ChatFormatting.GREEN));
	}
}
