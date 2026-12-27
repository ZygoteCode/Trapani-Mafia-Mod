package it.trapanimafia.events.mobilita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.Danni;
import it.trapanimafia.vehicles.Registro;
import it.trapanimafia.vehicles.Registro.Mezzo;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/** «My vehicles» on the phone [NC3-126]: where each was left, how far, with how much petrol and in what state; one touch, and the navigator takes there. */
public final class PaginaMezzi implements Pagine.Libro {
	private static final String K = "trapani_mafia.mezzi.";

	public static void register() {
		Pagine.app("mezzi", new PaginaMezzi());
	}

	/** Who else has something to say of a vehicle on its page, and buttons of their own: its papers (phase 32 [AD-15, AD-16]). */
	public interface Altro {
		void scrive(ServerPlayer p, Mezzo m, Pagina.Penna w);

		/** @return whether the button was one of theirs; {@code action} is what comes after the name of the page */
		boolean tasto(ServerPlayer p, String action);
	}

	public static final List<Altro> ALTRO = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** A line of the page: the vehicle, the street, how far in blocks. */
	record Riga(Mezzo mezzo, Component luogo, int lontano) {
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		return mezzi(Registro.di(p.getUUID()).stream().map(m -> new Riga(m, luogo(m.x(), m.z()), (int) Math.hypot(m.x() - p.getX(), m.z() - p.getZ()))).toList(), day, (w, m) -> ALTRO.forEach(a -> a.scrive(p, m, w)));
	}

	/** The street, and the town when it is not the city. */
	private static Component luogo(int x, int z) {
		CityRepository.Loaded data = CityRepository.at(x, z);
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 60);
		Comuni.Profilo town = Comuni.at(x, z);
		Component street = hit == null || hit.name().isEmpty() ? Component.translatable(K + "campagna") : Component.literal(hit.name());
		return town == null || town.id().equals("trapani") ? street : Component.translatable(K + "in", street, town.nome());
	}

	private static Component nome(Mezzo m) {
		return switch (m.kind()) {
			case MOTORINO -> Component.translatable(K + "nome.motorino");
			case UTILITARIA -> Component.translatable(K + "nome.utilitaria");
			case MOTOCARRO -> Component.translatable(K + "nome.motocarro");
			case CAMION -> Component.translatable(K + "nome.camion");
			default -> Component.translatable(m.kind().nameKey());
		};
	}

	/** Pure. */
	static Pagina mezzi(List<Riga> all, long day) {
		return mezzi(all, day, (w, m) -> {
		});
	}

	static Pagina mezzi(List<Riga> all, long day, java.util.function.BiConsumer<Pagina.Penna, Mezzo> more) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo"));
		if (all.isEmpty()) {
			return w.testo(Component.translatable(K + "nessuno")).piccolo(Component.translatable(K + "dove_si_compra")).pagina("mezzi");
		}
		for (Riga r : all) {
			Mezzo m = r.mezzo();
			w.riga().titolo(nome(m));
			switch (m.dove()) {
				case Registro.RIPOSTO -> w.testo(Component.translatable(K + "riposto"));
				case Registro.DEPOSITERIA -> w.male(Component.translatable(K + "depositeria", r.luogo()));
				case Registro.OFFICINA -> w.buono(Component.translatable(K + "officina", r.luogo()));
				default -> w.dato(r.luogo(), r.lontano() < 1_000 ? Component.translatable(K + "metri", r.lontano()) : Component.translatable(K + "chilometri", String.format(java.util.Locale.ROOT, "%.1f", r.lontano() / 1_000.0)));
			}
			if (Carburante.counts(m.kind()) && m.litri() >= 0) {
				w.dato(Component.translatable(K + "benzina"), Component.literal(Math.round(m.litri()) + " l"));
			}
			if (m.stato() < 100) {
				w.dato(Component.translatable(K + "stato"), Component.literal(m.stato() + "%"));
				w.piccolo(Component.translatable(K + "riparare", Money.format(Danni.repair(m.stato()))));
			}
			more.accept(w, m);
			if (day - m.giorno() >= 2 && !m.dove().equals(Registro.RIPOSTO)) {
				w.piccolo(Component.translatable(K + "da_giorni", day - m.giorno()));
			}
			if (!m.dove().equals(Registro.RIPOSTO)) {
				w.tasto(Component.translatable(K + "tasto.portami"), "mezzi:portami/" + m.id());
			}
		}
		return w.riga().piccolo(Component.translatable(K + "chiavi")).pagina("mezzi");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		if (!action.startsWith("portami/")) {
			ALTRO.stream().anyMatch(a -> a.tasto(p, action));
			return;
		}
		try {
			Mezzo m = Registro.mezzo(UUID.fromString(action.substring(8)));
			if (m != null && m.chi().equals(p.getUUID())) {
				Pagine.portami(p, nome(m), m.x(), m.z());
			}
		} catch (IllegalArgumentException ignored) {
			// not a number of ours
		}
	}
}
