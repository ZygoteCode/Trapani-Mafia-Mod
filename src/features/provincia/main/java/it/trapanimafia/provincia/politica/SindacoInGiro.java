package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.chiesa.Oratorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The invented mayor of a town, met in the street (phase 24 [PE-44]): the morning before the town hall, some afternoons at a ribbon with the band of three colours across the chest, on Sundays in the
 * square like everybody. One can stop them and ask: of what they have promised, of what they are no good at. Each speaks their own way ({@link Amministrazione.Stile}). Server thread.
 */
public final class SindacoInGiro implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.sindaco.";
	private static final List<String> DOMANDE = List.of("paese", "promessa", "limite", "sanita");
	/** Who is playing which part now, for the title under their name: until which day. */
	private record Parte(String ruolo, long giorno) {
	}

	private static final Map<UUID, Parte> RUOLI = new HashMap<>();
	/** Which comune whoever plays a mayor governs. */
	private static final Map<UUID, String> SINDACI = new HashMap<>();

	private SindacoInGiro() {
	}

	public static void register() {
		DialogueOptions.register(new SindacoInGiro());
		var before = Ruolo.of;
		Ruolo.of = id -> {
			Parte q = RUOLI.get(id);
			return q == null ? before.apply(id) : q.ruolo;
		};
		Programme.register(SindacoInGiro::curiosi);
		Paesani.register(SindacoInGiro::curiosi);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			RUOLI.clear();
			SINDACI.clear();
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 7) {
				tick(level);
			}
		});
	}

	/** Gives somebody a part for a day: the title under their name says it. */
	static void ruolo(UUID who, String key, long day) {
		RUOLI.values().removeIf(q -> q.giorno < day);
		RUOLI.put(who, new Parte(key, day));
	}

	/** Where a mayor is at an hour. Pure but for the map. */
	enum Dove {
		NESSUNA, MUNICIPIO, NASTRO, PIAZZA
	}

	static Dove dove(Comuni.Profilo c, long day, double hour, boolean ribbon) {
		int wd = CityCalendar.weekday(day);
		if (CityCalendar.quiet(day)) {
			return Dove.NESSUNA;
		}
		if (wd <= 4 && !CityCalendar.holiday(day) && hour >= 9.25 && hour < 12.75) {
			return Dove.MUNICIPIO;
		}
		if (ribbon && hour >= Allestimenti.NASTRO_DA && hour < Allestimenti.NASTRO_A) {
			return Dove.NASTRO;
		}
		return wd == 6 && hour >= 11 && hour < 12.75 || wd == 5 && hour >= 18.5 && hour < 20 ? Dove.PIAZZA : Dove.NESSUNA;
	}

	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		java.util.Set<String> done = new java.util.HashSet<>();
		for (ServerPlayer p : city.players()) {
			Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
			if (c == null || !done.add(c.id()) || s.paesi.get(c.id()).giocatore != null || s.paesi.get(c.id()).commissariato) {
				continue; // a player governs by themselves; three commissioners do not go to cut ribbons
			}
			BlockPos ribbon = SetUps.posto(Allestimenti.nome(c, "nastro"));
			Dove where = dove(c, day, hour, ribbon != null);
			int[] hall = where == Dove.NESSUNA ? null : Municipio.sede(c.id());
			if (hall == null) {
				continue;
			}
			int[] at = where == Dove.NASTRO ? new int[] {ribbon.getX(), ribbon.getZ()} : where == Dove.PIAZZA ? Allestimenti.piazza(c, hall) : hall;
			if (at == null) {
				continue; // which square it is will be known in a moment
			}
			at = Oratorio.accanto(at[0], at[1], CityHash.mix(c.istat().hashCode() + day), where == Dove.NASTRO ? 2 : 3);
			Elezioni.Candidato mayor = Elezioni.sindaco(c, s.paesi.get(c.id()));
			CittadinoEntity e = InServizio.tiene(city, "sindaco/" + c.id(), at[0], at[1], where == Dove.NASTRO ? Abito.SINDACO : Abito.ABITO_SCURO, null,
					r -> r.identity().female() == mayor.persona().donna() && Math.abs(r.identity().age() - mayor.persona().eta()) <= 12);
			if (e == null) {
				continue;
			}
			ruolo(e.residentId(), mayor.persona().donna() ? "trapani_mafia.ruolo.sindaca" : "trapani_mafia.ruolo.sindaco", day);
			SINDACI.put(e.residentId(), c.id());
			if (where == Dove.NASTRO && city.getGameTime() / 40 % 6 == 0) {
				CitizenAccessories.part(e, null, null, null, null, city.getGameTime() / 40 % 12 == 0 ? Gesto.INDICA : Gesto.SALUTA);
				Component line = Component.translatable(K + "nastro." + Math.floorMod(day + city.getGameTime() / 240, 6L));
				int[] by = at;
				city.players().stream().filter(q -> Math.hypot(q.getX() - by[0], q.getZ() - by[1]) < 18).forEach(q -> q.sendOverlayMessage(Component.literal(mayor.persona().intero() + ": ").append(line)));
			}
		}
	}

	/** A ribbon has always somebody who looks: those of the street, and who had come for something else. */
	private static Programme.Duty curiosi(Resident r, long day, double hour) {
		if (hour < Allestimenti.NASTRO_DA + 0.1 || hour >= Allestimenti.NASTRO_A - 0.2 || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 71), 100L) >= 10) {
			return null;
		}
		Comuni.Profilo c = Politica.comune(r);
		BlockPos at = c == null ? null : SetUps.posto(Allestimenti.nome(c, "nastro"));
		if (at == null || Math.hypot(r.home().doorX() - at.getX(), r.home().doorZ() - at.getZ()) > 500) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ 0x77L);
		int[] by = Oratorio.accanto(at.getX(), at.getZ(), h, 4 + (int) Math.floorMod(h >>> 9, 3L));
		return new Programme.Duty(Activity.PASSEGGIATA, by[0], by[1]);
	}

	// ------------------------------------------------------------------ what one can ask

	private static String comune(CittadinoEntity npc, long day) {
		Parte q = RUOLI.get(npc.residentId());
		return q == null || q.giorno != day || !q.ruolo.contains("sindac") ? null : SINDACI.get(npc.residentId());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (comune(npc, CityCalendar.day(p.level().getOverworldClockTime())) != null) {
			for (int k = 0; k < DOMANDE.size(); k++) {
				out.add(new DialogueOptions.Option("sindaco_" + DOMANDE.get(k), Component.translatable(K + "domanda." + DOMANDE.get(k)), 2 + k));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String c = id.startsWith("sindaco_") ? comune(npc, CityCalendar.day(p.level().getOverworldClockTime())) : null;
		if (c == null || !DOMANDE.contains(id.substring(8)) || ProvinciaServer.seen == null) {
			return null;
		}
		Elezioni.Candidato mayor = Elezioni.sindaco(Comuni.of(c), ProvinciaServer.seen.paesi.get(c));
		if (id.endsWith("sanita")) { // it is not up to them, and some say so better than others (phase 27 [OS-44])
			return DialogueOptions.Reply.of(detto(K + "sanita." + Math.floorMod(c.hashCode(), 3), Comuni.of(c).nome()));
		}
		String way = mayor.stile().name().toLowerCase(Locale.ROOT), key = id.endsWith("paese") ? K + "chi." + way : K + id.substring(8) + "." + PaginaPolitica.key(id.endsWith("limite") ? mayor.stile().debole : mayor.programma().getFirst());
		return DialogueOptions.Reply.of(detto(key, mayor.persona().intero(), Comuni.of(c).nome()));
	}

	/** A line of the texts, said aloud: in the language chosen for who speaks, with the others under it. */
	static Spoken detto(String key, Object... args) {
		String ital = ModLang.text(ModLang.ITALIAN, key, args), eng = ModLang.text(ModLang.ENGLISH, key, args), sic = ModLang.text(ModLang.SICILIAN, key, args);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return new Spoken(main, ital, eng, "da_verificare");
	}
}
