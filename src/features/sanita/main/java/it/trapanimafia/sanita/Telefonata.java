package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.Condizione.Voce;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** The calls to the 118 (phase 27 [OS-2, OS-3]): two touches, then the operator says what has set off, from where, and in how many minutes. Server thread. */
final class Telefonata {
	/** The number, as it is written in the telephone. */
	static final String NUMERO = "118";
	static final String LIBRO = "s118";
	/** After how many ticks from the first words the sheet with the questions is there. */
	private static final int FOGLIO = 38;

	/** One of them. */
	static final class Una {
		/** What the map says of where one is: a street, a place near by; what one has chosen of the two. */
		String via = "", presso = "", detto = "";
		Pagina118.Passo passo = Pagina118.Passo.DOVE;
		Voce voce;
		Assegnazione esito;
		String ospedale = "";
		boolean attesa, reale, capito = true;
		int vuote;
	}

	private static final Map<UUID, Una> IN_CORSO = new HashMap<>();
	private static final List<PoiKind> SEGNI = List.of(PoiKind.PHARMACY, PoiKind.PLACE_OF_WORSHIP, PoiKind.CAFE, PoiKind.SCHOOL, PoiKind.TOWNHALL, PoiKind.TRAIN_STATION, PoiKind.BANK, PoiKind.POST_OFFICE, PoiKind.FUEL);

	private Telefonata() {
	}

	static void register() {
		Numeri.CALLS.put(NUMERO, Telefonata::chiama);
		// the 112 hears what it is, and passes it on to who can come
		Function<ServerPlayer, String> before = Numeri.CALLS.get(Numeri.EMERGENZA);
		Numeri.CALLS.put(Numeri.EMERGENZA, p -> {
			if (serve(p)) {
				chiama(p);
				return "trapani_mafia.numeri.112.sanita";
			}
			return before == null ? "trapani_mafia.numeri.112.risposta" : before.apply(p);
		});
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Una t = IN_CORSO.get(p.getUUID());
				return t == null ? Pagina.VUOTA : Pagina118.di(t, scuola());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Telefonata.tasto(p, action);
			}
		});
	}

	static void clear() {
		IN_CORSO.clear();
	}

	static boolean scuola() {
		return it.trapanimafia.core.TrapaniConfig.get().gameplay.schoolMode;
	}

	/** Whether there is somebody about who needs an ambulance: who calls, or somebody on the ground by them. */
	private static boolean serve(ServerPlayer p) {
		Condizione c = SaluteServer.di(p).cosa();
		return c != null && c.livello() <= 4 && !SaluteServer.di(p).curato() || Soccorsi.aTerraPresso(p, 24) != null || Emergenze.presso(p, 30) != null;
	}

	/** The first words. @return the key of what the operator says */
	static String chiama(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
			return "trapani_mafia.numeri.118.fuori";
		}
		if (Soccorsi.di(p.getUUID()) != null) {
			return "trapani_mafia.numeri.118.arriva";
		}
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		Una t = new Una();
		t.vuote = SaluteServer.di(p).vuote(day);
		CityRepository.Loaded data = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		Comuni.Profilo town = Comuni.at(p.getX(), p.getZ());
		String where = town == null ? "" : town.nome();
		if (data != null) {
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.getX(), p.getZ(), 60);
			t.via = hit == null || hit.name().isEmpty() ? where : hit.name() + (where.isEmpty() ? "" : ", " + where);
			Poi sign = Luoghi.vicini(data, p.getX(), p.getZ(), 90, SEGNI::contains).stream().filter(o -> data.data().string(o.name()) != null && o.kind() != PoiKind.DOCTORS).findFirst().orElse(null);
			t.presso = sign == null ? "" : data.data().string(sign.name());
		}
		if (t.via.isEmpty()) {
			t.via = where;
		}
		boolean waits = t.vuote >= Chiamata118.PERDONATE && !serve(p);
		t.attesa = waits;
		IN_CORSO.put(p.getUUID(), t);
		UUID id = p.getUUID();
		TrapaniScheduler.later(waits ? Chiamata118.ATTESA : FOGLIO, server -> {
			ServerPlayer q = server.getPlayerList().getPlayer(id);
			if (q != null && IN_CORSO.get(id) == t) {
				t.attesa = false;
				Pagine.mostra(q, LIBRO + ":");
			}
		});
		return waits ? "trapani_mafia.numeri.118.attesa" : "trapani_mafia.numeri.118.risposta";
	}

	private static void tasto(ServerPlayer p, String action) {
		Una t = IN_CORSO.get(p.getUUID());
		if (t == null || !(p.level() instanceof ServerLevel city)) {
			return;
		}
		if (t.passo == Pagina118.Passo.DOVE && action.startsWith("dove")) {
			t.detto = action;
			t.passo = Pagina118.Passo.COSA;
		} else if (t.passo == Pagina118.Passo.COSA && action.startsWith("cosa/")) {
			for (Voce v : Voce.values()) {
				if (v.key().equals(action.substring(5))) {
					t.voce = v;
				}
			}
			if (t.voce != null) {
				manda(city, p, t);
			}
		} else if (action.equals("reale")) {
			t.reale = !t.reale;
		} else if (action.equals("annulla") && t.esito != null) {
			if (Soccorsi.annulla(city, p.getUUID())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.annullata").withStyle(ChatFormatting.GRAY));
			}
			IN_CORSO.remove(p.getUUID());
		}
	}

	/** Who it is for: whoever is on the ground near who calls, one of the town who is unwell, or who calls; and what is sent. */
	private static void manda(ServerLevel city, ServerPlayer p, Una t) {
		t.passo = Pagina118.Passo.RISPOSTA;
		ServerPlayer friend = Soccorsi.aTerraPresso(p, 24);
		Condizione mine = SaluteServer.di(p).cosa();
		boolean ill = mine != null && !SaluteServer.di(p).curato();
		Soccorso s = null;
		if (friend != null && (t.voce == Voce.TERRA || !ill)) {
			t.capito = t.voce == Voce.TERRA;
			Soccorsi.chiamato(friend);
			s = Soccorsi.chiama(friend, p.getUUID(), SaluteServer.di(friend).condizione(), true);
		} else {
			Emergenze.Una other = ill ? null : Emergenze.presso(p, 30);
			if (other != null) {
				t.capito = Chiamata118.capito(Condizione.di(other.condizione()), t.voce);
				s = Emergenze.chiama(city, other, p.getUUID());
			} else if (ill) {
				t.capito = Chiamata118.capito(mine, t.voce);
				s = Soccorsi.chiama(p, p.getUUID(), mine.id(), false);
			} else {
				long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
				SaluteServer.metti(p, SaluteServer.di(p).vuota(day));
				t.vuote = SaluteServer.di(p).vuote(day);
				t.passo = Pagina118.Passo.VUOTA;
				return;
			}
		}
		if (s != null) {
			t.esito = s.mezzo;
			t.ospedale = s.dove.verso().nome();
		} else {
			t.passo = Pagina118.Passo.NESSUNO;
		}
		city.playSound(null, p.blockPosition(), SanitaSuoni.RADIO, net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1f);
	}
}
