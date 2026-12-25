package it.trapanimafia.realestate.vicini;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.vicini.Vicinato.Via;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.NoteBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The neighbours of the players, and who waits for a home of the town (phase 21). The rules are in {@link Vicinato} and {@link CasaPopolare}. Server thread. */
public final class Vicini {
	private static final String K = PaginaVicini.K;
	private static final DelMondo<Map<String, Vicinato>> VICINI = new DelMondo<>("vicini", Codec.unboundedMap(Codec.STRING, Vicinato.CODEC), Map.of());
	private static final DelMondo<Map<String, CasaPopolare>> DOMANDE = new DelMondo<>("case_popolari", Codec.unboundedMap(Codec.STRING, CasaPopolare.CODEC), Map.of());
	private static final double PORTONE = 14;
	/** From how many homes a building has a doorman. */
	private static final int PORTIERE = 12;
	/** Until which tick the noise a player makes counts as the same. */
	private static final Map<UUID, Long> SENTITO = new HashMap<>();

	private Vicini() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> SENTITO.clear());
		Pagine.register("vicini", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Vicini.pagina(p, about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Vicini.tasto(p, about, action);
			}
		});
		Pagine.register("popolare", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaVicini.popolare(DOMANDE.di(p.level().getServer()).get(p.getUUID().toString()), spetta(p), giorno(p.level().getServer()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				domanda(p);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 60 == 23) {
				passa(server);
			}
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer p && level.dimension() == TrapaniWorld.LEVEL) {
				rumore(p, pos);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer p && level.dimension() == TrapaniWorld.LEVEL) {
				var block = level.getBlockState(hit.getBlockPos()).getBlock();
				if (block instanceof JukeboxBlock || block instanceof NoteBlock) {
					rumore(p, hit.getBlockPos());
				}
			}
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer p && entity instanceof CittadinoEntity e) {
				saluta(p, e);
			}
			return InteractionResult.PASS;
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static double ora(MinecraftServer server) {
		return CityCalendar.hour(server.overworld().getOverworldClockTime());
	}

	private static Vicinato di(MinecraftServer server, String key) {
		return VICINI.di(server).getOrDefault(key, Vicinato.NUOVO);
	}

	private static void salva(ServerPlayer p, String key, Vicinato.Passo step, Object... pieces) {
		MinecraftServer server = p.level().getServer();
		Map<String, Vicinato> all = new HashMap<>(VICINI.di(server));
		all.put(key, step.vicinato());
		VICINI.salva(server, Map.copyOf(all));
		if (step.stima() != 0) {
			Abitare.stima(server, key, step.stima());
		}
		for (String what : step.fatti()) {
			it.trapanimafia.realestate.palazzo.Voci.Fatto said = what.startsWith("rumore.") ? it.trapanimafia.realestate.palazzo.Voci.Fatto.RUMORE : what.equals("favore.grazie") ? it.trapanimafia.realestate.palazzo.Voci.Fatto.FAVORE
					: what.startsWith("lite.pace.") ? it.trapanimafia.realestate.palazzo.Voci.Fatto.PACE : what.startsWith("lite.") && !what.startsWith("lite.niente.") ? it.trapanimafia.realestate.palazzo.Voci.Fatto.LITE : null;
			if (said != null) {
				it.trapanimafia.realestate.palazzo.Palazzi.voce(server, key, said);
			}
			PhoneService.notify(p, Component.translatable(K + "mittente"), "vicini", Component.translatable(K + "sms." + what, pieces));
		}
	}

	public static void lascia(MinecraftServer server, String key) {
		Map<String, Vicinato> all = new HashMap<>(VICINI.di(server));
		if (all.remove(key) != null) {
			VICINI.salva(server, Map.copyOf(all));
		}
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.casa(o) ? o : null;
	}

	private static boolean alPortone(ServerPlayer p, Ownership o) {
		return p.level().dimension() == TrapaniWorld.LEVEL && Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) < PORTONE;
	}

	private static Pagina pagina(ServerPlayer p, String key) {
		Ownership o = mia(p, key);
		MinecraftServer server = p.level().getServer();
		return o == null ? null : PaginaVicini.di(di(server, key), o.label(), Abitare.stimaDi(server, key), alPortone(p, o), Abitare.unita(server, key) >= PORTIERE,
				Abitare.unita(server, key) >= PORTIERE && alPortone(p, o) && it.trapanimafia.realestate.palazzo.Palazzi.puoStareInPortineria(server, p.getUUID(), key, ora(server)), giorno(server));
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		Ownership o = mia(p, key);
		if (o == null) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		Vicinato v = di(server, key);
		if (action.equals("torna")) {
			Pagine.apri(p, "casa:" + key);
		} else if (action.equals("portineria") && Abitare.unita(server, key) >= PORTIERE && alPortone(p, o)) {
			it.trapanimafia.realestate.palazzo.Palazzi.portineria(p, key);
		} else if (action.equals("favore") && v.favore() >= 0 && alPortone(p, o)) {
			salva(p, key, v.favoreFatto());
			p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1);
		} else if (action.startsWith("via:")) {
			for (Via w : Via.values()) {
				if (w.name().equals(action.substring(4)) && v.puo(w)) {
					if (w.costo > 0 && !EconomyService.pay(p, w.costo, "trapani_mafia.ledger.lite", o.label())) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(w.costo)).withStyle(ChatFormatting.RED));
						return;
					}
					salva(p, key, v.prova(key, w, Abitare.stimaDi(server, key)));
				}
			}
		}
	}

	/** The home of a player a place is in, with its key; null outside it. */
	private static Map.Entry<String, Ownership> casa(ServerPlayer p, BlockPos at) {
		MinecraftServer server = p.level().getServer();
		Ownership here = RealEstateService.casaIn(server, at.getX(), at.getZ());
		if (here == null || !here.ownedBy(p.getUUID())) {
			return null;
		}
		return RealEstateService.holdings(server, p.getUUID()).stream().filter(e -> e.getValue().equals(here)).findFirst().orElse(null);
	}

	/** Something is hammered or played: at the hours of silence somebody hears it. */
	private static void rumore(ServerPlayer p, BlockPos at) {
		MinecraftServer server = p.level().getServer();
		if (!Vicinato.silenzio(ora(server))) {
			return;
		}
		long now = server.overworld().getGameTime();
		if (SENTITO.getOrDefault(p.getUUID(), 0L) > now) {
			return;
		}
		Map.Entry<String, Ownership> home = casa(p, at);
		if (home == null) {
			return;
		}
		SENTITO.put(p.getUUID(), now + 1_200);
		Vicinato.Passo step = di(server, home.getKey()).rumore(giorno(server));
		if (step.fatti().contains("rumore.vigili")) {
			EconomyService.pay(p, Vicinato.MULTA, "trapani_mafia.ledger.rumori", home.getValue().label());
		}
		p.level().playSound(null, p.blockPosition(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.PLAYERS, 0.35f, 1.6f); // somebody knocks on the wall
		salva(p, home.getKey(), step, Money.format(Vicinato.MULTA));
	}

	/** Good morning to somebody who lives behind the same front door. */
	private static void saluta(ServerPlayer p, CittadinoEntity e) {
		MinecraftServer server = p.level().getServer();
		var who = e.resident();
		if (who == null) {
			return;
		}
		for (Map.Entry<String, Ownership> h : RealEstateService.holdings(server, p.getUUID())) {
			Ownership o = h.getValue();
			if (RealEstateService.casa(o) && Math.abs(who.home().doorX() - o.x()) + Math.abs(who.home().doorZ() - o.z()) <= 3) {
				Vicinato.Passo step = di(server, h.getKey()).saluta(giorno(server));
				if (step.stima() > 0) {
					salva(p, h.getKey(), step);
					e.gesture(Gesto.SALUTA);
				}
				return;
			}
		}
	}

	// ------------------------------------------------------------------ the homes of the town

	private static boolean spetta(ServerPlayer p) {
		return CasaPopolare.spetta(EconomyService.wallet(p).total(), RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().anyMatch(e -> RealEstateService.casa(e.getValue())));
	}

	private static void domanda(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		String who = p.getUUID().toString();
		if (!spetta(p) || DOMANDE.di(server).containsKey(who)) {
			return;
		}
		Map<String, CasaPopolare> all = new HashMap<>(DOMANDE.di(server));
		all.put(who, CasaPopolare.domanda(EconomyService.wallet(p).total(), FactionsFeature.profile(p).family().size(), false, giorno(server)));
		DOMANDE.salva(server, Map.copyOf(all));
		p.sendSystemMessage(Component.translatable(K + "msg.domanda", all.get(who).punti()).withStyle(ChatFormatting.GREEN));
	}

	private static void popolari(MinecraftServer server, ServerPlayer p, long day) {
		CasaPopolare c = DOMANDE.di(server).get(p.getUUID().toString());
		if (c == null || !c.pronta(day)) {
			return;
		}
		Map<String, CasaPopolare> all = new HashMap<>(DOMANDE.di(server));
		if (!spetta(p)) {
			all.remove(p.getUUID().toString());
			DOMANDE.salva(server, Map.copyOf(all));
			PhoneService.notify(p, Component.translatable(K + "comune"), "comune", Component.translatable(K + "sms.popolare_no"));
			return;
		}
		if (RealEstateService.assegna(p, CasaPopolare.CANONE)) { // one where the player is; elsewhere it is tried again the next time
			all.remove(p.getUUID().toString());
			DOMANDE.salva(server, Map.copyOf(all));
		}
	}

	// ------------------------------------------------------------------ the days

	private static void passa(MinecraftServer server) {
		long day = giorno(server);
		double hour = ora(server);
		ServerLevel city = TrapaniWorld.level(server);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (hour >= 8 && hour < 20) {
				popolari(server, p, day);
			}
			for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
				Ownership o = e.getValue();
				if (!RealEstateService.casa(o) || it.trapanimafia.realestate.uso.UsoCase.di(server, e.getKey()).data()) {
					continue;
				}
				String key = e.getKey();
				Vicinato v = di(server, key);
				int units = Abitare.unita(server, key);
				if (hour >= 9 && v.giorno() < day) {
					salva(p, key, v.fino(key, day, units > 1));
				}
				if (city != null && units >= PORTIERE && (hour >= 8 && hour < 13 || hour >= 16 && hour < 20) && CityCalendar.weekday(day) < 6) {
					CittadinoEntity keeper = InServizio.tiene(city, "portiere/" + key.substring(0, key.lastIndexOf('/')), o.x() + 1, o.z(), Abito.ZU_AL_FRESCO, Accessorio.GIORNALE);
					if (keeper != null && p.level() == city && p.distanceTo(keeper) < 5 && di(server, key).saluto() < day) {
						keeper.gesture(Gesto.SALUTA_COPPOLA);
						salva(p, key, di(server, key).saluta(day));
						p.sendOverlayMessage(Component.translatable(K + "msg.portiere").withStyle(ChatFormatting.YELLOW));
					}
				}
			}
		}
	}
}
