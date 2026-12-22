package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/**
 * Those of the towns who live elsewhere (phase 20 [PV-16]): many of the young, after the diploma, go to study or to work in the north or abroad; for most of the year they are not met,
 * and in August and at Christmas they are back, on the first and on the last day with the suitcase. Who has a shop or an office of the town stays; by the sea, who works where it is
 * shut until Easter is elsewhere for the winter.
 */
final class Partiti implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.partiti.";
	static final int VOCI = 4;

	static void register() {
		Paesani.lontani = (r, town, day) -> fuori(r, town) && !Demografia.tornati(day) || stagionale(r, town, day) || RitornoInPorto.fuori(r, town, day);
		CitizenAccessories.valigia = (id, clock) -> {
			String town = Paesani.town(id);
			Resident r = town == null ? null : Paesani.get(id);
			return r != null && RitornoInPorto.sacca(id, clock) || r != null && fuori(r, town) && viaggia(id, CityCalendar.day(clock), CityCalendar.hour(clock));
		};
		DialogueOptions.register(new Partiti());
	}

	private static int sorte(UUID id, int what) {
		return (int) Math.floorMod(CityHash.mix(id.getLeastSignificantBits() ^ what * 0x9E3779B97F4A7C15L), 1000L);
	}

	/** Whether somebody of a town lives elsewhere for most of the year. */
	static boolean fuori(Resident r, String town) {
		int age = r.identity().age();
		return age >= 19 && age <= 35 && !r.work().hasPlace() && r.faction.isEmpty() && sorte(r.id(), 1) < 10 * Demografia.lontani(Comuni.of(town));
	}

	private static final java.util.Map<Long, java.util.Optional<PoiKind>> LUOGHI = new java.util.concurrent.ConcurrentHashMap<>();

	/** Whether where they work is shut until Easter: in winter they work somewhere else. */
	private static boolean stagionale(Resident r, String town, long day) {
		Comuni.Profilo c = Comuni.of(town);
		if (!r.work().hasPlace() || r.work().poiRef() == 0 || Demografia.stagionali(c, day) == 0) {
			return false;
		}
		PoiKind kind = LUOGHI.computeIfAbsent(r.work().poiRef(), ref -> {
			CityRepository.Loaded data = CityRepository.ready(r.work().x(), r.work().z());
			for (int k : data == null ? new int[0] : data.index().pois(r.work().x() - 6, r.work().z() - 6, r.work().x() + 6, r.work().z() + 6)) {
				if (data.data().pois().get(k).osmRef() == ref) {
					return java.util.Optional.of(data.data().pois().get(k).kind());
				}
			}
			return java.util.Optional.empty();
		}).orElse(null);
		return kind != null && Demografia.stagionale(c, kind, r.work().poiRef(), day);
	}

	/** Where: one of the cities of the texts. */
	static String dove(Resident r) {
		return Demografia.METE.get(sorte(r.id(), 2) % Demografia.METE.size());
	}

	/** Whether they are on their way with the suitcase: a couple of hours of the first day, and of the last. */
	static boolean viaggia(UUID id, long day, double hour) {
		if (!Demografia.tornati(day)) {
			return false;
		}
		double at = 8.5 + sorte(id, 3) / 100.0;
		return (!Demografia.tornati(day - 1) || !Demografia.tornati(day + 1)) && hour >= at && hour < at + 1.6;
	}

	/** The son or the daughter of somebody who lives elsewhere, or null: of the same house, a generation younger. */
	private static Resident figlio(Resident r, String town) {
		Paesani.Gente of = r.identity().age() < 44 ? null : Paesani.of(r.id());
		if (of == null) {
			return null;
		}
		for (Resident q : of.census().residents()) {
			if (q.home().household() == r.home().household() && q.identity().age() <= r.identity().age() - 18 && fuori(q, town)) {
				return q;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		if (town != null && fuori(r, town) && npc.distanceTo(p) <= 8) {
			out.add(new DialogueOptions.Option("paese_partiti", Component.translatable(KEY + "opzione"), 29));
		}
		if (town != null && npc.distanceTo(p) <= 8 && figlio(r, town) != null) {
			out.add(new DialogueOptions.Option("paese_figlio", Component.translatable(KEY + "opzione.figlio"), 28));
			long day = CityCalendar.day(npc.level().getOverworldClockTime());
			if (!Demografia.tornati(day) && !Commissioni.spedito(r.id(), day) && p.getAttached(Commissioni.IN_CORSO) == null) {
				out.add(new DialogueOptions.Option("paese_pacco", Component.translatable(KEY + "opzione.pacco"), 30));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("paese_figlio") || id.equals("paese_pacco")) {
			String here = Paesani.town(r.id());
			Resident child = here == null ? null : figlio(r, here);
			if (child == null) {
				return null;
			}
			boolean box = id.equals("paese_pacco");
			if (box && !Commissioni.daGiu(p, r, here, child.identity().firstName())) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.commissioni.mani_piene"));
				return null;
			}
			String line = KEY + (box ? "pacco." : Demografia.tornati(CityCalendar.day(npc.level().getOverworldClockTime())) ? "figlio_qui." : "figlio.") + r.identity().index() % 3, far = "trapani_mafia.demografia.meta." + dove(child), who = child.identity().firstName();
			return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, line, who, ModLang.text(ModLang.SICILIAN, far)), ModLang.text(ModLang.ITALIAN, line, who, ModLang.text(ModLang.ITALIAN, far)),
					ModLang.text(ModLang.ENGLISH, line, who, ModLang.text(ModLang.ENGLISH, far)), "comune"));
		}
		String town = id.equals("paese_partiti") ? Paesani.town(r.id()) : null;
		if (town == null) {
			return null;
		}
		String key = KEY + "voce." + sorte(r.id(), 4) % VOCI, city = "trapani_mafia.demografia.meta." + dove(r), name = Comuni.of(town).nome();
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key, ModLang.text(ModLang.SICILIAN, city), name), ModLang.text(ModLang.ITALIAN, key, ModLang.text(ModLang.ITALIAN, city), name),
				ModLang.text(ModLang.ENGLISH, key, ModLang.text(ModLang.ENGLISH, city), name), "comune"));
	}
}
