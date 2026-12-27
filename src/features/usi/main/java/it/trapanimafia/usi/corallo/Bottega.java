package it.trapanimafia.usi.corallo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The workshop of the coral maker (phase 11 [20]): a ground floor of the old town, «Bottega del Corallo», and the craftsman who works there in the shop hours. He
 * tells the story of the coral of Trapani, sells the branch of coral and the plate of gilded copper, and lets the player try the «retroincastro» at his bench: the
 * pendant that comes out is the player's, as good as the hands were.
 */
public final class Bottega implements DialogueOptions.Provider {
	public static final String NAME = "Bottega del Corallo";
	static final long CORAL_CENTS = 2_500, PLATE_CENTS = 1_000;
	public static Item CORALLO, LAMINA, CIONDOLO;

	/** Server -> client: open the bench, with the seed of the holes and the name of the master. */
	public record Banco(long seed, String master) implements CustomPacketPayload {
		public static final Type<Banco> TYPE = new Type<>(TrapaniIds.id("corallo_banco"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Banco> CODEC = StreamCodec.of((buf, b) -> {
			buf.writeLong(b.seed);
			buf.writeUtf(b.master);
		}, buf -> new Banco(buf.readLong(), buf.readUtf()));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Client -> server: when the file was taken up and put down, tick by tick; not how it went, which is worked out here (phase 32 [NC3-344]). */
	public record Lavoro(long seed, int[] strokes) implements CustomPacketPayload {
		public static final Type<Lavoro> TYPE = new Type<>(TrapaniIds.id("corallo_lavoro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lavoro> CODEC = StreamCodec.of((buf, l) -> {
			buf.writeLong(l.seed);
			buf.writeVarInt(l.strokes.length);
			for (int t : l.strokes) {
				buf.writeVarInt(t);
			}
		}, buf -> {
			long seed = buf.readLong();
			int[] all = new int[Math.clamp(buf.readVarInt(), 0, Retroincastro.COLPI * 2)];
			for (int k = 0; k < all.length; k++) {
				all[k] = buf.readVarInt();
			}
			return new Lavoro(seed, all);
		});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A pendant has come out of somebody's hands, and how well: for who passes them work (phase 25 [IT-45]). */
	public static volatile java.util.function.BiConsumer<ServerPlayer, Integer> fatto = (p, grade) -> {
	};

	/** Who is at the bench now: with which seed, since when by the clock on the wall, that a slow server does not slow down. */
	private record Posto(long seed, long da) {
	}

	private static final Map<UUID, Posto> AT_THE_BENCH = new HashMap<>();
	private static UUID master;
	private static Object masterOf;

	public static void register() {
		CORALLO = TrapaniItems.register("corallo_grezzo", Item::new, new Item.Properties().stacksTo(16)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.corallo_grezzo.lore")))));
		LAMINA = TrapaniItems.register("lamina_rame", Item::new, new Item.Properties().stacksTo(16)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.lamina_rame.lore")))));
		CIONDOLO = TrapaniItems.register("ciondolo_corallo", Item::new, new Item.Properties().stacksTo(1));
		PayloadTypeRegistry.clientboundPlay().register(Banco.TYPE, Banco.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Lavoro.TYPE, Lavoro.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Lavoro.TYPE, (l, context) -> done(context.player(), l));
		DialogueOptions.register(new Bottega());
		Programme.register(Bottega::duty);
	}

	/** Where the workshop is. */
	public static OurPlaces.Place place() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		for (OurPlaces.Place p : OurPlaces.all(city.data(), city.index())) {
			if (NAME.equals(p.name())) {
				return p;
			}
		}
		return null;
	}

	/** The master: a craftsman of the town between forty-five and seventy-five, the same every time. */
	public static synchronized UUID master() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (masterOf != census) {
			masterOf = census;
			master = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.ARTIGIANO && r.identity().age() >= 45 && r.identity().age() <= 75)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xC0BA11L))).map(Resident::id).orElse(null);
		}
		return master;
	}

	/** At the bench, Monday to Saturday, half past nine to one and half past four to half past seven. */
	static boolean open(long day, double hour) {
		return CityCalendar.weekday(day) < 6 && !CityCalendar.holiday(day) && (hour >= 9.5 && hour < 13 || hour >= 16.5 && hour < 19.5);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!r.id().equals(master()) || !open(day, hour)) {
			return null;
		}
		OurPlaces.Place p = place();
		return p == null ? null : new Programme.Duty(Activity.WORK, p.doorX(), p.doorZ());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!r.id().equals(master()) || npc.distanceTo(p) > 8 || r.activity != Activity.WORK) {
			return;
		}
		out.add(new DialogueOptions.Option("corallo_storia", Component.translatable("trapani_mafia.corallo.opzione_storia"), 30));
		out.add(new DialogueOptions.Option("corallo_ramo", Component.translatable("trapani_mafia.corallo.opzione_ramo", Money.format(CORAL_CENTS)), 31));
		out.add(new DialogueOptions.Option("corallo_lamina", Component.translatable("trapani_mafia.corallo.opzione_lamina", Money.format(PLATE_CENTS)), 32));
		if (has(p, CORALLO) && has(p, LAMINA)) {
			out.add(new DialogueOptions.Option("corallo_banco", Component.translatable("trapani_mafia.corallo.opzione_banco"), 20));
		}
	}

	private static void take(ServerPlayer p, Item item) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(item)) {
				p.getInventory().removeItem(i, 1);
				return;
			}
		}
	}

	private static boolean has(ServerPlayer p, Item item) {
		return p.getInventory().countItem(item) > 0;
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "corallo_storia" -> {
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo_storia", null).orElse(null));
			}
			case "corallo_ramo", "corallo_lamina" -> {
				boolean coral = id.equals("corallo_ramo");
				if (!EconomyService.pay(p, coral ? CORAL_CENTS : PLATE_CENTS, "trapani_mafia.ledger.corallo", NAME)) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return null;
				}
				ItemStack stack = new ItemStack(coral ? CORALLO : LAMINA);
				if (!p.getInventory().add(stack)) {
					p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo_vendita", null).orElse(null));
			}
			case "corallo_banco" -> {
				if (!has(p, CORALLO) || !has(p, LAMINA)) {
					return null;
				}
				take(p, CORALLO);
				take(p, LAMINA);
				long seed = p.getRandom().nextLong();
				AT_THE_BENCH.put(p.getUUID(), new Posto(seed, net.minecraft.util.Util.getMillis()));
				ServerPlayNetworking.send(p, new Banco(seed, r.fullName()));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo_banco", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	/** The work is over: the pendant, as good as it came; nothing if too many beads were lost. */
	private static void done(ServerPlayer p, Lavoro l) {
		Posto at = AT_THE_BENCH.remove(p.getUUID());
		if (at == null || at.seed != l.seed()) {
			return;
		}
		int grade = Retroincastro.grade(Retroincastro.rifatta(at.seed, l.strokes(), (net.minecraft.util.Util.getMillis() - at.da) / 50 + 60));
		if (grade == 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.corallo.niente").withStyle(ChatFormatting.GRAY));
			return;
		}
		ItemStack pendant = new ItemStack(CIONDOLO);
		pendant.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("trapani_mafia.corallo.grado." + grade).withStyle(ChatFormatting.GOLD),
				Component.translatable("item.trapani_mafia.ciondolo_corallo.lore"))));
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putInt("grado", grade);
		pendant.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		fatto.accept(p, grade);
		if (!p.getInventory().add(pendant)) {
			p.drop(pendant, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.corallo.fatto." + grade).withStyle(ChatFormatting.GOLD));
	}
}
