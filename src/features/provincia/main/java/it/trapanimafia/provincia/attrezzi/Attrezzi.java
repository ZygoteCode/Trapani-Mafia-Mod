package it.trapanimafia.provincia.attrezzi;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * The tools of the land in the hands of who plays (phase 25 [IT-5]): they wear out, they are never lost; whoever keeps a hardware shop mends them, and so does the consortium; at the edge of a plot, on a
 * farm, in a courtyard there is a shed to leave them in. Server thread.
 */
public final class Attrezzi implements DialogueOptions.Provider {
	private static final String K = PaginaAttrezzi.K;
	private static final DelMondo<Map<String, String>> CAPANNI = new DelMondo<>("capanni", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** Whose a shed is, by the first word of its name: "orto", "podere", "casa". */
	private static final Map<String, BiPredicate<ServerPlayer, String>> DI_CHI = new HashMap<>();
	/** How near the shopkeeper has to be to their shop. */
	private static final double BOTTEGA = 14;

	private Attrezzi() {
	}

	public static void register() {
		for (Attrezzo a : Attrezzo.values()) {
			TrapaniItems.register(a.id, Item::new, new Item.Properties().durability(a.usi() + 1).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + a.id + ".lore")))));
		}
		DialogueOptions.register(new Attrezzi());
		Pagine.register("capanno", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return mio(p, about) ? PaginaAttrezzi.capanno(capanno(p, about), addosso(p).size()) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (mio(p, about)) {
					Attrezzi.capanno(p, about, action.split(":"));
				}
			}
		});
		Pagine.register("attrezzi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaAttrezzi.ripara(consumati(p).stream().map(Attrezzi::voce).toList());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				String[] w = action.split(":");
				if (w[0].equals("ripara") && w.length > 1 && w[1].matches("\\d{1,2}")) {
					ripara(p, Integer.parseInt(w[1]));
				}
			}
		});
		ConsorzioAgrario.register();
	}

	/** Says who may open the sheds whose name begins so. */
	public static void diChi(String kind, BiPredicate<ServerPlayer, String> whose) {
		DI_CHI.put(kind, whose);
	}

	// ------------------------------------------------------------------ in the hand

	/** What a thing is among the tools, or null. */
	public static Attrezzo di(ItemStack s) {
		return s.isEmpty() ? null : Attrezzo.di(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
	}

	/** Whether what is in the hand is a tool of a kind, good or plain. */
	public static boolean in(ItemStack s, Attrezzo kind) {
		Attrezzo a = di(s);
		return a != null && a.tipo() == kind;
	}

	/** Uses it once. @return what the stroke is worth, or 0 when its handle has gone */
	public static int usa(ServerPlayer p, ItemStack s) {
		Attrezzo a = di(s);
		int worn = s.getDamageValue();
		if (a == null) {
			return 0;
		}
		if (a.rotto(worn)) {
			p.sendOverlayMessage(Component.translatable(K + "msg.rotto", PaginaAttrezzi.nome(a)).withStyle(ChatFormatting.RED));
			return 0;
		}
		s.setDamageValue(worn + 1);
		if (a.rotto(worn + 1)) {
			p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
			p.sendSystemMessage(Component.translatable(K + "msg.si_rompe", PaginaAttrezzi.nome(a)).withStyle(ChatFormatting.GOLD));
		}
		return a.vale(worn);
	}

	/** A tool of a kind that works, wherever who plays has it with them; empty for none. */
	public static ItemStack ha(ServerPlayer p, Attrezzo kind) {
		for (ItemStack s : p.getInventory()) {
			Attrezzo a = di(s);
			if (a != null && a.tipo() == kind && !a.rotto(s.getDamageValue())) {
				return s;
			}
		}
		return ItemStack.EMPTY;
	}

	private static List<ItemStack> addosso(ServerPlayer p) {
		List<ItemStack> out = new ArrayList<>();
		for (ItemStack s : p.getInventory()) {
			if (di(s) != null) {
				out.add(s);
			}
		}
		return out;
	}

	static List<ItemStack> consumati(ServerPlayer p) {
		return addosso(p).stream().filter(s -> s.getDamageValue() > 0).toList();
	}

	private static Capanno.Voce voce(ItemStack s) {
		return new Capanno.Voce(di(s), s.getDamageValue());
	}

	static void da(ServerPlayer p, String item, int worn) {
		ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(item)));
		if (worn > 0) {
			s.setDamageValue(worn);
		}
		p.getInventory().placeItemBackInInventory(s, Prediction.SERVER_ONLY);
	}

	private static void ripara(ServerPlayer p, int k) {
		List<ItemStack> all = consumati(p);
		if (k >= all.size()) {
			return;
		}
		ItemStack s = all.get(k);
		long cost = di(s).riparazione(s.getDamageValue());
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.attrezzi", "")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
			return;
		}
		s.setDamageValue(0);
		p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.35f, 1.5f);
		p.sendOverlayMessage(Component.translatable(K + "msg.riparato", s.getHoverName()).withStyle(ChatFormatting.GREEN));
	}

	// ------------------------------------------------------------------ the sheds

	private static boolean mio(ServerPlayer p, String shed) {
		BiPredicate<ServerPlayer, String> whose = DI_CHI.get(shed.contains("/") ? shed.substring(0, shed.indexOf('/')) : shed);
		return whose != null && whose.test(p, shed.substring(shed.indexOf('/') + 1));
	}

	/** The shed with what is in it; empty the first time. */
	private static Capanno capanno(ServerPlayer p, String shed) {
		String kept = CAPANNI.di(p.level().getServer()).get(shed);
		return kept == null ? new Capanno() : GSON.fromJson(kept, Capanno.class);
	}

	private static void salva(net.minecraft.server.MinecraftServer server, String shed, Capanno c) {
		Map<String, String> all = new HashMap<>(CAPANNI.di(server));
		if (c.dentro.isEmpty()) {
			all.remove(shed);
		} else {
			all.put(shed, GSON.toJson(c));
		}
		CAPANNI.salva(server, Map.copyOf(all));
	}

	/** Opens the door of a shed for whom it is of. @return whether it was theirs */
	public static boolean apre(ServerPlayer p, String shed) {
		if (!mio(p, shed)) {
			return false;
		}
		p.level().playSound(null, p.blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 0.5f, 1.2f);
		Pagine.mostra(p, "capanno:" + shed);
		return true;
	}

	private static void capanno(ServerPlayer p, String shed, String[] w) {
		Capanno c = capanno(p, shed);
		if (w[0].equals("posa")) {
			for (ItemStack s : addosso(p)) {
				if (c.mette(di(s), s.getDamageValue())) {
					s.shrink(1);
				}
			}
		} else if (w[0].equals("prende") && w.length > 1 && w[1].matches("\\d{1,2}")) {
			Capanno.Voce v = c.prende(Integer.parseInt(w[1]));
			if (v != null) {
				da(p, v.attrezzo().id, v.consumo());
			}
		}
		salva(p.level().getServer(), shed, c);
	}

	/** Somebody has been at a shed in the night (phase 25 [IT-48]): one of the tools is gone. @return which, or null when there was nothing */
	public static Attrezzo sparisce(net.minecraft.server.MinecraftServer server, String shed) {
		String kept = CAPANNI.di(server).get(shed);
		Capanno c = kept == null ? null : GSON.fromJson(kept, Capanno.class);
		Capanno.Voce gone = c == null ? null : c.prende(0);
		if (gone == null) {
			return null;
		}
		salva(server, shed, c);
		return gone.attrezzo();
	}

	// ------------------------------------------------------------------ who mends them

	private static boolean ferramenta(CittadinoEntity npc) {
		return !Luoghi.vicini(npc.getX(), npc.getZ(), BOTTEGA, k -> k == PoiKind.HARDWARE).isEmpty();
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.activity() == Activity.WORK && !consumati(p).isEmpty() && ferramenta(npc)) {
			out.add(new DialogueOptions.Option("attrezzi_ripara", Component.translatable(K + "opzione.ripara"), 21));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("attrezzi_ripara")) {
			return null;
		}
		Pagine.mostra(p, "attrezzi");
		return new DialogueOptions.Reply(it.trapanimafia.dialogue.Dialogue.say(npc, r, p, "attrezzi_ripara", null).orElse(null), true);
	}
}
