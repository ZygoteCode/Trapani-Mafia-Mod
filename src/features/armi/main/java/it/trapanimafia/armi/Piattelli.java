package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.CampoPiattelli;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Twenty-five clays (phase 29 [AR-15]): five from each of five plates. One stands on the plate, loads, takes aim; the clay leaves by itself a moment later, from one of three machines, and nobody knows from which. One of them is in the air
 * at a time. The members shoot too, when nobody who plays is at it. Server thread.
 */
final class Piattelli {
	static final String T = "trapani_mafia.armi.piattelli.";

	private static final class Serie {
		final long seme;
		final boolean gara;
		final List<Integer> esiti = new ArrayList<>();
		int mira;
		long prossimo;
		PiattelloEntity volo;

		Serie(long seed, boolean race) {
			seme = seed;
			gara = race;
		}

		int punti() {
			return esiti.stream().mapToInt(k -> k).sum();
		}
	}

	private static final Map<UUID, Serie> SERIE = new HashMap<>();
	private static final Map<UUID, List<Integer>> ULTIME = new HashMap<>();
	/** The clay of a member, and when it will be hit, or never. */
	private static PiattelloEntity socio;
	private static long colpo, prossimo;
	private static int pedana = -1;

	private Piattelli() {
	}

	static void clear() {
		SERIE.clear();
		ULTIME.clear();
		socio = null;
		pedana = -1;
		colpo = prossimo = 0;
	}

	static void register() {
		Bersaglio.conosce(e -> e instanceof PiattelloEntity ? Bersaglio.SAGOMA : null);
		Luoghi.aggiungi((p, day, hour) -> !Ventobasso.dentro(p) || !Ventobasso.pedane(p) ? null : new Luoghi.Qui(Luogo.PIATTELLI, Parte.POLIGONO.acceso() && Uffici.piattelli(day, hour)));
		Pagine.register("piattelli", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return about.equals("esito") ? PaginaLuoghi.serie(ULTIME.getOrDefault(p.getUUID(), List.of()), Carte.quaderno(p)) : PaginaLuoghi.ventobasso(Carte.di(p), Carte.quaderno(p), Carte.giorno(p), SERIE.containsKey(p.getUUID()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("comincia")) {
					comincia(p, false);
				} else if (action.equals("basta")) {
					SERIE.remove(p.getUUID());
					mostra(p, null);
				}
			}
		});
	}

	static boolean inGara(ServerPlayer p) {
		Serie s = SERIE.get(p.getUUID());
		return s != null && s.gara;
	}

	/** A series is begun: paid for, but for that of a race. */
	static void comincia(ServerPlayer p, boolean race) {
		long day = Carte.giorno(p);
		if (SERIE.containsKey(p.getUUID()) || !Uffici.piattelli(day, Carte.ora(p)) || !Carte.ha(p, Documento.PORTO_SPORTIVO) && !Carte.ha(p, Documento.PORTO_CACCIA)) {
			return;
		}
		if (!race && !EconomyService.pay(p, Dati.prezzo("piattelli"), "trapani_mafia.ledger.piattelli", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi").withStyle(ChatFormatting.YELLOW));
			return;
		}
		SERIE.put(p.getUUID(), new Serie(p.level().getGameTime() * 31 + p.getUUID().getLeastSignificantBits(), race));
		mostra(p, SERIE.get(p.getUUID()));
		p.sendSystemMessage(Component.translatable(T + "comincia").withStyle(ChatFormatting.GRAY));
	}

	private static void mostra(ServerPlayer p, Serie s) {
		if (ServerPlayNetworking.canSend(p, Messaggi.Punti.TYPE)) {
			ServerPlayNetworking.send(p, s == null ? new Messaggi.Punti(0, List.of(), 0, 0) : new Messaggi.Punti(s.gara ? 4 : 3, List.copyOf(s.esiti), s.punti(), Volo.PIATTELLI));
		}
	}

	private static PiattelloEntity lancia(ServerLevel city, long series, int n, UUID whose) {
		Telaio t = Ventobasso.telaio();
		Volo.Lancio l = Volo.lancio(series, n);
		double[] from = Volo.bocca(l), step = Volo.passo(l);
		Vec3 at = new Vec3(t.px(from[0], from[2]), Ventobasso.livello() + from[1], t.pz(from[0], from[2]));
		Vector3f way = new Vector3f((float) (t.px(from[0] + step[0], from[2] + step[2]) - at.x), (float) step[1], (float) (t.pz(from[0] + step[0], from[2] + step[2]) - at.z));
		city.playSound(null, at.x, at.y, at.z, ArmiSuoni.MACCHINA, SoundSource.BLOCKS, 1.6f, 1);
		return PiattelloEntity.lancia(city, at, way, whose);
	}

	/** One has come down, in dust or whole. */
	static void finito(ServerLevel city, PiattelloEntity e, boolean hit) {
		if (e == socio) {
			socio = null;
			prossimo = city.getGameTime() + 90;
			return;
		}
		Serie s = e.di == null ? null : SERIE.get(e.di);
		if (s == null || s.volo != e || !(city.getEntity(e.di) instanceof ServerPlayer p)) {
			return;
		}
		s.volo = null;
		s.mira = 0;
		s.prossimo = city.getGameTime() + 24;
		s.esiti.add(hit ? 1 : 0);
		mostra(p, s);
		p.sendOverlayMessage(Component.translatable(T + (hit ? "rotto" : "intero"), s.punti(), s.esiti.size()).withStyle(hit ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		if (s.esiti.size() >= Volo.PIATTELLI) {
			SERIE.remove(p.getUUID());
			ULTIME.put(p.getUUID(), List.copyOf(s.esiti));
			Carte.salva(p, Carte.quaderno(p).piattelli(s.punti()));
			if (s.gara) {
				Gare.consegna(p, Classifica.Gara.PIATTELLI, s.punti());
			}
			CittadinoEntity head = Ventobasso.chi("direttore");
			if (head != null) {
				head.face(p, 100);
				head.gesture(s.punti() >= 15 ? Gesto.APPLAUDE : Gesto.MANO_A_CARCIOFO);
				Spoken.key("trapani_mafia.armi.circolo.serie." + (s.punti() >= 21 ? "bene" : s.punti() >= 12 ? "cosi" : "male")).aloud(head, 110);
			}
			it.trapanimafia.core.TrapaniScheduler.later(30, server -> {
				mostra(p, null);
				Pagine.mostra(p, "piattelli:esito");
			});
		} else if (s.esiti.size() % Volo.PER_PEDANA == 0) {
			p.sendSystemMessage(Component.translatable(T + "cambia", Volo.pedana(s.esiti.size()) + 1).withStyle(ChatFormatting.WHITE));
		}
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now, long day, double hour) {
		if (SERIE.isEmpty() && socio == null && now % 20 != 5) {
			return;
		}
		boolean open = Parte.POLIGONO.acceso() && Uffici.piattelli(day, hour);
		for (Iterator<Map.Entry<UUID, Serie>> i = SERIE.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Serie> e = i.next();
			if (!(city.getEntity(e.getKey()) instanceof ServerPlayer p) || !Ventobasso.dentro(p) || !open && e.getValue().volo == null) {
				i.remove();
				if (city.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer gone) {
					mostra(gone, null);
					gone.sendSystemMessage(Component.translatable(T + "lasciata").withStyle(ChatFormatting.YELLOW));
				}
				continue;
			}
			turno(city, p, e.getValue(), now);
		}
		if (open && Ventobasso.vicino(city)) {
			soci(city, now);
		}
	}

	private static void turno(ServerLevel city, ServerPlayer p, Serie s, long now) {
		if (s.volo != null) {
			if (s.volo.isRemoved()) { // gone with its chunk: it is given again
				s.volo = null;
				s.mira = 0;
			}
			return;
		}
		int n = s.esiti.size(), k = Volo.pedana(n);
		Telaio t = Ventobasso.telaio();
		double off = Math.hypot(Ventobasso.u(p) - CampoPiattelli.PEDANE_U[k], Ventobasso.v(p) - CampoPiattelli.PEDANE_V);
		if (off > 1.15) {
			s.mira = 0;
			if (now % 8 == 0) {
				city.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, false, t.px(CampoPiattelli.PEDANE_U[k], CampoPiattelli.PEDANE_V), Ventobasso.livello() + 0.8, t.pz(CampoPiattelli.PEDANE_U[k], CampoPiattelli.PEDANE_V), 2, 0.25, 0.3, 0.25, 0);
			}
			if (now % 30 == 0) {
				p.sendOverlayMessage(Component.translatable(T + "pedana", k + 1));
			}
			return;
		}
		boolean ready = p.isUsingItem() && p.getUseItem().getItem() instanceof ArmaItem gun && gun.arma().dove().contains(Catalogo.Dove.PIATTELLI) && Carica.di(p.getUseItem()).colpi() > 0;
		if (!ready) {
			s.mira = 0;
			if (now % 40 == 0) {
				p.sendOverlayMessage(Component.translatable(T + "pronto", n + 1, Volo.PIATTELLI));
			}
			return;
		}
		if (now >= s.prossimo && socio == null && altri(s) && ++s.mira >= 10 + Volo.attesa(s.seme, n)) {
			s.volo = lancia(city, s.seme, n, p.getUUID());
		}
	}

	/** Whether nobody else's clay is in the air. */
	private static boolean altri(Serie mine) {
		return SERIE.values().stream().noneMatch(o -> o != mine && o.volo != null);
	}

	/** The members, in turn, when nobody who plays is about to shoot: a clay, a moment, a shot; two out of three are dust. */
	private static void soci(ServerLevel city, long now) {
		if (socio != null) {
			if (socio.isRemoved()) {
				socio = null;
			} else if (now == colpo) {
				CittadinoEntity e = Ventobasso.chi("pedana/" + pedana);
				Arma a = Catalogo.arma("fucile_caccia");
				if (e != null) {
					Rumore.sparo(city, e.getEyePosition(), a, Luogo.PIATTELLI);
					if (Math.floorMod(CityHash.mix(now), 3L) != 0) {
						PiattelloEntity hit = socio;
						hit.disfa(city);
					}
				}
			}
			return;
		}
		if (now % 20 != 5 || now < prossimo || SERIE.values().stream().anyMatch(s -> s.volo != null || s.mira > 0)) {
			return;
		}
		List<Integer> here = new ArrayList<>();
		for (int k = 0; k < Volo.PEDANE; k++) {
			CittadinoEntity e = Ventobasso.chi("pedana/" + k);
			if (e != null) {
				here.add(k);
				if (!(e.getMainHandItem().getItem() instanceof ArmaItem)) {
					ItemStack gun = new ItemStack(ArmiFeature.FUCILE);
					Carica.metti(gun, new Carica(Linea.DELLA_SEZIONE, 2, 0, false, false));
					CitizenAccessories.carry(e, gun);
				}
			}
		}
		if (here.isEmpty()) {
			return;
		}
		pedana = here.get((int) Math.floorMod(now / 20, (long) here.size()));
		socio = lancia(city, day(now), (int) Math.floorMod(now / 20, 25L), null);
		colpo = now + 16 + Math.floorMod(CityHash.mix(now * 7), 9L);
	}

	private static long day(long now) {
		return now / 24_000 * 7919 + 3;
	}
}
