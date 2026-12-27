package it.trapanimafia.quotidiano.motori;

import io.netty.buffer.ByteBuf;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.Distributori;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * At the pump (phase 32 [NC3-123, AD-17]): one fills the tank with one's own hands, gesture by gesture, or stays in one's seat and somebody does it who has done it all their life ({@link Benzinaio}); or has it done at once, for who is in a
 * hurry. Whoever drives off with the nozzle in the tank pays, says sorry, and nothing blows up. Server thread.
 */
public final class AllaPompa {
	/** What is seen of a filling up, kept on the vehicle: the pump; who has the nozzle, by the number of the body, or one of the two below; whether the cap is off; the litres and the cents on the little window. */
	public record Tubo(BlockPos pompa, int chi, boolean tappo, float litri, int centesimi) {
		static final StreamCodec<ByteBuf, Tubo> STREAM = StreamCodec.composite(BlockPos.STREAM_CODEC, Tubo::pompa, ByteBufCodecs.INT, Tubo::chi, ByteBufCodecs.BOOL, Tubo::tappo, ByteBufCodecs.FLOAT, Tubo::litri, ByteBufCodecs.INT, Tubo::centesimi,
				Tubo::new);
	}

	/** The nozzle is on its hook; it is in the tank. */
	public static final int APPESA = -1, DENTRO = -2;
	static final String FOGLIO = "pompa", K = "trapani_mafia.pompa.";
	private static final AttachmentType<Tubo> TUBO = AttachmentRegistry.create(TrapaniIds.id("tubo_pompa"), b -> b.syncWith(Tubo.STREAM, AttachmentSyncPredicate.all()));
	/** How long the hose is; from how far one has gone away. */
	private static final double TUBO_LUNGO = 6.2, VIA = 13;

	/** Somebody's filling up. */
	static final class Sessione {
		final UUID auto;
		final BlockPos pompa;
		final Rifornimento r;
		final double x, z;
		/** Who does it, when it is not the player. */
		final Benzinaio chi;
		private double versati;
		private boolean pagato;

		Sessione(VehicleEntity car, BlockPos pump, Rifornimento r, Benzinaio who) {
			auto = car.getUUID();
			pompa = pump;
			this.r = r;
			x = car.getX();
			z = car.getZ();
			chi = who;
		}
	}

	private static final Map<UUID, Sessione> ORA = new HashMap<>();

	private AllaPompa() {
	}

	static void register() {
		TUBO.identifier();
		Distributori.gesti = AllaPompa::tocca;
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v && ORA.get(p.getUUID()) instanceof Sessione s && s.auto.equals(v.getUUID())) {
				if (s.chi == null) {
					gesto(p, v, s, false);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { // whoever leaves the world with the nozzle in hand pays for what has run
			ServerPlayer p = handler.player;
			Sessione s = ORA.get(p.getUUID());
			if (s != null) {
				s.r.tronca();
				if (s.chi != null) {
					s.chi.smette(false);
				}
				finisce(p, p.level().getEntity(s.auto) instanceof VehicleEntity v ? v : null, s);
			}
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				VehicleEntity v = Benzinaio.mezzo(p);
				return v == null ? null : foglio(v.tank() - v.fuel(), Carburante.price(Vita.giorno(p)), Benzinaio.presso(p) != null, EconomyService.wallet(p).total());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				VehicleEntity v = Benzinaio.mezzo(p);
				BlockPos pump = BlockPos.of(Long.parseLong(about));
				if (v == null || ORA.containsKey(p.getUUID())) {
					return;
				}
				Pagine.chiudi(p);
				if (action.equals("subito")) {
					Distributori.subito((ServerLevel) p.level(), p, v);
				} else if (action.startsWith("solo/")) {
					comincia(p, v, pump, Long.parseLong(action.substring(5)), null);
				} else if (action.startsWith("servito/")) {
					Benzinaio who = Benzinaio.presso(p);
					if (who != null && !who.occupato()) {
						who.serve(p, v, pump, Long.parseLong(action.substring(8)));
					}
				}
			}
		});
	}

	/** What one is asked at the pump. Pure. */
	static Pagina foglio(double room, long price, boolean someone, long money) {
		long full = Math.round(room * price);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).dato(Component.translatable(K + "da_solo"), Component.translatable(K + "al_litro", Money.format(price)));
		if (someone) {
			w.dato(Component.translatable(K + "servito"), Component.translatable(K + "al_litro", Money.format(price + Carburante.SERVITO)));
		}
		w.dato(Component.translatable(K + "ci_stanno"), Component.literal(String.format(java.util.Locale.ROOT, "%.1f l", room))).riga().testo(Component.translatable(K + "come"));
		for (long amount : importi(full, money)) {
			w.tasto(Component.translatable(K + (amount == 0 ? "tasto.solo_pieno" : "tasto.solo"), Money.format(amount == 0 ? full : amount)), FOGLIO + ":solo/" + amount);
		}
		if (someone) {
			w.riga();
			long served = Math.round(room * (price + Carburante.SERVITO));
			for (long amount : importi(served, money)) {
				w.tasto(Component.translatable(K + (amount == 0 ? "tasto.servito_pieno" : "tasto.servito"), Money.format(amount == 0 ? served : amount)), FOGLIO + ":servito/" + amount);
			}
		} else {
			w.piccolo(Component.translatable(K + "nessuno"));
		}
		return w.riga().tasto(Component.translatable(K + "tasto.subito"), FOGLIO + ":subito").pagina(FOGLIO);
	}

	/** For how much one may ask: ten, twenty euros as long as so much goes in, and the full tank; never more than one has. Pure. */
	static List<Long> importi(long full, long money) {
		java.util.ArrayList<Long> out = new java.util.ArrayList<>();
		for (long a : new long[] {1_000, 2_000}) {
			if (a < full && a <= money) {
				out.add(a);
			}
		}
		if (full <= money) {
			out.add(0L);
		}
		return out;
	}

	/** Whose filling up is under way, or null. */
	static Sessione di(ServerPlayer p) {
		return ORA.get(p.getUUID());
	}

	/** A click on a pump. */
	private static boolean tocca(ServerLevel city, ServerPlayer p, BlockPos pump, VehicleEntity mine) {
		if (InTurno.tocca(p, true)) { // the morning's work: the pump is a tool
			return true;
		}
		Sessione s = ORA.get(p.getUUID());
		if (s != null) {
			if (s.chi != null) {
				Vita.sotto(p, ChatFormatting.GRAY, "pompa.ci_pensa_lui");
			} else if (city.getEntity(s.auto) instanceof VehicleEntity v) {
				gesto(p, v, s, true);
			}
			return true;
		}
		if (mine == null || mine.tank() - mine.fuel() < 0.1f || EconomyService.wallet(p).total() < 100) {
			return false; // the pump says why by itself
		}
		Pagine.mostra(p, FOGLIO + ":" + piede(city, pump).asLong());
		return true;
	}

	/** The lowest cell of a pump. */
	static BlockPos piede(ServerLevel city, BlockPos at) {
		return city.getBlockState(at).getBlock() instanceof it.trapanimafia.arredi.MultiArredoBlock b ? b.origin(at, city.getBlockState(at)) : at;
	}

	/** Whether there is anything in the purse; whoever has nothing is told so. */
	static boolean puo(ServerPlayer p) {
		if (EconomyService.wallet(p).total() > 0) {
			return true;
		}
		Vita.sotto(p, ChatFormatting.GOLD, "pompa.senza_soldi");
		return false;
	}

	/** It begins. @param who does it, or null when it is the player @return null when there is no money for a drop */
	static Sessione comincia(ServerPlayer p, VehicleEntity v, BlockPos pump, long amount, Benzinaio who) {
		if (!puo(p)) {
			return null;
		}
		long price = Carburante.price(Vita.giorno(p)) + (who == null ? 0 : Carburante.SERVITO), money = EconomyService.wallet(p).total();
		double room = v.tank() - v.fuel();
		long asked = amount > 0 ? Math.min(amount, money) : Math.round(room * price) > money ? money : 0;
		if (who == null) {
			p.stopRiding();
		}
		Sessione s = new Sessione(v, pump, new Rifornimento(room, price, asked, false), who);
		ORA.put(p.getUUID(), s);
		if (who == null) {
			Vita.scrive(p, ChatFormatting.AQUA, "pompa.comincia");
			dice(p, s);
		}
		mostra(p, v, s);
		return s;
	}

	/** One of the gestures of who does it alone. */
	private static void gesto(ServerPlayer p, VehicleEntity v, Sessione s, boolean pump) {
		String no = s.r.tocca(pump);
		if (no != null) {
			Vita.sotto(p, ChatFormatting.GOLD, "pompa.no." + no);
			return;
		}
		Corpo.fa(p, pump ? Gesto.PORGE : Gesto.EROGA);
		suono(p, v, s);
		Corpo.presta(p, s.r.passo() == Rifornimento.Passo.INFILA ? Accessorio.EROGATORE_CARBURANTE.id() : null);
		if (s.r.passo() == Rifornimento.Passo.FATTO) {
			finisce(p, v, s);
			return;
		}
		dice(p, s);
		mostra(p, v, s);
	}

	static void suono(ServerPlayer p, VehicleEntity v, Sessione s) {
		ServerLevel city = (ServerLevel) p.level();
		switch (s.r.passo()) {
			case EROGATORE, FATTO -> city.playSound(null, v.blockPosition(), QuotidianoSuoni.TAPPO, SoundSource.PLAYERS, 0.7f, s.r.passo() == Rifornimento.Passo.FATTO ? 0.9f : 1.1f);
			case INFILA, CHIUDI -> city.playSound(null, s.pompa, QuotidianoSuoni.AGGANCIO, SoundSource.BLOCKS, 0.8f, s.r.passo() == Rifornimento.Passo.CHIUDI ? 0.9f : 1.1f);
			default -> {
			}
		}
	}

	/** What comes next, over what one is looking at. */
	private static void dice(ServerPlayer p, Sessione s) {
		Vita.sotto(p, ChatFormatting.AQUA, "pompa.passo." + s.r.passo().name().toLowerCase(java.util.Locale.ROOT) + (s.r.passo() == Rifornimento.Passo.EROGA && !s.r.scorre() ? "_fermo" : ""), String.format(java.util.Locale.ROOT, "%.1f", s.r.litri()), Money.format(s.r.costo()));
	}

	/** What the others see of it. */
	static void mostra(ServerPlayer p, VehicleEntity v, Sessione s) {
		Entity hand = s.chi == null ? p : s.chi.corpo();
		int who = s.r.passo() == Rifornimento.Passo.EROGA ? DENTRO : s.r.passo() == Rifornimento.Passo.INFILA && hand != null ? hand.getId() : APPESA;
		v.setAttached(TUBO, new Tubo(s.pompa, who, s.r.senzaTappo(), (float) s.r.litri(), (int) s.r.costo()));
	}

	/** On both sides: the filling up of a vehicle, or null. */
	public static Tubo tubo(Entity v) {
		return v.getAttached(TUBO);
	}

	static void toglie(VehicleEntity v) {
		v.removeAttached(TUBO);
	}

	static void mostra(VehicleEntity v, Tubo t) {
		v.setAttached(TUBO, t);
	}

	/** What has run goes into the tank, now and then. */
	private static void versa(VehicleEntity v, Sessione s) {
		if (s.r.litri() > s.versati) {
			v.refuel((float) (s.r.litri() - s.versati));
			s.versati = s.r.litri();
		}
	}

	/** It is over: one pays for what has run. */
	private static void finisce(ServerPlayer p, VehicleEntity v, Sessione s) {
		ORA.remove(p.getUUID());
		if (s.chi == null) {
			Corpo.presta(p, null);
		}
		if (v != null) {
			versa(v, s);
			toglie(v);
		}
		paga(p, s);
	}

	private static void paga(ServerPlayer p, Sessione s) {
		long cost = s.r.costo();
		if (s.pagato || cost <= 0) {
			return;
		}
		s.pagato = true;
		long has = Math.min(cost, EconomyService.wallet(p).total());
		if (EconomyService.pay(p, has, "trapani_mafia.ledger.carburante", "trapani_mafia.controparte.distributore")) {
			Vita.scrive(p, ChatFormatting.GREEN, s.chi == null ? "pompa.pagato" : "pompa.pagato_servito", String.format(java.util.Locale.ROOT, "%.1f", s.r.litri()), Money.format(has), Money.format(s.r.prezzo()));
		}
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Sessione> e : Map.copyOf(ORA).entrySet()) {
			Sessione s = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			VehicleEntity v = city.getEntity(s.auto) instanceof VehicleEntity found ? found : null;
			if (p == null || p.level() != city || !p.isAlive()) {
				ORA.remove(e.getKey());
				if (v != null) {
					versa(v, s);
					toglie(v);
				}
				if (p != null) {
					paga(p, s);
				}
				continue;
			}
			if (v == null || Math.hypot(v.getX() - s.x, v.getZ() - s.z) > 1.1) { // off it goes, with whatever was in it
				boolean torn = s.r.fuori();
				s.r.tronca();
				if (s.chi != null) {
					s.chi.smette(torn);
				}
				finisce(p, v, s);
				if (torn) {
					Vita.scrive(p, ChatFormatting.GOLD, "pompa.strappo." + p.getRandom().nextInt(3));
					city.playSound(null, s.pompa, QuotidianoSuoni.AGGANCIO, SoundSource.BLOCKS, 1.2f, 0.7f);
				}
				continue;
			}
			double far = Math.hypot(p.getX() - s.pompa.getX() - 0.5, p.getZ() - s.pompa.getZ() - 0.5);
			if (s.chi == null && s.r.passo() == Rifornimento.Passo.INFILA && far > TUBO_LUNGO) {
				s.r.tocca(true);
				Corpo.presta(p, null);
				Vita.sotto(p, ChatFormatting.GOLD, "pompa.tubo_corto");
				mostra(p, v, s);
			} else if (s.chi == null && far > VIA) {
				s.r.tronca();
				finisce(p, v, s);
				Vita.scrive(p, ChatFormatting.GOLD, "pompa.via");
				continue;
			}
			if (s.r.scorre()) {
				boolean stopped = s.r.tick();
				if (!stopped && s.r.costo() >= EconomyService.wallet(p).total()) { // the money has gone on something else meanwhile
					s.r.ferma();
					stopped = true;
					Vita.sotto(p, ChatFormatting.GOLD, "pompa.senza_soldi");
				}
				if (city.getGameTime() % 8 == 0) {
					city.playSound(null, s.pompa, QuotidianoSuoni.EROGA, SoundSource.BLOCKS, 0.5f, 1);
				}
				if (city.getGameTime() % 10 == 0 || stopped) {
					versa(v, s);
				}
				if (city.getGameTime() % 3 == 0 || stopped) {
					mostra(p, v, s);
					if (s.chi == null) {
						dice(p, s);
					}
				}
				if (stopped) {
					city.playSound(null, v.blockPosition(), QuotidianoSuoni.SCATTO_EROGATORE, SoundSource.BLOCKS, 1, 1);
				}
			}
			if (s.chi != null && s.r.passo() == Rifornimento.Passo.FATTO) {
				finisce(p, v, s);
			}
		}
	}

	static boolean attiva() {
		return TrapaniConfig.get().vehicles.fuel;
	}

	/** From six to ten in the evening somebody is there; afterwards there is only the machine. */
	static boolean aperto(double hour) {
		return hour >= 6 && hour < 22;
	}

	static double ora(ServerLevel city) {
		return CityCalendar.hour(city.getOverworldClockTime());
	}

	static void clear() {
		ORA.clear();
	}
}
