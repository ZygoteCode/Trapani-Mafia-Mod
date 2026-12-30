package it.trapanimafia.provincia.impresa;

import com.mojang.serialization.Codec;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.realestate.bottega.Contratto;
import it.trapanimafia.realestate.bottega.Locali;
import it.trapanimafia.realestate.bottega.Serrande;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.SignWords;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Restituiti;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The offices of the enterprises in the streets of the towns (phase 25 [IT-38]): one of the empty shops, its shutter goes up in the hours of work, the brass plate by the door has the name on it, and behind
 * it the rooms are those of an office, desks and all: who works there sits at one, who comes waits. When it is given back the rooms are as they were. Server thread, but for the plans.
 */
public final class Uffici {
	/** Those that have been furnished, by building and lot: until they are given back. */
	private static final DelMondo<List<String>> FATTI = new DelMondo<>("uffici_arredati", Codec.STRING.listOf(), List.of());
	private static final Map<String, CompletableFuture<Restituiti.Piano>> PIANI = new HashMap<>();
	/** How far from who looks for one. */
	private static final double INTORNO = 420, VICINO = 90;

	private Uffici() {
	}

	static void register() {
		Premises.open(Uffici::gente);
	}

	static void clear() {
		PIANI.clear();
		GARAGE.clear();
		CAFFE.clear();
	}

	// ------------------------------------------------------------------ looking for one

	/** An office one could have: the front, the metres, the rent of a day. */
	public record Offerta(Fronte fronte, int metri, long canone) {
	}

	/** The fronts with only a garage behind the shutter, square by square, worked out aside the first time somebody looks there. */
	private static final Map<Long, CompletableFuture<List<Fronte>>> GARAGE = new HashMap<>();
	private static final int LATO = 128;

	/** Somebody opens the sheet of an enterprise that has none: the streets around are looked at meanwhile. */
	static void guarda(ServerPlayer p) {
		garage(p);
	}

	private static List<Fronte> garage(ServerPlayer p) {
		List<Fronte> out = new ArrayList<>();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int x0 = (Math.floorDiv(p.getBlockX(), LATO) + dx) * LATO, z0 = (Math.floorDiv(p.getBlockZ(), LATO) + dz) * LATO;
				CityRepository.Loaded data = CityRepository.ready(x0 + LATO / 2, z0 + LATO / 2);
				if (data == null) {
					continue;
				}
				CompletableFuture<List<Fronte>> found = GARAGE.computeIfAbsent((long) x0 << 32 | z0 & 0xFFFFFFFFL,
						k -> CompletableFuture.supplyAsync(() -> Serrande.garage(data, x0, z0, LATO), Util.backgroundExecutor()).exceptionally(e -> List.of()));
				if (found.isDone()) {
					out.addAll(found.join());
				}
			}
		}
		return out;
	}

	/** The empty shops and the garages near who looks, in the town of the enterprise: the nearest four. */
	static List<Offerta> liberi(ServerPlayer p, String town, long day) {
		List<Fronte> all = new ArrayList<>(Locali.vicine(p.getX(), p.getZ(), INTORNO));
		all.addAll(garage(p));
		all.sort(java.util.Comparator.comparingDouble(f -> Math.hypot(f.davanti()[0] - p.getX(), f.davanti()[1] - p.getZ())));
		List<Offerta> out = new ArrayList<>();
		for (Fronte f : all) {
			if (out.size() >= 4) {
				break;
			}
			if (!f.paese().equals(town) || f.via().isBlank() || f.saracinesche().isEmpty() || Serrande.affittato(f.id()) || Serrande.occupato(f.id()) || Serrande.chi(f, day) != null) {
				continue;
			}
			String street = f.via().replaceAll(" \\d+\\S*$", "");
			int metres = Contratto.metri(f.metri(), f.alto());
			out.add(new Offerta(f, metres, Contratto.canone(metres, Contratto.tariffa(street, !town.equals("trapani"), f.seme(), false, day))));
		}
		return out;
	}

	static void occupa(Ufficio u) {
		Serrande.occupa(Map.of(u.fronte, Ufficio::aperto));
	}

	// ------------------------------------------------------------------ what one sees from the street

	/** The name on the plate, as soon as it hangs. */
	private static void targa(ServerLevel city, Ufficio u, String name) {
		BlockPos at = SetUps.posto(u.nome() + "/targa");
		if (at != null && it.trapanimafia.world.Arrivo.ce(city, at) && city.getBlockEntity(at) instanceof ScrittaEntity words) {
			List<String> lines = SignWords.fit(name, 7, 4.4, 0.68);
			if (!words.lines().equals(lines)) {
				words.write(lines, 0, "");
			}
		}
	}

	// ------------------------------------------------------------------ the rooms

	/** What has to change behind the front; null while it is being worked out. */
	private static Restituiti.Piano piano(Ufficio u) {
		CityRepository.Loaded data = CityRepository.ready(u.x, u.z);
		if (data == null) {
			return null;
		}
		CompletableFuture<Restituiti.Piano> plan = PIANI.computeIfAbsent(u.fronte, k -> CompletableFuture.supplyAsync(() -> {
			var lot = data.data().buildings().get(u.edificio).lots().get(u.lotto);
			return Restituiti.plan(data.data(), data.index(), new Restituiti.Bene(u.edificio, u.lotto, lot.doorX(), lot.doorZ(), Trade.OFFICE));
		}, Util.backgroundExecutor()).exceptionally(error -> {
			TrapaniMafiaMod.LOGGER.error("L'ufficio {} non si arreda", u.fronte, error);
			return new Restituiti.Piano(List.of(), Premises.NOWHERE);
		}));
		return plan.isDone() ? plan.join() : null;
	}

	/** The rooms become an office when somebody comes near. */
	static void arreda(ServerLevel city, Ufficio u, String name) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - u.x, p.getZ() - u.z) < VICINO)) {
			return;
		}
		targa(city, u, name);
		List<String> done = FATTI.di(city.getServer());
		if (done.contains(u.fronte)) {
			return;
		}
		Restituiti.Piano plan = piano(u);
		if (plan != null && Restituiti.vicino(city, plan)) {
			Restituiti.furnish(city, plan);
			List<String> more = new ArrayList<>(done);
			more.add(u.fronte);
			FATTI.salva(city.getServer(), List.copyOf(more));
		}
	}

	/** The day somebody came round with the coffee last, by office. */
	private static final Map<String, Long> CAFFE = new HashMap<>();

	/** Some mornings the neighbour from upstairs comes in with a tray: six coffees, whoever is there. */
	static void caffe(ServerLevel city, Impresa i) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Ufficio u = i.ufficio;
		if (hour < 10 || hour >= 11.5 || !Ufficio.aperto(day, hour) || CAFFE.getOrDefault(u.fronte, -1L) == day || Math.floorMod(CityHash.mix(day * 31 + u.x), 3L) != 0) {
			return;
		}
		city.players().stream().filter(p -> i.di(p.getUUID().toString()) && Math.hypot(p.getX() - u.x, p.getZ() - u.z) < 9).findFirst().ifPresent(p -> {
			CAFFE.put(u.fronte, day);
			i.addetti.forEach(a -> a.umore = Math.min(100, a.umore + 2));
			p.sendSystemMessage(net.minecraft.network.chat.Component.translatable(PaginaImpresa.K + "msg.caffe." + Math.floorMod(day, 3)).withStyle(net.minecraft.ChatFormatting.GRAY));
		});
	}

	/** An office nobody has any more: the rooms go back to what they were. @return whether there is nothing left to do */
	static boolean rende(ServerLevel city, Ufficio u) {
		Serrande.libera(u.fronte);
		if (!FATTI.di(city.getServer()).contains(u.fronte)) {
			return true;
		}
		Restituiti.Piano plan = piano(u);
		if (plan == null || !Restituiti.vicino(city, plan)) {
			return false; // when somebody is there to see it
		}
		Restituiti.riporta(city, plan);
		FATTI.salva(city.getServer(), FATTI.di(city.getServer()).stream().filter(k -> !k.equals(u.fronte)).toList());
		PIANI.remove(u.fronte);
		return true;
	}

	// ------------------------------------------------------------------ who is there

	private static Premises.Place gente(int x, int z) {
		for (Impresa i : Imprese.tutte()) {
			if (i.ufficio != null && i.ufficio.x == x && i.ufficio.z == z) {
				Restituiti.Piano plan = piano(i.ufficio);
				return plan == null || plan.people().empty() ? null : plan.people();
			}
		}
		return null;
	}

	/** In the morning somebody comes in, takes a chair, asks something, goes. */
	static Programme.Duty cliente(Ufficio u, Resident r, long day, double hour) {
		if (hour < 9.6 || hour >= 12.7 || r.identity().age() < 24 || !Ufficio.aperto(day, hour) || Math.hypot(r.home().doorX() - u.x, r.home().doorZ() - u.z) > 600) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() * 11 + day * 7 + u.x);
		double comes = 9.6 + Math.floorMod(h >>> 14, 26L) / 10.0;
		return Math.floorMod(h, 1_000L) < 12 && hour >= comes && hour < comes + 0.5 ? new Programme.Duty(Activity.BAR, u.x, u.z) : null;
	}
}
