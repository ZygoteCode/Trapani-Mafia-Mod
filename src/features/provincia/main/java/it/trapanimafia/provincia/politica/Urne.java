package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Oratorio;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Elezioni;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The day of the vote and its night (phase 24 [PE-17 to PE-21]): who goes and when, the ballot in secret, a hand at the count, the board in the square. And, in the campaign, the man who has a parcel of
 * votes to sell: it is a crime, it always comes out, and nothing says how it would be done. Server thread.
 */
public final class Urne {
	private static final String K = "trapani_mafia.urne.";
	/** How many days before the vote the offer comes, in one campaign out of two. */
	private static final int OFFERTA = 4;
	private static final Map<UUID, Scrutinio> AL_TAVOLO = new HashMap<>();
	/** The other column of the ballot, while one is in the booth; who looks on for a list. */
	private static final Map<UUID, Nomi> NOMI = new HashMap<>();
	private static final Map<UUID, Vigilanza> VIGILA = new HashMap<>();
	private static final it.trapanimafia.core.Oggi PIEGATE = new it.trapanimafia.core.Oggi("scheda_piegata"), VISTI = new it.trapanimafia.core.Oggi("rappresentanti_lista");
	private static final double VIGILA_DA = 8, VIGILA_A = 20;
	/** Who has already been paid for a count, "player/comune", and on which day. */
	private static final it.trapanimafia.core.Oggi PAGATI = new it.trapanimafia.core.Oggi("scrutinio");

	private Urne() {
	}

	public static void register() {
		Usi.on(Urne::urna, "urna_elettorale", "cabina_elettorale");
		Usi.on(Urne::tabellone, "tabellone_spoglio");
		Programme.register(Urne::duty);
		Paesani.register(Urne::duty);
		Pagine.register("scheda", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Comuni.IDS.contains(about) ? scheda(p, Comuni.of(about)) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (!Comuni.IDS.contains(about)) {
					return;
				}
				Comuni.Profilo c = Comuni.of(about);
				BlockPos box = SetUps.posto(Allestimenti.nome(c, "urna"));
				if (action.equals("spoglio")) {
					comincia(p, c);
				} else if (action.equals("vigila")) {
					vigila(p, c);
				} else if (box != null && box.distToCenterSqr(p.getX(), p.getY(), p.getZ()) < 400 && fuori(p, action)) {
					return;
				} else if (box != null && box.distToCenterSqr(p.getX(), p.getY(), p.getZ()) < 400 && colonna(p, c, action)) {
					return;
				} else if (box != null && box.distToCenterSqr(p.getX(), p.getY(), p.getZ()) < 400) {
					Municipio.vota(p.level(), p, c, action.equals("bianca") ? Municipio.BIANCA : action.length() == 1 ? action.charAt(0) - '0' : 99);
				}
			}
		});
		Pagine.register("scrutinio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Scrutinio s = AL_TAVOLO.get(p.getUUID());
				return s == null ? null : s.pagina();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				scrutinio(p, about, action);
			}
		});
		Pagine.register("vigilanza", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Vigilanza v = VIGILA.get(p.getUUID());
				return v == null ? null : v.pagina();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Vigilanza v = VIGILA.get(p.getUUID());
				if (v == null) {
					return;
				}
				if (!action.equals("fine")) {
					VIGILA.put(p.getUUID(), v.risponde(action));
				} else if (v.finita()) {
					VIGILA.remove(p.getUUID());
					long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
					VISTI.put(p.getUUID() + "/" + about, day);
					Profile now = FactionsFeature.profile(p).withReputation(Profile.CITY, v.giuste());
					FactionsFeature.setProfile(p, v.giuste() == Vigilanza.QUANTI ? now.withReputation(Profile.JUSTICE, 1) : now);
				}
			}
		});
		Pagine.register("spoglio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (!Comuni.IDS.contains(about)) {
					return null;
				}
				long clock = p.level().getServer().overworld().getOverworldClockTime();
				StatoProvincia.Paese town = ProvinciaServer.today(p.level().getServer()).paesi.get(about);
				Spoglio now = Spoglio.di(town, Comuni.of(about), CityCalendar.day(clock), CityCalendar.hour(clock));
				return now == null ? null : now.pagina(Comuni.of(about), town);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		Pagine.register("offerta", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Corsa k = Comuni.IDS.contains(about) ? Politica.mia(ProvinciaServer.today(p.level().getServer()), Comuni.of(about), p) : null;
				return k == null || !k.offerto || k.offerta != 0 ? null : offerta();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Comuni.IDS.contains(about)) {
					risponde(p, Comuni.of(about), action);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			AL_TAVOLO.clear();
			NOMI.clear();
			VIGILA.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 100 == 61) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ the ballot

	private static Pagina scheda(ServerPlayer p, Comuni.Profilo c) {
		StatoProvincia.Paese town = ProvinciaServer.today(p.level().getServer()).paesi.get(c.id());
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (VotoEsterno.oggi(day)) {
			return schedaFuori(c, day, hour, ha_votato(p, day));
		}
		boolean lists = Municipio.votato(p, c, day) && town.attesa != day && PIEGATE.getOrDefault(p.getUUID() + "/" + c.id(), -1) != day && hour < Municipio.SEGGI_A;
		if (lists) { // the vote for the mayor is given: there is still the other column
			Pagina.Penna w = new Pagina.Penna();
			w.titolo(Component.translatable(K + "scheda.titolo", c.nome()));
			w.buono(Component.translatable(K + "scheda.votato"));
			NOMI.getOrDefault(p.getUUID(), Nomi.VUOTA).pagina(w, c, town.mandato + 1, town.aspiranti);
			return w.pagina("scheda");
		}
		return scheda(c, town, day, hour, p.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO).residenza().equals(c.id()), Municipio.votato(p, c, day), PAGATI.getOrDefault(p.getUUID() + "/" + c.id(), -1) == day);
	}

	/** The sheet at the polling station. Pure. */
	static Pagina scheda(Comuni.Profilo c, StatoProvincia.Paese town, long day, double hour, boolean resident, boolean voted, boolean counted) {
		String k = K + "scheda.";
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(k + "titolo", c.nome()));
		boolean open = Fase.di(town, c, day) == Fase.VOTO && hour >= Municipio.SEGGI_DA && hour < Municipio.SEGGI_A;
		if (!open) {
			w.testo(Component.translatable(k + "chiuso"));
			if (hour >= Municipio.SEGGI_A && !counted) {
				w.testo(Component.translatable(k + "scrutatore", Money.format(Scrutinio.COMPENSO)));
				w.tasto(Component.translatable(k + "tasto.scrutatore"), "scheda:spoglio");
			}
		} else if (!resident) {
			w.testo(Component.translatable(k + "non_qui", c.nome()));
		} else if (voted) {
			w.buono(Component.translatable(k + "votato"));
		} else {
			w.piccolo(Component.translatable(k + "matita"));
			for (Elezioni.Candidato q : PaginaPolitica.inCorsa(c, town, day)) {
				w.tasto(Component.literal(q.persona().intero() + " · «" + Elezioni.lista(c, town, q).nome() + "»"), "scheda:" + q.indice());
			}
			w.tasto(Component.translatable(k + "bianca"), "scheda:bianca");
			w.piccolo(Component.translatable(k + "segreto"));
		}
		if (open && hour >= VIGILA_DA && hour < VIGILA_A) {
			w.riga();
			w.piccolo(Component.translatable(k + "rappresentante"));
			w.tasto(Component.translatable(k + "tasto.rappresentante"), "scheda:vigila");
		}
		return w.pagina("scheda");
	}

	/** The ballot of a vote from outside [PE-40]. Pure. */
	static Pagina schedaFuori(Comuni.Profilo c, long day, double hour, boolean voted) {
		String k = "trapani_mafia.fuori.";
		Pagina.Penna w = new Pagina.Penna();
		VotoEsterno.Tipo what = VotoEsterno.tipo(day);
		w.titolo(Component.translatable(k + "titolo." + what.key()));
		w.piccolo(Component.translatable(k + "seggio", c.nome()));
		if (what == VotoEsterno.Tipo.REFERENDUM) {
			w.testo(Component.translatable(k + "volete", Component.translatable(k + "quesito." + VotoEsterno.quesito(day))));
			w.piccolo(Component.translatable(k + "quorum"));
		}
		if (hour < Municipio.SEGGI_DA || hour >= Municipio.SEGGI_A) {
			w.testo(Component.translatable(K + "scheda.chiuso"));
		} else if (voted) {
			w.buono(Component.translatable(k + "votato"));
		} else {
			if (what == VotoEsterno.Tipo.REFERENDUM) {
				w.tasto(Component.translatable(k + "si"), "scheda:f0");
				w.tasto(Component.translatable(k + "no"), "scheda:f1");
			} else {
				for (int n = 0; n < VotoEsterno.LISTE.size(); n++) {
					w.tasto(Component.literal("«" + VotoEsterno.LISTE.get(n) + "»"), "scheda:f" + n);
				}
			}
			w.tasto(Component.translatable(K + "scheda.bianca"), "scheda:fb");
			w.piccolo(Component.translatable(K + "scheda.segreto"));
		}
		return w.pagina("scheda");
	}

	private static boolean ha_votato(ServerPlayer p, long day) {
		VotoEsterno.Dati d = ProvinciaServer.today(p.level().getServer()).fuori;
		return d.giorno == day && d.voti.stream().anyMatch(v -> v.startsWith(p.getUUID() + "/"));
	}

	/** A vote from outside in the box: whoever is resident in any comune. @return whether it was one */
	private static boolean fuori(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!VotoEsterno.oggi(day) || action.length() != 2 || action.charAt(0) != 'f') {
			return false;
		}
		int most = VotoEsterno.tipo(day) == VotoEsterno.Tipo.REFERENDUM ? 2 : VotoEsterno.LISTE.size();
		char what = action.charAt(1);
		if (hour < Municipio.SEGGI_DA || hour >= Municipio.SEGGI_A || ha_votato(p, day) || what != 'b' && (what < '0' || what >= '0' + most)) {
			return true;
		}
		StatoProvincia s = ProvinciaServer.today(server);
		if (s.fuori.giorno != day) {
			s.fuori.giorno = day;
			s.fuori.voti.clear();
		}
		s.fuori.voti.add(p.getUUID() + "/" + what);
		ProvinciaServer.save(server);
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1, 0.8f);
		return true;
	}

	/** Something written in the column of the council. @return whether it was that */
	private static boolean colonna(ServerPlayer p, Comuni.Profilo c, String action) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		StatoProvincia.Paese town = s.paesi.get(c.id());
		if (!Municipio.votato(p, c, day) || PIEGATE.getOrDefault(p.getUUID() + "/" + c.id(), -1) == day) {
			return false;
		}
		Nomi now = NOMI.getOrDefault(p.getUUID(), Nomi.VUOTA).dice(c, town.mandato + 1, town.aspiranti, action);
		if (!now.chiusa()) {
			NOMI.put(p.getUUID(), now);
			return true;
		}
		NOMI.remove(p.getUUID());
		PIEGATE.put(p.getUUID() + "/" + c.id(), day);
		java.util.List<Nomi.Nome> all = now.lista() < 0 ? java.util.List.of() : Nomi.candidati(c, town.mandato + 1, now.lista(), town.aspiranti);
		for (int k : now.scelti()) { // the name of another player counts as one more; of whom it was written by, nothing is kept
			town.aspiranti.stream().filter(a -> a.chi.equals(all.get(k).chi())).forEach(a -> a.preferenze++);
		}
		ProvinciaServer.save(p.level().getServer());
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1, 0.9f);
		return true;
	}

	/** To look on for a list, once a day of vote [PE-18]. */
	private static void vigila(ServerPlayer p, Comuni.Profilo c) {
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (Fase.di(ProvinciaServer.today(p.level().getServer()).paesi.get(c.id()), c, day) != Fase.VOTO || hour < VIGILA_DA || hour >= VIGILA_A || VISTI.getOrDefault(p.getUUID() + "/" + c.id(), -1) == day) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.vigilanza.non_ora"));
			return;
		}
		VIGILA.putIfAbsent(p.getUUID(), Vigilanza.nuova(p.getUUID().getLeastSignificantBits() ^ day * 17));
		Pagine.apri(p, "vigilanza:" + c.id());
	}

	public static boolean urna(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		if (c == null) {
			return false;
		}
		Pagine.mostra(p, "scheda:" + c.id());
		return true;
	}

	/** The board in the square: how the count goes, or how it went. */
	public static boolean tabellone(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		if (c == null) {
			return false;
		}
		long clock = city.getServer().overworld().getOverworldClockTime();
		boolean counting = Spoglio.di(ProvinciaServer.today(city.getServer()).paesi.get(c.id()), c, CityCalendar.day(clock), CityCalendar.hour(clock)) != null;
		Pagine.mostra(p, (counting ? "spoglio:" : "politica:") + c.id());
		return true;
	}

	// ------------------------------------------------------------------ the count

	private static void comincia(ServerPlayer p, Comuni.Profilo c) {
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		StatoProvincia.Paese town = ProvinciaServer.today(p.level().getServer()).paesi.get(c.id());
		if (Fase.di(town, c, day) != Fase.VOTO || CityCalendar.hour(clock) < Municipio.SEGGI_A || PAGATI.getOrDefault(p.getUUID() + "/" + c.id(), -1) == day) {
			return;
		}
		if (Politica.mia(ProvinciaServer.today(p.level().getServer()), c, p) != null) {
			p.sendSystemMessage(Component.translatable(K + "candidato_no").withStyle(ChatFormatting.GRAY)); // who stands does not count
			return;
		}
		AL_TAVOLO.put(p.getUUID(), Scrutinio.nuovo(p.getUUID().getLeastSignificantBits() ^ day * 13));
		Pagine.apri(p, "scrutinio:" + c.id());
	}

	private static void scrutinio(ServerPlayer p, String about, String action) {
		Scrutinio s = AL_TAVOLO.get(p.getUUID());
		if (s == null) {
			return;
		}
		if (action.equals("fine")) {
			if (s.finito()) {
				AL_TAVOLO.remove(p.getUUID());
				long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
				Long paid = PAGATI.put(p.getUUID() + "/" + about, day);
				if (paid == null || paid != day) {
					EconomyService.earn(p, Scrutinio.COMPENSO, false, "trapani_mafia.ledger.scrutatore", "");
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
				}
			}
			return;
		}
		AL_TAVOLO.put(p.getUUID(), s.dice(action));
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.7f, 1);
	}

	// ------------------------------------------------------------------ who keeps the peace

	/** An officer before the school of a town that votes [PE-41]: outside, some steps from the door; nobody with a weapon goes where one votes. */
	private static void guardia(ServerLevel city, StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			if (!VotoEsterno.oggi(day) && Fase.di(s.paesi.get(c.id()), c, day) != Fase.VOTO) {
				continue;
			}
			BlockPos box = SetUps.posto(Allestimenti.nome(c, "urna"));
			if (box == null) {
				continue;
			}
			int[] at = Oratorio.accanto(box.getX(), box.getZ(), CityHash.mix(c.istat().hashCode()), 8);
			var e = it.trapanimafia.realestate.InServizio.tiene(city, "seggio/" + c.id(), at[0], at[1], it.trapanimafia.residents.model.Abito.POLIZIA, null, r -> r.identity().age() >= 25 && r.identity().age() <= 55);
			if (e != null) {
				SindacoInGiro.ruolo(e.residentId(), "trapani_mafia.ruolo.seggio", day);
			}
		}
	}

	// ------------------------------------------------------------------ who goes, and when

	/** Of ten grown people six or seven go, most of them before lunch; at night some wait for the numbers in the square. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		StatoProvincia s = CityCalendar.weekday(day) != 6 && !VotoEsterno.oggi(day) || hour < Municipio.SEGGI_DA || r.identity().age() < 18 ? null : ProvinciaServer.seen;
		Comuni.Profilo c = s == null ? null : Politica.comune(r);
		boolean outside = VotoEsterno.oggi(day);
		if (c == null || !outside && Fase.di(s.paesi.get(c.id()), c, day) != Fase.VOTO) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		if (outside && (Math.floorMod(h >>> 40, 100L) >= 60 || hour >= Spoglio.DALLE)) { // fewer go, and nobody waits in the square
			return null;
		}
		if (hour >= Spoglio.DALLE + 0.1) {
			BlockPos board = Math.floorMod(h >>> 30, 100L) < 9 ? SetUps.posto(Allestimenti.nome(c, "spoglio")) : null;
			if (board == null || hour > Spoglio.ALLE || Math.hypot(r.home().doorX() - board.getX(), r.home().doorZ() - board.getZ()) > 900) {
				return null;
			}
			int[] at = Oratorio.accanto(board.getX(), board.getZ(), h, 3 + (int) Math.floorMod(h >>> 7, 4L));
			return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
		}
		if (Math.floorMod(h, 100L) >= 63 || hour >= Municipio.SEGGI_A) {
			return null;
		}
		double mine = ora(h);
		BlockPos box = hour < mine || hour >= mine + 0.35 ? null : SetUps.posto(Allestimenti.nome(c, "urna"));
		if (box == null || Math.hypot(r.home().doorX() - box.getX(), r.home().doorZ() - box.getZ()) > 1_400) {
			return null;
		}
		int[] at = Oratorio.accanto(box.getX(), box.getZ(), h >>> 11, 2 + (int) Math.floorMod(h >>> 17, 3L));
		return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	/** At what hour somebody votes: few at seven, most between ten and one, some again before supper. */
	static double ora(long h) {
		long when = Math.floorMod(h >>> 8, 100L);
		double inside = Math.floorMod(h >>> 20, 1_000L) / 1_000.0;
		return when < 12 ? 7 + inside * 3 : when < 58 ? 10 + inside * 3 : when < 72 ? 13 + inside * 4 : 17 + inside * 4.5;
	}

	// ------------------------------------------------------------------ the parcel of votes

	private static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		StatoProvincia s = ProvinciaServer.seen == null ? null : ProvinciaServer.today(server); // something is written in it: never in a copy
		if (s != null && hour >= Municipio.SEGGI_DA && hour < Municipio.SEGGI_A) {
			guardia(city, s, day);
		}
		if (s == null || hour < 9) {
			return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			for (Map.Entry<String, StatoProvincia.Paese> e : s.paesi.entrySet()) {
				Corsa k = e.getValue().corse.isEmpty() ? null : Politica.mia(s, Comuni.of(e.getKey()), p);
				if (k == null || !k.ammessa || k.decaduta) {
					continue;
				}
				Comuni.Profilo c = Comuni.of(e.getKey());
				long left = Fase.voto(e.getValue(), c, day) - day;
				if (!k.offerto && left == OFFERTA && Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day), 2L) == 0) {
					k.offerto = true;
					ProvinciaServer.save(server);
					PhoneService.notify(p, Component.translatable(K + "sconosciuto"), "sconosciuto", Component.translatable(K + "sms"));
				} else if (k.offerta == 3 && left <= OFFERTA - 1) { // it comes out the day after: it always does
					k.decaduta = true;
					e.getValue().notteDi = Long.MIN_VALUE; // the votes of today are counted without them
					ProvinciaServer.save(server);
					JusticeService.report(p, CrimeKind.CORRUZIONE.id(), 3, 2, false);
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -20));
					s.nota(day, c.id(), "voto_di_scambio", k.nome);
					PhoneService.notify(p, Component.translatable(K + "procura"), "procura", Component.translatable(K + "sms_indagine"));
					return;
				}
			}
		}
	}

	static Pagina offerta() {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(K + "offerta.titolo"));
		w.testo(Component.translatable(K + "offerta.testo"));
		w.avviso(Component.translatable(K + "offerta.reato"));
		for (String a : new String[] {"denuncia", "rifiuta", "accetta"}) {
			w.tasto(Component.translatable(K + "offerta." + a), "offerta:" + a);
		}
		return w.pagina("offerta");
	}

	private static void risponde(ServerPlayer p, Comuni.Profilo c, String what) {
		MinecraftServer server = p.level().getServer();
		Corsa k = Politica.mia(ProvinciaServer.today(server), c, p);
		if (k == null || !k.offerto || k.offerta != 0) {
			return;
		}
		k.offerta = what.equals("denuncia") ? 1 : what.equals("rifiuta") ? 2 : what.equals("accetta") ? 3 : 0;
		if (k.offerta == 0) {
			return;
		}
		if (k.offerta == 1) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 6).withReputation(Profile.JUSTICE, 6));
			ProvinciaServer.today(server).nota(CityCalendar.day(server.overworld().getOverworldClockTime()), c.id(), "voto_denunciato", k.nome);
		}
		ProvinciaServer.save(server);
		p.sendSystemMessage(Component.translatable(K + "offerta.dopo." + what).withStyle(k.offerta == 1 ? ChatFormatting.GREEN : k.offerta == 2 ? ChatFormatting.GRAY : ChatFormatting.RED));
	}
}
