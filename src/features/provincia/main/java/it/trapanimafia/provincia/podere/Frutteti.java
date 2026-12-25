package it.trapanimafia.provincia.podere;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.attrezzi.Attrezzi;
import it.trapanimafia.provincia.attrezzi.Attrezzo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The orchards one plants (phase 25 [IT-16, IT-21]): a bare piece of land bought at the edge of a town, twelve holes, a tree for each; one waits some years, waters the young ones, prunes in the right month,
 * picks by hand. Server thread.
 */
public final class Frutteti {
	private static final String K = PaginaFrutteto.K;
	/** How many one can have. */
	static final int MASSIMO = 2;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("frutteti", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Frutteto> FRUTTETI = new HashMap<>();
	private static final Set<String> DETTI = new HashSet<>();

	private Frutteti() {
	}

	/** Whether somebody has an orchard. */
	public static boolean tiene(String who, String id) {
		Frutteto f = FRUTTETI.get(id);
		return f != null && f.chi.equals(who);
	}

	static void register() {
		SetUps.register(Frutteti::intorno);
		Usi.on(Frutteti::tocca, "buca_albero", "piantina_*", "alberello_*", "ficodindia_*", "cappero_*", "tronco_frutto");
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			BlockState s = city.getBlockState(hit.getBlockPos());
			boolean crown = Verde.FRUTTETO.containsValue(s.getBlock()) || s.is(Verde.FOGLIE_AGRUMI) || s.is(Verde.FOGLIE_AGRUMI_VERDI) || s.is(Verde.FOGLIE_AGRUMI_ZAGARA);
			return crown && tocca(p, city, hit.getBlockPos(), s) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
		});
		Pagine.register("frutteto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Appezzamento a = Appezzamento.di(about);
				Frutteto f = a == null ? null : FRUTTETI.get(about);
				if (f != null) {
					f.fino(giorno(p));
				}
				return a == null ? null : PaginaFrutteto.di(a, f, f != null && f.chi.equals(chi(p)), quanti(p) >= MASSIMO, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Appezzamento a = Appezzamento.di(about);
				if (a != null) {
					Frutteti.tasto(p, a, action.split(":"));
				}
			}
		});
		Pagine.register("frutteto_vendi", new Pagine.Libro() { // are you sure: the trees took years
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Frutteto f = FRUTTETI.get(about);
				return f == null || !f.chi.equals(chi(p)) ? null : PaginaFrutteto.sicuro(f.dove(), f, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Frutteto f = FRUTTETI.get(about);
				if (f != null && f.chi.equals(chi(p)) && action.equals("si")) {
					FRUTTETI.remove(about);
					EconomyService.earn(p, PaginaFrutteto.vale(f.dove(), f, giorno(p)), true, "trapani_mafia.ledger.podere_venduto", Comuni.of(f.dove().comune()).nome());
					salva(p.level().getServer());
					SetUps.again();
				}
				Pagine.apri(p, "frutteto:" + about);
			}
		});
		Pagine.register("frutteti", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Comuni.IDS.contains(about) ? PaginaFrutteto.lista(about, FRUTTETI, chi(p), giorno(p)) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("apri:") && Appezzamento.di(action.substring(5)) != null) {
					Pagine.apri(p, "frutteto:" + action.substring(5));
				}
			}
		});
		Campagna.voci(p -> FRUTTETI.values().stream().filter(f -> f.chi.equals(chi(p))).map(f -> new Campagna.Voce(PaginaFrutteto.nome(f.dove(), f), "frutteto:" + f.id)).toList());
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			FRUTTETI.clear();
			DATI.di(server).forEach((k, v) -> {
				if (Appezzamento.di(k) != null) {
					FRUTTETI.put(k, GSON.fromJson(v, Frutteto.class));
				}
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FRUTTETI.clear();
			DETTI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 133 && !FRUTTETI.isEmpty()) {
				vive(server);
			}
		});
	}

	private static String chi(ServerPlayer p) {
		return p.getUUID().toString();
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static long quanti(ServerPlayer p) {
		return FRUTTETI.values().stream().filter(f -> f.chi.equals(chi(p))).count();
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		FRUTTETI.forEach((k, f) -> all.put(k, GSON.toJson(f)));
		DATI.salva(server, Map.copyOf(all));
	}

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false;
		for (Frutteto f : FRUTTETI.values()) {
			if (f.giorno >= day) {
				continue;
			}
			f.fino(day);
			changed = true;
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(f.chi));
			for (Albero a : f.piante) {
				if (p != null && a != null && a.attesi > 0 && DETTI.add(f.id + "/" + a.specie + "/" + a.maturo)) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "terreni", Component.translatable(K + "sms.maturi", PaginaFrutteto.frutto(a.specie())));
					break;
				}
			}
		}
		if (changed) {
			salva(server);
			SetUps.again(); // a day older, they may look different
		}
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Appezzamento a : Appezzamento.tutti()) {
			if (a.x() >= x0 - 30 && a.x() < x0 + side + 30 && a.z() >= z0 - 30 && a.z() < z0 + side + 30) {
				Frutteto f = FRUTTETI.get(a.id());
				if (f != null) {
					f.fino(day);
				}
				Chioma.cose(a, f, day).stream().filter(s -> s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).forEach(out::add);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ with one's own hands

	/** The board of a bare piece of land, or of an orchard. @return whether there is one here */
	static boolean cartello(ServerPlayer p, BlockPos pos) {
		Appezzamento a = Appezzamento.tutti().stream().filter(q -> Math.hypot(q.cx() - pos.getX(), q.cz() - pos.getZ()) < 6).findFirst().orElse(null);
		if (a == null) {
			return false;
		}
		Pagine.mostra(p, "frutteto:" + a.id());
		return true;
	}

	/** A hand on a tree, on its crown, on a hole. */
	public static boolean tocca(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Appezzamento a = Appezzamento.tutti().stream().filter(q -> pos.getX() >= q.x() - 3 && pos.getX() < q.x() + Frutteto.LARGO + 3 && pos.getZ() >= q.z() - 3 && pos.getZ() < q.z() + Frutteto.LUNGO + 3).findFirst().orElse(null);
		Frutteto f = a == null ? null : FRUTTETI.get(a.id());
		if (f == null) {
			return false;
		}
		int k = 0;
		double best = Double.MAX_VALUE;
		for (int j = 0; j < Frutteto.POSTI; j++) {
			int[] at = Frutteto.posto(j);
			double off = Math.hypot(a.x() + at[0] - pos.getX(), a.z() + at[1] - pos.getZ());
			if (off < best) {
				best = off;
				k = j;
			}
		}
		if (best > 4.5) {
			return false;
		}
		if (!f.chi.equals(chi(p))) {
			p.sendOverlayMessage(Component.translatable(K + "msg.di", f.nome));
			return true;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		f.fino(day);
		Albero t = f.piante.get(k);
		if (t == null) {
			pianta(p, city, pos, f, k, day);
			return true;
		}
		String before = t.aspetto(day);
		ItemStack hand = p.getMainHandItem();
		if (hand.is(Items.SHEARS) || Attrezzi.in(hand, Attrezzo.FORBICI)) {
			if (!t.siPota(day)) {
				p.sendOverlayMessage(Component.translatable(K + (t.stadio(day) < 2 ? "msg.troppo_giovane" : "msg.non_si_pota"), Component.translatable("trapani_mafia.mese." + t.specie().potaDa()), Component.translatable("trapani_mafia.mese." + t.specie().potaA())));
				return true;
			}
			if (Attrezzi.di(hand) != null) {
				if (Attrezzi.usa(p, hand) == 0) {
					return true;
				}
			} else {
				hand.hurtAndBreak(1, p, InteractionHand.MAIN_HAND);
			}
			t.pota(day);
			city.playSound(null, pos, SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 1, 1.3f);
			p.sendOverlayMessage(Component.translatable(K + "msg.potato"));
		} else if (t.attesi > 0) {
			coglie(p, city, pos, t, CityCalendar.hour(clock));
		} else {
			PaginaFrutteto.stato(t, day).forEach(p::sendSystemMessage);
			return true;
		}
		salva(city.getServer());
		if (!before.equals(t.aspetto(day))) {
			SetUps.again();
		}
		return true;
	}

	private static void coglie(ServerPlayer p, ServerLevel city, BlockPos pos, Albero t, double hour) {
		ItemStack basket = Attrezzi.ha(p, Attrezzo.CESTO);
		int most = Tabella.intero(basket.isEmpty() ? "frutteto.mano" : "frutteto.mano_panaro");
		boolean pricks = false;
		if (t.specie() == Specie.FICODINDIA) {
			ItemStack gloves = Attrezzi.ha(p, Attrezzo.GUANTI);
			pricks = gloves.isEmpty();
			if (!pricks) {
				Attrezzi.usa(p, gloves);
			}
		}
		if (!basket.isEmpty()) {
			Attrezzi.usa(p, basket);
		}
		int got = t.coglie(pricks ? 2 : most, hour);
		Raccolti.miei(p, t.specie().oggetto, got);
		city.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.PLAYERS, 0.9f, 1);
		p.sendOverlayMessage(Component.translatable(K + (pricks ? "msg.spine" : t.specie() == Specie.CAPPERO && hour >= 9 ? "msg.capperi_tardi" : "msg.colti"), got, PaginaFrutteto.frutto(t.specie()), t.attesi));
	}

	private static void pianta(ServerPlayer p, ServerLevel city, BlockPos pos, Frutteto f, int k, long day) {
		boolean grown = f.scelta.endsWith("+");
		Specie s = Specie.di(grown ? f.scelta.substring(0, f.scelta.length() - 1) : f.scelta);
		if (s == null) {
			Pagine.mostra(p, "frutteto:" + f.id);
			return;
		}
		if (!EconomyService.pay(p, s.prezzo(grown), "trapani_mafia.ledger.piantine", "")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(s.prezzo(grown))).withStyle(ChatFormatting.RED));
			return;
		}
		f.pianta(k, s, day, grown);
		city.playSound(null, pos, SoundEvents.CROP_PLANTED.value(), SoundSource.PLAYERS, 1, 0.8f);
		p.sendOverlayMessage(Component.translatable(K + "msg.piantato", PaginaFrutteto.albero(s)).withStyle(ChatFormatting.GREEN));
		salva(city.getServer());
		SetUps.again();
	}

	private static void tasto(ServerPlayer p, Appezzamento a, String[] w) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(p);
		Frutteto f = FRUTTETI.get(a.id());
		if (w[0].equals("portami")) {
			Pagine.portami(p, PaginaFrutteto.nome(a, f), a.cx(), a.cz());
			return;
		}
		if (w[0].equals("lista")) {
			Pagine.apri(p, "frutteti:" + a.comune());
			return;
		}
		if (f == null) {
			long cost = a.prezzo(day) + Tabella.cents("frutteto.spese");
			if (w[0].equals("compra") && quanti(p) < MASSIMO) {
				if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.podere_rogito", Comuni.of(a.comune()).nome())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
					return;
				}
				FRUTTETI.put(a.id(), Frutteto.nuovo(chi(p), p.getGameProfile().name(), a, day));
				p.sendSystemMessage(Component.translatable(K + "msg.comprato").withStyle(ChatFormatting.GREEN));
				salva(server);
				SetUps.again();
			}
			return;
		}
		if (!f.chi.equals(chi(p))) {
			return;
		}
		f.fino(day);
		switch (w[0]) {
			case "scegli" -> {
				String what = w.length > 1 ? w[1] : "";
				if (Specie.di(what.endsWith("+") ? what.substring(0, what.length() - 1) : what) != null) {
					f.scelta = what;
				}
			}
			case "irriga" -> {
				if (f.acqua < 90 && EconomyService.pay(p, Tabella.cents("frutteto.irriga"), "trapani_mafia.ledger.podere_acqua", "")) {
					f.acqua = 100;
				}
			}
			case "banchetto" -> {
				Pagine.apri(p, "banchetto:frutteto/" + a.id());
				return;
			}
			case "vendi" -> {
				Pagine.apri(p, "frutteto_vendi:" + a.id());
				return;
			}
			default -> {
				return;
			}
		}
		salva(server);
	}
}
