package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.guide.Messe.Tipo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The papers of the parish office, and what one of them is good for (phase 23 [CC-4]): who has the certificate may stand godparent at the baptism or the confirmation of a family they are friends with.
 * From then on they are cumpari, which in Sicily is a relation: a tray put aside at Easter and at Christmas, and a door that opens. What one leaves at the office is an offering and goes to the larder;
 * nothing is an answer like the others. Server thread.
 */
public final class Segreteria implements DialogueOptions.Provider {
	private static final String K = PaginaParrocchia.K + "ufficio.";
	private static final DelMondo<Map<String, Pratica>> PRATICHE = new DelMondo<>("pratiche_parrocchia", Codec.unboundedMap(Codec.STRING, Pratica.CODEC), Map.of());
	/** The families each player is cumpari with: the people of the feast they stood for. */
	private static final DelMondo<Map<String, List<String>>> COMPARI = new DelMondo<>("compari", Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()), Map.of());
	/** The last feast the trays were announced to each player. */
	private static final DelMondo<Map<String, Long>> VASSOI = new DelMondo<>("compari_vassoi", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	/** How dear one has to be to be asked. */
	static final int CARO = 35;
	private static final String CARTA = "trapani_mafia:certificato_parrocchiale";

	private Segreteria() {
	}

	static void register() {
		DialogueOptions.register(new Segreteria());
	}

	private static <T> void salva(DelMondo<Map<String, T>> where, MinecraftServer server, String key, T value) {
		Map<String, T> all = new HashMap<>(where.di(server));
		if (value == null) {
			all.remove(key);
		} else {
			all.put(key, value);
		}
		where.salva(server, Map.copyOf(all));
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static ItemStack cosa(String id, int n) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), n);
	}

	private static ItemStack certificato(ServerPlayer p) {
		var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(CARTA));
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(item)) {
				return p.getInventory().getItem(i);
			}
		}
		return null;
	}

	/** Easter Sunday and the day of Christmas. */
	static boolean festa(long day) {
		int c = CityCalendar.cycleDay(day);
		return c == CityCalendar.EASTER_DAY || c == CityCalendar.CYCLE - 1;
	}

	// ------------------------------------------------------------------ the telephone

	static void avvisi(MinecraftServer server, ServerPlayer p, long day, double hour) {
		Pratica q = PRATICHE.di(server).get(chi(p));
		if (q != null && q.daDire(day, hour)) {
			if (q.stato() == Pratica.SPEDITA) {
				salva(PRATICHE, server, chi(p), null);
				PhoneService.notify(p, t("cugino"), "cugino", t("sms.cugino"));
			} else {
				salva(PRATICHE, server, chi(p), q.avvisata());
				PhoneService.notify(p, Component.translatable(PaginaParrocchia.K + "mittente"), "parrocchia", t("sms.pronto", q.nome()));
			}
		}
		List<String> mine = COMPARI.di(server).getOrDefault(chi(p), List.of());
		if (!mine.isEmpty() && festa(day) && hour >= 9 && VASSOI.di(server).getOrDefault(chi(p), -1L) != day) {
			salva(VASSOI, server, chi(p), day);
			Resident one = ResidentsFeature.resident(UUID.fromString(mine.getLast()));
			if (one != null && one.alive) {
				PhoneService.detta(p, one.identity().firstName(), "compare", K + "sms.vassoio", one.home().street(), one.home().number());
			}
		}
	}

	// ------------------------------------------------------------------ at the feast

	/** A family that asks a friend to stand godparent, two days before. */
	static void chiede(ServerPlayer p, Cerimonie.Festa f, Resident who) {
		Tipo what = f.che().tipo();
		if ((what == Tipo.BATTESIMO || what == Tipo.CRESIMA) && who != null && who.relation(p.getUUID()).affinity >= CARO) {
			PhoneService.detta(p, who.identity().firstName(), "padrino", K + "sms.padrino." + what.key());
		}
	}

	/** Whether one can stand for them now: a friend, with the paper in the bag, once. */
	static boolean puo(ServerPlayer p, Cerimonie.Festa f, Resident who) {
		Tipo what = f.che().tipo();
		return (what == Tipo.BATTESIMO || what == Tipo.CRESIMA) && who.relation(p.getUUID()).affinity >= CARO && certificato(p) != null && !compare(p, who.id());
	}

	static boolean compare(ServerPlayer p, UUID who) {
		return COMPARI.di(p.level().getServer()).getOrDefault(chi(p), List.of()).contains(who.toString());
	}

	/** They stand together: the paper is handed over, and from now on they are cumpari. */
	static void sta(ServerPlayer p, Cerimonie.Festa f) {
		ItemStack paper = certificato(p);
		if (paper == null) {
			return;
		}
		paper.shrink(1);
		MinecraftServer server = p.level().getServer();
		List<String> mine = new ArrayList<>(COMPARI.di(server).getOrDefault(chi(p), List.of()));
		for (UUID id : f.festeggiati()) {
			Resident r = ResidentsFeature.resident(id);
			if (r != null) {
				r.relation(p.getUUID()).changeAffinity(18);
				r.relation(p.getUUID()).changeTrust(12);
				if (!mine.contains(id.toString())) {
					mine.add(id.toString());
				}
				if (f.che().tipo() == Tipo.CRESIMA) {
					break; // one stands for one
				}
			}
		}
		ResidentsFeature.markDirty();
		salva(COMPARI, server, chi(p), List.copyOf(mine));
		p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
		p.sendSystemMessage(t("msg.compare").withStyle(ChatFormatting.GOLD));
	}

	// ------------------------------------------------------------------ at the desk, and at the door of a cumpari

	private static boolean ufficio(ServerPlayer p, Resident r) {
		long clock = p.level().getServer().overworld().getOverworldClockTime();
		return r.profession() == Profession.PRETE && !Clero.chiese(r).isEmpty() && Clero.ufficio(CityCalendar.day(clock), CityCalendar.hour(clock));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		MinecraftServer server = p.level().getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (ufficio(p, r)) {
			Pratica q = PRATICHE.di(server).get(chi(p));
			if (q == null) {
				out.add(new DialogueOptions.Option("ufficio_chiedi", t("opzione.chiedi"), 24));
			} else if (q.stato() != Pratica.SPEDITA && q.pronta(day, CityCalendar.hour(clock)) && Clero.chiese(r).stream().anyMatch(c -> c.ref() == q.chiesa())) {
				out.add(new DialogueOptions.Option("ufficio_ritira", t("opzione.ritira"), 1));
			}
		}
		if (festa(day) && compare(p, r.id()) && !r.relation(p.getUUID()).memories.contains("vassoio:" + day)) {
			out.add(new DialogueOptions.Option("compare_vassoio", t("opzione.vassoio"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		switch (id) {
			case "ufficio_chiedi" -> {
				Chiesa own = Clero.chiese(r).getFirst();
				Scelte.chiedi(p, t("titolo"), t("perche"), List.of(new Scelte.Opzione(t("uso.padrino"), q -> dove(q, "padrino", own)), new Scelte.Opzione(t("uso.lontano"), q -> dove(q, "lontano", own)),
						Scelte.Opzione.esce(t("uso.niente"), q -> {
						})));
				return new DialogueOptions.Reply(Dialogue.say(npc, r, p, "parroco_certificato", null).orElse(null), true);
			}
			case "ufficio_ritira" -> {
				Pratica q = PRATICHE.di(server).get(chi(p));
				if (q == null) {
					return null;
				}
				if (q.uso().equals("lontano")) {
					salva(PRATICHE, server, chi(p), q.spedita(day));
					p.sendSystemMessage(t("msg.spedita").withStyle(ChatFormatting.GREEN));
				} else {
					salva(PRATICHE, server, chi(p), null);
					p.getInventory().placeItemBackInInventory(cosa(CARTA, 1), net.minecraft.util.Prediction.SERVER_ONLY);
				}
				p.level().playSound(null, p.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 0.5f, 1.3f); // the stamp
				List<Scelte.Opzione> offers = new ArrayList<>();
				for (long cents : Pratica.OFFERTE) {
					offers.add(new Scelte.Opzione(cents == 0 ? t("offerta.niente") : Component.literal(Money.format(cents)), x -> offre(x, q.chiesa(), q.nome(), cents), cents == 0));
				}
				Scelte.chiedi(p, t("titolo"), t("offerta"), offers);
				return new DialogueOptions.Reply(Dialogue.say(npc, r, p, "parroco_certificato_pronto", null).orElse(null), true);
			}
			case "compare_vassoio" -> {
				if (!festa(day) || !compare(p, r.id()) || r.relation(p.getUUID()).memories.contains("vassoio:" + day)) {
					return null;
				}
				r.relation(p.getUUID()).remember("vassoio:" + day);
				r.relation(p.getUUID()).changeAffinity(4);
				ResidentsFeature.markDirty();
				p.getInventory().placeItemBackInInventory(cosa(CityCalendar.cycleDay(day) == CityCalendar.EASTER_DAY ? "trapani_mafia:cassatella" : "trapani_mafia:buccellato", 4), net.minecraft.util.Prediction.SERVER_ONLY);
				npc.gesture(Gesto.STRETTA_DI_MANO);
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "compare_auguri", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	private static void dove(ServerPlayer p, String use, Chiesa own) {
		List<Scelte.Opzione> where = new ArrayList<>();
		for (int k = 0; k <= Pratica.LONTANO; k++) {
			int one = k;
			where.add(new Scelte.Opzione(t("dove." + k), q -> {
				MinecraftServer server = q.level().getServer();
				long day = CityCalendar.day(server.overworld().getOverworldClockTime());
				if (!PRATICHE.di(server).containsKey(chi(q))) {
					salva(PRATICHE, server, chi(q), Pratica.nuova(use, own.ref(), own.nome(), one, day));
					q.sendSystemMessage(t("msg.chiesta." + (one == Pratica.LONTANO ? "lontano" : "qui"), PaginaParrocchia.giorno(day + Pratica.attesa(one))).withStyle(ChatFormatting.GREEN));
				}
			}));
		}
		Scelte.chiedi(p, t("titolo"), t("dove"), where);
	}

	private static void offre(ServerPlayer p, long church, String name, long cents) {
		if (cents > 0 && EconomyService.pay(p, cents, "trapani_mafia.ledger.offerta", name)) {
			Caritas.entra(p.level().getServer(), church, cents / (double) Dispensa.PACCO);
			p.sendOverlayMessage(Component.translatable(PaginaParrocchia.K + "msg.offerta", Money.format(cents)).withStyle(ChatFormatting.YELLOW));
		} else {
			p.sendOverlayMessage(t("offerta.grazie").withStyle(ChatFormatting.GRAY));
		}
	}
}
