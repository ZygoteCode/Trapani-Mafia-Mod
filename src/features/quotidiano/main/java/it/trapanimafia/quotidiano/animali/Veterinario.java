package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The vet of the quarter (phase 32 [AD-55, AD-56]): a door of ours, two chairs, somebody who talks to the animals and now and then to their owners. One comes with one's own once a year; or with a cat of a colony in a carrier, that the town pays for,
 * and brings her back. Nothing is said of what is done behind the door. Server thread.
 */
final class Veterinario implements DialogueOptions.Provider {
	static final String NOME = OurPlaces.VETERINARIO, CHIAVE = "veterinario/banco";
	static final long VISITA = 4_500;
	private static final int DURATA = 20 * 18;

	/** A cat on its way: from which colony, since when the vet has it (or -1), whether it is on its way back. */
	private static final class Viaggio {
		final Momento da;
		long dentro = -1;
		boolean pronta, torna;

		Viaggio(Momento m) {
			da = m;
		}
	}

	private static final Map<UUID, Viaggio> VIAGGI = new HashMap<>();

	private Veterinario() {
	}

	static void register() {
		DialogueOptions.register(new Veterinario());
	}

	static void clear() {
		VIAGGI.clear();
	}

	static OurPlaces.Place luogo() {
		CityRepository.Loaded l = CityRepository.get();
		return l == null ? null : OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.name().equals(NOME)).findFirst().orElse(null);
	}

	static boolean aperto(long day, double hour) {
		return CityCalendar.weekday(day) < 6 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 16 && hour < 19.5);
	}

	static boolean inViaggio(ServerPlayer p) {
		return VIAGGI.containsKey(p.getUUID());
	}

	/** With a cat in the carrier, to the vet's. */
	static void parte(ServerPlayer p, Momento m) {
		OurPlaces.Place at = luogo();
		if (at == null || inViaggio(p)) {
			return;
		}
		if (!aperto(Vita.giorno(p), Vita.ora(p))) {
			Vita.sotto(p, ChatFormatting.GOLD, "veterinario.chiuso");
			return;
		}
		VIAGGI.put(p.getUUID(), new Viaggio(m));
		Corpo.presta(p, Accessorio.TRASPORTINO_GATTO.id());
		p.level().playSound(null, p.blockPosition(), QuotidianoSuoni.MIAGOLIO, SoundSource.NEUTRAL, 1, 0.85f);
		Pagine.portami(p, Component.literal(NOME), at.doorX(), at.doorZ());
		Vita.scrive(p, ChatFormatting.AQUA, "veterinario.parti");
	}

	static void secondo(ServerLevel city, long day, double hour) {
		OurPlaces.Place at = luogo();
		if (at != null && aperto(day, hour) && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at.doorX(), p.getZ() - at.doorZ()) < 60)) {
			Premises.Place in = Premises.at(at.doorX(), at.doorZ(), Util.backgroundExecutor());
			if (in != null && !in.posts().isEmpty()) {
				Premises.Spot s = in.posts().getFirst();
				Custodi.tiene(city, CHIAVE, 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 32, s.x(), s.y(), s.z(), s.way(), Abito.MEDICO, null, null, Gesto.SCRIVE);
			}
		}
		for (Map.Entry<UUID, Viaggio> e : Map.copyOf(VIAGGI).entrySet()) {
			Viaggio v = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)) {
				VIAGGI.remove(e.getKey());
				continue;
			}
			if (v.dentro >= 0 && !v.pronta && city.getGameTime() - v.dentro > DURATA) {
				v.pronta = true;
				Vita.scrive(p, ChatFormatting.GREEN, "veterinario.pronta");
			}
			if (v.dentro < 0 || v.torna) {
				Corpo.presta(p, Accessorio.TRASPORTINO_GATTO.id());
				if (city.getRandom().nextInt(14) == 0) {
					city.playSound(null, p.blockPosition(), QuotidianoSuoni.MIAGOLIO, SoundSource.NEUTRAL, 0.6f, 0.9f);
				}
			}
			if (v.torna && v.da.posto() != null && Math.hypot(v.da.posto().x() - p.getX(), v.da.posto().z() - p.getZ()) < 6) {
				VIAGGI.remove(e.getKey());
				Corpo.presta(p, null);
				Vita.scrive(p, ChatFormatting.GREEN, "veterinario.tornata");
				for (CittadinoEntity c : Giornate.chi(city, v.da)) {
					Vita.dice(c, "veterinario.gattara");
					Vita.affetto(p, c.resident(), 5);
				}
				Giornate.compiuta(p, v.da.id(), day);
			}
		}
	}

	private static boolean lui(CittadinoEntity npc) {
		return npc.residentId() != null && Custodi.ruolo(npc.residentId()).equals("veterinario");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!lui(npc)) {
			return;
		}
		Viaggio v = VIAGGI.get(p.getUUID());
		if (v != null && v.dentro < 0) {
			out.add(new DialogueOptions.Option("vet_colonia", Component.translatable("trapani_mafia.veterinario.chiedi.colonia"), 2));
		} else if (v != null && v.pronta && !v.torna) {
			out.add(new DialogueOptions.Option("vet_riprendi", Component.translatable("trapani_mafia.veterinario.chiedi.riprendi"), 2));
		}
		Compagno.Insieme a = Compagno.fuori(p);
		if (a != null && a.prestato == null) {
			out.add(new DialogueOptions.Option("vet_visita", Component.translatable("trapani_mafia.veterinario.chiedi.visita", a.nome, Money.format(VISITA)), 3));
		}
		out.add(new DialogueOptions.Option("vet_consiglio", Component.translatable("trapani_mafia.veterinario.chiedi.consiglio"), 6));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("vet_") || !lui(npc)) {
			return null;
		}
		String k = "trapani_mafia.veterinario.dice.";
		Viaggio v = VIAGGI.get(p.getUUID());
		switch (id) {
			case "vet_colonia" -> {
				if (v != null && v.dentro < 0) {
					v.dentro = p.level().getGameTime();
					Corpo.presta(p, null);
				}
				return new DialogueOptions.Reply(Spoken.key(k + "colonia"), true);
			}
			case "vet_riprendi" -> {
				if (v != null && v.pronta) {
					v.torna = true;
					Corpo.presta(p, Accessorio.TRASPORTINO_GATTO.id());
					if (v.da.posto() != null) {
						Pagine.portami(p, Component.translatable(v.da.chiave("nome")), v.da.posto().x(), v.da.posto().z());
					}
				}
				return new DialogueOptions.Reply(Spoken.key(k + "riprendi"), true);
			}
			case "vet_visita" -> {
				Compagno.Insieme a = Compagno.fuori(p);
				if (a == null) {
					return new DialogueOptions.Reply(null, true);
				}
				if (!EconomyService.pay(p, VISITA, "trapani_mafia.ledger.veterinario", NOME)) {
					return new DialogueOptions.Reply(Spoken.key(k + "soldi"), true);
				}
				Compagno.segna(p, Compagno.cura(p, a.id).visitata(Vita.giorno(p)));
				return new DialogueOptions.Reply(Spoken.key(k + "visita." + (a.gatto ? "gatto." : "cane.") + p.getRandom().nextInt(3)), false);
			}
			default -> {
				return DialogueOptions.Reply.of(Spoken.key(k + "consiglio." + p.getRandom().nextInt(6)));
			}
		}
	}
}
