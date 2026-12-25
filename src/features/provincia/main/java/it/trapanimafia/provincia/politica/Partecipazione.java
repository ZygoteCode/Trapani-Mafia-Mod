package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Oratorio;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What one can do in a town without governing it (phase 24 [PE-31, PE-36 to PE-39]): the chairs in a circle of the committee, the cardboard box in the square, the young round a table, a paper asked for
 * at the town hall, the voice in the assembly of the mayors. Nothing of it is paid. Server thread.
 */
public final class Partecipazione {
	static final String K = PaginaPartecipa.K;
	private static final Map<UUID, String> FOGLIO = new HashMap<>();
	/** Since how many seconds each is at a meeting. */
	private static final Map<UUID, Integer> SEDUTI = new HashMap<>();
	/** How many illegal posters each has taken down, "player/n", by day. */
	private static final Oggi STACCATI = new Oggi("manifesti_staccati");
	private static final int AL_GIORNO = 3, ASCOLTO = 24;
	private static final double IN_CERCHIO = 7;

	private Partecipazione() {
	}

	public static void register() {
		Programme.register(Partecipazione::duty);
		Paesani.register(Partecipazione::duty);
		Usi.on((p, city, pos, state) -> {
			Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
			if (c == null) {
				return false;
			}
			FOGLIO.put(p.getUUID(), "piazza");
			Pagine.mostra(p, "partecipa:" + c.id());
			return true;
		}, "urna_quartiere");
		Usi.on(Partecipazione::stacca, "pannello_abusivo");
		Usi.on(Partecipazione::libro, "casetta_libri");
		Usi.on(Partecipazione::nastro, "nastro_inaugurale");
		Pagine.register("partecipa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (!Comuni.IDS.contains(about)) {
					return null;
				}
				long clock = p.level().getServer().overworld().getOverworldClockTime();
				Comuni.Profilo c = Comuni.of(about);
				return PaginaPartecipa.di(ProvinciaServer.today(p.level().getServer()), c, FOGLIO.getOrDefault(p.getUUID(), "indice"), io(p, c), CityCalendar.day(clock), CityCalendar.hour(clock));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Comuni.IDS.contains(about)) {
					Partecipazione.tasto(p, Comuni.of(about), action.split(":"));
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FOGLIO.clear();
			SEDUTI.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 17) {
				tick(level);
			}
		});
	}

	/** The names of the streets the committees of a comune meet in; empty while the map is not there. */
	static List<String> strade(Comuni.Profilo c) {
		List<int[]> places = Allestimenti.luoghi(c);
		List<String> out = new ArrayList<>();
		for (int[] at : places == null ? List.<int[]>of() : places) {
			CityRepository.Loaded data = CityRepository.ready(at[0], at[1]);
			String street = data == null ? null : CityPlaces.describe(data, at[0] + 0.5, at[1] + 0.5).street();
			out.add(street == null ? "" : street);
		}
		return out;
	}

	private static PaginaPartecipa.Io io(ServerPlayer p, Comuni.Profilo c) {
		StatoProvincia.Paese town = ProvinciaServer.today(p.level().getServer()).paesi.get(c.id());
		String me = p.getUUID().toString();
		int[] hall = Municipio.sede(c.id());
		BlockPos box = SetUps.posto(Allestimenti.nome(c, "urna_piazza"));
		return new PaginaPartecipa.Io(me, p.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO).residenza().equals(c.id()), town.giocatore != null && town.giocatore.chi.equals(me), Scrivania.consigliere(town, me),
				box != null && box.distToCenterSqr(p.getX(), p.getY(), p.getZ()) < 64, hall != null && Math.hypot(p.getX() - hall[0], p.getZ() - hall[1]) < Municipio.VICINO, strade(c));
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void stima(ServerPlayer p, int city, int justice) {
		Profile now = FactionsFeature.profile(p).withReputation(Profile.CITY, city);
		FactionsFeature.setProfile(p, justice == 0 ? now : now.withReputation(Profile.JUSTICE, justice));
	}

	private static int numero(String[] w) {
		return w.length > 1 && w[1].length() == 1 && Character.isDigit(w[1].charAt(0)) ? w[1].charAt(0) - '0' : -1;
	}

	private static void tasto(ServerPlayer p, Comuni.Profilo c, String[] w) {
		MinecraftServer server = p.level().getServer();
		StatoProvincia s = ProvinciaServer.today(server);
		StatoProvincia.Paese town = s.paesi.get(c.id());
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		PaginaPartecipa.Io me = io(p, c);
		int n = numero(w);
		Comitato k = n < 0 ? null : town.comitati.stream().filter(q -> q.dove == n).findFirst().orElse(null);
		Accesso paper = town.accessi.stream().filter(a -> a.chi.equals(me.chi())).findFirst().orElse(null);
		switch (w[0]) {
			case "foglio" -> {
				if (w.length > 1 && PaginaPartecipa.FOGLI.contains(w[1])) {
					FOGLIO.put(p.getUUID(), w[1]);
				}
				return;
			}
			case "elezioni" -> {
				Pagine.apri(p, "politica:" + c.id());
				return;
			}
			case "iscrivi" -> {
				if (k != null && k.iscritti.add(me.chi())) {
					dice(p, ChatFormatting.GREEN, "msg.iscritto");
				}
			}
			case "festa" -> {
				if (k == null || !k.iscritti.contains(me.chi()) || k.gia(me.chi(), "festa", day) || !EconomyService.pay(p, Comitato.SPESA, "trapani_mafia.ledger.festa_strada", c.nome())) {
					return;
				}
				k.fa(me.chi(), "festa", day, Comitato.FESTA);
				stima(p, 1, 0);
				dice(p, ChatFormatting.GREEN, "msg.festa");
			}
			case "lettera" -> {
				if (k == null || !k.iscritti.contains(me.chi()) || k.forza < Comitato.SCRIVE || !k.fa(me.chi(), "lettera", day, Comitato.LETTERA)) {
					return;
				}
				s.muovi(c.id(), Temi.Tema.values()[k.tema].per, 1.6);
				dice(p, ChatFormatting.GREEN, "msg.lettera");
			}
			case "vota" -> {
				if (!Partecipato.oggi(day) || hour < Partecipato.DALLE || hour >= Partecipato.ALLE || !me.allUrna() || !me.residente() || n < 0 || n > 2 || town.partecipato.voti.stream().anyMatch(v -> v.startsWith(me.chi() + "/"))) {
					return;
				}
				town.partecipato.voti.add(me.chi() + "/" + n);
				p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 0.9f, 1.1f);
				dice(p, ChatFormatting.GREEN, "msg.votato");
			}
			case "idea" -> {
				if (CityCalendar.cycleDay(day) != Partecipato.CONSULTA || hour < 17 || hour >= 19.5 || !me.inComune() || !Partecipato.idee(c, day).contains(n) || town.partecipato.sostegni.stream().anyMatch(v -> v.startsWith(me.chi() + "/"))) {
					return;
				}
				town.partecipato.sostegni.add(me.chi() + "/" + n);
				dice(p, ChatFormatting.GREEN, "msg.idea");
			}
			case "atto" -> {
				if (paper != null || n < 0 || n >= Accesso.ATTI) {
					return;
				}
				town.accessi.add(Accesso.nuovo(me.chi(), n, day));
				p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, 0.9f);
				dice(p, ChatFormatting.GREEN, "msg.atto", Accesso.GIORNI);
			}
			case "riesame" -> {
				if (paper == null || paper.stato != Accesso.TARDI) {
					return;
				}
				paper.riesame(day);
				town.consenso = Math.max(5, town.consenso - 0.6);
				dice(p, ChatFormatting.YELLOW, "msg.riesame");
			}
			case "strano" -> {
				if (paper == null || paper.stato != Accesso.RISPOSTO || !paper.strano(c) || w.length < 2) {
					return;
				}
				boolean paper_ = w[1].equals("gazzetta");
				town.accessi.remove(paper);
				town.consenso = Math.max(5, town.consenso - (paper_ ? 3 : 1.5));
				stima(p, paper_ ? 2 : 1, paper_ ? 0 : 3);
				s.nota(day, c.id(), paper_ ? "atto_gazzetta" : "atto_anac", p.getGameProfile().name());
				dice(p, ChatFormatting.GREEN, paper_ ? "msg.gazzetta" : "msg.anac");
			}
			case "archivia" -> {
				if (paper == null || paper.stato != Accesso.RISPOSTO) {
					return;
				}
				town.accessi.remove(paper);
			}
			case "presidente" -> {
				if (!me.governa() && !me.siede() || w.length < 2 || !it.trapanimafia.provincia.Consorzio.inCorsa(s).contains(w[1]) || it.trapanimafia.provincia.Consorzio.prossima(s, day) == day) {
					return;
				}
				s.consorzio.preferenze.put(me.chi(), w[1]);
				dice(p, ChatFormatting.GREEN, "msg.presidente");
			}
			case "assemblea" -> {
				if (!me.governa() || n < 0 || n > 2) {
					return;
				}
				town.giocatore.governo.assemblea = n;
			}
			case "priorita" -> {
				if (!me.governa() || !s.consorzio.presidente.equals(c.id()) || n < 0 || n > 2) {
					return;
				}
				s.consorzio.priorita = n;
			}
			default -> {
				return;
			}
		}
		ProvinciaServer.save(server);
	}

	// ------------------------------------------------------------------ things one touches

	/** Posters where they should not be: whoever takes them down does the town a favour, a few a day. */
	private static boolean stacca(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		city.destroyBlock(pos, false, p);
		city.playSound(null, pos, SoundEvents.PAINTING_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f);
		int done = 0;
		while (done < AL_GIORNO && STACCATI.getOrDefault(p.getUUID() + "/" + done, -1) == day) {
			done++;
		}
		if (done < AL_GIORNO) {
			STACCATI.put(p.getUUID() + "/" + done, day);
			stima(p, 1, 0);
		}
		p.sendOverlayMessage(Component.translatable(K + "msg.staccato"));
		return true;
	}

	/** The little house of the books: one takes one, reads a line, puts it back. */
	private static boolean libro(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		city.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, 1);
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		p.sendSystemMessage(Component.translatable(K + "libro." + it.trapanimafia.core.Giro.di(p.getUUID().getLeastSignificantBits(), day, 8)).withStyle(ChatFormatting.ITALIC));
		return true;
	}

	/** The ribbon is for who governs: the others may watch. */
	private static boolean nastro(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		StatoProvincia s = c == null ? null : ProvinciaServer.today(city.getServer());
		StatoProvincia.Paese town = s == null ? null : s.paesi.get(c.id());
		if (town == null || town.giocatore == null || !town.giocatore.chi.equals(p.getUUID().toString())) {
			p.sendOverlayMessage(Component.translatable(K + "nastro.altri"));
			return true;
		}
		city.destroyBlock(pos, false, p);
		city.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1, 1.2f);
		town.consenso = Math.min(95, town.consenso + 1);
		ProvinciaServer.save(city.getServer());
		p.sendSystemMessage(Component.translatable(K + "nastro.tagliato").withStyle(ChatFormatting.GREEN));
		return true;
	}

	// ------------------------------------------------------------------ who comes, and what one hears

	private static Programme.Duty duty(Resident r, long day, double hour) {
		boolean circle = CityCalendar.weekday(day) == Comitato.GIORNO && hour >= Comitato.DALLE - 0.1 && hour < Comitato.ALLE && !CityCalendar.quiet(day), box = Partecipato.oggi(day) && hour >= Partecipato.DALLE + 0.3 && hour < Partecipato.ALLE,
				young = CityCalendar.cycleDay(day) == Partecipato.CONSULTA && hour >= 17 && hour < 19.3;
		int age = r.identity().age();
		if (!circle && !box && !young || age < Partecipato.DA) {
			return null;
		}
		Comuni.Profilo c = Politica.comune(r);
		if (c == null) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 53);
		if (young && age <= Partecipato.A && Math.floorMod(h, 100L) < 14) {
			int[] hall = Municipio.sede(c.id());
			return hall == null || Math.hypot(r.home().doorX() - hall[0], r.home().doorZ() - hall[1]) > 1_500 ? null : accanto(hall[0], hall[1], h, 3);
		}
		if (box && age >= 16 && Math.floorMod(h, 100L) < 24) {
			double mine = Partecipato.DALLE + 0.4 + Math.floorMod(h >>> 9, 900L) / 100.0;
			BlockPos at = hour >= mine && hour < mine + 0.3 ? SetUps.posto(Allestimenti.nome(c, "urna_piazza")) : null;
			return at == null || Math.hypot(r.home().doorX() - at.getX(), r.home().doorZ() - at.getZ()) > 1_200 ? null : accanto(at.getX(), at.getZ(), h >>> 20, 2);
		}
		if (circle && age >= 20 && Math.floorMod(h, 100L) < 9) {
			for (int n = 0; n < Vicinato.comitati(c); n++) {
				BlockPos at = SetUps.posto(Allestimenti.nome(c, "comitato/" + n));
				if (at != null && Math.hypot(r.home().doorX() - at.getX(), r.home().doorZ() - at.getZ()) < 450) {
					return accanto(at.getX(), at.getZ(), h >>> 14, 3);
				}
			}
		}
		return null;
	}

	private static Programme.Duty accanto(int x, int z, long h, int far) {
		int[] at = Oratorio.accanto(x, z, h, far);
		return new Programme.Duty(Activity.VISIT, at[0], at[1]);
	}

	private static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		if (ProvinciaServer.seen == null || city.players().isEmpty()) {
			return;
		}
		StatoProvincia s = ProvinciaServer.today(server);
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean changed = false;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			String me = p.getUUID().toString();
			for (Map.Entry<String, StatoProvincia.Paese> e : s.paesi.entrySet()) {
				for (Accesso a : e.getValue().accessi) {
					if (!a.detto && a.chi.equals(me) && hour >= 9) {
						a.detto = true;
						changed = true;
						PhoneService.notify(p, Component.translatable(K + "mittente", Comuni.of(e.getKey()).nome()), "comune", Component.translatable(K + (a.stato == Accesso.TARDI ? "sms.tardi" : "sms.risposto"), Component.translatable(K + "atto." + a.atto)));
					}
				}
				for (Corsa k : e.getValue().corse) {
					if (k.abusivi == 2 && k.chi.equals(me) && hour >= 8) { // the fine finds who it is for
						k.abusivi = 4;
						changed = true;
						long fine = Regole.get().affissione();
						EconomyService.pay(p, fine, "trapani_mafia.ledger.affissione", Comuni.of(e.getKey()).nome());
						PhoneService.notify(p, Component.translatable(K + "mittente", Comuni.of(e.getKey()).nome()), "comune", Component.translatable(K + "sms.affissione", Money.format(fine)));
					}
				}
			}
			changed |= cerchio(city, s, p, day, hour);
		}
		if (changed) {
			ProvinciaServer.save(server);
		}
	}

	/** Who sits in the circle for a while is one of them: once a week. */
	private static boolean cerchio(ServerLevel city, StatoProvincia s, ServerPlayer p, long day, double hour) {
		if (CityCalendar.weekday(day) != Comitato.GIORNO || hour < Comitato.DALLE || hour >= Comitato.ALLE || p.level() != city) {
			SEDUTI.remove(p.getUUID());
			return false;
		}
		Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
		StatoProvincia.Paese town = c == null ? null : s.paesi.get(c.id());
		for (Comitato k : town == null ? List.<Comitato>of() : town.comitati) {
			BlockPos at = SetUps.posto(Allestimenti.nome(c, "comitato/" + k.dove));
			if (at == null || at.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > IN_CERCHIO * IN_CERCHIO) {
				continue;
			}
			int since = SEDUTI.merge(p.getUUID(), 2, Integer::sum);
			if (since % 8 == 2 && since < ASCOLTO) {
				p.sendOverlayMessage(Component.translatable(K + "voce." + Temi.Tema.values()[k.tema].key() + "." + (since / 8 % 2)));
			}
			if (since == ASCOLTO && k.fa(p.getUUID().toString(), "presenza", day, Comitato.PRESENZA)) {
				k.iscritti.add(p.getUUID().toString());
				stima(p, 1, 0);
				dice(p, ChatFormatting.GREEN, "msg.riunione");
				return true;
			}
			return false;
		}
		SEDUTI.remove(p.getUUID());
		return false;
	}
}
