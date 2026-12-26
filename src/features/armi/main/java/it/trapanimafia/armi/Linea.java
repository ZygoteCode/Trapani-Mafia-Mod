package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Famiglia;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.FoglioTiro.Colpo;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.SezioneTiro;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The line where one shoots at paper (phase 29 [AR-13, AR-14]): ten shots a sheet, from one's own lane; what one has lent by the section stays in the section; the whistle, now and then, and everybody stops; a warning, a second one, and for
 * that day it is over. Beside who plays there are the members, and one hears them. Server thread.
 */
final class Linea {
	static final String T = "trapani_mafia.armi.linea.";
	/** The numbers of what belongs to the section, and how many magazines go with it. */
	static final int DELLA_SEZIONE = 99, CARICATORI = 5;
	/** How often everybody stops, and for how long, in ticks. */
	private static final int OGNI = 4_200, FERMI = 200;
	/** How far from the way of the lanes one may turn with something in it, in degrees. */
	static final double GIRA = 70;

	/** Somebody at the benches. */
	private static final class Turno {
		final List<Colpo> colpi = new ArrayList<>();
		int avvisi;
		boolean cuffie, gara;
		long pausa, inizio = -1;
		String arma = "";
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final Map<UUID, Colpo> COLPITO = new HashMap<>();
	private static final Map<UUID, List<Colpo>> ULTIMI = new HashMap<>();
	private static final Map<UUID, String> ULTIMA = new HashMap<>();
	private static long fermi = Long.MIN_VALUE, prossimi = Long.MIN_VALUE;

	private Linea() {
	}

	static void clear() {
		TURNI.clear();
		COLPITO.clear();
		ULTIMI.clear();
		ULTIMA.clear();
		fermi = prossimi = Long.MIN_VALUE;
	}

	private static boolean aperta(long day, double hour) {
		return Parte.POLIGONO.acceso() && (Uffici.sezione(day, hour) || Uffici.gara(day, hour));
	}

	static void register() {
		Luoghi.aggiungi((p, day, hour) -> !Sezione.linea(p) ? null : new Luoghi.Qui(Luogo.POLIGONO, aperta(day, hour) && Carte.quaderno(p).fuori() != day));
		Sparo.sagoma((city, p, a, eye, look, wall) -> {
			if (!Sezione.linea(p)) {
				return null;
			}
			Telaio t = Sezione.telaio();
			double u = t.pu(eye.x, eye.z), v = t.pv(eye.x, eye.z), du = t.pu(eye.x + look.x, eye.z + look.z) - u, dv = t.pv(eye.x + look.x, eye.z + look.z) - v;
			Colpo c = FoglioTiro.colpo(u, v, eye.y - Sezione.livello(), du, dv, look.y);
			double far = c == null ? 0 : (FoglioTiro.centro(0)[1] - v) / dv;
			if (c == null || !c.sulFoglio() || far > wall + 0.6 || far > a.raggio()) {
				return null;
			}
			COLPITO.put(p.getUUID(), c);
			return eye.add(look.scale(far));
		});
		Sparo.ascolta((city, what) -> {
			Colpo c = COLPITO.remove(what.chi().getUUID());
			if (what.qui().luogo() == Luogo.POLIGONO) {
				sparato(city, what.chi(), what.arma(), c);
			}
		});
		Pagine.register("linea", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.equals("foglio")) {
					List<Colpo> last = ULTIMI.getOrDefault(p.getUUID(), List.of());
					return PaginaLuoghi.foglio(last, ULTIMA.getOrDefault(p.getUUID(), ""), Carte.quaderno(p));
				}
				return PaginaLuoghi.linea(Carte.di(p), Carte.quaderno(p), Carte.giorno(p), haDellaSezione(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("noleggia/")) {
					noleggia(p, action.substring(9), false);
				} else if (action.equals("rendi")) {
					riprende(p, "reso");
				}
			}
		});
	}

	// ------------------------------------------------------------------ what the section lends

	static boolean dellaSezione(ItemStack s) {
		int number = Carica.di(s).matricola();
		return (s.getItem() instanceof ArmaItem || s.getItem() instanceof CaricatoreItem) && number > 0 && number <= DELLA_SEZIONE;
	}

	static boolean haDellaSezione(ServerPlayer p) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (dellaSezione(p.getInventory().getItem(k))) {
				return true;
			}
		}
		return false;
	}

	/** One of the two things for paper, with its magazines full. @return whether it has been given */
	static boolean noleggia(ServerPlayer p, String what, boolean race) {
		Arma a = Catalogo.arma(what);
		Documenti d = Carte.di(p);
		long day = Carte.giorno(p);
		if (a == null || a.famiglia() != Famiglia.TIRO || !d.ha(Documento.TESSERA, day) || !d.ha(Documento.MANEGGIO, day) || Carte.quaderno(p).fuori() == day || !aperta(day, Carte.ora(p))) {
			return false;
		}
		if (!race && !EconomyService.pay(p, Dati.prezzo("linea"), "trapani_mafia.ledger.sezione_tiro", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		riprende(p, null);
		int number = 1 + (int) Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits()), (long) DELLA_SEZIONE);
		ItemStack gun = new ItemStack(ArmiFeature.di(what));
		Carica.metti(gun, Carica.NUOVA.matricola(number));
		InMano.rende(p, gun);
		for (int k = 0; k < CARICATORI; k++) {
			InMano.rende(p, caricatore(number, Catalogo.CARICATORE));
		}
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.SCATTI, SoundSource.PLAYERS, 0.6f, 1);
		p.sendSystemMessage(Component.translatable(T + "prestito").withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** A magazine that goes back to the section with what it belongs to. */
	static ItemStack caricatore(int number, int rounds) {
		ItemStack mag = new ItemStack(ArmiFeature.CARICATORE);
		mag.set(Carica.DATO, new Carica(number, 0, 0, false, false));
		mag.set(Carica.CONTA, rounds);
		return mag;
	}

	/** Whatever belongs to the section goes back to it; {@code how} the words for it, or none. */
	static void riprende(ServerPlayer p, String how) {
		boolean any = false;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (dellaSezione(p.getInventory().getItem(k))) {
				p.getInventory().setItem(k, ItemStack.EMPTY);
				any = true;
			}
		}
		if (any && how != null) {
			p.sendSystemMessage(Component.translatable(T + how).withStyle(ChatFormatting.GRAY));
		}
	}

	// ------------------------------------------------------------------ the shots

	/** One enters the race: from now on the sheet counts. */
	static void gara(ServerPlayer p) {
		Turno t = TURNI.computeIfAbsent(p.getUUID(), k -> new Turno());
		t.gara = true;
		t.colpi.clear();
		t.inizio = -1;
	}

	static boolean inGara(ServerPlayer p) {
		Turno t = TURNI.get(p.getUUID());
		return t != null && t.gara;
	}

	private static void sparato(ServerLevel city, ServerPlayer p, Arma a, Colpo c) {
		Turno t = TURNI.computeIfAbsent(p.getUUID(), k -> new Turno());
		long now = city.getGameTime();
		int own = SezioneTiro.corsia(Sezione.telaio().pu(p.getX(), p.getZ()));
		if (now < fermi) {
			avviso(city, p, t, "fischio");
			return;
		}
		if (c != null && c.corsia() != own) { // somebody else's sheet
			avviso(city, p, t, "altrui");
			c = null;
		}
		if (!t.cuffie && !Rumore.cuffie.test(p)) {
			t.cuffie = true;
			p.sendSystemMessage(Component.translatable(T + "cuffie").withStyle(ChatFormatting.YELLOW));
		}
		if (t.inizio < 0) {
			t.inizio = now;
			t.arma = a.id();
		}
		Colpo mine = c == null ? new Colpo(own, 99, 99, 0) : c;
		t.colpi.add(mine);
		p.sendOverlayMessage(Component.translatable(T + (mine.punti() == 0 ? "fuori_foglio" : "punti"), mine.punti(), t.colpi.size(), FoglioTiro.SERIE, FoglioTiro.punti(t.colpi)).withStyle(mine.punti() >= 9 ? ChatFormatting.GOLD : mine.punti() > 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY));
		mostra(p, t);
		if (t.colpi.size() >= FoglioTiro.SERIE) {
			finisce(city, p, t);
		}
	}

	private static void finisce(ServerLevel city, ServerPlayer p, Turno t) {
		int points = FoglioTiro.punti(t.colpi);
		ULTIMI.put(p.getUUID(), List.copyOf(t.colpi));
		ULTIMA.put(p.getUUID(), t.arma);
		Quaderno q = Carte.quaderno(p).foglio(t.arma, points);
		Carte.salva(p, q);
		if (t.gara) {
			t.gara = false;
			Gare.consegna(p, Classifica.Gara.CARTA, points);
		}
		t.colpi.clear();
		t.inizio = -1;
		city.playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.7f, 1);
		it.trapanimafia.core.TrapaniScheduler.later(24, s -> {
			if (Sezione.dentro(p)) {
				Pagine.mostra(p, "linea:foglio");
			}
		});
	}

	private static void mostra(ServerPlayer p, Turno t) {
		if (!ServerPlayNetworking.canSend(p, Messaggi.Punti.TYPE)) {
			return;
		}
		List<Integer> at = new ArrayList<>();
		for (Colpo c : t.colpi) {
			at.add((int) Math.round(Math.clamp(c.x() / FoglioTiro.RAGGIO, -1.3, 1.3) * 100));
			at.add((int) Math.round(Math.clamp(c.y() / FoglioTiro.RAGGIO, -1.4, 1.4) * 100));
		}
		ServerPlayNetworking.send(p, new Messaggi.Punti(t.gara ? 2 : 1, at, FoglioTiro.punti(t.colpi), FoglioTiro.SERIE));
	}

	/** A word from who runs the line; the second one is the last of the day. */
	private static void avviso(ServerLevel city, ServerPlayer p, Turno t, String why) {
		long now = city.getGameTime();
		if (now < t.pausa) {
			return;
		}
		t.pausa = now + 60;
		t.avvisi++;
		CittadinoEntity officer = Sezione.chi("direttore");
		city.playSound(null, officer == null ? p.blockPosition() : officer.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 0.9f, 1);
		boolean out = t.avvisi > 1;
		if (officer != null) {
			officer.face(p, 80);
			officer.gesture(Gesto.INDICA);
			Spoken.key("trapani_mafia.armi.direttore.avviso." + why).aloud(officer, 90);
		}
		p.sendSystemMessage(Component.translatable(T + "avviso." + why).withStyle(ChatFormatting.YELLOW));
		if (out) {
			ItemStack held = p.getMainHandItem();
			if (held.getItem() instanceof ArmaItem && !Carica.di(held).custodia()) {
				InMano.custodia(p, held);
			}
			riprende(p, null);
			Carte.salva(p, Carte.quaderno(p).fuori(Carte.giorno(p)));
			TURNI.remove(p.getUUID());
			p.sendSystemMessage(Component.translatable(T + "fuori").withStyle(ChatFormatting.RED));
		}
	}

	// ------------------------------------------------------------------ every tick

	static void tick(ServerLevel city, long now, long day, double hour) {
		boolean open = aperta(day, hour);
		if (now % 20 == 7) {
			for (ServerPlayer p : city.players()) {
				if (haDellaSezione(p) && !(open && Sezione.dentro(p))) {
					riprende(p, open ? "ripreso" : "chiude");
				}
			}
			TURNI.keySet().removeIf(id -> !(city.getEntity(id) instanceof ServerPlayer p) || !Sezione.dentro(p));
		}
		if (!open || !Sezione.vicino(city)) {
			return;
		}
		if (now % 5 == 2) {
			for (ServerPlayer p : city.players()) {
				if (Sezione.linea(p)) {
					guarda(city, p, now);
				}
			}
		}
		if (now % 20 == 11) {
			fischio(city, now);
			soci(city, now, day, hour);
		}
	}

	/** What who runs the line looks at: where it looks when there is something in it, who has gone beyond the yellow line. */
	private static void guarda(ServerLevel city, ServerPlayer p, long now) {
		Telaio t = Sezione.telaio();
		ItemStack held = p.getMainHandItem();
		boolean ready = held.getItem() instanceof ArmaItem && !Carica.di(held).custodia() && Carica.di(held).colpi() > 0;
		if (ready) {
			Vec3 look = p.getLookAngle();
			double ahead = t.pv(p.getX() + look.x, p.getZ() + look.z) - t.pv(p.getX(), p.getZ());
			if (Math.toDegrees(Math.acos(Math.clamp(ahead, -1, 1))) > GIRA) {
				avviso(city, p, TURNI.computeIfAbsent(p.getUUID(), k -> new Turno()), "gira");
			}
		}
		if (t.pv(p.getX(), p.getZ()) > SezioneTiro.LINEA_V + 0.7 && now >= fermi) {
			avviso(city, p, TURNI.computeIfAbsent(p.getUUID(), k -> new Turno()), "linea");
		}
	}

	/** Every few minutes, when somebody who plays is there: the whistle, everybody stops, and after a while one starts again. */
	private static void fischio(ServerLevel city, long now) {
		if (city.players().stream().noneMatch(Sezione::linea)) {
			prossimi = now + OGNI / 2;
			return;
		}
		if (prossimi == Long.MIN_VALUE || prossimi - now > OGNI) {
			prossimi = now + OGNI / 2;
		}
		CittadinoEntity officer = Sezione.chi("direttore");
		if (now >= prossimi && officer != null) {
			prossimi = now + OGNI;
			fermi = now + FERMI;
			officer.gesture(Gesto.ALT);
			city.playSound(null, officer.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 1, 0.95f);
			Spoken.key("trapani_mafia.armi.direttore.ferma").aloud(officer, 100);
			dice(city, "ferma", ChatFormatting.RED);
		} else if (fermi != Long.MIN_VALUE && now >= fermi) {
			fermi = Long.MIN_VALUE;
			if (officer != null) {
				officer.gesture(Gesto.AVANTI);
				Spoken.key("trapani_mafia.armi.direttore.riprende").aloud(officer, 80);
			}
			dice(city, "riprende", ChatFormatting.GREEN);
		}
	}

	private static void dice(ServerLevel city, String key, ChatFormatting colour) {
		for (ServerPlayer p : city.players()) {
			if (Sezione.linea(p)) {
				p.sendOverlayMessage(Component.translatable(T + key).withStyle(colour));
			}
		}
	}

	/** The members on their lanes: one takes aim, one lets one go, the paper has another hole. */
	private static void soci(ServerLevel city, long now, long day, double hour) {
		for (int k = 0; k < SezioneTiro.CORSIE; k++) {
			CittadinoEntity e = Sezione.chi("linea/" + k);
			if (e == null) {
				continue;
			}
			Arma a = Catalogo.arma(k % 2 == 0 ? "carabina_tiro" : "pistola_tiro");
			if (e.getMainHandItem().getItem() != ArmiFeature.di(a.id())) {
				ItemStack gun = new ItemStack(ArmiFeature.di(a.id()));
				Carica.metti(gun, new Carica(DELLA_SEZIONE, a.colpi(), 0, false, true));
				CitizenAccessories.carry(e, gun);
			}
			if (now < fermi || Math.floorMod(CityHash.mix(now / 20 * 31 + k * 7919L), 6L) != 0) {
				continue;
			}
			Vec3 from = e.getEyePosition();
			Rumore.sparo(city, from, a, Luogo.POLIGONO);
			Telaio t = Sezione.telaio();
			city.sendParticles(ParticleTypes.SMOKE, t.px(SezioneTiro.CORSIA_U + SezioneTiro.CORSIA_PASSO * k, SezioneTiro.BANCO_V + 0.6), from.y - 0.1, t.pz(SezioneTiro.CORSIA_U + SezioneTiro.CORSIA_PASSO * k, SezioneTiro.BANCO_V + 0.6), 3, 0.04, 0.04, 0.04, 0.01);
			double[] end = {SezioneTiro.CORSIA_U + SezioneTiro.CORSIA_PASSO * k + (Math.floorMod(now, 7) - 3) * 0.08, SezioneTiro.ARGINE_V0 + 0.6};
			city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState()), t.px(end[0], end[1]), Sezione.livello() + 1.4, t.pz(end[0], end[1]), 6, 0.05, 0.05, 0.05, 0.02);
		}
	}
}
