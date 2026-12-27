package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the animals go once they have been saved (phase 26 [VF-19]): a day at the vet's, then the shelter, where a cat or a dog waits for somebody; the horse has its master, the hedgehog its hedge, the gull the sky. Who has a home may take
 * one in, two at the most, for the price of the visit: it waits before the door. Nobody is left without a place. Server thread; the {@link Ospite} is pure.
 */
public final class Ospiti {
	/** One of them: {@code trovatore} who has helped, or nobody; {@code padrone} who has taken it in, by their id and their name. */
	public record Ospite(int id, String specie, int manto, String nome, String comune, long giorno, String trovatore, String padrone, String padroneNome) {
		static final Codec<Ospite> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(Ospite::id), Codec.STRING.fieldOf("specie").forGetter(Ospite::specie), Codec.INT.fieldOf("manto").forGetter(Ospite::manto),
				Codec.STRING.fieldOf("nome").forGetter(Ospite::nome), Codec.STRING.fieldOf("comune").forGetter(Ospite::comune), Codec.LONG.fieldOf("giorno").forGetter(Ospite::giorno), Codec.STRING.optionalFieldOf("trovatore", "").forGetter(Ospite::trovatore),
				Codec.STRING.optionalFieldOf("padrone", "").forGetter(Ospite::padrone), Codec.STRING.optionalFieldOf("padrone_nome", "").forGetter(Ospite::padroneNome)).apply(i, Ospite::new));

		/** Where it is on a day, as the end of a key. */
		public String dove(long day) {
			return !padrone.isEmpty() ? "casa" : !cercaCasa() ? "libero_" + specie : day <= giorno ? "veterinario" : "rifugio";
		}

		/** Whether it is one of those that want a home. */
		public boolean cercaCasa() {
			return specie.equals("gatto") || specie.equals("pozzo");
		}

		Ospite con(String owner, String name) {
			return new Ospite(id, specie, manto, nome, comune, giorno, trovatore, owner, name);
		}
	}

	private static final String K = Pompieri.K + "ospiti.";
	/** What the visit and the chip cost, in cents; how many one may take in; how many are remembered; how many names there are. */
	static final long VISITA = 4_500;
	static final int DUE = 2, TANTI = 24, NOMI = 20;

	/** The kind of a dog that wants a home, as it has been since the first one was pulled out of a well. */
	public static final String CANE = "pozzo";
	/** Those that are out with their master are not before the door (phase 32 [AD-55]). */
	public static final java.util.Set<Integer> FUORI = java.util.concurrent.ConcurrentHashMap.newKeySet();

	private static DelMondo<List<Ospite>> tutti;
	/** Until when each of them is afraid (phase 31 [CB-22]). */
	private static final Map<Integer, Long> PAURA = new HashMap<>();
	/** Those that wait before a door, by their number. */
	private static final Map<Integer, AnimaleEntity> CORPI = new HashMap<>();

	private Ospiti() {
	}

	static void register() {
		tutti = new DelMondo<>("vvf_ospiti", Ospite.CODEC.listOf(), List.of());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CORPI.clear();
			PAURA.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 9) {
				casa(level);
			}
		});
		Pagine.register("vvf_ospiti", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = CityCalendar.day(p.level().getOverworldClockTime());
				return PaginaOspiti.di(tutti.di(p.level().getServer()), day, p.getUUID().toString(), dimora(p) != null);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("indietro")) {
					Pagine.apri(p, "vvf:" + about);
				} else if (action.startsWith("prendi")) {
					prendi(p, Integer.parseInt(action.substring("prendi".length())));
				}
			}
		});
	}

	/** The name an animal gets at the vet's: one of {@link #NOMI}, by its number. */
	static int nome(int id) {
		return (int) Math.floorMod(CityHash.mix(id * 0x9E3779B97F4A7C15L + 5), (long) NOMI);
	}

	/** Adds one: those that nobody has taken and that are free make room first. Pure. */
	static List<Ospite> aggiungi(List<Ospite> all, Ospite one) {
		List<Ospite> out = new ArrayList<>(all);
		out.addFirst(one);
		for (int k = out.size() - 1; k > 0 && out.size() > TANTI; k--) {
			if (out.get(k).padrone().isEmpty()) {
				out.remove(k);
			}
		}
		return List.copyOf(out);
	}

	/** An animal has been saved. */
	static void arriva(ServerLevel city, Chiamata c, long day) {
		if (c.posto.caso() == Caso.SCIAME) {
			return; // they have gone with the beekeeper
		}
		List<Ospite> all = tutti.di(city.getServer());
		int id = all.stream().mapToInt(Ospite::id).max().orElse(0) + 1;
		ServerPlayer best = null;
		for (ServerPlayer p : city.players()) {
			best = c.lavoro.mani.getOrDefault(p.getUUID(), 0) > (best == null ? 0 : c.lavoro.mani.getOrDefault(best.getUUID(), 0)) ? p : best;
		}
		Ospite one = new Ospite(id, c.posto.caso().id(), Bestie.manto(c.posto.caso(), c.id), String.valueOf(nome(id)), c.comune, day, best == null ? "" : best.getGameProfile().name(), "", "");
		tutti.salva(city.getServer(), aggiungi(all, one));
		if (best != null && one.cercaCasa()) {
			PhoneService.notify(best, Component.translatable(K + "mittente"), "comune", Component.translatable(K + "arrivato", Component.translatable(K + "nome." + one.nome()), Comuni.of(c.comune).nome()));
		}
	}

	/** Those of somebody. */
	public static List<Ospite> di(net.minecraft.server.MinecraftServer server, java.util.UUID who) {
		String id = who.toString();
		return tutti.di(server).stream().filter(o -> o.padrone().equals(id)).toList();
	}

	/** Its body before the door, or null. */
	public static AnimaleEntity corpo(int id) {
		AnimaleEntity e = CORPI.get(id);
		return e == null || e.isRemoved() ? null : e;
	}

	/** Somebody takes home one that comes from the shelter of the town: null when they have no house, or two already. */
	public static Ospite adotta(ServerPlayer p, String specie, int manto, String nome, String comune) {
		net.minecraft.server.MinecraftServer server = p.level().getServer();
		List<Ospite> all = tutti.di(server);
		if (dimora(p) == null || di(server, p.getUUID()).size() >= DUE) {
			return null;
		}
		Ospite one = new Ospite(all.stream().mapToInt(Ospite::id).max().orElse(0) + 1, specie, manto, nome, comune, CityCalendar.day(p.level().getOverworldClockTime()) - 1, p.getGameProfile().name(), p.getUUID().toString(), p.getGameProfile().name());
		tutti.salva(server, aggiungi(all, one));
		return one;
	}

	private static Ownership dimora(ServerPlayer p) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().map(Map.Entry::getValue).filter(RealEstateService::casa).findFirst().orElse(null);
	}

	private static void prendi(ServerPlayer p, int id) {
		List<Ospite> all = new ArrayList<>(tutti.di(p.level().getServer()));
		String who = p.getUUID().toString();
		long day = CityCalendar.day(p.level().getOverworldClockTime()), mine = all.stream().filter(o -> o.padrone().equals(who)).count();
		for (int k = 0; k < all.size(); k++) {
			Ospite o = all.get(k);
			if (o.id() != id || !o.dove(day).equals("rifugio") || mine >= DUE || dimora(p) == null) {
				continue;
			}
			if (!EconomyService.pay(p, VISITA, "trapani_mafia.ledger.veterinario", "")) {
				p.sendSystemMessage(Component.translatable(K + "soldi", Money.format(VISITA)).withStyle(ChatFormatting.YELLOW));
				return;
			}
			all.set(k, o.con(who, p.getGameProfile().name()));
			tutti.salva(p.level().getServer(), List.copyOf(all));
			p.sendSystemMessage(Component.translatable(K + "preso", Component.translatable(K + "nome." + o.nome())).withStyle(ChatFormatting.GREEN));
			return;
		}
	}

	/** Something has banged: those within reach of it shiver for a while. */
	public static void spavento(ServerLevel city, double x, double z, double reach, long until) {
		CORPI.forEach((id, e) -> {
			if (e != null && !e.isRemoved() && Math.hypot(e.getX() - x, e.getZ() - z) < reach) {
				PAURA.put(id, until);
			}
		});
	}

	/** Every second: those that have a home wait before its door while their master is about. */
	private static void casa(ServerLevel city) {
		for (Ospite o : tutti.di(city.getServer())) {
			if (o.padrone().isEmpty()) {
				continue;
			}
			if (FUORI.contains(o.id())) {
				CORPI.remove(o.id());
				continue;
			}
			ServerPlayer p = city.players().stream().filter(q -> q.getUUID().toString().equals(o.padrone())).findFirst().orElse(null);
			Ownership home = p == null ? null : dimora(p);
			if (home == null || Math.hypot(home.x() - p.getX(), home.z() - p.getZ()) > 44 || city.getChunkSource().getChunkNow(home.x() >> 4, home.z() >> 4) == null) {
				CORPI.remove(o.id()); // without anybody to keep it, it goes by itself
				continue;
			}
			CityRepository.Loaded data = CityRepository.ready(home.x(), home.z());
			int[] out = data == null ? null : CityTerrain.doorSide(data.data(), data.index(), home.x(), home.z());
			if (out == null) {
				continue;
			}
			int wx = out[0] - home.x(), wz = out[1] - home.z(), side = o.id() % 2 == 0 ? 1 : -1;
			AnimaleEntity e = CORPI.get(o.id());
			if (e == null || e.isRemoved()) {
				e = (o.specie().equals("gatto") ? PersonaggiFeature.GATTO : PersonaggiFeature.CANE).create(city, EntitySpawnReason.EVENT);
				if (e == null) {
					continue;
				}
				e.look(o.manto());
				e.snapTo(out[0] + 0.5 - wz * side, CityTerrain.standY(out[0], out[1]), out[1] + 0.5 + wx * side, 0, 0);
				e.setCustomName(Component.translatable(K + "nome." + o.nome()));
				city.addFreshEntity(e);
				CORPI.put(o.id(), e);
			}
			double x = out[0] + 0.5 - wz * side * 1.1, z = out[1] + 0.5 + wx * side * 1.1, near = p.distanceTo(e);
			double hour = CityCalendar.hour(city.getOverworldClockTime());
			e.keep(x, CityTerrain.standY((int) Math.floor(x), (int) Math.floor(z)), z, near < 9 ? (float) Math.toDegrees(Math.atan2(-(p.getX() - x), p.getZ() - z)) : (float) Math.toDegrees(Math.atan2(-wx, wz)), 40);
			boolean scared = PAURA.getOrDefault(o.id(), 0L) > city.getGameTime();
			if (scared && near < 3.4 && p.isShiftKeyDown()) {
				PAURA.remove(o.id()); // somebody it knows is there
			}
			e.trema(scared);
			e.act(scared ? AnimaleEntity.Atto.SDRAIATA : near < 5 ? AnimaleEntity.Atto.RIPOSO : hour > 22 || hour < 6.5 || city.getGameTime() / 600 % 3 == 0 ? AnimaleEntity.Atto.SDRAIATA : o.specie().equals("gatto") && city.getGameTime() / 300 % 2 == 0 ? AnimaleEntity.Atto.BRUCA : AnimaleEntity.Atto.RIPOSO);
		}
	}
}
