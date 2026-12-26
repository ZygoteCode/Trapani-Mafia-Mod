package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.ProvaScuola.Fase;
import it.trapanimafia.provincia.pompieri.ProvaScuola.Luogo;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** The drill, before the schools of the towns (phase 26 [VF-44]): the bell, the class in line, the count, the one who is missing. Server thread. */
public final class InScuola {
	private static final String K = Pompieri.K + "scuola.";
	private static final double VICINO = 60;
	private static final int RAGIONI = 4;
	private static final Oggi GRAZIE = new Oggi("vvf_scuola");

	private static final class Prova {
		final Luogo dove;
		Fase fase = Fase.ATTESA;
		long da, via;
		int presenti, sbagli;
		/** Who has counted right, and goes to look; whether the one who was missing has been found. */
		UUID chi;

		Prova(Luogo l) {
			dove = l;
		}
	}

	private static final Map<String, Prova> PROVE = new HashMap<>();
	private static final Map<String, Optional<Luogo>> LUOGHI = new ConcurrentHashMap<>();
	private static final Set<String> CERCATI = ConcurrentHashMap.newKeySet();
	private static long giorno = Long.MIN_VALUE;

	/** Who else wants to know that somebody has done their part in a drill: the volunteers of the Protezione civile (phase 28 [FA-36]). */
	public static volatile java.util.function.Consumer<ServerPlayer> finita = p -> {
	};

	private InScuola() {
	}

	/** Where the drill of a town is today, or null when there is none near anybody. */
	public static List<Luogo> oggi() {
		return PROVE.values().stream().map(q -> q.dove).toList();
	}

	static void clear() {
		PROVE.clear();
		giorno = Long.MIN_VALUE;
	}

	static void register() {
		Usi.on((p, city, pos, state) -> {
			for (Prova q : PROVE.values()) {
				if (Math.hypot(pos.getX() - q.dove.mx(), pos.getZ() - q.dove.mz()) < 3) {
					Pagine.mostra(p, "vvf_scuola:" + q.dove.comune());
					return true;
				}
			}
			return false;
		}, "punto_raccolta");
		Pagine.register("vvf_scuola", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Prova q = PROVE.get(about);
				return q == null ? Pagina.VUOTA : InScuola.pagina(about, q.fase, q.presenti, q.dove.mx());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Prova q = PROVE.get(about);
				if (q == null || !(p.level() instanceof ServerLevel city) || Math.hypot(p.getX() - q.dove.mx(), p.getZ() - q.dove.mz()) > 12) {
					return;
				}
				if (action.equals("via") && q.fase == Fase.ATTESA) {
					passa(city, q, Fase.CAMPANELLA);
				} else if (action.startsWith("n") && action.length() < 4 && q.fase == Fase.APPELLO) {
					conta(city, p, q, Integer.parseInt(action.substring(1)));
				}
			}
		});
	}

	/** Pure. */
	static Pagina pagina(String town, Fase now, int there, long seed) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo", Comuni.of(town).nome()));
		switch (now) {
			case ATTESA -> w.testo(Component.translatable(K + "come")).tasto(Component.translatable(K + "tasto.via"), "vvf_scuola:via");
			case APPELLO -> {
				w.testo(Component.translatable(K + "conta", there + 1)).piccolo(Component.translatable(K + "conta_come"));
				for (int n : ProvaScuola.quanti(there, seed)) {
					w.tasto(Component.translatable(K + "ne_conto", n), "vvf_scuola:n" + n);
				}
			}
			default -> w.testo(Component.translatable(K + "fase." + now.name().toLowerCase(java.util.Locale.ROOT)));
		}
		return w.pagina("vvf_scuola");
	}

	private static void dice(ServerLevel city, Luogo l, Component what) {
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - l.mx(), p.getZ() - l.mz()) < VICINO) {
				p.sendSystemMessage(what);
			}
		}
	}

	private static void passa(ServerLevel city, Prova q, Fase to) {
		q.fase = to;
		q.da = city.getGameTime();
		if (to == Fase.CAMPANELLA) {
			q.via = q.da;
		}
		if (to != Fase.ATTESA && to != Fase.CAMPANELLA) {
			dice(city, q.dove, Component.translatable(K + "dice." + to.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.AQUA));
		}
	}

	private static void conta(ServerLevel city, ServerPlayer p, Prova q, int said) {
		if (said != q.presenti) {
			q.sbagli++;
			p.sendSystemMessage(Component.translatable(K + (q.sbagli > 1 ? "aiuto" : "riconta"), q.presenti).withStyle(ChatFormatting.YELLOW));
			if (q.sbagli < 2) {
				return;
			}
		}
		q.chi = p.getUUID();
		TurnoVolontario.meta(p, q.dove.x(), q.dove.z(), K + "meta");
		passa(city, q, Fase.MANCA);
	}

	private static String chiave(Prova q) {
		return "vvf_scuola/" + q.dove.comune();
	}

	/** Every second: the schools near who is about, on their day. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			PROVE.values().forEach(InScuola::chiude);
			PROVE.clear();
		}
		if (hour < ProvaScuola.DALLE || hour >= ProvaScuola.ALLE + 0.5 || city.players().isEmpty()) {
			return;
		}
		for (Comuni.Profilo c : Comuni.all()) {
			if (!ProvaScuola.oggi(c, day)) {
				continue;
			}
			Prova q = PROVE.get(c.id());
			if (q == null) {
				Luogo l = luogo(c.id());
				if (l == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - l.mx(), p.getZ() - l.mz()) < 90)) {
					continue;
				}
				PROVE.put(c.id(), q = new Prova(l));
				cose(l).forEach(SetUps::add);
			}
			secondo(city, q, hour, now);
		}
	}

	/** Null while it is being looked for, and where there is none. */
	private static Luogo luogo(String town) {
		Optional<Luogo> known = LUOGHI.get(town);
		if (known == null && CERCATI.add(town)) {
			Util.backgroundExecutor().execute(() -> {
				Luogo l = null;
				try {
					l = ProvaScuola.trova(town);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Prova di evacuazione: {}", town, e);
				}
				LUOGHI.put(town, Optional.ofNullable(l));
			});
		}
		return known == null ? null : known.orElse(null);
	}

	/** The sign, a step aside where a pole or a bench has its place; and the door on the yard with its lit sign, where they do not use the door of the building. */
	public static List<SetUps.SetUp> cose(Luogo l) {
		List<SetUps.SetUp> out = new ArrayList<>();
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
			others.add(() -> cartello(l, d[0], d[1]));
		}
		out.add(new SetUps.SetUp("vvf_scuola/" + l.comune() + "/cartello", l.mx(), l.mz(), 0, 24, () -> cartello(l, 0, 0), others));
		if (l.uscita() >= 0) {
			int y = CityTerrain.standY(l.x(), l.z());
			out.add(new SetUps.SetUp("vvf_scuola/" + l.comune() + "/porta", l.x(), l.z(), 0, 24, () -> new Pieces().add("porta_antipanico", l.x(), y, l.z(), l.uscita()).add("uscita_sicurezza", l.x(), y + 2, l.z(), l.uscita()).blocks()));
		}
		return out;
	}

	private static Map<BlockPos, BlockState> cartello(Luogo l, int dx, int dz) {
		return new Pieces().add("punto_raccolta", l.mx() + dx, CityTerrain.standY(l.mx() + dx, l.mz() + dz), l.mz() + dz, l.verso()).blocks();
	}

	private static void chiude(Prova q) {
		Volontari.congeda(chiave(q));
		Volontari.congeda(chiave(q) + "/manca");
		cose(q.dove).forEach(s -> SetUps.toglie(s.id()));
	}

	private static void secondo(ServerLevel city, Prova q, double hour, long now) {
		Luogo l = q.dove;
		int t = (int) (now - q.da);
		// who keeps the time, and the teacher
		int rx = l.mx() + (l.verso() % 2 == 0 ? 2 : 0), rz = l.mz() + (l.verso() % 2 == 1 ? 2 : 0), tx = 2 * l.mx() - rx, tz = 2 * l.mz() - rz;
		CittadinoEntity crew = InServizio.tiene(city, "vvf_scuola/" + l.comune() + "/vigile", rx, rz, Abito.POMPIERE, null);
		if (crew != null) {
			CitizenAccessories.part(crew, Abito.POMPIERE, Accessorio.BERRETTO_VVF, null, null, q.fase == Fase.USCITA ? Gesto.GUARDA_OROLOGIO : null);
		}
		CittadinoEntity teacher = InServizio.tiene(city, "vvf_scuola/" + l.comune() + "/maestra", tx, tz, null, null, r -> r.identity().female() && r.identity().age() >= 28 && r.identity().age() <= 64);
		if (teacher != null && q.fase == Fase.APPELLO) {
			CitizenAccessories.part(teacher, null, null, null, null, Gesto.SCRIVE);
		}
		switch (q.fase) {
			case ATTESA -> {
				if (hour >= ProvaScuola.COMUNQUE) {
					passa(city, q, Fase.CAMPANELLA);
				}
			}
			case CAMPANELLA -> {
				if (t <= 60) {
					city.playSound(null, new BlockPos(l.x(), CityTerrain.standY(l.x(), l.z()) + 2, l.z()), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.4f, 1.5f);
				} else {
					passa(city, q, Fase.USCITA);
				}
			}
			case USCITA -> {
				classe(city, q, t);
				if (t > l.tutti() + 60) {
					q.presenti = quanti(city, q);
					passa(city, q, q.presenti == 0 ? Fase.FINE : Fase.APPELLO);
				}
			}
			case APPELLO -> {
				classe(city, q, 100_000);
				q.presenti = quanti(city, q);
				if (t > 1_600) { // nobody counts: the teacher does
					passa(city, q, Fase.MANCA);
				}
			}
			case MANCA -> {
				classe(city, q, 100_000);
				manca(city, q, false);
				ServerPlayer p = q.chi == null ? null : city.getServer().getPlayerList().getPlayer(q.chi);
				if (p != null && Math.hypot(p.getX() - l.x() - 0.5, p.getZ() - l.z() - 0.5) < 2.6 || t > (q.chi == null ? 200 : 1_200)) {
					if (p != null) {
						p.sendSystemMessage(Component.translatable(K + "ragione." + Math.floorMod(l.mx() + q.da / 20, RAGIONI)).withStyle(ChatFormatting.GREEN));
						TurnoVolontario.meta(p, l.mx(), l.mz(), K + "meta_raccolta");
					}
					passa(city, q, Fase.RITORNO);
				}
			}
			case RITORNO -> {
				classe(city, q, 100_000);
				manca(city, q, true);
				if (t > l.lungo() / ProvaScuola.PASSO * 1.6 + 60) {
					fine(city, q, now);
				}
			}
			case FINE -> {
				if (t < 260) {
					classe(city, q, 100_000);
					manca(city, q, true);
				} else {
					Volontari.congeda(chiave(q));
					Volontari.congeda(chiave(q) + "/manca");
				}
			}
		}
	}

	/** How many of them one can count at the sign. */
	private static int quanti(ServerLevel city, Prova q) {
		List<CittadinoEntity> all = new ArrayList<>();
		Volontari.tiene(city, chiave(q), q.dove.x(), q.dove.z(), 0, true, 2_500, r -> true, (e, k) -> all.add(e));
		return (int) all.stream().filter(e -> Math.hypot(e.getX() - q.dove.mx(), e.getZ() - q.dove.mz()) < 9).count();
	}

	private static void classe(ServerLevel city, Prova q, int ticks) {
		Volontari.tiene(city, chiave(q), q.dove.x(), q.dove.z(), q.fase == Fase.USCITA ? ProvaScuola.CLASSE : 0, true, 2_500, r -> r.identity().age() >= 6 && r.identity().age() <= 10, (e, k) -> {
			double[] at = q.dove.fila(k, ticks);
			e.setTarget((int) Math.floor(at[0]), (int) Math.floor(at[1]), Activity.SCHOOL, 0);
			CitizenAccessories.part(e, Abito.SCOLARO, null, null, null, q.fase == Fase.FINE ? Gesto.APPLAUDE : null);
			if (ticks > 90_000) {
				e.getLookControl().setLookAt(q.dove.mx(), e.getEyeY(), q.dove.mz());
			}
		});
	}

	/** The one who is missing: by the door, then along. */
	private static void manca(ServerLevel city, Prova q, boolean along) {
		Volontari.tiene(city, chiave(q) + "/manca", q.dove.x(), q.dove.z(), 1, true, 2_500, r -> !r.identity().female() && r.identity().age() >= 6 && r.identity().age() <= 10, (e, k) -> {
			double[] at = along ? q.dove.fila(ProvaScuola.CLASSE, 100_000) : new double[] {q.dove.x() + 0.5, q.dove.z() + 0.5};
			e.setTarget((int) Math.floor(at[0]), (int) Math.floor(at[1]), Activity.SCHOOL, 0);
			CitizenAccessories.part(e, Abito.SCOLARO, null, null, null, null);
		});
	}

	private static void fine(ServerLevel city, Prova q, long now) {
		passa(city, q, Fase.FINE);
		long day = CityCalendar.day(city.getOverworldClockTime());
		dice(city, q.dove, Component.translatable(K + "tempo", (now - q.via) / 20, q.presenti + 1).withStyle(ChatFormatting.GREEN));
		city.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.dove.mx() + 0.5, CityTerrain.standY(q.dove.mx(), q.dove.mz()) + 1.6, q.dove.mz() + 0.5, 20, 1.4, 0.4, 1.4, 0);
		ServerPlayer p = q.chi == null ? null : city.getServer().getPlayerList().getPlayer(q.chi);
		if (p != null) {
			TurnoVolontario.meta(p, 0, 0, "");
			if (GRAZIE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				GRAZIE.put(p.getUUID(), day);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
				Ringraziamenti.aiutato(p, Caso.PORTA, q.dove.comune(), day); // sooner or later there will be a drawing
				finita.accept(p);
			}
		}
	}
}
