package it.trapanimafia.armi;

import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.armi.Domande.Materia;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The offices of the two associations (phase 29 [AR-42]): somebody at the desk in the afternoons, the leaflet on its trestle before the door; one joins the one, the other, or neither, and does what each of them does. Server thread.
 */
final class Sedi {
	private static final double VICINO = 90;

	/** An evening of questions: which ones, how many have been answered, how many well. */
	private static final class Serata {
		final List<Domanda> domande;
		int n, giuste;

		Serata(List<Domanda> all) {
			domande = all;
		}
	}

	private static final Map<UUID, Serata> SERATE = new HashMap<>();
	/** Which of the two leaflets somebody is reading. */
	private static final Map<UUID, Quale> LEGGE = new HashMap<>();

	private Sedi() {
	}

	static void clear() {
		SERATE.clear();
		LEGGE.clear();
	}

	static OurPlaces.Place luogo(Quale which) {
		int[] at = which.zona();
		CityRepository.Loaded l = CityRepository.ready(at[0], at[1]);
		return l == null ? null : OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.name().equals(which.nome())).findFirst().orElse(null);
	}

	/** The pavement by the door of a place, two steps to the side, and the way out to the street; null before its square of the map has been read. */
	static int[] accanto(OurPlaces.Place at, int nearX, int nearZ) {
		CityRepository.Loaded l = CityRepository.ready(nearX, nearZ);
		int[] out = at == null || l == null ? null : CityTerrain.doorSide(l.data(), l.index(), at.doorX(), at.doorZ());
		if (out == null) {
			return null;
		}
		int dx = out[0] - at.doorX(), dz = out[1] - at.doorZ();
		return new int[] {out[0] + 2 * Integer.signum(dz), out[1] - 2 * Integer.signum(dx), Largo.verso(dx, dz)};
	}

	static void register() {
		NewsDesk.addSpecial(day -> Parte.CACCIA.acceso() ? Associazioni.notizia(day) : null);
		SetUps.register((long day, int x0, int z0, int side) -> {
			double[] hours = Associazioni.ore(day);
			List<SetUps.SetUp> out = new ArrayList<>();
			for (Quale q : Quale.values()) {
				int[] near = q.zona();
				if (!Parte.CACCIA.acceso() || hours == null || near[0] < x0 - 130 || near[0] >= x0 + side + 130 || near[1] < z0 - 130 || near[1] >= z0 + side + 130) {
					continue;
				}
				if (CityRepository.ready(near[0], near[1]) == null) {
					return null;
				}
				int[] at = accanto(luogo(q), near[0], near[1]);
				if (at != null && at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
					out.add(new SetUps.SetUp("sede/" + q.id(), at[0], at[1], hours[0], hours[1], () -> new Pieces().add("cavalletto_" + q.id(), at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2]).blocks()).vicino(3));
				}
			}
			return out;
		});
		for (Quale q : Quale.values()) {
			Usi.on((p, city, pos, state) -> {
				apre(p, q);
				return true;
			}, "cavalletto_" + q.id());
		}
		Pagine.register("sede", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return foglio(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Parte.CACCIA.acceso()) {
					fai(p, action);
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSecondaryUseActive() || !(entity instanceof CittadinoEntity c) || c.resident() == null) {
				return InteractionResult.PASS;
			}
			String key = Custodi.chiave(c.resident().id());
			if (key == null || !key.startsWith("sede/")) {
				return InteractionResult.PASS;
			}
			c.face(p, 80);
			if (key.startsWith("sede/rilascio/")) {
				Mattina.dice(p, c, "rilascio." + Math.floorMod(c.resident().id().hashCode(), 3));
				return InteractionResult.SUCCESS_SERVER;
			}
			Quale q = Quale.di(key.substring(5));
			if (q != null) {
				it.trapanimafia.dialogue.Spoken.key(Associazioni.K + q.id() + ".dice." + Math.floorMod(Carte.giorno(p), 3L)).aloud(c, 90);
				apre(p, q);
			}
			return InteractionResult.SUCCESS_SERVER;
		});
		Agenda.register((p, from, to, out) -> {
			Socio s = Carte.socio(p);
			for (long d = from; Parte.CACCIA.acceso() && !s.di().isEmpty() && d <= to; d++) {
				if (Associazioni.tavolo(d)) {
					out.accept(new Agenda.Impegno(d, 17, Agenda.Tipo.IMPEGNO, Component.translatable(Associazioni.T + "agenda")));
				}
				if (s.di(Quale.ALBA, d) && Associazioni.rilascio(d)) {
					out.accept(new Agenda.Impegno(d, 7, Agenda.Tipo.IMPEGNO, Associazioni.t("rilascio.agenda", Associazioni.dove(d).nome())));
				}
			}
		});
	}

	private static void apre(ServerPlayer p, Quale q) {
		LEGGE.put(p.getUUID(), q);
		SERATE.remove(p.getUUID());
		Pagine.mostra(p, "sede:");
	}

	/** The leaflet, wherever one is: from the phone. */
	static void daTelefono(ServerPlayer p) {
		apre(p, Quale.di(Carte.socio(p).di()) == Quale.ZAMPA ? Quale.ZAMPA : Quale.ALBA);
	}

	private static Pagina foglio(ServerPlayer p) {
		Serata s = SERATE.get(p.getUUID());
		if (s != null && s.n < s.domande.size()) {
			return PaginaSedi.domanda(s.domande.get(s.n), s.n, s.domande.size(), s.giuste);
		}
		Pagina count = Censimento.foglio(p);
		if (count != null) {
			return count;
		}
		Zone.Dove here = Caccia.dove(p);
		return PaginaSedi.sede(LEGGE.getOrDefault(p.getUUID(), Quale.ALBA), Carte.socio(p), Carte.vigile(p).segnalazioni(), Carte.giorno(p), Carte.ora(p), Censimento.inGiro(p), Censimento.aperto(here));
	}

	private static void fai(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Socio s = Carte.socio(p);
		if (action.startsWith("iscrivi/")) {
			Quale q = Quale.di(action.substring(8));
			if (q == null || s.di(q, day)) {
				return;
			}
			if (!EconomyService.pay(p, Associazioni.quota(), "trapani_mafia.ledger.associazione", q.nome())) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi").withStyle(ChatFormatting.YELLOW));
				return;
			}
			Censimento.basta(p);
			Carte.salva(p, s.iscrive(q, day + Associazioni.dati().get("dura").getAsInt()));
			p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.7f, 1);
			p.sendSystemMessage(Associazioni.t("benvenuto." + q.id()).copy().withStyle(ChatFormatting.GREEN));
		} else if (action.equals("lascia")) {
			Censimento.basta(p);
			Carte.salva(p, s.lascia());
		} else if (action.equals("tavolo")) {
			Tavolo.porta(p);
			return;
		} else if (action.equals("rilascio") && s.di(Quale.ALBA, day) && Associazioni.rilascio(day)) {
			Uscite.Meta m = Associazioni.dove(day);
			Pagine.portami(p, Associazioni.t("rilascio"), m.postaX(), m.postaZ());
			return;
		} else if (action.equals("serata") && s.di(Quale.ALBA, day) && s.serata() < day - 6) {
			SERATE.put(p.getUUID(), new Serata(domande(p.getUUID().getLeastSignificantBits() ^ day * 7919L)));
		} else if (action.startsWith("risposta/") && action.length() == 10) {
			risponde(p, s, day, action.charAt(9) - '0');
		} else if (action.equals("conta") && s.di(Quale.ZAMPA, day)) {
			Censimento.comincia(p, day, hour);
			return;
		} else if (action.equals("basta")) {
			Censimento.basta(p);
		} else if (action.equals("consegna")) {
			Censimento.consegna(p);
		}
		Pagine.rinfresca(p, "sede");
	}

	/** Five on what one must not do, on first aid, on how one behaves: nothing on how something works. */
	static List<Domanda> domande(long seed) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed));
		List<Domanda> all = new ArrayList<>(Domande.tutte().stream().filter(q -> q.materia() == Materia.SICUREZZA || q.materia() == Materia.SOCCORSO || q.materia() == Materia.ETICA).toList()), out = new ArrayList<>();
		while (out.size() < Associazioni.parte("serata").get("domande").getAsInt()) {
			out.add(all.remove(rng.nextInt(all.size())).mischiata(rng));
		}
		return out;
	}

	private static void risponde(ServerPlayer p, Socio s, long day, int k) {
		Serata e = SERATE.get(p.getUUID());
		if (e == null || e.n >= e.domande.size() || k < 0 || k > 2) {
			return;
		}
		boolean right = e.domande.get(e.n).giusta() == k;
		e.giuste += right ? 1 : 0;
		e.n++;
		p.sendOverlayMessage(Associazioni.t(right ? "serata.giusta" : "serata.sbagliata").copy().withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (e.n >= e.domande.size()) {
			SERATE.remove(p.getUUID());
			boolean well = e.giuste >= Associazioni.parte("serata").get("giuste").getAsInt();
			Carte.salva(p, s.risponde(day, well));
			p.sendSystemMessage(Associazioni.t(well ? "serata.bene" : "serata.male", e.giuste, e.domande.size()).copy().withStyle(well ? ChatFormatting.GREEN : ChatFormatting.WHITE));
			if (well) {
				stima(p, 1);
			}
		}
	}

	/** Nothing in money: what the town thinks of one. */
	static void stima(ServerPlayer p, int points) {
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, points));
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!Parte.CACCIA.acceso()) {
			return;
		}
		Tavolo.tick(city, day, hour);
		Rilascio.tick(city, day, hour);
		if (!Associazioni.sede(day, hour)) {
			return;
		}
		for (Quale q : Quale.values()) {
			int[] near = q.zona();
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - near[0], p.getZ() - near[1]) < VICINO + 130)) {
				continue;
			}
			OurPlaces.Place at = luogo(q);
			Premises.Place in = at == null ? null : Premises.at(at.doorX(), at.doorZ(), Util.backgroundExecutor());
			if (in == null || in.posts().isEmpty()) {
				continue;
			}
			Premises.Spot s = in.posts().getFirst();
			Custodi.tiene(city, "sede/" + q.id(), 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= (q == Quale.ALBA ? 45 : 24) && r.identity().age() <= (q == Quale.ALBA ? 74 : 60), s.x(), s.y(), s.z(), s.way(), null, q == Quale.ALBA ? Accessorio.COPPOLA : null,
					Accessorio.PENNA, Gesto.SCRIVE);
		}
	}
}
