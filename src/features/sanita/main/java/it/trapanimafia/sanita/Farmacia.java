package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

/**
 * The chemist's (phase 27 [OS-11]): the prescription is in the card, one is given a box with no name on it. At night one of them stays open, a week each: a hand comes out of the hatch. Server thread,
 * but for who has the turn, that is pure.
 */
final class Farmacia implements DialogueOptions.Provider {
	/** How near the door one must be to ring at night. */
	static final double CAMPANELLO = 9;

	private Farmacia() {
	}

	static void register() {
		DialogueOptions.register(new Farmacia());
	}

	private static long quota() {
		return Dati.leggi("pronto").get("ticket_ricetta").getAsLong();
	}

	/** Which one is on duty in the town where one is; null where there is none. In the city the one the shops' boards say; elsewhere they take turns the same way. */
	static Poi diTurno(double x, double z, long day) {
		Comuni.Profilo town = Comuni.at(x, z);
		if (town != null && (town.id().equals("trapani") || town.id().equals("erice"))) {
			Poi there = Bottega.farmaciaDiTurno(day);
			if (there != null) {
				return there;
			}
		}
		List<Poi> all = Luoghi.vicini(x, z, 4_000, k -> k == PoiKind.PHARMACY).stream().filter(p -> town == null || town.equals(Comuni.at(p.blockX(), p.blockZ()))).sorted(Comparator.comparingLong(Poi::osmRef)).toList();
		return all.isEmpty() ? null : all.get(turno(all.size(), day));
	}

	/** Whose turn it is among so many: a week each. */
	static int turno(int many, long day) {
		return (int) Math.floorMod(Math.floorDiv(day, 7L), (long) many);
	}

	static String nome(Poi p) {
		CityRepository.Loaded d = CityRepository.at(p.blockX(), p.blockZ());
		String name = d == null || p.name() < 0 ? null : d.data().string(p.name());
		return name == null || name.isBlank() ? "Farmacia" : name;
	}

	static boolean notte(double hour) {
		return hour >= 20 || hour < 8.5;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** Whether one stands by the door of the one on duty, at night. */
	static boolean alCampanello(ServerPlayer p) {
		Poi one = notte(CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime())) ? diTurno(p.getX(), p.getZ(), giorno(p)) : null;
		return one != null && Math.hypot(one.blockX() - p.getX(), one.blockZ() - p.getZ()) < CAMPANELLO + 6;
	}

	/** The box for the prescription. @return whether there was one */
	static boolean consegna(ServerPlayer p) {
		Salute s = SaluteServer.di(p);
		if (s.ricetta().isEmpty()) {
			return false;
		}
		String kind = s.ricetta();
		if (EconomyService.pay(p, quota(), "trapani_mafia.ledger.ricetta", "")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.farmacia.quota", Money.format(quota())).withStyle(ChatFormatting.GRAY));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.esente").withStyle(ChatFormatting.GRAY));
		}
		SaluteServer.metti(p, s.prescritta("", giorno(p)));
		p.getInventory().placeItemBackInInventory(SanitaOggetti.scatola(kind), net.minecraft.util.Prediction.SERVER_ONLY);
		return true;
	}

	/** Rings the bell of the one on duty. */
	static void suona(ServerPlayer p) {
		if (!alCampanello(p)) {
			return;
		}
		Accoglienza.suono(p, SanitaSuoni.CHIAMATA, 0.6f);
		p.sendSystemMessage(Component.translatable(consegna(p) ? "trapani_mafia.ospedale.farmacia.sportello" : "trapani_mafia.ospedale.farmacia.niente"));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.FARMACISTA || !r.onDuty) {
			return;
		}
		if (!SaluteServer.di(p).ricetta().isEmpty()) {
			out.add(new DialogueOptions.Option("farm_ricetta", Component.translatable("trapani_mafia.ospedale.opzione.ricetta"), 1));
		}
		out.add(new DialogueOptions.Option("farm_turno", Component.translatable("trapani_mafia.ospedale.opzione.turno"), 14));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("farm_ricetta")) {
			String kind = SaluteServer.di(p).ricetta();
			return DialogueOptions.Reply.of(consegna(p) ? Spoken.key("trapani_mafia.ospedale.farmacia.dice", "trapani_mafia.ospedale.cura." + kind) : Spoken.key("trapani_mafia.ospedale.farmacia.niente"));
		}
		if (id.equals("farm_turno")) {
			Poi one = diTurno(npc.getX(), npc.getZ(), giorno(p));
			if (one == null) {
				return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.ospedale.farmacia.solo_noi"));
			}
			Pagine.portami(p, Component.literal(nome(one)), one.blockX(), one.blockZ());
			return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.ospedale.farmacia.turno", nome(one)));
		}
		return null;
	}
}
