package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Opere.Fase;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What one sees in the streets of the towns of what the comune does and does not do (phase 20 [PV-33, PV-41]): the bags that stay by the doors when the lorry of the rubbish has not come; the
 * scaffold of the public work of the moment, with its masons, or without them when it has stopped again; the ribbon, the day it opens, and who came to see it cut.
 */
final class OpereInStrada implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.opera_strada.", TEAM = "opera/", FESTA = "opera_festa/";
	/** From when to when the masons are there; when the ribbon is cut. */
	private static final double APRE = 7.3, CHIUDE = 16, NASTRO = 11, FINE = 12.2;
	/** How far from the stop of the coaches the public work may be. */
	private static final int CENTRO = 210;

	private static final Map<String, Optional<Fronte>> LUOGHI = new ConcurrentHashMap<>();
	private static final Set<String> CHIESTI = ConcurrentHashMap.newKeySet();
	private static final SoundEvent[] COLPI = new SoundEvent[1];
	private static final Map<String, Long> TAGLIATI = new ConcurrentHashMap<>();

	private OpereInStrada() {
	}

	static void register() {
		SetUps.register((SetUps.Around) OpereInStrada::sacchi);
		SetUps.register((SetUps.Around) OpereInStrada::intorno);
		DialogueOptions.register(new OpereInStrada());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 17) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ the bags

	/** How many doors in a hundred have bags beside them: none while the town is clean, one in three where nobody has come for a week. */
	static int sporco(StatoProvincia.Paese p) {
		return (int) Math.clamp((64 - p.decoro) * 0.62 + (p.rifiuti > 0 ? 7 : 0), 0, 36);
	}

	private static List<SetUps.SetUp> sacchi(long day, int x0, int z0, int side) {
		StatoProvincia s = ProvinciaServer.seen;
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		List<Fronte> fronts = data == null || s == null ? null : CaseVuote.fronti(data, x0, z0, side);
		return fronts == null ? null : sacchi(s, fronts, day);
	}

	static List<SetUps.SetUp> sacchi(StatoProvincia s, List<Fronte> fronts, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			StatoProvincia.Paese p = s.paesi.get(f.paese());
			int h = (int) Math.floorMod(CityHash.mix(f.seme() ^ 0x5ACC0L), 10_000L);
			if (p == null || h % 100 >= sporco(p)) {
				continue;
			}
			String what = p.decoro < 34 && h / 100 % 7 == 0 ? "ingombranti" : h / 100 % 3 == 0 ? "sacchi_neri" : "sacco_nero";
			out.add(f.allestisce(SetUps.FAR + "sacchi/" + f.id() + "/" + f.ingresso().x(), 1, (c, y) -> new Pieces().add(what, c.x(), y, c.z(), f.verso())));
		}
		return out;
	}

	// ------------------------------------------------------------------ the work of the moment

	/** Where the work of a comune is: a wide front near the middle of the town, another one for each kind of work; null while it is being looked for, or where there is none. */
	static Fronte luogo(String comune, Opere.Tipo what) {
		String key = comune + "/" + what;
		Optional<Fronte> f = LUOGHI.get(key);
		if (f == null && CHIESTI.add(key)) {
			Util.backgroundExecutor().execute(() -> {
				Optional<Fronte> found = Optional.empty();
				try {
					found = Optional.ofNullable(trova(comune, what));
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Opere: {}", key, e);
				}
				LUOGHI.put(key, found);
			});
		}
		return f == null ? null : f.orElse(null);
	}

	/** The same, here and now: the maps are read. */
	static Fronte trova(String comune, Opere.Tipo what) {
		Fermate.Fermata stop = Fermate.of(comune, Fermate.Mezzo.CORRIERA);
		int cx = stop == null ? 0 : stop.x(), cz = stop == null ? 0 : stop.z();
		CityRepository.Loaded data = stop == null ? null : CityRepository.at(cx, cz);
		if (data == null) {
			return null;
		}
		Fronte best = null;
		double worth = -1;
		for (Fronte f : Facciate.del(data, AcquaInPaese::paese, cx - CENTRO, cz - CENTRO, 2 * CENTRO)) {
			if (!f.paese().equals(comune) || f.colonne().size() < 6 || f.alto() < 5 || f.bottega() || f.luogo() != null || CaseAntiche.of(comune, f.seme()) != null) {
				continue;
			}
			long free = f.colonne().stream().filter(Colonna::libera).count();
			double far = Math.hypot(f.ingresso().x() - cx, f.ingresso().z() - cz);
			double here = Math.min(14, f.colonne().size()) + free * 0.6 + Math.min(12, f.alto()) * 0.5 - far / 26 + CityHash.at((int) f.seme(), what.ordinal(), 0x0BE7) % 100 / 12.0;
			if (free >= 5 && here > worth) {
				worth = here;
				best = f;
			}
		}
		return best;
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return null;
		}
		String town = AcquaInPaese.paese(x0 + side / 2, z0 + side / 2);
		StatoProvincia.Paese p = town == null ? null : s.paesi.get(town);
		if (p == null) {
			return List.of();
		}
		Fronte f = luogo(town, p.opera.tipo);
		if (f == null) {
			return LUOGHI.containsKey(town + "/" + p.opera.tipo) ? List.of() : null;
		}
		Colonna d = f.ingresso();
		return d.x() < x0 || d.z() < z0 || d.x() >= x0 + side || d.z() >= z0 + side ? List.of() : cose(f, p.opera, day);
	}

	/** What stands before the front in a phase of the works. */
	static List<SetUps.SetUp> cose(Fronte f, Opere.Opera o, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		String id = SetUps.FAR + "opera/" + f.id() + "/" + o.tipo + "/" + (o.fase == Fase.COLLAUDO ? "nastro/" : "");
		if (o.fase == Fase.LAVORI || o.fase == Fase.FERMA) {
			Cantiere.ponteggio(out, id, f);
			Cantiere.accanto(out, id, f, "cartello_lavori", -3);
			Cantiere.accanto(out, id, f, o.fase == Fase.LAVORI ? "betoniera" : "transenna", 3);
			var places = Cantiere.cassone(f);
			out.add(new SetUps.SetUp(id + "cassone", f.ingresso().x(), f.ingresso().z(), 0, 24, places.getFirst(), places.subList(1, places.size())));
			if (o.fase == Fase.FERMA) { // the grass is quicker than the works
				out.add(SetUps.SetUp.loose(id + "erbe", f.ingresso().x(), f.ingresso().z(), 0, 24, () -> {
					Pieces p = new Pieces();
					for (Colonna c : f.colonne()) {
						int g = CityHash.at(c.x(), c.z(), 0x0BE8);
						if (c.libera() && c != f.ingresso() && g % 100 < 46) {
							p.add(CaseVuote.ERBE[(g >> 8) % 3], c.x(), CityTerrain.streetY(c.x(), c.z()) + 1, c.z(), f.verso());
						}
					}
					return p.blocks();
				}));
			}
		} else if (o.fase == Fase.COLLAUDO && day == o.fino) {
			Colonna d = f.ingresso();
			out.add(new SetUps.SetUp(id + "tricolore", d.x(), d.z(), 7, NASTRO + 0.2, () -> new Pieces().add("nastro_tricolore", d.x() + f.dx(), CityTerrain.streetY(d.x() + f.dx(), d.z() + f.dz()) + 1, d.z() + f.dz(), f.verso()).blocks(),
					List.of(() -> new Pieces().add("nastro_tricolore", d.x(), CityTerrain.streetY(d.x(), d.z()) + 1, d.z(), f.verso()).blocks())));
		}
		return out;
	}

	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Set<String> work = new java.util.HashSet<>(), feast = new java.util.HashSet<>();
		for (ServerPlayer p : city.players()) {
			String town = AcquaInPaese.paese(p.getBlockX(), p.getBlockZ());
			StatoProvincia.Paese q = town == null ? null : s.paesi.get(town);
			Fronte f = q == null || q.opera.fase == Fase.FINITA || q.opera.fase == Fase.GARA || q.opera.fase == Fase.PROGETTO ? null : luogo(town, q.opera.tipo);
			if (f == null) {
				continue;
			}
			int x = f.ingresso().x() + 3 * f.dx(), z = f.ingresso().z() + 3 * f.dz();
			if (q.opera.fase == Fase.LAVORI && CityCalendar.weekday(day) < 5 && !CityCalendar.solemn(day) && Tempo.di(day).pioggia() < 8 && hour >= APRE && hour < CHIUDE && !(hour >= 12.5 && hour < 13.4) && work.add(TEAM + town)) {
				Accessorio[] hands = {Accessorio.BADILE, Accessorio.SECCHIO_CALCINACCI, null};
				Volontari.tiene(city, TEAM + town, x, z, 3, true, (e, k) -> CitizenAccessories.part(e, Abito.MURATORE, Accessorio.ELMETTO_CANTIERE, hands[Math.min(k, 2)], null, null));
				if (city.getRandom().nextInt(4) == 0) {
					if (COLPI[0] == null) {
						COLPI[0] = SoundEvent.createVariableRangeEvent(TrapaniIds.id("martello_cantiere"));
					}
					city.playSound(null, x + 0.5, f.livello() + 4, z + 0.5, COLPI[0], SoundSource.BLOCKS, 1f, 0.9f + city.getRandom().nextFloat() * 0.15f);
				}
			}
			if (q.opera.fase == Fase.COLLAUDO && q.opera.fino == day && hour >= NASTRO - 0.7 && hour < FINE && feast.add(FESTA + town)) {
				Volontari.tiene(city, FESTA + town, x + 2 * f.dx(), z + 2 * f.dz(), 9, true, (e, k) -> CitizenAccessories.part(e, null, null, null, null, hour >= NASTRO ? Gesto.APPLAUDE : Gesto.CHIACCHIERA));
				if (hour >= NASTRO && TAGLIATI.getOrDefault(town, Long.MIN_VALUE) != day) {
					TAGLIATI.put(town, day);
					String mayor = Elezioni.sindaco(Comuni.of(town), q).persona().intero();
					for (ServerPlayer near : city.players()) {
						if (Math.hypot(near.getX() - x, near.getZ() - z) < 40) {
							near.sendSystemMessage(Component.translatable(KEY + "taglio", mayor, Component.translatable("trapani_mafia.opera." + q.opera.tipo.name().toLowerCase(java.util.Locale.ROOT)),
									Component.translatable(KEY + "discorso." + Math.floorMod(CityHash.mix(day * 31 + town.hashCode()), 4L))).withStyle(ChatFormatting.GOLD));
						}
					}
				}
			}
		}
		Volontari.soltanto(TEAM, work);
		Volontari.soltanto(FESTA, feast);
	}

	// ------------------------------------------------------------------ what the masons say

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) <= 8 && Volontari.posto(TEAM, r.id()) != null) {
			out.add(new DialogueOptions.Option("opera_come", Component.translatable(KEY + "opzione"), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String at = id.equals("opera_come") ? Volontari.posto(TEAM, r.id()) : null;
		StatoProvincia s = ProvinciaServer.seen;
		StatoProvincia.Paese q = at == null || s == null ? null : s.paesi.get(at.substring(TEAM.length()));
		if (q == null) {
			return null;
		}
		int done = (int) (q.opera.fatto / 10);
		String key = KEY + "dice." + (done < 30 ? "inizio" : done < 75 ? "mezzo" : "fine") + "." + r.identity().index() % 2, what = "trapani_mafia.opera." + q.opera.tipo.name().toLowerCase(java.util.Locale.ROOT);
		return DialogueOptions.Reply.of(new Spoken(ModLang.text(ModLang.SICILIAN, key, done, ModLang.text(ModLang.SICILIAN, what)), ModLang.text(ModLang.ITALIAN, key, done, ModLang.text(ModLang.ITALIAN, what)),
				ModLang.text(ModLang.ENGLISH, key, done, ModLang.text(ModLang.ENGLISH, what)), "comune"));
	}
}
