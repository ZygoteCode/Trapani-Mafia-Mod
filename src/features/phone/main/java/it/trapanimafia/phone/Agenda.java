package it.trapanimafia.phone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The diary of the telephone (leftover of the fourth phase): what one has to do and when, from every part of the game that knows of a day and an hour ({@link Fonte}), and what one has written
 * down oneself. In the morning it says what the day has in store, and an hour before it says so again.
 */
public final class Agenda {
	/** What an entry is: a feast of the town, somebody's day, something one has to go to, something that falls due, a note of one's own. */
	public enum Tipo {
		FESTA, PERSONE, IMPEGNO, SCADENZA, NOTA
	}

	/** An entry: the day, the hour (below nought for the whole day), what it is, its words; the number of the note, or -1. */
	public record Impegno(long giorno, double ora, Tipo tipo, Component testo, long nota) {
		public Impegno(long giorno, double ora, Tipo tipo, Component testo) {
			this(giorno, ora, tipo, testo, -1);
		}
	}

	/** Who knows of something that a player has to do on some days, from the first to the last. */
	@FunctionalInterface
	public interface Fonte {
		void scrive(ServerPlayer p, long from, long to, Consumer<Impegno> out);
	}

	/** Something written down: the words of a key with what goes in them, or, when there is no key, the words of the player. */
	public record Nota(long id, long giorno, double ora, String chiave, List<String> parole) {
		static final Codec<Nota> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("id").forGetter(Nota::id), Codec.LONG.fieldOf("giorno").forGetter(Nota::giorno),
				Codec.DOUBLE.fieldOf("ora").forGetter(Nota::ora), Codec.STRING.optionalFieldOf("chiave", "").forGetter(Nota::chiave), Codec.STRING.listOf().fieldOf("parole").forGetter(Nota::parole)).apply(i, Nota::new));

		Component testo() {
			return chiave.isEmpty() ? Component.literal(parole.isEmpty() ? "" : parole.getFirst())
					: Component.translatable(chiave, parole.stream().map(s -> s.startsWith("trapani_mafia.") ? Component.translatable(s) : (Object) s).toArray());
		}
	}

	/** What is kept with the player: the notes, their birthday (a day of the cycle, or -1), the number of the next note. */
	public record Dati(List<Nota> note, int compleanno, long prossima) {
		static final Dati VUOTA = new Dati(List.of(), -1, 1);
		static final Codec<Dati> CODEC = RecordCodecBuilder.create(i -> i.group(Nota.CODEC.listOf().optionalFieldOf("note", List.of()).forGetter(Dati::note),
				Codec.INT.optionalFieldOf("compleanno", -1).forGetter(Dati::compleanno), Codec.LONG.optionalFieldOf("prossima", 1L).forGetter(Dati::prossima)).apply(i, Dati::new));
	}

	/** What is saved with the player; apart, because it can be registered only inside the game. */
	private static final class Salvata {
		static final AttachmentType<Dati> DATI = AttachmentRegistry.create(TrapaniIds.id("agenda"), b -> b.persistent(Dati.CODEC).copyOnDeath());
	}

	/** How many notes one keeps. */
	private static final int NOTE = 40;
	private static final List<Fonte> FONTI = new CopyOnWriteArrayList<>();
	private static final Set<String> RICORDATI = new HashSet<>();

	private Agenda() {
	}

	static void register() {
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Agenda salvata in {}", Salvata.DATI.identifier());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RICORDATI.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 57) {
				server.getPlayerList().getPlayers().forEach(Agenda::ricorda);
			}
		});
	}

	public static void register(Fonte source) {
		FONTI.add(source);
	}

	public static Dati di(ServerPlayer p) {
		return p.getAttachedOrElse(Salvata.DATI, Dati.VUOTA);
	}

	/** Writes down something for a day: a key of the lang files, and what goes in it. */
	public static void segna(ServerPlayer p, long day, double hour, String key, String... words) {
		Dati d = di(p);
		List<Nota> all = new ArrayList<>(d.note());
		all.removeIf(n -> n.giorno() == day && n.ora() == hour && n.chiave().equals(key) && n.parole().equals(List.of(words)));
		all.add(new Nota(d.prossima(), day, hour, key, List.of(words)));
		long today = CityCalendar.day(p.level().getOverworldClockTime());
		all.removeIf(n -> n.giorno() < today);
		while (all.size() > NOTE) {
			all.removeFirst();
		}
		p.setAttached(Salvata.DATI, new Dati(List.copyOf(all), d.compleanno(), d.prossima() + 1));
	}

	/** Something the player writes for a day, in their own words; "18:30 ..." at the beginning is the hour. */
	public static void scrivi(ServerPlayer p, long day, String text) {
		double[] hour = {-1};
		String words = senzaOra(text, hour);
		segna(p, day, hour[0], "", words.isEmpty() ? text : words);
	}

	/** Takes the hour off the beginning of a note: "18:30 dal barbiere", "alle 9 in piazza". Pure. */
	static String senzaOra(String text, double[] hour) {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(?:alle |ore |at )?([01]?\\d|2[0-3])(?:[:.]([0-5]\\d))?\\s+(.*)$", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text.trim());
		if (!m.matches() || m.group(2) == null && !text.toLowerCase(java.util.Locale.ROOT).startsWith("alle ") && !text.toLowerCase(java.util.Locale.ROOT).startsWith("ore ") && !text.toLowerCase(java.util.Locale.ROOT).startsWith("at ")) {
			return text.trim();
		}
		hour[0] = Integer.parseInt(m.group(1)) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)) / 60.0);
		return m.group(3).trim();
	}

	public static void cancella(ServerPlayer p, long nota) {
		Dati d = di(p);
		p.setAttached(Salvata.DATI, new Dati(d.note().stream().filter(n -> n.id() != nota).toList(), d.compleanno(), d.prossima()));
	}

	/** The birthday of the player: a day of the cycle. */
	public static void compleanno(ServerPlayer p, int day) {
		Dati d = di(p);
		p.setAttached(Salvata.DATI, new Dati(d.note(), Math.floorMod(day, CityCalendar.CYCLE), d.prossima()));
	}

	/** What there is to do from a day to another, in order. */
	public static List<Impegno> impegni(ServerPlayer p, long from, long to) {
		List<Impegno> out = new ArrayList<>();
		for (Fonte f : FONTI) {
			f.scrive(p, from, to, i -> {
				if (i.giorno() >= from && i.giorno() <= to) {
					out.add(i);
				}
			});
		}
		for (Nota n : di(p).note()) {
			if (n.giorno() >= from && n.giorno() <= to) {
				out.add(new Impegno(n.giorno(), n.ora(), n.chiave().isEmpty() ? Tipo.NOTA : Tipo.IMPEGNO, n.testo(), n.id()));
			}
		}
		return ordina(out);
	}

	/** By the day, then those of the whole day, then by the hour. Pure. */
	static List<Impegno> ordina(List<Impegno> all) {
		List<Impegno> out = new ArrayList<>(all);
		out.sort(Comparator.comparingLong(Impegno::giorno).thenComparingDouble(i -> Math.max(-1, i.ora())).thenComparing(Impegno::tipo));
		return List.copyOf(out);
	}

	/** A day as one says it: the weekday, the number, the month. */
	public static Component data(long day) {
		java.time.LocalDate date = java.time.LocalDate.ofYearDay(2025, Math.clamp(NameDays.dayOfYear((int) Math.floorMod(day, (long) CityCalendar.CYCLE)) + 1, 1, 365));
		return Component.translatable("trapani_mafia.calendario.data", Component.translatable("trapani_mafia.giorno." + CityCalendar.weekday(day)), date.getDayOfMonth(),
				Component.translatable("trapani_mafia.mese." + date.getMonthValue()));
	}

	/** The day and the month as one writes them on a card: 7/4. */
	public static String breve(long day) {
		java.time.LocalDate date = java.time.LocalDate.ofYearDay(2025, Math.clamp(NameDays.dayOfYear((int) Math.floorMod(day, (long) CityCalendar.CYCLE)) + 1, 1, 365));
		return date.getDayOfMonth() + "/" + date.getMonthValue();
	}

	/** An hour as the clock has it. */
	public static String ora(double hour) {
		return String.format(java.util.Locale.ROOT, "%d:%02d", (int) hour, (int) Math.round((hour - Math.floor(hour)) * 60) % 60);
	}

	/** In the morning, what the day has in store; an hour before, once more. The feasts and the birthdays have their own words elsewhere. */
	private static void ricorda(ServerPlayer p) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (hour < 7.6) {
			return;
		}
		String me = p.getUUID() + "|" + day + "|";
		List<Impegno> today = null;
		if (RICORDATI.add(me + "mattina")) {
			RICORDATI.removeIf(s -> s.startsWith(p.getUUID().toString()) && !s.startsWith(me));
			today = impegni(p, day, day);
			int told = 0;
			for (Impegno i : today) {
				if (i.tipo().ordinal() >= Tipo.IMPEGNO.ordinal() && (i.ora() < 0 || i.ora() > hour) && told++ < 3) {
					dice(p, i, "trapani_mafia.agenda.oggi");
				}
			}
			return;
		}
		if ((int) (hour * 6) % 2 != 0 || !RICORDATI.add(me + "giro" + (int) (hour * 3))) {
			return; // every twenty minutes of the clock
		}
		for (Impegno i : impegni(p, day, day)) {
			if (i.ora() > hour && i.ora() - hour <= 1.05 && i.tipo().ordinal() >= Tipo.IMPEGNO.ordinal() && RICORDATI.add(me + i.ora() + i.testo().getString())) {
				dice(p, i, "trapani_mafia.agenda.fra_poco");
			}
		}
	}

	private static void dice(ServerPlayer p, Impegno i, String key) {
		PhoneService.notify(p, Component.translatable("trapani_mafia.phone.calendar"), "calendario",
				i.ora() < 0 ? Component.translatable("trapani_mafia.agenda.oggi.tutto", i.testo()) : Component.translatable(key, ora(i.ora()), i.testo()));
	}
}
