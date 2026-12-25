package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Oratorio;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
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
import java.util.concurrent.ConcurrentHashMap;

/**
 * A player in politics (phase 24): to stand for mayor of any comune one lives in, the signatures in the square, the posters on the boards, from door to door, the platform, the debate, the silence of the
 * day before. A vote is asked for, never bought: the game has no way to. Server thread.
 */
public final class Politica implements DialogueOptions.Provider {
	private static final String K = PaginaPolitica.K;
	/** What the posters of a board and an evening on the platform cost, in cents. */
	static final long MANIFESTI = 2_500, PALCO = 6_000;
	/** The most signatures one collects in a day, and how near the table one has to be. */
	private static final int FIRME_AL_GIORNO = 9;
	private static final double AL_BANCHETTO = 6;
	private static final Map<UUID, Comizio> SUL_PALCO = new HashMap<>();
	/** Which rally or debate that is. */
	private static final Map<UUID, String> QUANDO = new HashMap<>();
	/** The comune of a home, by its door. */
	private static final Map<Long, String> CASE = new ConcurrentHashMap<>();

	private Politica() {
	}

	public static void register() {
		DialogueOptions.register(new Politica());
		VotoTraffico.register();
		it.trapanimafia.usi.Usi.on(Politica::tabellone, "tabellone_elettorale");
		it.trapanimafia.usi.Usi.on(Politica::leggio, "leggio_comizio");
		it.trapanimafia.usi.Usi.on(Politica::albo, "albo_pretorio", "banchetto_firme");
		SetUps.register((day, x0, z0, side) -> intorno(day, x0, z0, side));
		Programme.register(Politica::folla);
		Paesani.register(Politica::folla);
		Pagine.register("politica", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (!Comuni.IDS.contains(about)) {
					return null;
				}
				long clock = p.level().getServer().overworld().getOverworldClockTime();
				return PaginaPolitica.di(ProvinciaServer.today(p.level().getServer()), Comuni.of(about), io(p, about), CityCalendar.day(clock), CityCalendar.hour(clock));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Comuni.IDS.contains(about)) {
					Politica.tasto(p, Comuni.of(about), action.split(":"));
				}
			}
		});
		Pagine.register("comizio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Comizio c = SUL_PALCO.get(p.getUUID());
				return c == null ? null : c.pagina();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				parla(p, action);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			SUL_PALCO.clear();
			QUANDO.clear();
			CASE.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
	}

	private static PaginaPolitica.Io io(ServerPlayer p, String comune) {
		return new PaginaPolitica.Io(p.getUUID().toString(), p.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO).residenza().equals(comune), JusticeFeature.data(p).convictions() > 0 || !FactionsFeature.profile(p).faction().isEmpty(),
				ProvinciaServer.today(p.level().getServer()).paesi.get(comune).esclusi.getOrDefault(p.getUUID().toString(), Long.MIN_VALUE) >= CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()));
	}

	static Corsa mia(StatoProvincia s, Comuni.Profilo c, ServerPlayer p) {
		return s.paesi.get(c.id()).corse.stream().filter(k -> k.chi.equals(p.getUUID().toString())).findFirst().orElse(null);
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void tasto(ServerPlayer p, Comuni.Profilo c, String[] w) {
		MinecraftServer server = p.level().getServer();
		StatoProvincia s = ProvinciaServer.today(server);
		StatoProvincia.Paese town = s.paesi.get(c.id());
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Fase f = Fase.di(town, c, day);
		Corsa k = mia(s, c, p);
		if (Scrivania.cittadino(p, s, c, w, day)) {
			ProvinciaServer.save(server);
			return;
		}
		if (w[0].equals("mandato")) {
			Pagine.apri(p, "mandato:" + c.id());
			return;
		}
		if (k == null) {
			PaginaPolitica.Io me = io(p, c.id());
			boolean twice = town.giocatore != null && town.giocatore.chi.equals(me.chi()) && town.giocatore.mandati >= Regole.get().mandati();
			if (w[0].equals("candidati") && (f == Fase.NIENTE || f == Fase.DEPOSITO) && me.residente() && !me.condannato() && !me.escluso() && !twice && town.corse.size() < Corsa.NOMI.size()) {
				k = Corsa.nuova(me.chi(), p.getGameProfile().name(), (FactionsFeature.profile(p).rep(Profile.CITY) + 20) / 120.0);
				Corsa made = k;
				while (town.corse.stream().anyMatch(o -> o.lista == made.lista)) {
					k.lista++;
				}
				if (town.giocatore != null && town.giocatore.chi.equals(me.chi())) {
					Map<Problema, Double> now = new java.util.EnumMap<>(Problema.class);
					for (Problema q : Problema.values()) {
						now.put(q, town.indice(q));
					}
					k.memoria = town.giocatore.bilancio(now) + (town.consenso - 50) / 5;
				}
				town.corse.add(k);
				ProvinciaServer.save(server);
				SetUps.again(); // the table of the signatures, today
				dice(p, ChatFormatting.GREEN, "msg.candidato", c.nome(), Regole.get().firme(c));
			}
			return;
		}
		if (k.decaduta) {
			return;
		}
		if (w[0].equals("offerta") && k.offerto && k.offerta == 0) {
			Pagine.apri(p, "offerta:" + c.id());
			return;
		}
		boolean before = !k.ammessa;
		switch (w[0]) {
			case "nome" -> {
				if (before) {
					Corsa me = k;
					do {
						k.lista = (k.lista + 1) % Corsa.NOMI.size();
					} while (town.corse.stream().anyMatch(o -> o != me && o.lista == me.lista));
				}
			}
			case "genere" -> k.sindaca = before ? !k.sindaca : k.sindaca;
			case "promessa" -> {
				for (Problema q : Problema.values()) {
					if (before && w.length > 1 && PaginaPolitica.key(q).equals(w[1]) && !k.promesse.remove(q) && k.promesse.size() < Regole.get().promesse()) {
						k.promesse.add(q);
					}
				}
			}
			case "ritira" -> {
				if (before) {
					town.corse.remove(k);
					SetUps.again();
				}
			}
			case "palco" -> {
				long evening = PaginaPolitica.serata(town, c, day, hour);
				if (f == Fase.CAMPAGNA && evening >= 0 && k.comizio < day && k.comiziFatti < Regole.get().comizi() && spende(p, k, c, PALCO, "trapani_mafia.ledger.comizio")) {
					k.comizio = evening;
					dice(p, ChatFormatting.GREEN, k.comizio == day ? "palco_oggi" : "palco_domani");
				}
			}
			case "radio" -> {
				if (f == Fase.CAMPAGNA && k.confronto == 0 && Fase.voto(town, c, day) - day <= 3 && hour >= 18 && hour < 21.5) {
					sale(p, "radio/" + day, Comizio.nuovo(c, CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day) >>> 20, k, true));
					Pagine.apri(p, "comizio:" + c.id());
				}
			}
			case "alleanza" -> {
				for (Elezioni.Candidato o : Elezioni.candidati(c, town)) {
					if (f == Fase.CAMPAGNA && town.attesa >= day && w.length > 1 && w[1].equals(String.valueOf(o.indice())) && PaginaPolitica.inCorsa(c, town, day).stream().noneMatch(q -> q.indice() == o.indice())) {
						// one agrees on what is to be done, not on seats: they come if what they care about most is on the leaflet
						if (k.promesse.contains(o.programma().getFirst())) {
							k.alleati.add(o.indice());
							dice(p, ChatFormatting.GREEN, "msg.alleato", o.persona().intero(), Component.translatable(K + "promessa." + PaginaPolitica.key(o.programma().getFirst())));
						} else {
							dice(p, ChatFormatting.GRAY, "msg.non_alleato", o.persona().intero(), Component.translatable(K + "promessa." + PaginaPolitica.key(o.programma().getFirst())));
						}
					}
				}
			}
			default -> {
				return;
			}
		}
		ProvinciaServer.save(server);
	}

	/** Money of the campaign: from one's own pocket, up to the ceiling. */
	private static boolean spende(ServerPlayer p, Corsa k, Comuni.Profilo c, long cents, String why) {
		if (k.spesa + cents > Regole.get().tetto(c)) {
			dice(p, ChatFormatting.GOLD, "msg.tetto", Money.format(Regole.get().tetto(c)));
			return false;
		}
		if (!EconomyService.pay(p, cents, why, c.nome())) {
			return false;
		}
		k.spesa += cents;
		return true;
	}

	/** The day before the vote one is quiet: who is not is fined, and people do not like it. */
	private static boolean zitto(ServerPlayer p, Corsa k, Fase f) {
		if (f != Fase.SILENZIO && f != Fase.VOTO) {
			return false;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		if (k.multata == day) { // told already: a gesture held down is one gesture [NC3-307]
			return true;
		}
		k.multata = day;
		k.multe++;
		EconomyService.pay(p, Regole.get().multa(), "trapani_mafia.ledger.silenzio", "");
		dice(p, ChatFormatting.RED, "msg.silenzio", Money.format(Regole.get().multa()));
		ProvinciaServer.save(p.level().getServer());
		return true;
	}

	// ------------------------------------------------------------------ what stands in the squares

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		Comuni.Profilo c = Comuni.at(x0 + side / 2.0, z0 + side / 2.0);
		if (c == null) {
			return List.of();
		}
		StatoProvincia s = ProvinciaServer.seen;
		List<SetUps.SetUp> all = s == null || s.giorno < day ? null : Allestimenti.di(s, c, day, Municipio.sede(c.id()));
		if (all == null) {
			return null; // not known yet: an empty list would be believed until midnight [NC3-304]
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (SetUps.SetUp u : all) {
			if (u.x() >= x0 && u.x() < x0 + side && u.z() >= z0 && u.z() < z0 + side) {
				out.add(u);
			}
		}
		return out;
	}

	/** A board for the posters: who stands puts up their own, in their own space. */
	public static boolean tabellone(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		if (c == null) {
			return false;
		}
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		StatoProvincia.Paese town = s.paesi.get(c.id());
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		Fase f = Fase.di(town, c, day);
		Corsa k = mia(s, c, p);
		if (k == null || !k.ammessa || k.decaduta || f == Fase.SILENZIO || f == Fase.VOTO) { // in the days of silence one only reads
			Pagine.mostra(p, "politica:" + c.id());
			return true;
		}
		int which = -1;
		for (int n = 0; n < Corsa.TABELLONI; n++) {
			BlockPos at = SetUps.posto(Allestimenti.nome(c, "tabellone/" + n));
			which = at != null && at.distManhattan(pos) < 6 ? n : which;
		}
		if (which < 0 || k.tabelloni.contains(which)) {
			p.sendOverlayMessage(Component.translatable(K + "msg.gia_attaccato"));
			return true;
		}
		if (f == Fase.CAMPAGNA && spende(p, k, c, MANIFESTI, "trapani_mafia.ledger.manifesti")) {
			k.tabelloni.add(which);
			city.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 1, 0.8f);
			p.sendOverlayMessage(Component.translatable(K + "msg.manifesto", k.tabelloni.size(), Corsa.TABELLONI));
			ProvinciaServer.save(city.getServer());
		}
		return true;
	}

	/** The notice board of the Comune, and the table of the signatures: the sheet of the elections. */
	public static boolean albo(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		if (c != null) {
			Pagine.mostra(p, "politica:" + c.id());
		}
		return c != null;
	}

	/** The lectern: on the evening one has booked it. */
	public static boolean leggio(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		StatoProvincia s = c == null ? null : ProvinciaServer.today(city.getServer());
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Corsa k = s == null ? null : mia(s, c, p);
		if (k == null || k.comizio != day || hour < Allestimenti.PALCO_DA || hour >= Allestimenti.PALCO_A) {
			p.sendOverlayMessage(Component.translatable(K + (k != null && k.comizio == day ? "msg.palco_ora" : "msg.palco_altri")));
			return true;
		}
		sale(p, "palco/" + day, Comizio.nuovo(c, CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 7) >>> 20, k, false));
		Pagine.mostra(p, "comizio:" + c.id());
		return true;
	}

	/** Goes up to speak: who had already begun goes on from there, one does not start again because it went badly [NC3-315]. */
	private static void sale(ServerPlayer p, String when, Comizio fresh) {
		Comizio begun = SUL_PALCO.get(p.getUUID());
		if (begun == null || begun.finito() || !when.equals(QUANDO.get(p.getUUID()))) {
			SUL_PALCO.put(p.getUUID(), fresh);
			QUANDO.put(p.getUUID(), when);
		}
	}

	private static void parla(ServerPlayer p, String action) {
		Comizio c = SUL_PALCO.get(p.getUUID());
		if (c == null) {
			return;
		}
		Comizio next = c.risponde(action);
		if (action.equals("fine") && c.finito()) {
			SUL_PALCO.remove(p.getUUID());
			return;
		}
		SUL_PALCO.put(p.getUUID(), next);
		if (next.numero() > c.numero()) {
			boolean good = next.punti() - c.punti() >= 3;
			p.level().playSound(null, p.blockPosition(), good ? SoundEvents.VILLAGER_CELEBRATE : next.punti() == c.punti() ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.4f, 0.9f);
		}
		if (next.finito() && !c.finito()) {
			MinecraftServer server = p.level().getServer();
			Corsa k = mia(ProvinciaServer.today(server), Comuni.of(next.comune()), p);
			if (k != null) {
				if (next.radio()) {
					k.confronto = Math.max(0.5, next.valore());
				} else {
					k.comizi += next.valore();
					k.comiziFatti++;
					k.comizio = -1;
				}
				ProvinciaServer.save(server);
			}
		}
	}

	// ------------------------------------------------------------------ the people

	/** The evenings of the campaign: who stops to listen before the platform. */
	private static Programme.Duty folla(Resident r, long day, double hour) {
		if (hour < Allestimenti.PALCO_DA + 0.3 || hour >= Allestimenti.PALCO_A - 0.3 || r.identity().age() < 16 || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 101), 100L) >= 11) {
			return null;
		}
		StatoProvincia s = ProvinciaServer.seen;
		Comuni.Profilo c = s == null ? null : comune(r);
		if (c == null || Fase.di(s.paesi.get(c.id()), c, day) != Fase.CAMPAGNA) {
			return null;
		}
		BlockPos stage = SetUps.posto(Allestimenti.nome(c, "palco"));
		if (stage == null || Math.hypot(r.home().doorX() - stage.getX(), r.home().doorZ() - stage.getZ()) > 900) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits());
		int[] at = Oratorio.accanto(stage.getX(), stage.getZ(), h, 4 + (int) Math.floorMod(h >>> 7, 5L));
		return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	/** The comune somebody lives in. */
	static Comuni.Profilo comune(Resident r) {
		String id = CASE.computeIfAbsent((long) r.home().doorX() << 32 | r.home().doorZ() & 0xFFFFFFFFL, k -> {
			Comuni.Profilo c = Comuni.at(r.home().doorX(), r.home().doorZ());
			return c == null ? "" : c.id();
		});
		return id.isEmpty() ? null : Comuni.of(id);
	}

	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null || city.players().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
			if (c == null) {
				continue;
			}
			StatoProvincia.Paese town = s.paesi.get(c.id());
			Fase f = Fase.di(town, c, day);
			Corsa k = mia(s, c, p);
			if (f == Fase.DEPOSITO && k != null && hour >= Allestimenti.FIRME_DA && hour < Allestimenti.FIRME_A) {
				firme(city, p, c, k, day);
			}
			if (f == Fase.CAMPAGNA && hour >= Allestimenti.PALCO_DA + 0.4 && hour < Allestimenti.PALCO_A - 0.4 && town.corse.stream().noneMatch(o -> o.comizio == day)) {
				altri(city, c, town, day);
			}
		}
	}

	/** Who stands by the table: now and then somebody stops and signs. */
	private static void firme(ServerLevel city, ServerPlayer p, Comuni.Profilo c, Corsa k, long day) {
		BlockPos at = SetUps.posto(Allestimenti.nome(c, "firme"));
		if (at == null || at.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > AL_BANCHETTO * AL_BANCHETTO || k.giornoFirme == day && k.firmeOggi >= FIRME_AL_GIORNO) {
			return;
		}
		if (city.getRandom().nextDouble() < 0.06 + 0.12 * k.stima + (k.completa() ? 0.05 : 0)) {
			firma(city, p, c, k, day);
		}
	}

	private static void firma(ServerLevel city, ServerPlayer p, Comuni.Profilo c, Corsa k, long day) {
		k.firme++;
		k.firmeOggi = k.giornoFirme == day ? k.firmeOggi + 1 : 1;
		k.giornoFirme = day;
		city.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.7f, 1.1f);
		p.sendOverlayMessage(Component.translatable(K + "msg.firma", k.firme, Regole.get().firme(c)));
		ProvinciaServer.save(city.getServer());
	}

	/** On the evenings no player has the platform, one of the others speaks: each in turn. */
	private static void altri(ServerLevel city, Comuni.Profilo c, StatoProvincia.Paese town, long day) {
		BlockPos stage = SetUps.posto(Allestimenti.nome(c, "palco"));
		if (stage == null) {
			return;
		}
		List<Elezioni.Candidato> run = PaginaPolitica.inCorsa(c, town, day).stream().filter(k -> k.indice() < it.trapanimafia.provincia.Amministrazione.quanteListe(c)).toList();
		if (run.isEmpty()) {
			return;
		}
		CittadinoEntity e = InServizio.tiene(city, "comizio/" + c.id(), stage.getX(), stage.getZ(), null, null);
		if (e != null) {
			CitizenAccessories.part(e, null, null, null, null, city.getGameTime() / 40 % 5 < 3 ? Gesto.INDICA : Gesto.MANO_A_CARCIOFO);
		}
		if (city.getGameTime() / 40 % 8 == 0) {
			Elezioni.Candidato k = run.get((int) Math.floorMod(day, (long) run.size()));
			Component line = Component.translatable("trapani_mafia.elezioni.slogan." + PaginaPolitica.key(k.programma().get((int) (city.getGameTime() / 320 % k.programma().size()))) + "." + k.persona().eta() % 3);
			city.players().stream().filter(q -> stage.distToCenterSqr(q.getX(), q.getY(), q.getZ()) < 900).forEach(q -> q.sendOverlayMessage(Component.literal(k.persona().intero() + ": ").append(line)));
			city.playSound(null, stage, SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 1.2f, 0.7f);
		}
	}

	// ------------------------------------------------------------------ from door to door

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Comuni.Profilo c = r.identity().age() < 18 || ProvinciaServer.seen == null ? null : comune(r);
		Corsa k = c == null ? null : mia(ProvinciaServer.seen, c, p);
		if (k == null || k.chiesti.contains(r.id() + "/" + k.ammessa) || k.decaduta) {
			return;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		Fase f = Fase.di(ProvinciaServer.seen.paesi.get(c.id()), c, day);
		if (f == Fase.DEPOSITO && !k.ammessa) {
			out.add(new DialogueOptions.Option("politica_firma", Component.translatable(K + "opzione.firma"), 24));
		} else if ((f == Fase.CAMPAGNA || f == Fase.SILENZIO || f == Fase.VOTO) && k.ammessa) {
			out.add(new DialogueOptions.Option("politica_voto", Component.translatable(K + "opzione.voto"), 24));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("politica_firma") && !id.equals("politica_voto")) {
			return null;
		}
		ServerLevel city = p.level();
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		Comuni.Profilo c = comune(r);
		Corsa k = c == null ? null : mia(s, c, p);
		if (k == null || k.decaduta || !k.chiesti.add(r.id() + "/" + k.ammessa)) {
			return null;
		}
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		Fase f = Fase.di(s.paesi.get(c.id()), c, day);
		long h = Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day), 100L);
		int liking = r.relation(p.getUUID()).affinity;
		if (id.equals("politica_firma")) {
			boolean signs = liking >= 8 || h < 30 + 35 * k.stima + liking;
			if (signs) {
				firma(city, p, c, k, day);
			} else {
				ProvinciaServer.save(city.getServer());
			}
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, signs ? "politica_firma_si" : "politica_firma_no", null).orElse(null));
		}
		if (zitto(p, k, f)) {
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "politica_silenzio", null).orElse(null));
		}
		if (k.giornoPorte != day) {
			k.giornoPorte = day;
			k.porteOggi = 0;
		}
		if (k.porteOggi >= Regole.get().visite()) {
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "politica_stanco", null).orElse(null));
		}
		k.porteOggi++;
		// what each cares about: what weighs in the town, and something of their own
		Problema mine = Problema.values()[(int) Math.floorMod(CityHash.mix(r.id().getMostSignificantBits()), (long) Problema.values().length)];
		boolean heard = k.promesse.contains(mine);
		if (heard || liking >= 5) {
			k.porte++;
		}
		r.relation(p.getUUID()).changeAffinity(1);
		ResidentsFeature.markDirty();
		ProvinciaServer.save(city.getServer());
		p.sendOverlayMessage(Component.translatable(K + "msg.porta", k.porteOggi, Regole.get().visite()));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, heard ? "politica_promessa_" + PaginaPolitica.key(mine) : liking >= 5 ? "politica_simpatia" : "politica_scettico", null).orElse(null));
	}
}
