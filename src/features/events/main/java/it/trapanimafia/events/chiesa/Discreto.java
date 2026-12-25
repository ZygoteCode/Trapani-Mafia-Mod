package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.dialogue.Conversation;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Messe.Comunita;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * To help without being seen (phase 23 [CC-19]). Whoever cannot make ends meet lets it be understood in passing, once in a while, to who stops and talks; money in their hand offends them, a coffee
 * together does not, and a word to the priest, that nobody else hears, brings a parcel to their door. At the counters one can pay for the shopping of whoever will need it. No thanks for any of it.
 * Server thread.
 */
public final class Discreto implements DialogueOptions.Provider {
	private static final String K = PaginaParrocchia.K + "discreto.";
	private static final Set<PoiKind> BANCHI = EnumSet.of(PoiKind.BAKERY, PoiKind.DELI, PoiKind.CONVENIENCE, PoiKind.GREENGROCER, PoiKind.BUTCHER, PoiKind.SUPERMARKET, PoiKind.PHARMACY);
	private static final DelMondo<Map<String, Sospeso>> SOSPESI = new DelMondo<>("spesa_sospesa", Codec.unboundedMap(Codec.STRING, Sospeso.CODEC), Map.of());
	/** The homes somebody has said a word about to the priest, and until which day they are looked after. */
	private static final DelMondo<Map<String, Long>> SEGUITI = new DelMondo<>("case_seguite", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final int SEGUE = 9, CHIEDE = 1_000, CAFFE = 120;

	/** Who has let something be understood, to whom, on which day. */
	private record Detto(UUID who, long day) {
	}

	private static final Map<UUID, Detto> CONFIDATI = new HashMap<>();

	private Discreto() {
	}

	static void register() {
		DialogueOptions.register(new Discreto());
		Conversation.talking((r, w) -> {
			if (fragile(r, giorno())) {
				w.put("conti", 7);
			}
		});
		Conversation.detto = (p, r, topic) -> {
			if (topic.equals("conti")) {
				CONFIDATI.put(p.getUUID(), new Detto(r.id(), giorno()));
			}
		};
	}

	static void dimentica() {
		CONFIDATI.clear();
		oggi = 0;
	}

	/** The day it is, kept by the clock of the parishes: the small talk has no server at hand. */
	static volatile long oggi;

	private static long giorno() {
		return oggi;
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String casa(Resident r) {
		return r.home().buildingRef() + "/" + r.home().floor() + "/" + r.home().household();
	}

	/** Whether somebody is of a home that is hard up, and that nobody is looking after already. */
	static boolean fragile(Resident r, long day) {
		Census people = ResidentsFeature.census();
		if (people == null || r.identity().age() < 18 || people.get(r.id()) == null || SEGUITI.noto().getOrDefault(casa(r), -1L) >= day) {
			return false;
		}
		return Fragilita.indice(people.household(r.home().household()), day) >= Fragilita.FRAGILE;
	}

	/** How many homes in difficulty there are round a place. */
	private static int intorno(int x, int z, long day) {
		Census people = ResidentsFeature.census();
		if (people == null) {
			return 0;
		}
		Set<Integer> homes = new java.util.HashSet<>();
		for (Resident r : people.residents()) {
			if (r.alive && r.identity().age() >= 18 && Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) < 450 && !homes.contains(r.home().household()) && fragile(r, day)) {
				homes.add(r.home().household());
			}
		}
		return homes.size();
	}

	private static Poi banco(CittadinoEntity npc, Resident r) {
		if (r.activity != Activity.WORK || r.onDuty || !r.work().hasPlace()) {
			return null;
		}
		Poi at = Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		return at != null && BANCHI.contains(at.kind()) && Math.hypot(npc.getX() - at.blockX(), npc.getZ() - at.blockZ()) <= 24 ? at : null;
	}

	private static Chiesa parrocchia(double x, double z) {
		return Parrocchie.vicine(x, z, 900).stream().filter(c -> c.comunita() == Comunita.PARROCCHIA).findFirst().orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		if (banco(npc, r) != null) {
			out.add(new DialogueOptions.Option("sospeso", t("sospeso", Money.format(Sospeso.VALE)), 895));
		}
		Detto d = CONFIDATI.get(p.getUUID());
		if (d != null && d.day == day && d.who.equals(r.id())) {
			out.add(new DialogueOptions.Option("conti_soldi", t("soldi", Money.format(CHIEDE)), 2));
			out.add(new DialogueOptions.Option("conti_caffe", t("caffe", Money.format(CAFFE)), 3));
			out.add(new DialogueOptions.Option("conti_parroco", t("parroco"), 4));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		if (id.equals("sospeso")) {
			Poi at = banco(npc, r);
			if (at == null) {
				return null;
			}
			String key = String.valueOf(at.osmRef());
			Sospeso now = SOSPESI.di(server).getOrDefault(key, new Sospeso(0, day)).fino(day, intorno(at.blockX(), at.blockZ(), day));
			if (now.restano() >= Sospeso.PIENO) {
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "sospeso_pieno", null).orElse(null));
			}
			if (!EconomyService.pay(p, Sospeso.VALE, "trapani_mafia.ledger.sospeso", r.work().placeName())) {
				return DialogueOptions.Reply.of(null);
			}
			Map<String, Sospeso> all = new HashMap<>(SOSPESI.di(server));
			all.put(key, now.piu());
			SOSPESI.salva(server, Map.copyOf(all));
			Chiesa c = parrocchia(at.blockX(), at.blockZ());
			if (c != null && Solidale.prima(p, "sospeso", day)) {
				Solidale.con(server, c.ref(), Rete.Filo.CIBO, 2, day);
			}
			p.sendOverlayMessage(t("barattolo", now.piu().restano()).withStyle(ChatFormatting.YELLOW));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "sospeso_grazie", null).orElse(null));
		}
		Detto d = CONFIDATI.get(p.getUUID());
		if (!id.startsWith("conti_") || d == null || d.day != day || !d.who.equals(r.id())) {
			return null;
		}
		CONFIDATI.remove(p.getUUID());
		Resident.Relation rel = r.relation(p.getUUID());
		switch (id) {
			case "conti_soldi" -> { // nothing changes hands
				rel.changeAffinity(-5);
				ResidentsFeature.markDirty();
				npc.gesture(Gesto.BRACCIA_CONSERTE);
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "conti_orgoglio", null).orElse(null));
			}
			case "conti_caffe" -> {
				if (EconomyService.pay(p, CAFFE, "trapani_mafia.ledger.caffe_offerto", r.fullName())) {
					rel.changeAffinity(4);
					rel.changeTrust(2);
					ResidentsFeature.markDirty();
				}
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "conti_caffe", null).orElse(null));
			}
			default -> {
				Chiesa c = parrocchia(r.home().doorX(), r.home().doorZ());
				boolean goes = c != null && Caritas.pacco(server, c.ref(), day);
				if (goes) {
					Map<String, Long> all = new HashMap<>(SEGUITI.di(server));
					all.values().removeIf(until -> until < day);
					all.put(casa(r), day + SEGUE);
					SEGUITI.salva(server, Map.copyOf(all));
					Solidale.con(server, c.ref(), Rete.Filo.CIBO, 3, day);
					Ricorrenze.servizio(p, day);
				}
				p.sendSystemMessage(t(goes ? "msg.parroco" : "msg.vuota").withStyle(ChatFormatting.GRAY));
				return new DialogueOptions.Reply(Dialogue.say(npc, r, p, "farewell", null).orElse(null), true);
			}
		}
	}
}
