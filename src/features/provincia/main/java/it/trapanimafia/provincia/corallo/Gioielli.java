package it.trapanimafia.provincia.corallo;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.corallo.Bottega;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The orders to measure of the coral worker (phase 25 [IT-45]): a jewel for somebody, with their name behind it; and the work he passes on to who has a good hand. Server thread. */
public final class Gioielli implements DialogueOptions.Provider {
	private static final String K = PaginaCorallo.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("ordini_corallo", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Ordine> TUTTI = new HashMap<>();
	/** What somebody is choosing: which thing, for whom. */
	private static final Map<UUID, int[]> BOZZE = new HashMap<>();
	private static final Map<String, Item> COSE = new HashMap<>();

	private Gioielli() {
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public static void register() {
		COSE.put("ciondolo_corallo", Bottega.CIONDOLO);
		for (String thing : Ordine.COSE) {
			COSE.computeIfAbsent(thing, name -> TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))))));
		}
		Bottega.fatto = (p, grade) -> {
			Ordine o = di(p);
			if (grade >= 2 && o.mano < 2) {
				p.sendSystemMessage(t("msg.bravo").withStyle(ChatFormatting.GOLD));
			}
			o.mano = Math.max(o.mano, grade);
			salva(p.level().getServer());
		};
		DialogueOptions.register(new Gioielli());
		Pagine.register("corallo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				int[] b = BOZZE.computeIfAbsent(p.getUUID(), k -> new int[] {1, 1});
				Resident whom = scelto(p, b[1]);
				return PaginaCorallo.di(di(p), Ordine.COSE.get(b[0]), whom == null ? "" : whom.fullName(), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Gioielli.tasto(p, action);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, one) -> TUTTI.put(k, GSON.fromJson(one, Ordine.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TUTTI.clear();
			BOZZE.clear();
		});
	}

	private static Ordine di(ServerPlayer p) {
		return TUTTI.computeIfAbsent(p.getUUID().toString(), k -> new Ordine());
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, o) -> all.put(k, GSON.toJson(o)));
		DATI.salva(server, Map.copyOf(all));
	}

	/** The people one could have something made for, the dearest first; the place 0 is oneself. */
	private static Resident scelto(ServerPlayer p, int k) {
		var census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> dear = census.residents().stream().filter(r -> r.alive && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity >= 15)
				.sorted(Comparator.comparingInt((Resident r) -> -r.relationOrNull(p.getUUID()).affinity)).limit(9).toList();
		int at = Math.floorMod(k, dear.size() + 1);
		return at == 0 ? null : dear.get(at - 1);
	}

	private static void tasto(ServerPlayer p, String action) {
		Ordine o = di(p);
		int[] b = BOZZE.computeIfAbsent(p.getUUID(), k -> new int[] {1, 1});
		long day = giorno(p);
		if (o.cosa.isEmpty()) {
			switch (action) {
				case "cosa" -> b[0] = (b[0] + 1) % Ordine.COSE.size();
				case "per" -> b[1]++;
				case "ordina" -> {
					String thing = Ordine.COSE.get(b[0]);
					Resident whom = scelto(p, b[1]);
					if (!EconomyService.pay(p, Ordine.prezzo(thing) / 2, "trapani_mafia.ledger.corallo", Bottega.NAME)) {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
						return;
					}
					o.ordina(thing, whom == null ? "" : whom.id().toString(), whom == null ? "" : whom.fullName(), day);
					p.sendSystemMessage(t("msg.ordinato").withStyle(ChatFormatting.GREEN));
				}
				default -> {
				}
			}
		} else if (action.equals("ritira") && day >= o.pronto) {
			var shop = Bottega.place();
			if (shop == null || Math.hypot(p.getX() - shop.doorX(), p.getZ() - shop.doorZ()) > 16) {
				p.sendSystemMessage(t("msg.in_bottega").withStyle(ChatFormatting.GRAY));
				return;
			}
			if (!EconomyService.pay(p, o.saldo(), "trapani_mafia.ledger.corallo", Bottega.NAME)) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return;
			}
			ItemStack jewel = new ItemStack(COSE.get(o.cosa));
			Resident master = ResidentsFeature.resident(Bottega.master());
			CompoundTag tag = new CompoundTag();
			tag.putInt("grado", 3);
			tag.putString("per", o.per);
			jewel.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			if (!o.nome.isEmpty()) {
				jewel.set(DataComponents.CUSTOM_NAME, t("dedica", PaginaCorallo.cosa(o.cosa), o.nome).withStyle(s -> s.withItalic(false)));
			}
			jewel.set(DataComponents.LORE, new ItemLore(List.of(t("fatto_da", master == null ? Bottega.NAME : master.fullName()).withStyle(ChatFormatting.GOLD))));
			if (!p.getInventory().add(jewel)) {
				p.drop(jewel, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			o.ritirato();
		}
		salva(p.level().getServer());
	}

	// ------------------------------------------------------------------ the work he passes on

	/** Who has asked for it: somebody grown up of the town, always the same for a round. */
	private static Resident cliente(ServerPlayer p, long day) {
		var census = ResidentsFeature.census();
		if (census == null || census.residents().isEmpty()) {
			return null;
		}
		List<Resident> all = List.copyOf(census.residents());
		long h = CityHash.mix(Ordine.giro(day) * 104_729L ^ p.getUUID().getLeastSignificantBits());
		for (int k = 0; k < 60; k++) {
			Resident r = all.get((int) Math.floorMod(h + k * 7_919L, (long) all.size()));
			if (r.alive && r.identity().age() >= 25 && r.faction.isEmpty()) {
				return r;
			}
		}
		return null;
	}

	/** The pendant in the pockets that comes nearest to what is asked for: where it is, or -1. */
	private static int pronto(ServerPlayer p, int grade) {
		int best = -1, how = 9;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			CompoundTag tag = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			int g = tag.getIntOr("grado", 0);
			if (s.is(Bottega.CIONDOLO) && tag.getStringOr("per", "").isEmpty() && g >= grade && g < how) {
				best = i;
				how = g;
			}
		}
		return best;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!r.id().equals(Bottega.master()) || npc.distanceTo(p) > 8 || r.activity != Activity.WORK) {
			return;
		}
		Ordine o = di(p);
		long day = giorno(p);
		if (o.scaduto(day)) {
			p.sendSystemMessage(t("msg.scaduto").withStyle(ChatFormatting.GRAY));
			salva(p.level().getServer());
		}
		out.add(new DialogueOptions.Option("corallo_misura", t(o.cosa.isEmpty() ? "opzione.misura" : "opzione.ritiro"), 28));
		if (!o.cliente.isEmpty() && pronto(p, o.grado) >= 0) {
			out.add(new DialogueOptions.Option("corallo_consegna", t("opzione.consegna", o.cliente), 18));
		} else if (o.offre(day)) {
			out.add(new DialogueOptions.Option("corallo_lavoro", t("opzione.lavoro"), 19));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!r.id().equals(Bottega.master())) {
			return null;
		}
		Ordine o = di(p);
		long day = giorno(p);
		switch (id) {
			case "corallo_misura" -> {
				Pagine.mostra(p, "corallo:");
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo.misura", null).orElse(null));
			}
			case "corallo_lavoro" -> {
				Resident who = o.offre(day) ? cliente(p, day) : null;
				if (who == null) {
					return null;
				}
				String what = o.occasione(day, p.getUUID().getLeastSignificantBits());
				Scelte.chiedi(p, t("lavoro"), t("offerta", who.fullName(), t("occasione." + what), Component.translatable("trapani_mafia.corallo.grado." + Ordine.serve(what)), Money.format(Ordine.paga(Ordine.serve(what)))),
						List.of(new Scelte.Opzione(t("offerta_si"), q -> {
							di(q).prende(who.fullName(), what, giorno(q));
							salva(q.level().getServer());
							q.sendSystemMessage(t("msg.preso", who.fullName()).withStyle(ChatFormatting.GREEN));
						}), Scelte.Opzione.esce(t("offerta_no"), q -> {
							di(q).rifiuta(giorno(q));
							salva(q.level().getServer());
						})));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo.lavoro", null).orElse(null));
			}
			case "corallo_consegna" -> {
				int at = o.cliente.isEmpty() ? -1 : pronto(p, o.grado);
				if (at < 0) {
					return null;
				}
				String who = o.cliente;
				long pay = o.consegna(o.grado, day);
				if (pay > 0) {
					p.getInventory().getItem(at).shrink(1);
					Imprese.vende(p, pay, "trapani_mafia.ledger.corallo_lavoro", who);
					r.relation(p.getUUID()).changeAffinity(5);
					p.sendSystemMessage(t("msg.consegnato", who, Money.format(pay)).withStyle(ChatFormatting.GREEN));
				}
				salva(p.level().getServer());
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "corallo.consegna", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
