package it.trapanimafia.provincia.prevenzione;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.pompieri.Pompieri;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.bottega.Botteghe;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The prevention at work (phase 26 [VF-10, VF-34...VF-37, VF-46, VF-47]): the extinguisher and the green sign in the player's shop, the inspector, the basket by the door that catches fire and that one puts out before the crew comes, the
 * insurance; the desk at Milo where the papers go; the boards of the ban by the woods. Server thread.
 */
public final class Prevenzione {
	private static final String K = PaginaPrevenzione.K;
	private static final DelMondo<Map<String, Antincendio>> STATI = new DelMondo<>("antincendio", Codec.unboundedMap(Codec.STRING, Antincendio.CODEC), Map.of());

	/** A basket that burns, before a shop. */
	private static final class Cestino {
		final String key;
		final UUID chi;
		final BlockPos dove;
		final long day;
		final long da;
		int colpi;
		long ultimo;

		Cestino(String key, UUID chi, BlockPos dove, long day, long da) {
			this.key = key;
			this.chi = chi;
			this.dove = dove;
			this.day = day;
			this.da = da;
		}

		String id() {
			return "vvf/cestino/" + key;
		}
	}

	private static final Map<String, Cestino> FUOCHI = new HashMap<>();
	private static final Set<String> FATTI = new HashSet<>();
	/** How many puffs it takes, how many ticks between one and the next; after how many ticks somebody else has thrown a bucket on it; how near the owner must be to be asked. */
	private static final int SBUFFI = 3, RESPIRO = 14, DA_SOLO = 45 * 20;
	private static final double VICINO = 60;
	/** The room of the desk at Milo: x0, z0, x1, z1. */
	private static final int[] STANZA = {5667, 814, 5675, 827};

	private Prevenzione() {
	}

	public static void register() {
		Botteghe.altro(K + "tasto.antincendio", "vvf_bottega");
		Pagine.register("vvf_bottega", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Ownership o = mia(p, about);
				return o == null ? null : PaginaPrevenzione.bottega(di(p.level().getServer(), about), o.label(), giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (mia(p, about) != null) {
					fa(p, about, action);
				}
			}
		});
		Pagine.register("vvf_ufficio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = giorno(p);
				List<PaginaPrevenzione.Mia> shops = new ArrayList<>();
				RealEstateService.holdings(p.level().getServer(), p.getUUID()).forEach(e -> {
					if (bottega(e.getKey(), e.getValue())) {
						shops.add(new PaginaPrevenzione.Mia(e.getKey(), e.getValue().label(), di(p.level().getServer(), e.getKey())));
					}
				});
				return PaginaPrevenzione.ufficio(shops, it.trapanimafia.provincia.podere.Terreni.puliti(p, day), day, CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime()), Vigilanza.del(day));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				String key = action.contains(":") ? action.substring(action.indexOf(':') + 1) : "";
				if (mia(p, key) == null) {
					return;
				}
				if (action.startsWith("bottega:")) {
					Pagine.apri(p, "vvf_bottega:" + key);
				} else if (action.startsWith("rapporto:") && di(p.level().getServer(), key).danno() > 0) {
					salva(p.level().getServer(), key, di(p.level().getServer(), key).chiede(giorno(p)));
					dice(p, ChatFormatting.GREEN, "rapporto.fatto");
				}
			}
		});
		Usi.on((p, city, pos, state) -> {
			boolean here = pos.getX() >= STANZA[0] && pos.getX() <= STANZA[2] && pos.getZ() >= STANZA[1] && pos.getZ() <= STANZA[3];
			if (here) {
				double hour = CityCalendar.hour(city.getOverworldClockTime());
				if (aperto(CityCalendar.day(city.getOverworldClockTime()), hour)) {
					if (!Pompieri.pratica(p)) { // an inspector has first the paper of the day
						Pagine.mostra(p, "vvf_ufficio:milo");
					}
				} else {
					p.sendOverlayMessage(Component.translatable(K + "ufficio.chiuso"));
				}
			}
			return here;
		}, "scrivania_ufficio");
		Usi.on((p, city, pos, state) -> {
			Cestino c = FUOCHI.values().stream().filter(o -> o.dove.distManhattan(pos) <= 4).findFirst().orElse(null);
			if (c != null) {
				spegne(p, city, c);
			}
			return c != null;
		}, "cestino_fuoco");
		Usi.on((p, city, pos, state) -> {
			long day = CityCalendar.day(city.getOverworldClockTime());
			p.sendSystemMessage(Component.translatable(K + (Divieto.vale(day) ? "cartello.vale" : "cartello.non_vale"), Divieto.mancano(day)).withStyle(ChatFormatting.GOLD));
			return true;
		}, "cartello_fuochi");
		Usi.on((p, city, pos, state) -> {
			// the one on the wall serves for what burns near it: one does not go and look for the other (phase 15)
			Cestino near = FUOCHI.values().stream().filter(o -> o.dove.distSqr(pos) <= 14 * 14).min(java.util.Comparator.comparingDouble(o -> o.dove.distSqr(pos))).orElse(null);
			if (near != null) {
				spegne(p, city, near);
			} else {
				p.sendOverlayMessage(Component.translatable(K + "estintore_muro"));
				city.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.4f, 1.4f);
			}
			return true;
		}, "estintore_muro");
		// the boards by the woods, all the year round
		SetUps.register((SetUps.Around) Prevenzione::cartelli);
		Presidio.register();
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FUOCHI.clear();
			FATTI.clear();
			Presidio.clear();
		});
	}

	/** The office is open in the mornings of the working days. */
	static boolean aperto(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && hour >= 8 && hour < 13.5;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static boolean bottega(String key, Ownership o) {
		return key.startsWith("shop/") && o.kind().equals(RealEstateService.BUSINESS);
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && bottega(key, o) ? o : null;
	}

	static Antincendio di(MinecraftServer server, String key) {
		return STATI.di(server).getOrDefault(key, Antincendio.NUOVO);
	}

	private static void salva(MinecraftServer server, String key, Antincendio a) {
		Map<String, Antincendio> all = new HashMap<>(STATI.di(server));
		all.put(key, a);
		STATI.salva(server, Map.copyOf(all));
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.translatable(K + "mittente"), "comune", Component.translatable(K + key, args));
	}

	/** A button of the sheet of a shop. */
	private static void fa(ServerPlayer p, String key, String action) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(p);
		Antincendio a = di(server, key), then = a;
		String cost = switch (action) {
			case "estintori" -> a.estintori() < 0 ? "estintore" : null;
			case "revisione" -> a.estintori() >= 0 ? "revisione" : null;
			case "cartelli" -> a.cartelli() ? null : "cartelli";
			case "pratica" -> a.certificato() || a.pratica() >= 0 ? null : "pratica";
			default -> null;
		};
		if (action.equals("polizza")) {
			salva(server, key, a.assicura(!a.polizza()));
			return;
		}
		if (cost == null || !EconomyService.pay(p, Divieto.numero(cost), "trapani_mafia.ledger.antincendio", "")) {
			if (cost != null) {
				dice(p, ChatFormatting.RED, "senza_soldi");
			}
			return;
		}
		then = switch (action) {
			case "estintori", "revisione" -> a.compra(day);
			case "cartelli" -> a.appende();
			default -> a.presenta(day);
		};
		salva(server, key, then);
		dice(p, ChatFormatting.GREEN, "fatto." + action);
	}

	// ------------------------------------------------------------------ as time goes by

	private static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Iterator<Cestino> i = FUOCHI.values().iterator(); i.hasNext(); ) {
			if (brucia(city, i.next(), now)) {
				i.remove();
			}
		}
		Presidio.tick(city, now);
		if (now % 60 != 23) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			for (Map.Entry<String, Ownership> e : RealEstateService.holdings(city.getServer(), p.getUUID())) {
				if (bottega(e.getKey(), e.getValue())) {
					vive(city, p, e.getKey(), e.getValue(), day, hour, now);
				}
			}
		}
	}

	private static void vive(ServerLevel city, ServerPlayer p, String key, Ownership o, long day, double hour, long now) {
		MinecraftServer server = city.getServer();
		Antincendio a = di(server, key);
		if (a.ultimo() < 0) { // a shop that has just been bought: from tomorrow
			salva(server, key, a.dal(day));
			sms(p, "sms.benvenuto", o.label());
			return;
		}
		for (long d = Math.max(a.ultimo() + 1, day - 14); d <= day; d++) {
			Antincendio.Giorno g = a.avanza(key, d);
			a = g.dopo();
			salva(server, key, a); // the day is over before its money moves
			if (g.paga() > 0) {
				EconomyService.pay(p, g.paga(), "trapani_mafia.ledger.antincendio", "");
			}
			if (g.riceve() > 0) {
				EconomyService.earn(p, g.riceve(), true, "trapani_mafia.ledger.assicurazione", "");
			}
			for (String what : g.fatti()) {
				sms(p, "sms." + what, o.label(), Money.format(what.equals("multa") ? Divieto.numero("multa_bottega") : g.riceve()));
			}
			salva(server, key, a);
		}
		cose(city, key, o, a);
		if (a.brucia(key, day) && hour >= Antincendio.ora(key, day) && hour < Antincendio.ora(key, day) + 1 && FATTI.add(key + "/" + day)) {
			boolean near = p.level() == city && Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) < VICINO;
			BlockPos at = near ? accanto(o, 2) : null;
			if (at == null) { // nobody of the house is there: whoever is behind the counter does what they can
				finito(server, p, key, o, a, day, a.pronti(day), "da_soli");
				return;
			}
			FUOCHI.put(key, new Cestino(key, p.getUUID(), at, day, now));
			sms(p, a.pronti(day) ? "sms.fumo" : "sms.fumo_senza", o.label());
		}
	}

	/** Before the door of a shop, so many steps aside, on the pavement; null when there is no room or the map is not there. */
	private static BlockPos accanto(Ownership o, int aside) {
		CityRepository.Loaded data = CityRepository.ready(o.x(), o.z());
		int[] out = data == null ? null : CityTerrain.doorSide(data.data(), data.index(), o.x(), o.z());
		if (out == null) {
			return null;
		}
		int wx = out[0] - o.x(), wz = out[1] - o.z(), x = out[0] - wz * aside, z = out[1] + wx * aside;
		return new BlockPos(x, CityTerrain.standY(x, z), z);
	}

	/** The extinguisher and the sign, inside by the door: there as soon as they have been bought. */
	private static void cose(ServerLevel city, String key, Ownership o, Antincendio a) {
		CityRepository.Loaded data = CityRepository.ready(o.x(), o.z());
		int[] out = data == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - o.x(), p.getZ() - o.z()) < 80) ? null : CityTerrain.doorSide(data.data(), data.index(), o.x(), o.z());
		if (out == null) {
			return;
		}
		int wx = out[0] - o.x(), wz = out[1] - o.z(), way = wx > 0 ? 3 : wx < 0 ? 1 : wz > 0 ? 0 : 2, y = CityTerrain.standY(out[0], out[1]);
		int ix = o.x() - wx, iz = o.z() - wz;
		if (a.estintori() >= 0) { // on the inner side of the front wall, beside the door
			SetUps.add(new SetUps.SetUp("vvf/estintore/" + key, ix, iz, 0, 24, () -> new Pieces().add("estintore_muro", ix - wz, y, iz + wx, way).blocks(), List.of(() -> new Pieces().add("estintore_muro", ix + wz, y, iz - wx, way).blocks(),
					() -> new Pieces().add("estintore_muro", ix - 2 * wz, y, iz + 2 * wx, way).blocks())));
		}
		if (a.cartelli()) {
			SetUps.add(new SetUps.SetUp("vvf/uscita/" + key, ix, iz, 0, 24, () -> new Pieces().add("uscita_sicurezza", ix, y + 2, iz, way).blocks()));
		}
	}

	private static List<SetUps.SetUp> cartelli(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Bosco b : Bosco.tutti()) {
			if (b.x() < x0 || b.x() >= x0 + side || b.z() < z0 || b.z() >= z0 + side) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.ready(b.x(), b.z());
			if (data == null) {
				return null;
			}
			int[] at = Divieto.cartello(data, b);
			if (at != null) {
				out.add(new SetUps.SetUp("vvf/divieto/" + b.id(), at[0], at[1], 0, 24, () -> new Pieces().add("cartello_fuochi", at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2]).blocks()));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ the basket

	/** @return whether it is over */
	private static boolean brucia(ServerLevel city, Cestino c, long now) {
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(c.chi);
		Ownership o = RealEstateService.proprieta(city.getServer(), c.key);
		if (p == null || o == null || now - c.da > DA_SOLO || c.colpi >= SBUFFI) {
			SetUps.toglie(c.id());
			if (p != null && o != null) {
				finito(city.getServer(), p, c.key, o, di(city.getServer(), c.key), c.day, c.colpi >= SBUFFI, c.colpi >= SBUFFI ? "spento" : "tardi");
			}
			return true;
		}
		if (now % 40 == 5) {
			SetUps.add(new SetUps.SetUp(c.id(), c.dove.getX(), c.dove.getZ(), 0, 24, () -> new Pieces().add("cestino_fuoco", c.dove.getX(), c.dove.getY(), c.dove.getZ(), 0).blocks()));
		}
		double left = 1 - c.colpi / (double) SBUFFI;
		if (now % 3 == 0) {
			city.sendParticles(ParticleTypes.FLAME, c.dove.getX() + 0.5, c.dove.getY() + 0.7, c.dove.getZ() + 0.5, 1 + (int) (5 * left), 0.18, 0.14, 0.18, 0.01);
			city.sendParticles(ParticleTypes.SMOKE, c.dove.getX() + 0.5, c.dove.getY() + 1.2, c.dove.getZ() + 0.5, 3, 0.16, 0.3, 0.16, 0.02);
		}
		if (now % 60 == 0) {
			city.playSound(null, c.dove, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1.2f, 1f);
		}
		return false;
	}

	/** A puff of the extinguisher, if there is one that works. */
	private static void spegne(ServerPlayer p, ServerLevel city, Cestino c) {
		long now = city.getGameTime();
		if (now - c.ultimo < RESPIRO) {
			return;
		}
		c.ultimo = now;
		if (!di(city.getServer(), c.key).pronti(c.day)) {
			p.sendOverlayMessage(Component.translatable(K + "senza_estintore").withStyle(ChatFormatting.RED));
			return;
		}
		c.colpi++;
		city.playSound(null, c.dove, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 0.8f);
		city.sendParticles(ParticleTypes.CLOUD, c.dove.getX() + 0.5, c.dove.getY() + 0.9, c.dove.getZ() + 0.5, 26, 0.4, 0.2, 0.4, 0.05);
		p.sendOverlayMessage(Component.translatable(K + "sbuffo." + Math.min(SBUFFI, c.colpi)).withStyle(ChatFormatting.GREEN));
	}

	/** What it has cost: paid at once; the insurance gives it back to who asks for the report. */
	private static void finito(MinecraftServer server, ServerPlayer p, String key, Ownership o, Antincendio a, long day, boolean out, String how) {
		long cost = Antincendio.costo(key, day, out);
		// one pays with what one has; what has really been paid is what can be asked back
		long paid = Math.min(cost, EconomyService.wallet(p).total());
		if (paid > 0 && !EconomyService.pay(p, paid, "trapani_mafia.ledger.danni_incendio", "")) {
			paid = 0;
		}
		salva(server, key, a.bruciato(day, paid));
		sms(p, "sms.bruciato." + how, o.label(), Money.format(cost));
	}
}
