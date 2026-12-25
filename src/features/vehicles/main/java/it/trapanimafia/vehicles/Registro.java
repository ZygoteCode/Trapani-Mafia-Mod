package it.trapanimafia.vehicles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where the vehicles of the players have been left [NC3-126, NC3-347]: in a province as large as the real one a forgotten car would be lost. Each writes here where it is, how much petrol it has and
 * how it is, when it changes and when its square is put away; so the telephone finds it also far off, and the keys give back the same vehicle and not a new one with a full tank.
 */
public final class Registro {
	/** On the street, put away by its owner, at the municipal pound, at a garage. */
	public static final String STRADA = "", RIPOSTO = "riposto", DEPOSITERIA = "depositeria", OFFICINA = "officina";

	/** One of them, as it was last seen; {@code litri} below nought when it has never been counted. */
	public record Mezzo(UUID id, UUID chi, String tipo, int colore, int x, int z, float litri, int stato, long giorno, String dove) {
		static final Codec<Mezzo> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Mezzo::id), UUIDUtil.CODEC.fieldOf("chi").forGetter(Mezzo::chi),
				Codec.STRING.fieldOf("tipo").forGetter(Mezzo::tipo), Codec.INT.fieldOf("colore").forGetter(Mezzo::colore), Codec.INT.fieldOf("x").forGetter(Mezzo::x), Codec.INT.fieldOf("z").forGetter(Mezzo::z),
				Codec.FLOAT.fieldOf("litri").forGetter(Mezzo::litri), Codec.INT.fieldOf("stato").forGetter(Mezzo::stato), Codec.LONG.fieldOf("giorno").forGetter(Mezzo::giorno),
				Codec.STRING.optionalFieldOf("dove", STRADA).forGetter(Mezzo::dove)).apply(i, Mezzo::new));

		/** Whether something worth writing down has changed: some steps, a litre, a knock, the place. */
		boolean diverso(Mezzo o) {
			return o == null || Math.hypot(o.x - x, o.z - z) > 2.5 || Math.abs(o.litri - litri) >= 1 || o.stato != stato || o.colore != colore || !o.dove.equals(dove);
		}

		Mezzo a(String place) {
			return new Mezzo(id, chi, tipo, colore, x, z, litri, stato, giorno, place);
		}

		public VehicleType kind() {
			for (VehicleType t : VehicleType.values()) {
				if (t.id().equals(tipo)) {
					return t;
				}
			}
			return VehicleType.UTILITARIA;
		}
	}

	/** What is kept: the vehicles, and those that have been called elsewhere while they were far away: when they are met again they go. */
	record Dati(List<Mezzo> mezzi, List<UUID> richiamati) {
		static final Codec<Dati> CODEC = RecordCodecBuilder.create(i -> i.group(Mezzo.CODEC.listOf().fieldOf("mezzi").forGetter(Dati::mezzi),
				UUIDUtil.CODEC.listOf().optionalFieldOf("richiamati", List.of()).forGetter(Dati::richiamati)).apply(i, Dati::new));
	}

	private static final int MEZZI = 400, RICHIAMATI = 400;
	private static DelMondo<Dati> dati;
	private static final Map<UUID, Mezzo> MIEI = new LinkedHashMap<>();
	private static final java.util.LinkedHashSet<UUID> VIA = new java.util.LinkedHashSet<>();
	private static boolean cambiato;

	private Registro() {
	}

	static void register() {
		dati = new DelMondo<>("registro_mezzi", Dati.CODEC, new Dati(List.of(), List.of()));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			MIEI.clear();
			VIA.clear();
			Dati d = dati.di(server);
			d.mezzi().forEach(m -> MIEI.put(m.id(), m));
			VIA.addAll(d.richiamati());
			for (Mezzo m : d.mezzi()) { // who was at the pound is still there, and still to be paid for
				if (m.dove().equals(DEPOSITERIA)) {
					Rimozione.TOWED.put(m.id(), Rimozione.FEE);
				}
			}
			cambiato = false;
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(Registro::salva);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MIEI.clear();
			VIA.clear();
			cambiato = false;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 173) {
				salva(server);
			}
		});
	}

	private static void salva(MinecraftServer server) {
		if (cambiato) {
			cambiato = false;
			dati.salva(server, new Dati(List.copyOf(MIEI.values()), List.copyOf(VIA)));
		}
	}

	/** Those of a player, the last used first. */
	public static List<Mezzo> di(UUID player) {
		List<Mezzo> out = new ArrayList<>(MIEI.values().stream().filter(m -> m.chi().equals(player)).toList());
		out.sort(Comparator.comparingLong(m -> -m.giorno()));
		return out;
	}

	public static Mezzo mezzo(UUID id) {
		return MIEI.get(id);
	}

	/** A vehicle says where it is. */
	static void osserva(VehicleEntity v) {
		if (v.owner() == null || !(v.level() instanceof ServerLevel level) || !v.kind().ownable() || v.isTaxi() || v.isTraffic() || v.isSchool() || v.prestato()) {
			return;
		}
		Mezzo before = MIEI.get(v.getUUID());
		String place = Rimozione.TOWED.containsKey(v.getUUID()) ? DEPOSITERIA : before != null && before.dove().equals(OFFICINA) && Math.hypot(before.x() - v.getX(), before.z() - v.getZ()) < 4 ? OFFICINA : STRADA;
		Mezzo now = new Mezzo(v.getUUID(), v.owner(), v.kind().id(), v.color(), v.getBlockX(), v.getBlockZ(), v.litri(), v.condition(), CityCalendar.day(level.getOverworldClockTime()), place);
		if (now.diverso(before)) {
			metti(now);
		}
	}

	private static void metti(Mezzo m) {
		MIEI.remove(m.id());
		MIEI.put(m.id(), m);
		while (MIEI.size() > MEZZI) {
			MIEI.remove(MIEI.keySet().iterator().next());
		}
		cambiato = true;
	}

	/** Where a vehicle is now: at the garage, at the pound, put away. */
	static void dove(VehicleEntity v, String place) {
		osserva(v);
		Mezzo m = MIEI.get(v.getUUID());
		if (m != null && !m.dove().equals(place)) {
			metti(new Mezzo(m.id(), m.chi(), m.tipo(), m.colore(), v.getBlockX(), v.getBlockZ(), v.litri(), v.condition(), m.giorno(), place));
		}
	}

	/** It is somewhere else now, under another number: this one is no more; if it was far away, it goes when it is met. */
	static void togli(UUID id, boolean loaded) {
		if (MIEI.remove(id) != null) {
			cambiato = true;
		}
		if (!loaded) {
			VIA.add(id);
			while (VIA.size() > RICHIAMATI) {
				VIA.remove(VIA.iterator().next());
			}
			cambiato = true;
		}
	}

	/** Whether a vehicle that has just been loaded has been called elsewhere in the meantime. */
	static boolean richiamato(UUID id) {
		if (VIA.remove(id)) {
			cambiato = true;
			return true;
		}
		return false;
	}
}
