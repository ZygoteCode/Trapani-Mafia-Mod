package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Carriera.Grado;
import it.trapanimafia.provincia.pompieri.Carriera.Lezione;
import it.trapanimafia.provincia.pompieri.Carriera.Passo;
import it.trapanimafia.provincia.pompieri.PaginaCarriera.Davanti;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The career of a player in the fire brigade (phase 26 [VF-38, VF-46]): the sheets of the board and of who one speaks to at Milo, the messages of the competition, the report after a call for who is in charge, the inspector's papers.
 * The steps are those of {@link Carriera}. Server thread.
 */
final class Carriere implements DialogueOptions.Provider {
	static final AttachmentType<Carriera> CARRIERA = AttachmentRegistry.create(TrapaniIds.id("vigile_carriera"), b -> b.persistent(Carriera.CODEC).copyOnDeath());
	private static final String K = PaginaCarriera.K;
	/** One paper of the prevention a day, for an inspector: what it is worth, in cents. */
	private static final Oggi PRATICA = new Oggi("vvf_pratica");
	private static final long PAGA_PRATICA = 3_500;

	/** A report under way: which call, how many answers. */
	private record Scritto(Caso caso, long seme, int risposte, int buone) {
	}

	private static final Map<UUID, Scritto> RAPPORTI = new HashMap<>();
	/** The papers of the prevention open on somebody's desk: what they have marked, the verdict when it is signed. */
	private static final Map<UUID, Set<Istruttoria.Punto>> SEGNI = new HashMap<>();
	private static final Map<UUID, Boolean> FIRME = new HashMap<>();

	private Carriere() {
	}

	static void clear() {
		RAPPORTI.clear();
		SEGNI.clear();
		FIRME.clear();
	}

	static Carriera di(ServerPlayer p) {
		return p.getAttachedOrElse(CARRIERA, Carriera.NIENTE);
	}

	private static void salva(ServerPlayer p, Carriera c) {
		p.setAttached(CARRIERA, c);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.translatable(Pompieri.K + "mittente"), "comune", Component.translatable(K + "sms." + key, args));
	}

	static void register() {
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Carriere in {}", CARRIERA.identifier());
		DialogueOptions.register(new Carriere());
		CampoProve.register();
		Pagine.register("vvf_carriera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Carriera c = di(p);
				return about.equals("congedo") ? PaginaCarriera.congedo(c) : about.equals("graduatoria") ? PaginaCarriera.graduatoria(Carriera.bando(c.dal() - 1), c.posto(), p.getGameProfile().name(), c.colloquio())
						: PaginaCarriera.di(c, davanti(about), quadro(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				preme(p, davanti(about), action);
			}
		});
		Pagine.register("vvf_rapporto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Scritto s = RAPPORTI.get(p.getUUID());
				return s == null ? Pagina.VUOTA : PaginaCarriera.rapporto(s.caso, s.seme, s.risposte, s.buone);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Scritto s = RAPPORTI.get(p.getUUID());
				if (s == null || s.risposte >= Rapporto.Domanda.values().length || action.length() != 1) {
					return;
				}
				int good = s.buone + (Rapporto.bene(s.caso, s.seme, Rapporto.Domanda.values()[s.risposte], action.charAt(0) - '0') ? 1 : 0);
				Scritto next = new Scritto(s.caso, s.seme, s.risposte + 1, good);
				RAPPORTI.put(p.getUUID(), next);
				if (next.risposte >= Rapporto.Domanda.values().length) {
					salva(p, di(p).scrive(good >= Rapporto.BASTA));
				}
			}
		});
		Pagine.register("vvf_pratica", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return !ispettore(p) ? Pagina.VUOTA : PaginaCarriera.pratica(pratica(p), SEGNI.computeIfAbsent(p.getUUID(), u -> EnumSet.noneOf(Istruttoria.Punto.class)), FIRME.get(p.getUUID()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (!ispettore(p) || FIRME.containsKey(p.getUUID())) {
					return;
				}
				Set<Istruttoria.Punto> marks = SEGNI.computeIfAbsent(p.getUUID(), u -> EnumSet.noneOf(Istruttoria.Punto.class));
				if (action.equals("firma")) {
					firma(p, marks);
				} else if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) < '0' + Istruttoria.Punto.values().length) {
					Istruttoria.Punto one = Istruttoria.Punto.values()[action.charAt(0) - '0'];
					if (!marks.remove(one)) {
						marks.add(one);
					}
				}
			}
		});
	}

	private static Davanti davanti(String about) {
		try {
			return Davanti.valueOf(about.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return Davanti.BACHECA;
		}
	}

	private static PaginaCarriera.Quadro quadro(ServerPlayer p) {
		long day = giorno(p);
		double hour = ora(p);
		return new PaginaCarriera.Quadro(p.getUUID().toString(), day, hour, JusticeFeature.data(p).convictions() == 0, TurnoVolontario.inTurno(p), TurnoVolontario.percheCarriera(p, day, hour),
				p.level() instanceof ServerLevel city ? CampoProve.migliori(city) : List.of());
	}

	// ------------------------------------------------------------------ the buttons

	private static void preme(ServerPlayer p, Davanti who, String action) {
		Carriera c = di(p);
		long day = giorno(p);
		int answer = action.length() == 2 && action.charAt(1) >= '1' && action.charAt(1) <= '3' ? action.charAt(1) - '0' : 0;
		boolean ready = c.pronto(day);
		String me = p.getUUID().toString();
		switch (who) {
			case BACHECA -> {
				switch (action) {
					case "domanda" -> {
						if (c.passo() == Passo.FUORI && Carriera.aperto(day) && JusticeFeature.data(p).convictions() == 0) {
							salva(p, c.iscrive(day));
							sms(p, "iscritto");
						}
					}
					case "dove" -> dove(p, c, day);
					case "congedo" -> {
						if (c.passo() == Passo.IDONEO || c.inServizio()) {
							Pagine.apri(p, "vvf_carriera:congedo");
						}
					}
					case "torna" -> Pagine.apri(p, "vvf_carriera:bacheca");
					case "graduatoria" -> {
						if (c.posto() > 0) {
							Pagine.apri(p, "vvf_carriera:graduatoria");
						}
					}
					case "congedo_si" -> {
						if ((c.passo() == Passo.IDONEO || c.inServizio()) && !TurnoVolontario.inTurno(p)) {
							salva(p, c.ritira());
							Pagine.apri(p, "vvf_carriera:bacheca");
						}
					}
					case "inizia", "basta" -> TurnoVolontario.carriera(p, action);
					default -> {
					}
				}
			}
			case ESAMINATORE -> {
				if (answer == 0 || !PaginaCarriera.riceve(who, ora(p))) {
					return;
				}
				if (action.charAt(0) == 'q' && c.passo() == Passo.SCRITTO && ready) {
					Carriera then = c.risponde(Concorso.giusta(Concorso.quiz(me, c.dal(), c.risposte()), answer), day);
					salva(p, then);
					if (then.passo() == Passo.PROVA) {
						sms(p, "scritto_bene", then.giuste(), Carriera.regole().domande());
					} else if (then.passo() == Passo.FUORI) {
						sms(p, "scritto_male", then.giuste(), Carriera.regole().domande());
					}
				} else if (action.charAt(0) == 'l' && c.passo() == Passo.CORSO && c.lezione() == Lezione.TEORIA && ready) {
					boolean right = Concorso.giusta(Concorso.classe(me, c.dal(), c.risposte()), answer);
					Carriera then = c.inClasse(right, day);
					salva(p, then);
					dice(p, right ? ChatFormatting.GREEN : ChatFormatting.YELLOW, right ? "classe.giusto" : "classe.sbagliato");
					if (then.ultima() == day) {
						dice(p, ChatFormatting.GOLD, then.lezioni() > c.lezioni() ? "lezione.fatta" : "lezione.ripeti");
					}
				} else if (action.charAt(0) == 'e' && c.manca() != null && c.manca().isEmpty() && c.grado().dopo().esame() && c.ultima() < day) {
					Carriera then = c.esaminato(Concorso.giustaCapo(Concorso.capo(me, day, c.risposte()), answer), day);
					salva(p, then);
					if (then.grado() != c.grado()) {
						promosso(p, then);
					} else if (then.ultima() == day) {
						sms(p, "interno_male");
					}
				}
			}
			case ISTRUTTORE -> {
				if (!(p.level() instanceof ServerLevel city) || !PaginaCarriera.riceve(who, ora(p)) || Math.hypot(p.getX() - Percorso.ISTRUTTORE[0], p.getZ() - Percorso.ISTRUTTORE[1]) > 24) {
					return;
				}
				if (action.equals("via")) {
					if (c.passo() == Passo.FUORI && !Pompieri.volontario(p)) {
						dice(p, ChatFormatting.GRAY, "percorso.chi");
					} else {
						CampoProve.inizia(p, city);
					}
				} else if (action.equals("fuochi") && c.passo() == Passo.CORSO && c.lezione() == Lezione.FUOCO && ready) {
					CampoProve.accende(p);
				}
			}
			case COMANDANTE -> {
				if (action.equals("giuro") && c.passo() == Passo.CORSO && c.lezione() == Lezione.GIURAMENTO && ready) {
					Carriera then = c.impara(day);
					salva(p, then);
					sms(p, "servizio", String.valueOf(then.lettera()));
					festa(p, "giuramento.fatto");
				} else if (answer > 0 && action.charAt(0) == 'c' && c.passo() == Passo.COLLOQUIO && ready) {
					int q = Concorso.colloquio(me, c.dal(), c.lezioni());
					Carriera then = c.parla(Concorso.vale(q, answer), day);
					salva(p, then);
					dice(p, ChatFormatting.AQUA, "colloquio." + q + "." + answer + ".dice");
					if (then.passo() == Passo.GRADUATORIA) {
						dice(p, ChatFormatting.YELLOW, "colloquio.fine");
					}
				}
			}
		}
	}

	private static void festa(ServerPlayer p, String key) {
		dice(p, ChatFormatting.GOLD, key);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1f);
	}

	private static void promosso(ServerPlayer p, Carriera c) {
		Component rank = Component.translatable(K + "grado." + c.grado().id());
		sms(p, "promosso", rank);
		dice(p, ChatFormatting.GOLD, "promosso", rank);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1f);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
	}

	/** The arrow towards who one has to see. */
	private static void dove(ServerPlayer p, Carriera c, long day) {
		Davanti who = PaginaCarriera.chi(c, day);
		if (who != null) {
			int[] at = VitaCaserma.dove(who);
			TurnoVolontario.meta(p, at[0], at[1], K + "meta." + who.name().toLowerCase(Locale.ROOT));
		}
	}

	// ------------------------------------------------------------------ what comes from elsewhere

	/** Somebody has run the course. */
	static void corsa(ServerPlayer p, int tenths) {
		Carriera c = di(p);
		long day = giorno(p);
		if (c.passo() == Passo.PROVA) {
			Carriera then = c.corre(tenths, day);
			salva(p, then);
			if (then.passo() == Passo.COLLOQUIO) {
				sms(p, "prova_bene", tenths / 10, tenths % 10);
			} else {
				dice(p, ChatFormatting.YELLOW, "prova.lento", Carriera.regole().limite());
			}
		} else if (c.passo() == Passo.CORSO && c.lezione() == Lezione.PERCORSO && c.pronto(day)) {
			boolean well = tenths <= PaginaCarriera.CORSO_LIMITE * 10;
			if (well) {
				salva(p, c.impara(day));
			}
			dice(p, ChatFormatting.GOLD, well ? "lezione.fatta" : "percorso.ancora");
		} else if (c.inServizio()) {
			salva(p, c.corre(tenths, day));
		}
	}

	/** The three fires of the course are out. */
	static void fuochi(ServerPlayer p, boolean well) {
		Carriera c = di(p);
		long day = giorno(p);
		if (c.passo() == Passo.CORSO && c.lezione() == Lezione.FUOCO && c.pronto(day)) {
			salva(p, well ? c.impara(day) : c.ripete(day));
			dice(p, well ? ChatFormatting.GOLD : ChatFormatting.YELLOW, well ? "lezione.fatta" : "lezione.ripeti");
		}
	}

	/** A call of a shift is over. */
	static void intervento(ServerPlayer p, Caso what, long seed) {
		Carriera c = di(p).intervenuto();
		salva(p, c);
		if (c.grado().capo()) {
			RAPPORTI.put(p.getUUID(), new Scritto(what, seed, 0, 0));
			Pagine.mostra(p, "vvf_rapporto:");
		}
	}

	/** A shift is over, so many calls of those there were. */
	static void smonta(ServerPlayer p, int done, int of) {
		if (done == 0) {
			return;
		}
		Carriera c = di(p).smonta();
		long pay = c.paga() * Math.min(done, of) / of;
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.vigile_carriera", "Vigili del fuoco");
		dice(p, ChatFormatting.GREEN, "smontato", Money.format(pay));
		Grado next = c.grado().dopo();
		if (next != null && !next.esame() && c.manca().isEmpty()) { // by years, without a test
			c = c.promuove(c.ultima());
			salva(p, c);
			promosso(p, c);
			return;
		}
		salva(p, c);
		if (next != null && c.manca().isEmpty()) {
			sms(p, "esame", Component.translatable(K + "grado." + next.id()));
		}
	}

	// ------------------------------------------------------------------ the inspector

	static boolean ispettore(ServerPlayer p) {
		Carriera c = di(p);
		return c.inServizio() && c.grado() == Grado.ISPETTORE;
	}

	/** The paper of today, of those of each inspector. */
	private static Istruttoria pratica(ServerPlayer p) {
		return Istruttoria.di(giorno(p), Math.floorMod(p.getUUID().hashCode(), 97));
	}

	/** The desk of the prevention, for who works at it. @return whether there is a paper for them */
	static boolean scrivania(ServerPlayer p) {
		if (!ispettore(p) || PRATICA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == giorno(p)) {
			return false;
		}
		SEGNI.remove(p.getUUID());
		FIRME.remove(p.getUUID());
		Pagine.mostra(p, "vvf_pratica:");
		return true;
	}

	private static void firma(ServerPlayer p, Set<Istruttoria.Punto> marks) {
		long day = giorno(p);
		if (PRATICA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return;
		}
		PRATICA.put(p.getUUID(), day);
		boolean well = pratica(p).giusta(marks);
		FIRME.put(p.getUUID(), well);
		salva(p, di(p).giudica(well));
		p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1f, 0.7f);
		if (well) {
			EconomyService.earn(p, PAGA_PRATICA, true, "trapani_mafia.ledger.vigile_carriera", "Vigili del fuoco");
		}
	}

	// ------------------------------------------------------------------ day after day

	/** Every second: the list comes out, the names on it are called, who has forgotten is told. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (hour < 9 || hour > 21) {
			return;
		}
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			Carriera c = di(p);
			if (c.passo() == Passo.FUORI || c.passo() == Passo.SERVIZIO) {
				continue;
			}
			if (c.decaduto(day)) {
				salva(p, c.ritira());
				sms(p, "decaduto");
			} else if (c.passo() == Passo.GRADUATORIA && day >= c.dal()) {
				Volontario v = TurnoVolontario.di(p);
				int points = c.punti(v == null ? 0 : v.interventi(), v != null && v.abilitato()), place = Concorso.posto(Carriera.bando(day), Carriera.regole().candidati(), points);
				Carriera then = c.classifica(place, points, day);
				salva(p, then);
				sms(p, then.passo() == Passo.CORSO ? "vinto" : "idoneo", place, Carriera.regole().candidati() + 1);
			} else if (c.chiamato(day)) {
				salva(p, c.alCorso(day + 1));
				sms(p, "scorrimento");
			}
		}
	}

	// ------------------------------------------------------------------ who one speaks to

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Davanti who = VitaCaserma.ruolo(r.id());
		if (who == null || !PaginaCarriera.riceve(who, ora(p))) {
			return;
		}
		Davanti mine = PaginaCarriera.chi(di(p), giorno(p));
		if (who == Davanti.ISTRUTTORE || mine == who) {
			out.add(new DialogueOptions.Option("vvf_carriera", Component.translatable(K + "opzione." + who.name().toLowerCase(Locale.ROOT)), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Davanti who = id.equals("vvf_carriera") ? VitaCaserma.ruolo(r.id()) : null;
		if (who == null) {
			return null;
		}
		Pagine.mostra(p, "vvf_carriera:" + who.name().toLowerCase(Locale.ROOT));
		return new DialogueOptions.Reply(null, true);
	}
}
