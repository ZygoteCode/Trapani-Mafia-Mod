package it.trapanimafia.usi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.LineBuses;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.signals.BusStops;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;

/**
 * What the panel of a bus stop says (E-42): the next buses of the real timetable ({@link Linee}), and those that are already on their way, which are the ones to
 * count on.
 *
 * @param stop  the street it is in
 * @param table which timetable is in force: "inverno", "estate" or "festivo"
 * @param note  which of the lines at the foot: "indicativi", "sciopero", "notte", "gratis"
 * @param first when the first bus of tomorrow passes, for the note of the night
 */
public record Palina(String stop, List<Corsa> lines, String table, String note, String first) implements CustomPacketPayload {
	/**
	 * The next buses of a line.
	 *
	 * @param to      where it is going from here
	 * @param minutes in how long, on the clock of the town; 0 when it is coming in
	 * @param seen    whether it is a bus that is really on its way, or only what the timetable promises
	 * @param after   the times of those that come after it
	 */
	public record Corsa(String line, String to, int minutes, boolean seen, List<String> after) {
	}

	public static final Type<Palina> TYPE = new Type<>(TrapaniIds.id("palina"));
	public static final StreamCodec<RegistryFriendlyByteBuf, Palina> CODEC = StreamCodec.of((buf, p) -> {
		buf.writeUtf(p.stop);
		buf.writeVarInt(p.lines.size());
		for (Corsa c : p.lines) {
			buf.writeUtf(c.line);
			buf.writeUtf(c.to);
			buf.writeVarInt(c.minutes);
			buf.writeBoolean(c.seen);
			buf.writeVarInt(c.after.size());
			c.after.forEach(buf::writeUtf);
		}
		buf.writeUtf(p.table);
		buf.writeUtf(p.note);
		buf.writeUtf(p.first);
	}, buf -> {
		String stop = buf.readUtf();
		List<Corsa> lines = new ArrayList<>();
		for (int n = buf.readVarInt(); n > 0; n--) {
			String line = buf.readUtf(), to = buf.readUtf();
			int minutes = buf.readVarInt();
			boolean seen = buf.readBoolean();
			List<String> after = new ArrayList<>();
			for (int k = buf.readVarInt(); k > 0; k--) {
				after.add(buf.readUtf());
			}
			lines.add(new Corsa(line, to, minutes, seen, List.copyOf(after)));
		}
		return new Palina(stop, lines, buf.readUtf(), buf.readUtf(), buf.readUtf());
	});
	/** How many lines fit on the panel, and how many more times of each. */
	static final int ROWS = 6, MORE = 2;

	@Override
	public Type<Palina> type() {
		return TYPE;
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		Usi.on(Palina::read, "palina_fermata");
	}

	/** A time of the clock, from the minutes since midnight. */
	static String clock(int minutes) {
		return String.format(Locale.ROOT, "%d:%02d", Math.floorMod(minutes / 60, 24), Math.floorMod(minutes, 60));
	}

	/**
	 * What is on the panel of a stop. Pure.
	 *
	 * @param coming in how many minutes a bus of a line that is on the road will be here, or -1
	 */
	static Palina of(String name, int x, int z, long day, double hour, boolean strike, ToIntFunction<String> coming) {
		List<Corsa> lines = new ArrayList<>();
		int now = (int) Math.floor(hour * 60);
		boolean free = false;
		for (Linee.Passa p : Linee.at(x, z, BusStops.SERVED_WITHIN, day, hour)) {
			int real = coming.applyAsInt(p.line().label);
			List<Integer> waits = new ArrayList<>(strike ? List.of() : p.line().waits(day, hour, p.way(), 12));
			// a run that should have been in sight by now, and is not, has been left out; the one in sight is not counted twice
			waits.removeIf(w -> w < LineBuses.LEAD || real >= 0 && w < real + 6);
			if (real < 0 && waits.isEmpty()) {
				continue;
			}
			int first = real >= 0 ? real : waits.removeFirst();
			lines.add(new Corsa(p.line().label, p.towards(), first, real >= 0, waits.stream().limit(MORE).map(w -> clock(now + w)).toList()));
			free |= p.line().gratis(day, hour);
		}
		lines.sort(Comparator.comparingInt(Corsa::minutes));
		String note = strike ? "sciopero" : lines.isEmpty() ? "notte" : free ? "gratis" : "indicativi";
		return new Palina(name, List.copyOf(lines.subList(0, Math.min(ROWS, lines.size()))), Linee.table(day), note, lines.isEmpty() ? tomorrow(x, z, day, hour) : "");
	}

	/** When the first bus after a time without any passes by a stop. */
	private static String tomorrow(int x, int z, long day, double hour) {
		int best = Linee.first(x, z, BusStops.SERVED_WITHIN, day, hour);
		return best < 0 ? "—" : clock(best);
	}

	/** The panel of a stop of the coaches in a town of the province (phase 20 [PV-6]): the next runs towards Trapani and away from it. Pure. */
	static Palina coaches(it.trapanimafia.core.provincia.Fermate.Fermata f, long day, double hour, boolean strike) {
		List<Corsa> lines = new ArrayList<>();
		int now = (int) Math.floor(hour * 60), first = -1;
		for (it.trapanimafia.core.provincia.Corriere.Linea l : it.trapanimafia.core.provincia.Corriere.all()) {
			var here = l.tappa(f.comune());
			if (here == null || strike) {
				continue;
			}
			boolean ends = l.tappe().getLast() == here;
			for (boolean home : new boolean[] {true, false}) {
				if (!home && ends) {
					continue;
				}
				List<Integer> due = new ArrayList<>();
				for (int leaves : l.partenze(day)) {
					due.add(home ? leaves + l.giro() - here.minuti() : leaves + here.minuti());
				}
				first = due.isEmpty() ? first : first < 0 ? due.getFirst() : Math.min(first, due.getFirst());
				due.removeIf(t -> t < now);
				if (!due.isEmpty()) {
					lines.add(new Corsa(l.codice(), home ? "Trapani" : l.capolinea(), due.getFirst() - now, false, due.stream().skip(1).limit(MORE).map(Palina::clock).toList()));
				}
			}
		}
		lines.sort(Comparator.comparingInt(Corsa::minutes));
		return new Palina(f.nome(), List.copyOf(lines.subList(0, Math.min(ROWS, lines.size()))), Linee.table(day), strike ? "sciopero" : lines.isEmpty() ? "notte" : "indicativi", lines.isEmpty() ? first < 0 ? "—" : clock(first) : "");
	}

	private static boolean read(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		var coach = it.trapanimafia.core.provincia.Fermate.near(pos.getX() + 0.5, pos.getZ() + 0.5, 9);
		if (coach != null && coach.mezzo() == it.trapanimafia.core.provincia.Fermate.Mezzo.CORRIERA) {
			long now = level.getOverworldClockTime();
			ServerPlayNetworking.send(p, coaches(coach, CityCalendar.day(now), CityCalendar.hour(now), Linee.sciopero(CityCalendar.day(now))));
			return true;
		}
		CityRepository.Loaded city = CityRepository.at(pos.getX(), pos.getZ());
		BusStops.Stop stop = city == null ? null : BusStops.of(city.data(), city.index()).stream().filter(s -> Math.hypot(s.signX() - pos.getX(), s.signZ() - pos.getZ()) < 3).findFirst().orElse(null);
		if (stop == null) {
			Usi.tell(p, "stop.nobody");
			return true;
		}
		long clock = level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, pos.getX() + 0.5, pos.getZ() + 0.5, 30);
		String name = Linee.terminal(stop.x(), stop.z()) ? Linee.TERMINAL_NAME : hit == null ? "" : hit.name();
		ServerPlayNetworking.send(p, of(name, stop.x(), stop.z(), day, hour, LineBuses.onStrike(day, hour), line -> LineBuses.get().minutesTo(line, stop.x() + 0.5, stop.z() + 0.5)));
		LineBuses.get().waits(p); // who waits here gets the bus that is promised
		return true;
	}
}
