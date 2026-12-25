package it.trapanimafia.provincia.pompieri;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.Ricostruzione.Fase;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The carpenters' sheds of the towns, one of which burns each year and is built again (phase 26 [VF-47]): the owner before it, the board, the papers, the shifts, the opening. Server thread, but for the pages. */
public final class Capannoni {
	static final String K = Pompieri.K + "capannone.";
	private static final Gson GSON = new Gson();
	private static final long PAGA = 3_500;
	private static final int VIAGGI = 4;
	private static final Oggi TURNO = new Oggi("vvf_capannone");
	private static DelMondo<String> dati;
	private static Ricostruzione tutto = new Ricostruzione();
	private static List<Capannone> all;
	/** Who carries bricks: how many trips are done, whether the hands are full. */
	private static final Map<UUID, int[]> PORTANO = new HashMap<>();
	private static long festa = Long.MIN_VALUE;

	private Capannoni() {
	}

	static void clear() {
		tutto = new Ricostruzione();
		PORTANO.clear();
		festa = Long.MIN_VALUE;
	}

	public static synchronized List<Capannone> tutti() {
		if (all == null) {
			List<Capannone> out = new ArrayList<>();
			try (InputStream in = Capannoni.class.getResourceAsStream("/data/trapani_mafia/pompieri/capannoni.json")) {
				if (in != null) {
					for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
						JsonArray v = e.getAsJsonArray();
						out.add(new Capannone(v.get(0).getAsString(), v.get(1).getAsInt(), v.get(2).getAsInt(), v.get(3).getAsInt()));
					}
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			all = List.copyOf(out);
		}
		return all;
	}

	static void register() {
		dati = new DelMondo<>("vvf_capannone", Codec.STRING, "");
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			String saved = dati.di(server);
			tutto = saved.isEmpty() ? new Ricostruzione() : GSON.fromJson(saved, Ricostruzione.class);
		});
		SetUps.register((long day) -> tutti().stream().map(c -> cosa(c, day)).toList());
		NewsDesk.addSpecial(day -> tutti().isEmpty() || tutto.anno < 0 ? null : day == tutto.fuoco() ? "trapani_mafia.news.special.capannone_fuoco" : day == tutto.riapre() + 1 && tutto.fase(day - 1) == Fase.FESTA ? "trapani_mafia.news.special.capannone_riapre" : null);
		Usi.on((p, city, pos, state) -> {
			Capannone c = qui(pos);
			long day = CityCalendar.day(city.getOverworldClockTime());
			if (c == null || c != questo(day) || tutto.fase(day) == Fase.INTERO) {
				return false;
			}
			Pagine.mostra(p, "vvf_capannone:" + c.comune());
			return true;
		}, "cartello_riapro");
		Usi.on(Capannoni::foto, "fascine_bruciate", "trave_caduta", "lamiere_cadute");
		Usi.on(Capannoni::mattoni, "bancale_mattoni");
		Pagine.register("vvf_capannone", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
				return PaginaCapannone.di(tutto, about, day, TURNO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (p.level() instanceof ServerLevel city) {
					Capannoni.tasto(p, city, action);
				}
			}
		});
	}

	private static void salva(MinecraftServer server) {
		dati.salva(server, GSON.toJson(tutto));
	}

	/** The one of this year; null where there are none. */
	private static Capannone questo(long day) {
		return tutti().isEmpty() ? null : tutti().get(Ricostruzione.quale(day, tutti().size()));
	}

	private static Capannone qui(BlockPos pos) {
		return tutti().stream().filter(c -> Math.hypot(pos.getX() - c.x(), pos.getZ() - c.z()) < 18).findFirst().orElse(null);
	}

	private static SetUps.SetUp cosa(Capannone c, long day) {
		boolean mine = c == questo(day) && tutto.anno == Math.floorDiv(day, (long) CityCalendar.CYCLE);
		Fase f = mine ? tutto.fase(day) : Fase.INTERO;
		int step = f == Fase.CANTIERE ? (int) Math.round(tutto.avanti(day) * 3) : 0;
		return new SetUps.SetUp(SetUps.FAR + "capannone/" + c.comune() + "/" + f.name() + step, c.x(), c.z(), 0, 24, () -> c.blocchi(f, step));
	}

	// ------------------------------------------------------------------ the papers

	private static void tasto(ServerPlayer p, ServerLevel city, String action) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		String who = p.getUUID().toString();
		Fase f = tutto.fase(day);
		if (action.startsWith("somma:") && f == Fase.BRUCIATO && (tutto.carte & Ricostruzione.PERIZIA) == 0) {
			boolean right = Long.parseLong(action.substring(6)) == Ricostruzione.totale(tutto.anno);
			p.sendSystemMessage(Component.translatable(K + (right ? "msg.somma_si" : "msg.somma_no")).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
			if (right) {
				carta(p, city, Ricostruzione.PERIZIA, day);
			}
		} else if (action.equals("turno") && f == Fase.CANTIERE && TURNO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			PORTANO.put(p.getUUID(), new int[] {0, 0});
			p.sendSystemMessage(Component.translatable(K + "msg.turno", VIAGGI).withStyle(ChatFormatting.AQUA));
		}
		salva(city.getServer());
	}

	private static void carta(ServerPlayer p, ServerLevel city, int which, long day) {
		if (tutto.carta(which, p.getUUID().toString(), day)) {
			p.sendSystemMessage(Component.translatable(K + "msg.tutte").withStyle(ChatFormatting.GOLD));
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
		salva(city.getServer());
	}

	/** One of the three heaps in the burnt shed: a picture for the insurance. */
	private static boolean foto(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		Capannone c = qui(pos);
		if (c == null || c != questo(day) || tutto.fase(day) != Fase.BRUCIATO) {
			return false;
		}
		int k = c.mucchio(pos);
		if (k < 0 || (tutto.carte & Ricostruzione.FOTO) != 0 || (tutto.scatti & 1 << k) != 0) {
			p.sendOverlayMessage(Component.translatable(K + "msg.foto_gia"));
			return true;
		}
		boolean over = tutto.scatta(k, p.getUUID().toString(), day);
		city.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1f, 1.4f);
		p.sendOverlayMessage(Component.translatable(K + "msg.foto", Integer.bitCount(tutto.scatti), Ricostruzione.SCATTI).withStyle(ChatFormatting.AQUA));
		if (over && tutto.carte == Ricostruzione.TUTTE) {
			p.sendSystemMessage(Component.translatable(K + "msg.tutte").withStyle(ChatFormatting.GOLD));
		}
		salva(city.getServer());
		return true;
	}

	/** What the board of the station that went there adds: the report, for who asks it for the owner. */
	static Pagina aggiunge(Pagina board, Sedi.Sede s, long day) {
		Capannone c = questo(day);
		if (board == null || c == null || tutto.fase(day) != Fase.BRUCIATO || (tutto.carte & Ricostruzione.RAPPORTO) != 0 || !Sedi.vicina(c.x(), c.z()).id().equals(s.id())) {
			return board;
		}
		List<Pagina.Voce> voices = new ArrayList<>(board.voci());
		voices.addAll(Math.min(3, voices.size()), new Pagina.Penna().tasto(Component.translatable(K + "tasto.rapporto", Comuni.of(c.comune()).nome()), "vvf:capannone").pagina("vvf").voci());
		return new Pagina(board.id(), List.copyOf(voices.subList(0, Math.min(voices.size(), Pagina.MASSIMO))));
	}

	static void rapporto(ServerPlayer p, ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (tutto.fase(day) == Fase.BRUCIATO && (tutto.carte & Ricostruzione.RAPPORTO) == 0) {
			p.sendSystemMessage(Component.translatable(K + "msg.rapporto").withStyle(ChatFormatting.GREEN));
			carta(p, city, Ricostruzione.RAPPORTO, day);
		}
	}

	// ------------------------------------------------------------------ the works

	private static boolean mattoni(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		int[] m = PORTANO.get(p.getUUID());
		Capannone c = qui(pos);
		if (m == null || c == null) {
			return false;
		}
		if (m[1] == 0) {
			m[1] = 1;
			city.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1f, 0.7f);
			int[] to = c.muratore();
			TurnoVolontario.meta(p, to[0], to[1], K + "meta");
		}
		p.sendOverlayMessage(Component.translatable(K + "msg.carico", m[0] + 1, VIAGGI).withStyle(ChatFormatting.AQUA));
		return true;
	}

	/** Every second. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (tutto.anno(day)) {
			salva(city.getServer());
			SetUps.again();
		}
		Capannone c = questo(day);
		Fase f = tutto.fase(day);
		if (c == null || f == Fase.INTERO) {
			PORTANO.clear();
			return;
		}
		if (hour >= 8.5 && hour < 18) {
			int[] at = c.davanti();
			CittadinoEntity owner = InServizio.tiene(city, "vvf_capannone/" + c.comune(), at[0], at[1], null, null, r -> r.identity().age() >= 34 && r.identity().age() <= 66);
			if (owner != null) {
				CitizenAccessories.part(owner, null, null, null, null, f == Fase.BRUCIATO ? Gesto.BRACCIA_CONSERTE : f == Fase.FESTA ? Gesto.SALUTA : Gesto.INDICA);
			}
			if (f == Fase.CANTIERE && hour < 16.5) {
				int[] w = c.muratore();
				CittadinoEntity mason = InServizio.tiene(city, "vvf_capannone/" + c.comune() + "/muratore", w[0], w[1], Abito.MURATORE, null);
				if (mason != null) {
					CitizenAccessories.part(mason, Abito.MURATORE, null, null, null, Gesto.SPALA);
				}
			}
		}
		if (f == Fase.BRUCIATO && day == tutto.fuoco() && city.getGameTime() / 20 % 3 == 0) { // it still smokes, the first morning
			int[] in = c.muratore();
			city.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, in[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(in[0], in[1]) + 1, in[1] + 0.5, 4, 2, 0.3, 2, 0.01);
		}
		for (Map.Entry<UUID, int[]> e : Map.copyOf(PORTANO).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			int[] m = e.getValue(), to = c.muratore();
			if (p == null || p.level() != city || Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) > 60 || f != Fase.CANTIERE) {
				PORTANO.remove(e.getKey());
				if (p != null) {
					TurnoVolontario.meta(p, 0, 0, "");
				}
				continue;
			}
			if (m[1] == 1) {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0, true, false, false));
			}
			if (m[1] == 1 && Math.hypot(p.getX() - to[0] - 0.5, p.getZ() - to[1] - 0.5) < 2.8) {
				m[1] = 0;
				city.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_MASON, SoundSource.PLAYERS, 1f, 0.9f);
				TurnoVolontario.meta(p, 0, 0, "");
				if (++m[0] >= VIAGGI) {
					PORTANO.remove(e.getKey());
					TURNO.put(p.getUUID(), day);
					tutto.turno(p.getUUID().toString());
					EconomyService.earn(p, PAGA, false, "trapani_mafia.ledger.cantiere_falegname", Comuni.of(c.comune()).nome());
					p.sendSystemMessage(Component.translatable(K + "msg.turno_fatto", Money.format(PAGA)).withStyle(ChatFormatting.GREEN));
					salva(city.getServer());
				} else {
					p.sendOverlayMessage(Component.translatable(K + "msg.posato", m[0], VIAGGI).withStyle(ChatFormatting.GREEN));
				}
			}
		}
		if (f == Fase.FESTA) {
			festa(city, c, day, hour);
		}
	}

	/** The opening: the town before the door, who has helped among them. */
	private static void festa(ServerLevel city, Capannone c, long day, double hour) {
		if (festa != day && hour >= 9) {
			festa = day;
			for (String who : tutto.aiutanti) {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(UUID.fromString(who));
				if (p != null) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "comune", Component.translatable(K + "sms.riapre", Comuni.of(c.comune()).nome()));
				}
			}
		}
		int[] at = c.davanti();
		Volontari.tiene(city, "vvf_capannone/" + c.comune() + "/festa", at[0], at[1], 9, hour >= 10 && hour < 12.5, 2_500, r -> r.identity().age() >= 6 && r.identity().age() <= 78, (e, k) -> {
			int[] to = c.punto(1 + k % 5 * 2, -3 - k / 5 * 2);
			e.setTarget(to[0], to[1], Activity.VISIT, 1);
			CitizenAccessories.part(e, null, null, null, null, k % 3 == 0 ? Gesto.APPLAUDE : k % 3 == 1 ? Gesto.CHIACCHIERA : null);
		});
	}
}
