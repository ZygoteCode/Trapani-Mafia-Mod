package it.trapanimafia.provincia.pompieri;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.pompieri.Usura.Lato;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The pumpers of the stations, how used and how dirty they are (phase 26 [VF-41]): kept with the world; the service, the wash with the buckets round the truck. Server thread. */
final class Usure {
	private static final String K = Pompieri.K + "usura.";
	private static final Gson GSON = new Gson();
	private static final long PAGA = 600;
	private static DelMondo<Map<String, String>> dati;
	private static final Map<String, Usura> TUTTE = new HashMap<>();
	/** The washes that are going on, by the station; since when. */
	private static final Map<String, Usura.Lavaggio> LAVAGGI = new HashMap<>();
	private static final Map<String, Long> DA = new HashMap<>();
	private static final int LASCIATO = 6_000;
	private static long visto = Long.MIN_VALUE;

	private Usure() {
	}

	static void clear() {
		TUTTE.clear();
		LAVAGGI.clear();
		DA.clear();
		visto = Long.MIN_VALUE;
	}

	static void register() {
		dati = new DelMondo<>("vvf_usura", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> dati.di(server).forEach((k, one) -> TUTTE.put(k, GSON.fromJson(one, Usura.class))));
		Usi.on(Usure::secchio, "secchio_lavaggio");
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTE.forEach((k, u) -> all.put(k, GSON.toJson(u)));
		dati.salva(server, Map.copyOf(all));
	}

	static Usura di(Sedi.Sede s) {
		return TUTTE.computeIfAbsent(s.id(), k -> new Usura());
	}

	/** Every second: a new day, the washes nobody goes on with. */
	static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (day != visto) {
			visto = day;
			for (Sedi.Sede s : Sedi.all()) {
				if (s.territorio() && di(s).avanza(s, day) == day) {
					Officina.segnala(city.getServer(), s, day);
				}
			}
			salva(city.getServer());
		}
		DA.entrySet().removeIf(e -> {
			boolean gone = city.getGameTime() - e.getValue() > LASCIATO;
			if (gone) {
				toglie(e.getKey());
			}
			return gone;
		});
	}

	/** The metres a pumper has been driven by a player; a call they have been to with it. */
	static void guidato(ServerLevel city, Sedi.Sede s, double metres, Caso call) {
		Usura u = di(s);
		u.guida(metres / 1_000);
		if (call != null) {
			u.lavora(call);
			salva(city.getServer());
		}
	}

	// ------------------------------------------------------------------ at the board

	/** Whether the pumper is before the station at that hour. */
	private static boolean qui(Sedi.Sede s, long day, double hour) {
		return Rimessa.presenze(s, day).stream().anyMatch(w -> Math.hypot(w.x() - s.mx(), w.z() - s.mz()) < 0.5 && hour >= w.dalle() && hour < w.alle());
	}

	/** Why it cannot be washed now, as the end of a key; null when it can. */
	private static String perche(Sedi.Sede s, long day, double hour) {
		Usura u = di(s);
		return LAVAGGI.containsKey(s.id()) ? "gia" : u.sporco < Usura.SPORCO ? "pulita" : hour < 8 || hour >= 19 ? "ora" : Tempo.di(day).pioggia() > 2 ? "piove" : !qui(s, day, hour) ? "fuori" : null;
	}

	/** What the board says of the pumper, after its first lines. */
	static Pagina aggiunge(Pagina board, Sedi.Sede s, boolean crew, long day, double hour) {
		if (board == null || !s.territorio()) {
			return board;
		}
		return board(board, di(s), crew, perche(s, day, hour), day);
	}

	/** Pure. @param why why it cannot be washed now, null when it can */
	static Pagina board(Pagina board, Usura u, boolean crew, String why, long day) {
		Pagina.Penna w = new Pagina.Penna();
		int worn = u.percento(day);
		w.dato(Component.translatable(K + "titolo"), Component.translatable(K + "percento", worn), worn >= Usura.RISCHIO ? 0xB3402A : worn >= Usura.AVVISA ? 0xD9A32B : 0x5C8A4A);
		w.piccolo(Component.translatable(K + "conta", Math.round(u.km), Math.round(u.ore), Component.translatable(K + "sporco." + (u.sporco < Usura.SPORCO ? 0 : u.sporco < 65 ? 1 : 2))));
		if (u.chiesto > day) {
			w.buono(Component.translatable(K + "domani"));
		} else if (worn >= Usura.AVVISA && crew) {
			w.tasto(Component.translatable(K + "tasto.tagliando"), "vvf:tagliando");
		}
		if (why == null) {
			w.tasto(Component.translatable(K + "tasto.lava"), "vvf:lava");
		}
		List<Pagina.Voce> all = new ArrayList<>(board.voci());
		all.addAll(Math.min(3, all.size()), w.pagina("vvf").voci());
		return new Pagina(board.id(), List.copyOf(all.subList(0, Math.min(all.size(), Pagina.MASSIMO))));
	}

	/** A button of the board. @return whether it was one of these */
	static boolean tasto(ServerPlayer p, ServerLevel city, Sedi.Sede s, String action) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (action.equals("tagliando")) {
			Usura u = di(s);
			if ((Pompieri.volontario(p) || Carriere.di(p).inServizio()) && u.percento(day) >= Usura.AVVISA && u.chiesto <= day) {
				u.chiesto = day + 1;
				salva(city.getServer());
			}
			return true;
		}
		if (!action.equals("lava")) {
			return false;
		}
		if (perche(s, day, CityCalendar.hour(clock)) == null) {
			LAVAGGI.put(s.id(), new Usura.Lavaggio());
			DA.put(s.id(), city.getGameTime());
			for (Lato side : Lato.values()) {
				SetUps.add(posto(s, side));
			}
			p.sendSystemMessage(Component.translatable(K + "msg.comincia").withStyle(ChatFormatting.AQUA));
		}
		return true;
	}

	// ------------------------------------------------------------------ the buckets

	/** Where the bucket of a side is: a step out of the truck. */
	private static int[] dove(Sedi.Sede s, Lato side, double out) {
		return switch (side) {
			case MUSO -> NastroPresidio.davanti(s, 5 + out, 0);
			case CODA -> NastroPresidio.davanti(s, -5 - out, 0);
			case DESTRA -> NastroPresidio.davanti(s, 0.6, 2.2 + out);
			case SINISTRA -> NastroPresidio.davanti(s, 0.6, -2.2 - out);
		};
	}

	private static SetUps.SetUp posto(Sedi.Sede s, Lato side) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (double out : new double[] {0, 1, 2, 3}) {
			int[] at = dove(s, side, out);
			places.add(() -> new Pieces().add("secchio_lavaggio", at[0], CityTerrain.standY(at[0], at[1]), at[1], side.ordinal()).blocks());
		}
		int[] at = dove(s, side, 0);
		return new SetUps.SetUp("vvf/lavaggio/" + s.id() + "/" + side.name(), at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static void toglie(String station) {
		LAVAGGI.remove(station);
		for (Lato side : Lato.values()) {
			SetUps.toglie("vvf/lavaggio/" + station + "/" + side.name());
		}
	}

	private static boolean secchio(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		for (Map.Entry<String, Usura.Lavaggio> e : LAVAGGI.entrySet()) {
			Sedi.Sede s = Sedi.di(e.getKey());
			for (Lato side : Lato.values()) {
				BlockPos there = SetUps.posto("vvf/lavaggio/" + e.getKey() + "/" + side.name());
				if (s == null || !pos.equals(there)) {
					continue;
				}
				int what = e.getValue().tocca(side);
				if (what < 0) {
					p.sendOverlayMessage(Component.translatable(K + "msg.lato_pulito").withStyle(ChatFormatting.YELLOW));
					return true;
				}
				DA.put(e.getKey(), city.getGameTime());
				spruzza(city, s, side, what);
				p.sendOverlayMessage(Component.translatable(K + "gesto." + Usura.GESTI.get(what), e.getValue().quanti(), Lato.values().length * Usura.GESTI.size()).withStyle(ChatFormatting.AQUA));
				if (e.getValue().pulito()) {
					di(s).lavato();
					salva(city.getServer());
					toglie(e.getKey());
					DA.remove(e.getKey());
					fatto(p, s);
				}
				return true;
			}
		}
		return false;
	}

	/** Foam, elbow grease or water, along the side of the truck. */
	private static void spruzza(ServerLevel city, Sedi.Sede s, Lato side, int what) {
		for (double k = -3; k <= 3; k += 1) {
			boolean end = side == Lato.MUSO || side == Lato.CODA;
			double a = Math.toRadians(s.yaw()), fx = -Math.sin(a), fz = Math.cos(a), ahead = end ? side == Lato.MUSO ? 4.4 : -4.4 : k, aside = end ? k / 3 : side == Lato.DESTRA ? 1.5 : -1.5;
			double x = s.mx() + fx * ahead - fz * aside, z = s.mz() + fz * ahead + fx * aside, y = CityTerrain.standY((int) Math.floor(x), (int) Math.floor(z)) + 1.4;
			city.sendParticles(what == 0 ? ParticleTypes.CLOUD : what == 1 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, x, y, z, what == 2 ? 14 : 5, 0.3, 0.6, 0.3, what == 0 ? 0.01 : 0.05);
		}
		city.playSound(null, s.mx(), CityTerrain.standY((int) Math.floor(s.mx()), (int) Math.floor(s.mz())) + 1, s.mz(), what == 2 ? SoundEvents.GENERIC_SPLASH : what == 1 ? SoundEvents.BRUSH_GENERIC : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 1.1f);
	}

	private static void fatto(ServerPlayer p, Sedi.Sede s) {
		if (Pompieri.volontario(p)) {
			EconomyService.earn(p, PAGA, true, "trapani_mafia.ledger.vigile_controlli", "Vigili del fuoco");
			p.sendSystemMessage(Component.translatable(K + "msg.fatto_paga", Money.format(PAGA)).withStyle(ChatFormatting.GREEN));
		} else {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			p.sendSystemMessage(Component.translatable(K + "msg.fatto").withStyle(ChatFormatting.GREEN));
		}
	}
}
