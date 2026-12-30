package it.trapanimafia.quotidiano.motori;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.vehicles.Danni;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The mechanic of the quarter (phase 32 [AD-20]): he says what the vehicle has, piece by piece, with the price and the time; one has all of it done, or what cannot wait, or lends a hand, or pays more to have it now. The rest is an hour at the
 * bar, until the telephone rings. Server thread.
 */
final class Officina {
	/** A vehicle in the hands of the mechanic: whose, how many points it gets back, until when by the clock of the town. */
	record Lavoro(UUID auto, UUID chi, int punti, long fino, boolean detto) {
		static final Codec<Lavoro> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("auto").forGetter(Lavoro::auto), UUIDUtil.CODEC.fieldOf("chi").forGetter(Lavoro::chi), Codec.INT.fieldOf("punti").forGetter(Lavoro::punti),
				Codec.LONG.fieldOf("fino").forGetter(Lavoro::fino), Codec.BOOL.optionalFieldOf("detto", false).forGetter(Lavoro::detto)).apply(i, Lavoro::new));
	}

	static final String FOGLIO = "officina", K = "trapani_mafia.officina.";
	/** Ticks of the clock in a minute of the town. */
	private static final double MINUTO = 1000 / 60.0;
	static final int DOMANDE = 3, ATTREZZI = 6;
	private static DelMondo<List<Lavoro>> lavori;
	/** Which vehicle each is talking about. */
	private static final Map<UUID, UUID> DI_CHE = new HashMap<>();

	private Officina() {
	}

	static void register() {
		lavori = new DelMondo<>("officina_lavori", Lavoro.CODEC.listOf(), List.of());
		Danni.bancone = (p, v) -> {
			if (preso(p.level().getServer(), v.getUUID()) instanceof Lavoro l) {
				Vita.sotto(p, ChatFormatting.GOLD, "officina.sotto_i_ferri", Math.max(1, Math.round((l.fino - ora(p.level().getServer())) / MINUTO)));
				return true;
			}
			DI_CHE.put(p.getUUID(), v.getUUID());
			Pagine.mostra(p, FOGLIO + ":");
			return true;
		};
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				VehicleEntity v = mezzo(p);
				return v == null ? null : foglio(Component.translatable(v.kind().nameKey()), Guasti.diagnosi(v.getUUID(), v.condition()), v.condition());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				VehicleEntity v = mezzo(p);
				if (v == null) {
					return;
				}
				Pagine.chiudi(p);
				List<Guasti.Voce> all = Guasti.diagnosi(v.getUUID(), v.condition());
				switch (action) {
					case "tutto" -> affida(p, v, all, 0);
					case "poco" -> affida(p, v, Guasti.urgenti(all, v.condition()), 0);
					case "subito" -> subito(p, v, all);
					case "aiuto" -> attrezzo(p, v.getUUID(), 0, 0);
					default -> {
					}
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v && preso(p.level().getServer(), v.getUUID()) instanceof Lavoro l) {
				Vita.sotto(p, ChatFormatting.GOLD, "officina.sotto_i_ferri", Math.max(1, Math.round((l.fino - ora(p.level().getServer())) / MINUTO)));
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	static void clear() {
		DI_CHE.clear();
	}

	private static long ora(MinecraftServer server) {
		return server.overworld().getOverworldClockTime();
	}

	private static Lavoro preso(MinecraftServer server, UUID car) {
		return lavori.di(server).stream().filter(l -> l.auto.equals(car)).findFirst().orElse(null);
	}

	private static VehicleEntity mezzo(ServerPlayer p) {
		UUID which = DI_CHE.get(p.getUUID());
		return which != null && ((ServerLevel) p.level()).getEntity(which) instanceof VehicleEntity v && v.distanceTo(p) < 24 && v.condition() < 100 ? v : null;
	}

	/** What he has found. Pure. */
	static Pagina foglio(Component what, List<Guasti.Voce> all, int state) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo", what)).piccolo(Component.translatable(K + "stato", state));
		for (Guasti.Voce v : all) {
			w.riga().dato(Component.translatable(K + "pezzo." + v.pezzo().id()), Component.literal(Money.format(v.costo()))).piccolo(Component.translatable(K + "dice." + v.pezzo().id()));
		}
		List<Guasti.Voce> few = Guasti.urgenti(all, state);
		w.riga().tasto(Component.translatable(K + "tasto.tutto", Money.format(Guasti.costo(all)), Guasti.minuti(all)), FOGLIO + ":tutto");
		if (!few.isEmpty() && few.size() < all.size()) {
			w.tasto(Component.translatable(K + "tasto.poco", Money.format(Guasti.costo(few)), Guasti.minuti(few)), FOGLIO + ":poco");
		}
		return w.tasto(Component.translatable(K + "tasto.aiuto", Math.round(Guasti.AIUTO * DOMANDE * 100)), FOGLIO + ":aiuto").tasto(Component.translatable(K + "tasto.subito", Money.format(Math.round(Guasti.costo(all) * (1 + Guasti.FRETTA)))), FOGLIO + ":subito")
				.pagina(FOGLIO);
	}

	/** He keeps it; paid now, less what has been earned with one's own hands. */
	private static void affida(ServerPlayer p, VehicleEntity v, List<Guasti.Voce> what, int right) {
		long cost = Math.round(Guasti.costo(what) * (1 - Guasti.AIUTO * right));
		MinecraftServer server = p.level().getServer();
		if (what.isEmpty() || preso(server, v.getUUID()) != null || !paga(p, cost)) { // one that is on the bench already is not left there twice
			return;
		}
		int minutes = TrapaniConfig.get().everyday.queues ? Math.max(8, Math.round(Guasti.minuti(what) * (1 - 0.15f * right))) : 0;
		if (minutes == 0) {
			v.mend(Guasti.punti(what));
			Vita.scrive(p, ChatFormatting.GREEN, "officina.pronta", Component.translatable(v.kind().nameKey()));
			return;
		}
		v.ejectPassengers();
		List<Lavoro> all = new ArrayList<>(lavori.di(server));
		all.add(new Lavoro(v.getUUID(), p.getUUID(), Guasti.punti(what), ora(server) + Math.round(minutes * MINUTO), false));
		lavori.salva(server, List.copyOf(all));
		Vita.scrive(p, ChatFormatting.AQUA, "officina.lasciata", Money.format(cost), minutes);
	}

	private static void subito(ServerPlayer p, VehicleEntity v, List<Guasti.Voce> all) {
		if (paga(p, Math.round(Guasti.costo(all) * (1 + Guasti.FRETTA)))) {
			v.mend();
			Vita.scrive(p, ChatFormatting.GREEN, "officina.subito");
		}
	}

	private static boolean paga(ServerPlayer p, long cost) {
		if (EconomyService.pay(p, cost, "trapani_mafia.ledger.riparazione", "trapani_mafia.controparte.officina")) {
			return true;
		}
		Vita.scrive(p, ChatFormatting.RED, "danni.soccorso.soldi", Money.format(cost));
		return false;
	}

	/** Under the bonnet with him: he asks for a tool, and one hands it over. */
	private static void attrezzo(ServerPlayer p, UUID car, int k, int right) {
		if (k >= DOMANDE) {
			if (((ServerLevel) p.level()).getEntity(car) instanceof VehicleEntity v) {
				Vita.scrive(p, ChatFormatting.AQUA, "officina.aiutato." + right);
				affida(p, v, Guasti.diagnosi(car, v.condition()), right);
			}
			return;
		}
		int[] q = domanda(p.getRandom().nextLong());
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 1; a < q.length; a++) {
			boolean good = q[a] == q[0];
			options.add(new Scelte.Opzione(Component.translatable(K + "attrezzo." + q[a]), who -> {
				Corpo.fa(who, Gesto.PORGE);
				Vita.sotto(who, good ? ChatFormatting.GREEN : ChatFormatting.GOLD, good ? "officina.giusto" : "officina.sbagliato." + who.getRandom().nextInt(2));
				attrezzo(who, car, k + 1, right + (good ? 1 : 0));
			}));
		}
		options.add(Scelte.Opzione.basta(who -> attrezzo(who, car, DOMANDE, right)));
		Scelte.chiedi(p, Component.translatable(K + "aiuto", k + 1, DOMANDE), Component.translatable(K + "serve." + q[0]), options);
	}

	/** Which tool he wants, and the three he may be given, of which that is one. Pure. */
	static int[] domanda(long seed) {
		java.util.SplittableRandom r = new java.util.SplittableRandom(seed);
		int want = r.nextInt(ATTREZZI), a = (want + 1 + r.nextInt(ATTREZZI - 1)) % ATTREZZI, b;
		do {
			b = r.nextInt(ATTREZZI);
		} while (b == want || b == a);
		int[] three = {want, a, b};
		int at = r.nextInt(3), other = three[at];
		three[at] = three[0];
		three[0] = other;
		return new int[] {want, three[0], three[1], three[2]};
	}

	/** Every second: what is done is given back, when it is where one can see it; its owner is told as soon as it is ready. */
	static void secondo(ServerLevel city) {
		MinecraftServer server = city.getServer();
		List<Lavoro> all = lavori.di(server);
		if (all.isEmpty()) {
			return;
		}
		long now = ora(server);
		List<Lavoro> left = new ArrayList<>();
		boolean changed = false;
		for (Lavoro l : all) {
			if (now < l.fino && l.fino - now < 72_000L) {
				left.add(l);
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(l.chi);
			boolean here = city.getEntity(l.auto) instanceof VehicleEntity v && mette(v, l.punti);
			boolean told = l.detto;
			if (!told && p != null) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.controparte.officina"), "officina", Component.translatable(K + "e_pronta." + Math.floorMod(l.auto.getLeastSignificantBits(), 3L)));
				told = true;
			}
			if (!here) {
				left.add(new Lavoro(l.auto, l.chi, l.punti, l.fino, told));
			}
			changed |= here || told != l.detto;
		}
		if (changed) {
			lavori.salva(server, List.copyOf(left));
		}
	}

	private static boolean mette(VehicleEntity v, int points) {
		v.mend(points);
		return true;
	}
}
