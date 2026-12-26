package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.armi.Classifica.Gara;
import it.trapanimafia.armi.Classifica.Riga;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The races of a Sunday, at the paper and at the clays (phase 29 [AR-14, AR-15]): who enters, what each has done, the board, the cup. Nobody wins money. Server thread. */
final class Gare {
	/** What the players have done in the last race of a kind, and who has had their cup. */
	record Domenica(long giorno, List<Riga> giocatori, Set<String> premiati) {
		static final Domenica NESSUNA = new Domenica(-1, List.of(), Set.of());
		static final Codec<Riga> RIGA = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Riga::nome), Codec.INT.fieldOf("punti").forGetter(Riga::punti)).apply(i, (n, p) -> new Riga(n, p, true)));
		static final Codec<Domenica> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Domenica::giorno), RIGA.listOf().optionalFieldOf("giocatori", List.of()).forGetter(Domenica::giocatori),
				Codec.STRING.listOf().<Set<String>>xmap(HashSet::new, ArrayList::new).optionalFieldOf("premiati", Set.of()).forGetter(Domenica::premiati)).apply(i, Domenica::new));
	}

	private static DelMondo<Domenica> carta, piattelli;

	private Gare() {
	}

	static void register() {
		carta = new DelMondo<>("gara_carta", Domenica.CODEC, Domenica.NESSUNA);
		piattelli = new DelMondo<>("gara_piattelli", Domenica.CODEC, Domenica.NESSUNA);
		NewsDesk.addSpecial(day -> !Parte.POLIGONO.acceso() ? null : Uffici.garaPiattelli(day - 1) ? "trapani_mafia.news.special.gara_piattelli" : Uffici.gara(day - 1) ? "trapani_mafia.news.special.gara_tiro" : null);
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, "gara:carta");
			return true;
		}, "tabellone_gare");
		Usi.on((p, level, pos, state) -> {
			Pagine.mostra(p, "gara:piattelli");
			return true;
		}, "tabellone_piattelli");
		Pagine.register("gara", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Gara g = about.startsWith("piattelli") ? Gara.PIATTELLI : Gara.CARTA;
				long day = Carte.giorno(p);
				MinecraftServer server = p.level().getServer();
				boolean on = corre(g, day, Carte.ora(p));
				Domenica last = di(g).di(server);
				if (about.endsWith("/iscrizione")) {
					return PaginaLuoghi.iscrizione(g, Carte.di(p), day, on, last.giorno == day && Classifica.posto(classifica(server, g, day), p.getGameProfile().name()) > 0, inGara(p, g));
				}
				long shown = on ? day : ultima(g, day);
				return PaginaLuoghi.classifica(g, shown, on, shown < 0 ? List.of() : classifica(server, g, shown), p.getGameProfile().name(), Carte.quaderno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				iscrive(p, action);
			}
		});
	}

	private static DelMondo<Domenica> di(Gara g) {
		return g == Gara.CARTA ? carta : piattelli;
	}

	static boolean corre(Gara g, long day, double hour) {
		return g == Gara.CARTA ? Uffici.gara(day, hour) : Uffici.garaPiattelli(day, hour);
	}

	private static boolean inGara(ServerPlayer p, Gara g) {
		return g == Gara.CARTA ? Linea.inGara(p) : Piattelli.inGara(p);
	}

	/** The last day there was one, today left out; -1 when there has not been any. */
	private static long ultima(Gara g, long day) {
		for (long d = day - 1; d >= Math.max(0, day - CityCalendar.CYCLE); d--) {
			if (g == Gara.CARTA ? Uffici.gara(d) : Uffici.garaPiattelli(d)) {
				return d;
			}
		}
		return -1;
	}

	/** The nine members who always come, by name: the same in a world. */
	private static List<String> soci(Gara g) {
		var census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		return census.residents().stream().filter(r -> r.alive && Custodi.ADULTI.test(r)).sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ (g == Gara.CARTA ? 0x7A290L : 0x7A291L)))).limit(Classifica.SOCI)
				.map(Resident::fullName).toList();
	}

	private static List<Riga> classifica(MinecraftServer server, Gara g, long day) {
		Domenica last = di(g).di(server);
		return Classifica.di(g, day, soci(g), last.giorno == day ? last.giocatori : List.of());
	}

	private static void iscrive(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		String[] w = action.split("/");
		if (w.length < 2 || !w[0].equals("iscrive")) {
			return;
		}
		Gara g = w[1].equals("piattelli") ? Gara.PIATTELLI : Gara.CARTA;
		if (!corre(g, day, hour) || inGara(p, g) || Classifica.posto(classifica(p.level().getServer(), g, day), p.getGameProfile().name()) > 0) {
			return;
		}
		if (g == Gara.CARTA && w.length == 3 && (w[2].equals("mia") ? Carte.ha(p, Documento.PORTO_SPORTIVO) : Linea.noleggia(p, w[2], true))) {
			Linea.gara(p);
		} else if (g == Gara.PIATTELLI) {
			Piattelli.comincia(p, true);
		}
	}

	/** Somebody has done their ten, or their twenty-five. */
	static void consegna(ServerPlayer p, Gara g, int points) {
		MinecraftServer server = p.level().getServer();
		long day = Carte.giorno(p);
		Domenica last = di(g).di(server);
		List<Riga> all = new ArrayList<>(last.giorno == day ? last.giocatori : List.of());
		String name = p.getGameProfile().name();
		all.removeIf(r -> r.nome().equals(name));
		all.add(new Riga(name, points, true));
		di(g).salva(server, new Domenica(day, List.copyOf(all), last.giorno == day ? last.premiati : Set.of()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.armi.gara.consegnato", points, g.massimo));
	}

	/** Every five seconds, for each player: when a race is over, the place, and for the first three the cup. */
	static void premia(ServerPlayer p, long day, double hour) {
		for (Gara g : Gara.values()) {
			Domenica last = di(g).di(p.level().getServer());
			String name = p.getGameProfile().name();
			if (last.giorno < 0 || last.giorno == day && corre(g, day, hour) || last.premiati.contains(name) || last.giocatori.stream().noneMatch(r -> r.nome().equals(name))) {
				continue;
			}
			Set<String> done = new HashSet<>(last.premiati);
			done.add(name);
			di(g).salva(p.level().getServer(), new Domenica(last.giorno, last.giocatori, Set.copyOf(done)));
			int place = Classifica.posto(classifica(p.level().getServer(), g, last.giorno), name);
			Carte.salva(p, Carte.quaderno(p).gara(place <= 3));
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi." + (g == Gara.CARTA ? "sezione" : "ventobasso") + ".nome"), "tiro", Component.translatable("trapani_mafia.armi.gara." + (place == 1 ? "primo" : place <= 3 ? "podio" : "posto"), place));
			if (place <= 3) {
				InMano.rende(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(place == 1 ? "coppa_oro" : place == 2 ? "coppa_argento" : "coppa_bronzo"))));
				InMano.rende(p, new ItemStack(ArmiFeature.COCCARDA));
			}
		}
	}
}
