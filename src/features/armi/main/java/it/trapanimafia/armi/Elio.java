package it.trapanimafia.armi;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.armi.Riscatto.Passo;
import it.trapanimafia.civic.CivicData;
import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.live.Restituiti;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Whoever leans on the gate (phase 29 [AR-46]): the steps of {@link Riscatto} on the server, for each player their own. He is somebody of the census, nineteen or a little more, with a name of his own; he is where the story is: at the gate, in the
 * room, before its door on the evening of the easy little job. Boys come with him once, and stay outside. Server thread.
 */
final class Elio implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.armi.riscatto.";
	/** Where he leans, in the frame of the section: on the pavement beside its gate; the boys farther on. */
	static final int[] CANCELLO = {3, -1};
	static final int[][] BIMBI = {{5, -1}, {6, -2}};
	/** As it is written on the plaque by the door. */
	private static final String ASSOCIAZIONE = "Sezione di tiro Passo Ginestra";
	/** From where the town looks for a room. */
	private static final int[] CENTRO = {420, -120};
	private static final Map<UUID, Integer> SBAGLIATA = new HashMap<>();
	private static CompletableFuture<int[]> ricerca;

	private Elio() {
	}

	static void clear() {
		SBAGLIATA.clear();
		ricerca = null;
	}

	static void register() {
		DialogueOptions.register(new Elio());
		Custodi.veduta("riscatto", 60, 12);
		Usi.COMUNE.add(p -> {
			if (!Parte.POLIGONO.acceso() || Carte.riscatto(p).passo() != Passo.COMUNE) {
				return false;
			}
			cerca(p.level().getServer(), Carte.giorno(p));
			Pagine.mostra(p, "riscatto:");
			return true;
		});
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> Sala.noto().coppa() >= 0 && Sala.noto().coppa() == day - 1 ? "trapani_mafia.news.special.sala_ragazzi" : null);
		Pagine.register("riscatto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Riscatto r = Carte.riscatto(p);
				return about.equals("coppa") ? PaginaRiscatto.coppa(r, p.getUUID().getLeastSignificantBits()) : r.passo().chiede() ? PaginaRiscatto.domanda(r, SBAGLIATA.getOrDefault(p.getUUID(), -1)) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.length() == 2 && action.charAt(0) == 'r') {
					risponde(p, action.charAt(1) - '0');
				}
			}
		});
	}

	// ------------------------------------------------------------------ what is said

	private static void risponde(ServerPlayer p, int answer) {
		Riscatto r = Carte.riscatto(p);
		if (!r.passo().chiede() || answer < 0 || answer > Riscatto.GIUSTA) {
			return;
		}
		String key = T + r.domande() + (answer == Riscatto.GIUSTA ? ".si" : ".no." + answer);
		Riscatto next = r.dice(answer, Carte.giorno(p));
		Carte.salva(p, next);
		if (next.passo() == r.passo() && next.domanda() == r.domanda()) { // one may think it over
			SBAGLIATA.put(p.getUUID(), answer);
			Pagine.mostra(p, "riscatto:");
			return;
		}
		SBAGLIATA.remove(p.getUUID());
		p.sendSystemMessage(Component.translatable(key, r.nome()).withStyle(answer == Riscatto.GIUSTA ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (next.passo().chiede() && next.passo() != Passo.COMUNE) {
			Pagine.mostra(p, "riscatto:");
			return;
		}
		Pagine.chiudi(p);
		if (r.passo() == Passo.COMUNE) {
			p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.8f, 1);
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Parte.POLIGONO.acceso() && Carte.riscatto(p).chi().equals(r.id().toString()) && String.valueOf(Custodi.chiave(r.id())).startsWith("riscatto/")) {
			out.add(new DialogueOptions.Option("armi_elio", Component.translatable(T + "opzione." + Carte.riscatto(p).passo().id()), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Riscatto s = Carte.riscatto(p);
		if (!id.equals("armi_elio") || !s.chi().equals(r.id().toString())) {
			return null;
		}
		boolean asks = s.passo().chiede() && s.passo() != Passo.COMUNE && (s.passo() != Passo.SERA || s.sera(Carte.giorno(p), Carte.ora(p)));
		if (asks) {
			TrapaniScheduler.later(12, server -> Pagine.mostra(p, "riscatto:"));
		}
		return new DialogueOptions.Reply(Spoken.key(T + "dice." + s.passo().id()), true);
	}

	// ------------------------------------------------------------------ the room

	/** Looks aside for a ground floor where one can shoot across the room: the plans of many are made for it. */
	private static void cerca(MinecraftServer server, long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (ricerca != null || city == null || CivicFeature.bene(server, Sala.USO) != null) {
			return;
		}
		List<int[]> doors = CivicFeature.liberi(server, CENTRO[0], CENTRO[1], 14, day);
		ricerca = CompletableFuture.supplyAsync(() -> scelta(city, doors), Util.backgroundExecutor()).exceptionally(error -> {
			TrapaniMafiaMod.LOGGER.error("Nessuna sala per i ragazzi", error);
			return null;
		});
	}

	/** Of some doors that behind which there is most room for it, the first of those that are alike; null when there is none. Pure. */
	static int[] scelta(CityRepository.Loaded city, List<int[]> doors) {
		int[] best = null;
		int most = 0;
		for (int[] d : doors) {
			Restituiti.Bene b = Restituiti.of(city.data(), city.index(), d[0], d[1], it.trapanimafia.world.gen.interior.Trade.RAGAZZI);
			int worth = b == null ? 0 : Sala.vale(Restituiti.plan(city.data(), city.index(), b));
			if (worth > most) {
				most = worth;
				best = d;
			}
		}
		return best;
	}

	/** The town gives it, as soon as one has been found. */
	private static void assegna(ServerPlayer p, long day) {
		MinecraftServer server = p.level().getServer();
		if (CivicFeature.bene(server, Sala.USO) != null) {
			return;
		}
		cerca(server, day);
		if (ricerca == null || !ricerca.isDone()) {
			return;
		}
		int[] door = ricerca.join();
		ricerca = null;
		CivicData.Confiscation c = door == null ? null : CivicFeature.affida(server, door[0], door[1], Sala.USO, ASSOCIAZIONE, day);
		if (c != null) {
			PhoneService.notify(p, Component.literal("Comune di Trapani"), "comune", Component.translatable(T + "sms.assegnata", c.label()));
		}
	}

	// ------------------------------------------------------------------ the days go by

	private static boolean adatto(Resident r) {
		return r.faction.isEmpty() && !r.identity().female() && !r.profession().lawEnforcement() && r.identity().age() >= Riscatto.DA && r.identity().age() <= Riscatto.A;
	}

	private static void sms(ServerPlayer p, Riscatto r, String what, Object... more) {
		Object[] args = new Object[more.length + 1];
		args[0] = r.nome();
		System.arraycopy(more, 0, args, 1, more.length);
		boolean him = what.equals("stanza") || what.equals("sera") || what.startsWith("dopo");
		PhoneService.notify(p, him ? Component.literal(r.nome()) : Component.translatable("trapani_mafia.armi.sezione.nome"), him ? "famiglia" : "sezione", Component.translatable(T + "sms." + what, args));
	}

	/** Every five seconds, for each player, by day. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (!Parte.POLIGONO.acceso() || hour < 9 || hour >= 22) {
			return;
		}
		Riscatto r = Carte.riscatto(p);
		if (r.passo() == Passo.NIENTE) {
			if (Carte.ha(p, Documento.TESSERA) && r.giorno() < 0) {
				Carte.salva(p, r.socio(day));
			} else if (r.inizia(day) && hour < 19) {
				Telaio t = Sezione.telaio();
				Resident who = t == null ? null : Custodi.scegli("riscatto/" + p.getUUID(), t.px(CANCELLO[0], CANCELLO[1]), t.pz(CANCELLO[0], CANCELLO[1]), 12_000, Elio::adatto);
				if (who != null) {
					Riscatto now = r.comincia(who.id().toString(), who.identity().firstName(), day);
					Carte.salva(p, now);
					sms(p, now, "cancello");
				}
			}
			return;
		}
		CivicData.Confiscation c = CivicFeature.bene(p.level().getServer(), Sala.USO);
		if (r.passo() == Passo.CHIAVI && c == null) {
			assegna(p, day);
			return;
		}
		Riscatto next = r.passa(day, c != null && c.assigned());
		if (next.passo() == Passo.SGOMBERO && Sala.stato(p.level().getServer()).pulita()) {
			next = next.va(Passo.LEZIONE, day); // it is as clean as it can be
		}
		if (next != r) {
			Carte.salva(p, next);
			if (next.passo() == Passo.STANZA || next.passo() == Passo.SGOMBERO || next.passo() == Passo.LEZIONE) {
				sms(p, next, next.passo().id(), c == null ? "" : c.label());
			}
			return;
		}
		// what is said on its day, once
		if (r.domanda() == 0 && r.passo() == Passo.SERA && day == r.giorno() && hour >= 17.6) {
			sms(p, r, "sera", c == null ? "" : c.label());
			Carte.salva(p, r.detto(1));
		} else if (r.passo() == Passo.COPPA && r.domanda() == 0 && hour >= 9.5 && day >= r.giorno() + (r.ascolto() == 0 ? 0 : 1)) {
			sms(p, r, "dopo." + r.ascolto());
			Carte.salva(p, r.detto(1));
		} else if (r.domanda() == 1 && r.festa(day) && hour >= 10 && Sala.aperta(day, 17)) {
			sms(p, r, "coppa", c == null ? "" : c.label());
			Carte.salva(p, r.detto(2));
		}
	}

	/** Three arrows have been shot by somebody. */
	static void tirato(ServerPlayer p, int total) {
		Riscatto r = Carte.riscatto(p);
		if (r.chi().isEmpty()) {
			return;
		}
		Riscatto next = r.tira(total, Carte.giorno(p));
		Carte.salva(p, next);
		if (next.passo() != r.passo()) {
			TrapaniScheduler.later(60, s -> p.sendSystemMessage(Component.translatable(T + "lezione.fine", r.nome(), Math.min(30, Math.max(12, total + 5))).withStyle(ChatFormatting.AQUA)));
		}
	}

	private static void festa(ServerLevel city, ServerPlayer p, Riscatto r, long day) {
		Sala.coppa(city, day);
		Carte.salva(p, r.va(Passo.FINITO, day));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, r.ascolto() == 2 ? 6 : 4));
		Resident who = ResidentsFeature.resident(UUID.fromString(r.chi()));
		if (who != null) {
			who.relation(p.getUUID()).changeAffinity(r.ascolto() == 2 ? 22 : 14);
			who.relation(p.getUUID()).changeTrust(8);
			ResidentsFeature.markDirty();
		}
		Pagine.mostra(p, "riscatto:coppa");
	}

	// ------------------------------------------------------------------ where he is

	/** Every second: whoever has a story has him where it is. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!Parte.POLIGONO.acceso()) {
			return;
		}
		boolean empty = false;
		for (ServerPlayer p : city.players()) {
			Riscatto r = Carte.riscatto(p);
			empty |= r.passo() == Passo.SGOMBERO;
			if (!r.chi().isEmpty()) {
				uno(city, p, r, day, hour);
			}
		}
		Sala.tick(city, empty);
	}

	private static void uno(ServerLevel city, ServerPlayer p, Riscatto r, long day, double hour) {
		String key = "riscatto/" + p.getUUID().toString().substring(0, 8);
		Resident who = ResidentsFeature.resident(UUID.fromString(r.chi()));
		if (who == null) {
			return;
		}
		if ((r.passo() == Passo.CANCELLO || r.passo() == Passo.REGOLE || r.passo() == Passo.STANZA) && Riscatto.alCancello(day, hour)) {
			Telaio t = Sezione.telaio();
			if (t == null || Math.hypot(p.getX() - t.px(3, -1), p.getZ() - t.pz(3, -1)) > 70) {
				return;
			}
			sta(city, key, who, t.x(CANCELLO[0], CANCELLO[1]), t.z(CANCELLO[0], CANCELLO[1]), t.way(0), Gesto.BRACCIA_CONSERTE);
			for (int k = 0; k < BIMBI.length && r.passo() == Passo.STANZA; k++) { // his brother and a friend of his: they look in from outside
				int x = t.x(BIMBI[k][0], BIMBI[k][1]), z = t.z(BIMBI[k][0], BIMBI[k][1]);
				Custodi.tiene(city, key + "/" + k, 12_000, b -> b.faction.isEmpty() && b.identity().age() >= Riscatto.BIMBI_DA && b.identity().age() <= Riscatto.BIMBI_A, x, CityTerrain.standY(x, z), z, t.way(0), null, null, null, null);
			}
			return;
		}
		int[] door = Sala.porta();
		if (door == null || Math.hypot(p.getX() - door[0], p.getZ() - door[1]) > 60 || r.passo().ordinal() < Passo.SGOMBERO.ordinal()) {
			return;
		}
		if (r.passo() == Passo.SERA) {
			int[] out = r.sera(day, hour) ? fuori(door) : null;
			if (out != null) {
				sta(city, key, who, out[0], out[1], out[2], Gesto.TELEFONO);
			}
			return;
		}
		Sala.Stanza s = Sala.qui();
		boolean there = r.passo() == Passo.SGOMBERO ? hour >= 9 && hour < 20 : Sala.aperta(day, hour);
		if (s == null || s.corsie().isEmpty() || !there) {
			return;
		}
		int[] at = Sala.libero(city, s, false);
		if (at == null) {
			return;
		}
		CittadinoEntity e = Custodi.tieni(city, key, who, at[0], at[1], at[2], at[3], null, null, null, r.passo() == Passo.SGOMBERO ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA);
		if (e != null && r.festa(day) && r.domanda() == 2 && s.vicino(p.getX(), p.getZ(), 11)) {
			festa(city, p, r, day);
		}
	}

	private static void sta(ServerLevel city, String key, Resident who, int x, int z, int way, Gesto habit) {
		Custodi.tieni(city, key, who, x, CityTerrain.standY(x, z), z, way, null, null, null, habit);
	}

	/** The pavement beside a door, on level ground: x, z, the way out. */
	static int[] fuori(int[] door) {
		CityRepository.Loaded city = CityRepository.get();
		int[] out = city == null ? null : CityTerrain.doorSide(city.data(), city.index(), door[0], door[1]);
		if (out == null) {
			return null;
		}
		int way = Largo.verso(out[0] - door[0], out[1] - door[1]);
		int[] at = new Giurata.Uscio(0, door[0], door[1], out[0], out[1], way).fianco((x, z) -> CityTerrain.standY(x, z));
		return at == null ? new int[] {out[0], out[1], way} : new int[] {at[0], at[1], way};
	}
}
