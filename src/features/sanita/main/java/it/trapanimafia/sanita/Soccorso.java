package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.Intervento.Fase;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * One rescue (phase 27 [OS-3, OS-4, OS-5, OS-28]): the ambulance the centre has sent, its crew, the stretcher, and who they have come for, a player or somebody of the town, from the call to the door of the hospital. Server thread.
 */
final class Soccorso {
	/** How many steps away who has called may be before they are looked for where they are now; how far is too far. */
	private static final double ALTROVE = 6, SPARITO = 70;
	/** How far one sees an ambulance come into the world; how many ticks the eyes are shut on a long road, and after how many of them one is there. */
	private static final double VISTO = 40;
	static final int BUIO = 110, LA = 34;

	final int id;
	/** Who it is for: a player, or one of the town. */
	final UUID chi;
	final boolean giocatore;
	/** Who has called, or null when it went by itself. */
	final UUID chiamante;
	final String condizione;
	final Assegnazione mezzo;
	final Destinazione.Scelta dove;
	/** How many hours whoever is waited for had been unwell before somebody called. */
	double atteso;
	/** Whether who is waited for cannot say anything. */
	boolean svenuto;
	/** Where they are, or were. */
	private double x, z;

	Fase fase = Fase.ATTESA;
	private long da;
	private int dura;
	private CompletableFuture<Accesso[]> ricerca;
	private Accesso strada, rampa;
	private Corsa corsa, auto;
	private Discesa.Piano piano;
	private BarellaEntity barella;
	private Trasporto.Viaggio viaggio;
	private boolean rifiuta, chiesto, inOspedale, congedati, finito;
	private int detto;
	private long buio = Long.MIN_VALUE;
	/** Who comes along: the friends of a player. */
	private final Set<UUID> insieme = new java.util.HashSet<>();

	Soccorso(int id, UUID chi, boolean giocatore, UUID chiamante, String condizione, Assegnazione mezzo, Destinazione.Scelta dove, double x, double z, boolean svenuto, long now) {
		this.id = id;
		this.chi = chi;
		this.giocatore = giocatore;
		this.chiamante = chiamante;
		this.condizione = condizione;
		this.mezzo = mezzo;
		this.dove = dove;
		this.x = x;
		this.z = z;
		this.svenuto = svenuto;
		da = now;
		cercaStrada();
	}

	String key() {
		return "118/" + id;
	}

	Condizione cosa() {
		return Condizione.di(condizione);
	}

	private int quanti() {
		return mezzo.medico() ? 3 : 2;
	}

	/** The streets, aside: to who waits, and to the ramp of the hospital. */
	private void cercaStrada() {
		double px = x, pz = z;
		int[] ps = dove.verso().ps();
		double[] post = {mezzo.da().sosta()[0], mezzo.da().sosta()[1]};
		long seed = id * 31L + 7;
		ricerca = CompletableFuture.supplyAsync(() -> {
			Accesso ramp = null, here = null;
			try {
				CityRepository.Loaded there = CityRepository.at(ps[0], ps[1]), data = CityRepository.at((int) px, (int) pz);
				ramp = there == null ? null : Accesso.cerca(there, ps[0] + 0.5, ps[1] + 0.5, new double[] {px, pz}, null, seed);
				double[] to = ramp == null ? new double[] {ps[0], ps[1]} : ramp.arrivo().getLast();
				here = data == null ? null : Accesso.cerca(data, px, pz, post, to, seed + 1);
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Soccorso a {}, {}", px, pz, e);
			}
			return new Accesso[] {here, ramp};
		}, Util.backgroundExecutor());
	}

	/** Who is waited for, if they are about. */
	Entity paziente(ServerLevel city) {
		if (giocatore) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(chi);
			return p != null && p.level() == city ? p : null;
		}
		return ResidentsFeature.director().entityOf(chi);
	}

	ServerPlayer player(ServerLevel city) {
		return giocatore && paziente(city) instanceof ServerPlayer p ? p : null;
	}

	private void passa(Fase to, long now) {
		fase = to;
		da = now;
		detto = 0;
		dura = Intervento.ticks(to, piano == null ? 0 : piano.passi(), mezzo.medico(), cosa());
	}

	/** Whether somebody of the crew is by who has fainted. */
	boolean accanto() {
		return fase.ordinal() >= Fase.VALUTAZIONE.ordinal() && fase.ordinal() <= Fase.SBARCO.ordinal();
	}

	boolean aBordo() {
		return fase == Fase.TRASPORTO || fase == Fase.SBARCO;
	}

	VehicleEntity ambulanza() {
		return corsa == null ? null : corsa.mezzo();
	}

	/** A friend gets on, beside who drives. */
	boolean accompagna(ServerPlayer p) {
		VehicleEntity v = ambulanza();
		if (v == null || p.getUUID().equals(chi) || fase.ordinal() < Fase.CARICO.ordinal() || fase.ordinal() > Fase.TRASPORTO.ordinal() || p.isPassenger() || !p.startRiding(v)) {
			return false;
		}
		insieme.add(p.getUUID());
		p.sendOverlayMessage(Component.translatable("trapani_mafia.sanita.accompagni"));
		return true;
	}

	/** One stays awake on the road. */
	void sveglio() {
		rifiuta = true;
	}

	/** Every tick. @return whether it is over */
	boolean tick(ServerLevel city, long now) {
		Entity who = paziente(city);
		if (giocatore && who == null) {
			chiudi(city);
			return true;
		}
		if (who != null && fase.ordinal() < Fase.CARICO.ordinal()) {
			x = who.getX();
			z = who.getZ();
		}
		if (barella != null && !barella.isRemoved()) {
			barella.resta();
		}
		switch (fase) {
			case ATTESA -> attesa(city, now);
			case IN_ARRIVO -> {
				if (auto != null) {
					avanzaAuto(city, now);
				}
				if (corsa.avanza(city)) {
					corsa.ferma(city, strada.stop(), mezzo.codice().sirena());
					scendono(city, now);
				}
			}
			case DISCESA -> {
				double gone = Math.max(0, now - da - Intervento.PORTE) * Intervento.PASSO;
				if (now - da >= Intervento.PORTE - 6) {
					muovi(city, now, gone, false);
				}
				if (now - da >= dura) {
					dice(city, svenuto ? "svenuto" : "valuta", 0);
					passa(Fase.VALUTAZIONE, now);
				}
			}
			case VALUTAZIONE -> valuta(city, who, now);
			case CARICO -> {
				if (now - da == dura / 2 && who != null) {
					sale(city, who);
				}
				if (now - da >= dura) {
					if (barella != null) {
						barella.come(BarellaEntity.Come.ALTA);
					}
					passa(Fase.RITORNO, now);
				}
			}
			case RITORNO -> {
				double all = piano.passi(), gone = Math.min(all, (now - da) * Intervento.CARICA);
				tiene(city, who);
				if (gone < all) {
					muovi(city, now, all - gone, true);
				} else if (now - da >= dura - Intervento.PORTE && !congedati) {
					imbarca(city);
				}
				if (now - da >= dura) {
					if (giocatore && !(who instanceof ServerPlayer p && p.getRootVehicle() == ambulanza()) && !svenuto) {
						lascia(city, now); // got off at the last moment: nobody is taken away against their will
					} else {
						parte(city, now);
					}
				}
			}
			case TRASPORTO -> trasporto(city, who, now);
			case SBARCO -> sbarco(city, who, now);
			case RIENTRO -> {
				if (now - da == 60 && !congedati) {
					Volontari.sparisce(key());
					congedati = true;
					corsa.equipaggio("GC");
					corsa.porte(city, false);
				}
				if (now - da == 100) {
					List<double[]> away = strada == null || strada.partenza().isEmpty() ? diritto() : strada.partenza();
					corsa.via(city, inOspedale && rampa != null ? diritto(rampa) : away, strada == null ? 1.2 : strada.corsia());
					if (auto != null) {
						auto.via(city, away, strada == null ? 1.2 : strada.corsia());
					}
				}
				boolean gone = now - da > 100 && corsa.avanza(city) && corsa.sparita();
				if (auto != null && now - da > 100) {
					auto.avanza(city);
				}
				if (gone || now - da > 1_400) {
					passa(Fase.FINE, now);
				}
			}
			case FINE -> {
				chiudi(city);
				return true;
			}
		}
		if (now % 10 == 3) {
			squadra(city, who, now);
		}
		return false;
	}

	// ------------------------------------------------------------------ the road to who waits

	/** Whoever has called has said where, and what they see, and has not hung up: a third of the wait is spared (phase 30 [DD-33]). */
	void chiara() {
		if (fase == Fase.ATTESA) {
			da -= mezzo.secondi() * 20L * 3 / 10;
		}
	}

	private void attesa(ServerLevel city, long now) {
		if (now - da < mezzo.secondi() * 20L || !ricerca.isDone()) {
			return;
		}
		Accesso[] found = ricerca.join();
		strada = found[0];
		rampa = found[1];
		corsa = new Corsa(VehicleType.AMBULANZA, mezzo.medico() ? 1 : 0);
		if (strada == null || !corsa.parte(city, strada.arrivo(), strada.corsia(), mezzo.codice().sirena(), mezzo.medico() ? "GCS" : "GC", VISTO)) {
			if (now - da < mezzo.secondi() * 20L + 200) {
				return; // the streets about may still be loading
			}
			// no street can be driven from anywhere near: they come on foot from the corner, and one is told so
			strada = null;
			ServerPlayer p = player(city);
			if (p != null) {
				Accoglienza.arriva(p, this, true);
			} else if (!giocatore) {
				Accoglienza.residente(city, chi, this);
			}
			passa(Fase.FINE, now);
			return;
		}
		if (mezzo.automedica()) {
			auto = new Corsa(VehicleType.AUTOMEDICA, 0);
		}
		passa(Fase.IN_ARRIVO, now);
	}

	private void avanzaAuto(ServerLevel city, long now) {
		if (now - da == 70) {
			auto.parte(city, it.trapanimafia.provincia.pompieri.Posto.accorcia(strada.arrivo(), 9), strada.corsia(), true, "GC", VISTO);
		} else if (now - da > 70 && auto.mezzo() != null) {
			auto.avanza(city);
		}
	}

	/** Whether one can stand on a column of the world as it is now. */
	private static boolean libero(ServerLevel city, int x, int z) {
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null || !CityTerrain.land(CityRepository.ready(x, z), x, z)) {
			return false;
		}
		int y = CityTerrain.standY(x, z);
		for (int up = 0; up < 2; up++) {
			BlockPos at = new BlockPos(x, y + up, z);
			BlockState s = city.getBlockState(at);
			if (!s.getCollisionShape(city, at).isEmpty() && (up > 0 || s.getCollisionShape(city, at).max(Direction.Axis.Y) > 0.6)) {
				return false;
			}
		}
		return true;
	}

	/** They get off: who, by which door, and the way of the stretcher; to where one is now, if one has moved. */
	private void scendono(ServerLevel city, long now) {
		VehicleEntity v = ambulanza();
		double vx = v == null ? strada.stop()[0] : v.getX(), vz = v == null ? strada.stop()[1] : v.getZ(), yaw = v == null ? strada.stop()[2] : v.getYRot();
		piano = Discesa.scegli(vx, vz, yaw, quanti(), Mth.floor(x), Mth.floor(z), strada.stretto(), (cx, cz) -> libero(city, cx, cz));
		corsa.porte(city, true);
		corsa.equipaggio((piano.resta().contains(0) ? "G" : "") + (piano.resta().contains(1) ? "C" : ""));
		dice(city, "arrivano", 0);
		passa(Fase.DISCESA, now);
	}

	/** Puts the stretcher so many blocks along its way; the head goes first towards the ambulance. */
	private void muovi(ServerLevel city, long now, double along, boolean back) {
		List<int[]> way = piano.cammino();
		double left = along;
		double px = way.getFirst()[0] + 0.5, pz = way.getFirst()[1] + 0.5;
		float yaw = barella == null ? 0 : barella.getYRot();
		for (int k = 1; k < way.size(); k++) {
			double ax = way.get(k - 1)[0] + 0.5, az = way.get(k - 1)[1] + 0.5, bx = way.get(k)[0] + 0.5, bz = way.get(k)[1] + 0.5, d = Math.hypot(bx - ax, bz - az);
			yaw = (float) Math.toDegrees(Math.atan2(-(ax - bx), az - bz)); // the head towards the ambulance
			px = ax + (bx - ax) * Math.min(1, left / d);
			pz = az + (bz - az) * Math.min(1, left / d);
			left -= d;
			if (left <= 0) {
				break;
			}
		}
		if (barella == null || barella.isRemoved()) {
			barella = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
			if (barella == null) {
				return;
			}
			barella.snapTo(px, CityTerrain.surfaceY(city, px, pz), pz, yaw, 0);
			barella.come(BarellaEntity.Come.ALTA);
			city.addFreshEntity(barella);
		}
		barella.porta(px, CityTerrain.surfaceY(city, px, pz), pz, Mth.rotLerp(0.2f, barella.getYRot(), yaw));
		if (now % 32 == 0) {
			city.playSound(null, barella, SanitaSuoni.RUOTE, SoundSource.NEUTRAL, 0.5f, 1f);
		}
	}

	// ------------------------------------------------------------------ by who waits

	private void valuta(ServerLevel city, Entity who, long now) {
		long gone = now - da;
		if (gone == 1 && barella != null) {
			barella.come(BarellaEntity.Come.BASSA);
		}
		int lines = cosa() != null && cosa().rete().equals("cuore") ? 4 : 3;
		int line = (int) (gone * lines / Math.max(1, dura));
		if (line > detto && line < lines) {
			detto = line;
			dice(city, svenuto ? "svenuto" : line == 3 ? "striscia" : "valuta", line);
			if (line == 3) { // the strip comes out of the machine, and the ward knows already (phase 27 [OS-22])
				for (ServerPlayer q : city.players()) {
					if (q.distanceToSqr(x, q.getY(), z) < 64 && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(q, SaluteServer.Striscia.TYPE)) {
						net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(q, new SaluteServer.Striscia(120));
					}
				}
			}
		}
		if (who instanceof ServerPlayer p && !svenuto) {
			if (Math.hypot(p.getX() - x, p.getZ() - z) > ALTROVE || barella != null && p.distanceTo(barella) > SPARITO) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.dove_va").withStyle(ChatFormatting.YELLOW));
			}
			if (gone == dura / 2 && !chiesto) {
				chiesto = true;
				Soccorsi.chiediTrasporto(p, this);
			}
		}
		if (gone >= dura && (svenuto || !giocatore || !chiesto || risposta != null || gone > dura + 400)) {
			if (Boolean.FALSE.equals(risposta)) {
				lascia(city, now);
			} else {
				passa(Fase.CARICO, now);
			}
		}
	}

	/** What a player has answered to who would take them to the hospital; null while they think about it. */
	private Boolean risposta;

	void risponde(boolean yes) {
		risposta = yes;
	}

	private void sale(ServerLevel city, Entity who) {
		if (barella == null) {
			return;
		}
		who.stopRiding();
		who.startRiding(barella, true, true);
		barella.copri(true);
		if (who instanceof ServerPlayer p) {
			sguardo(p);
		}
	}

	/** One looks towards one's own feet, a little up. */
	private void sguardo(ServerPlayer p) {
		float yaw = Mth.wrapDegrees(barella.getYRot() + 180);
		p.forceSetRotation(yaw, false, -24f, false); // a teleport would take them off it
	}

	/** Who cannot stand stays where they are laid, whatever key they press. */
	private void tiene(ServerLevel city, Entity who) {
		if (who != null && svenuto && barella != null && !barella.isRemoved() && who.getVehicle() != barella) {
			who.startRiding(barella, true, true);
		}
	}

	/** Nobody is taken: they have been looked after there, or would not come. */
	private void lascia(ServerLevel city, long now) {
		ServerPlayer p = player(city);
		if (p != null) {
			Accoglienza.sulPosto(p, this);
		}
		if (barella != null) {
			barella.ejectPassengers();
			barella.discard();
			barella = null;
		}
		finito = true;
		passa(Fase.RIENTRO, now);
	}

	/** The stretcher into the ambulance; the doors shut; the crew is aboard. */
	private void imbarca(ServerLevel city) {
		congedati = true;
		VehicleEntity v = ambulanza();
		if (v != null && barella != null) {
			barella.come(BarellaEntity.Come.BASSA);
			barella.startRiding(v, true, true);
			corsa.porte(city, false);
			corsa.equipaggio("GS");
		}
		Volontari.sparisce(key());
	}

	// ------------------------------------------------------------------ to the hospital

	private void parte(ServerLevel city, long now) {
		viaggio = Trasporto.di(Math.max(1, strada.metri()), !strada.partenza().isEmpty(), mezzo.codice().sirena());
		it.trapanimafia.world.Arrivo.prepara(city, dove.verso().ps()[0], dove.verso().ps()[1]); // the hospital, before one gets there
		corsa.riparte(city, strada.partenza().isEmpty() ? diritto() : strada.partenza(), strada.corsia(), mezzo.codice().sirena());
		if (auto != null) {
			auto.via(city, strada.partenza().isEmpty() ? diritto() : strada.partenza(), strada.corsia());
		}
		ServerPlayer p = player(city);
		if (p != null) {
			long clock = city.getServer().overworld().getOverworldClockTime();
			missione = MissioneSoccorso.per(cosa(), x, z, dove.verso(), it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock));
			boolean flies = missione.mezzo() != MissioneSoccorso.Mezzo.NESSUNO;
			p.sendSystemMessage((flies ? Component.translatable("trapani_mafia.volo.verso", missione.molo() != null ? missione.molo().nome() : missione.da().nome(), dove.verso().nome()) : Component.translatable("trapani_mafia.sanita.verso", dove.verso().nome(), viaggio.minuti())).withStyle(ChatFormatting.AQUA));
			if (viaggio.stacco() > 0 && !flies) {
				Soccorsi.chiediSveglio(p, this, viaggio);
			}
		} else {
			Accoglienza.residente(city, chi, this);
		}
		passa(Fase.TRASPORTO, now);
	}

	/** Straight on along the last piece of the way it has come by, for where the streets do not go on. */
	private List<double[]> diritto() {
		return diritto(strada);
	}

	private static List<double[]> diritto(Accesso a) {
		List<double[]> way = a.arrivo();
		double[] p = way.get(way.size() - 2), q = way.getLast();
		double n = Math.max(1e-6, Math.hypot(q[0] - p[0], q[1] - p[1]));
		List<double[]> out = new ArrayList<>();
		for (int k = 1; k <= 12; k++) {
			out.add(new double[] {q[0] + (q[0] - p[0]) / n * 10 * k, q[1] + (q[1] - p[1]) / n * 10 * k});
		}
		return out;
	}

	private void trasporto(ServerLevel city, Entity who, long now) {
		boolean there = corsa.avanza(city);
		if (auto != null) {
			auto.avanza(city);
		}
		if (!giocatore) { // out of sight one of the town is at the hospital
			VehicleEntity v = ambulanza();
			nasce(city, now);
			List<ServerPlayer> with = v == null ? List.of() : tutti(city).stream().filter(q -> q.getRootVehicle() == v).toList();
			if (!with.isEmpty()) {
				if (there || now - da > ACCOMPAGNA) {
					portati(city, with);
					passa(Fase.FINE, now);
				}
				return;
			}
			if (v == null || there || city.getNearestPlayer(v.getX(), v.getY(), v.getZ(), 110, false) == null || now - da > 1_600) {
				passa(Fase.FINE, now);
			}
			return;
		}
		ServerPlayer p = (ServerPlayer) who;
		if (trasferta != null) { // by the sky, or by the sea (phase 27 [OS-25, OS-26])
			if (trasferta.tick(city, now)) {
				trasferta = null;
				inOspedale = true;
				consegna(city);
				passa(Fase.FINE, now);
			}
			return;
		}
		if (missione.mezzo() != MissioneSoccorso.Mezzo.NESSUNO && now - da >= VERSO_LA_PISTA) {
			corsa.togli();
			if (barella != null) {
				barella.ejectPassengers();
				barella.discard();
				barella = null;
			}
			trasferta = new Trasferta(missione, p, tutti(city).stream().filter(q -> q != p).toList(), now);
			return;
		}
		tiene(city, who);
		if (buio != Long.MIN_VALUE) {
			if (now - buio == LA) {
				trasloca(city, p);
			} else if (now - buio >= BUIO - 40 && !ripresa(city, p, now)) {
				arrivati(city, now);
			}
			return;
		}
		if (!svenuto && p.getRootVehicle() != ambulanza() && ambulanza() != null) {
			lascia(city, now);
			return;
		}
		int cut = Trasporto.stacco(viaggio, rifiuta);
		if (cut > 0 && now - da >= cut || corsa.mezzo() == null) {
			buio = now;
			for (ServerPlayer q : tutti(city)) {
				SaluteServer.stacco(q, BUIO, Component.literal(dove.verso().nome()), Component.translatable("trapani_mafia.sanita.dopo", viaggio.minuti()));
			}
			return;
		}
		if (now % 20 == 0 && ReteTempo.conta(cosa()) && !there) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.ospedale.tempo.barra", ReteTempo.barra(minuti()), minuti()));
		}
		if (there) {
			arrivati(city, now);
		} else if (now % 90 == 0) {
			p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(now % 270 == 0 ? SanitaSuoni.RADIO : SanitaSuoni.BIP), SoundSource.NEUTRAL, p.getX(), p.getY(), p.getZ(), 0.4f, 1f, now));
		}
	}

	/** How somebody goes on from here, when the road is not enough; the flight they are on; how long they are driven to it before the eyes shut. */
	private MissioneSoccorso missione = MissioneSoccorso.per(null, 0, 0, null, 0, 0);
	private Trasferta trasferta;
	private static final int VERSO_LA_PISTA = 150;

	/** How long whoever has come along with one of the town rides before the eyes shut on the rest of the road. */
	private static final int ACCOMPAGNA = 520;

	/** One time out of four a child does not wait for the hospital: a cry, and four people who laugh (phase 27 [OS-21]). */
	private void nasce(ServerLevel city, long now) {
		if (now - da == 240 && condizione.equals("travaglio") && Math.floorMod(chi.hashCode() + id, 4) == 0 && ambulanza() != null) {
			city.playSound(null, ambulanza().blockPosition(), SanitaSuoni.VAGITO, SoundSource.NEUTRAL, 0.9f, 1f);
			for (ServerPlayer q : city.players()) {
				if (q.distanceTo(ambulanza()) < 24) {
					q.sendSystemMessage(Component.translatable("trapani_mafia.sanita.dice", Component.translatable("trapani_mafia.sanita.voce.nata." + id % 2)).withStyle(ChatFormatting.LIGHT_PURPLE));
				}
			}
		}
	}

	/** Whoever has come along gets off at the door of the hospital. */
	private void portati(ServerLevel city, List<ServerPlayer> with) {
		int[] at = Ingressi.punto(dove.verso().ps(), 1, 2);
		for (ServerPlayer q : with) {
			SaluteServer.stacco(q, 50, Component.literal(dove.verso().nome()), Component.translatable("trapani_mafia.sanita.accompagnato"));
			q.stopRiding();
			q.teleportTo(city, at[0] + 0.5, CityTerrain.standY(at[0] + 0.5, at[1] + 0.5) + 0.1, at[1] + 0.5, Set.of(), q.getYRot(), 0f, true);
		}
		insieme.clear();
	}

	/** From the first pain to the door of the hospital, as the operations centre writes it down. */
	int minuti() {
		boolean flies = missione.mezzo() != MissioneSoccorso.Mezzo.NESSUNO;
		return ReteTempo.minuti(atteso, mezzo.minuti(), flies ? 8 + missione.minuti() + missione.attesa() / 3 : viaggio == null ? 12 : viaggio.minuti());
	}

	/** Who lies in it, and who has come along. */
	private List<ServerPlayer> tutti(ServerLevel city) {
		List<ServerPlayer> out = new ArrayList<>();
		if (player(city) != null) {
			out.add(player(city));
		}
		for (UUID u : insieme) {
			ServerPlayer q = city.getServer().getPlayerList().getPlayer(u);
			if (q != null && q.level() == city) {
				out.add(q);
			}
		}
		return out;
	}

	/** While the eyes are shut: all of them to the hospital, where the ambulance will come into sight again. */
	private void trasloca(ServerLevel city, ServerPlayer p) {
		corsa.togli();
		if (barella != null) {
			barella.ejectPassengers();
			barella.discard();
			barella = null;
		}
		double[] at = rampa == null ? new double[] {dove.verso().ps()[0] + 0.5, dove.verso().ps()[1] + 0.5} : rampa.ultimi(60).getFirst();
		for (ServerPlayer q : tutti(city)) {
			q.stopRiding();
			q.teleportTo(city, at[0], CityTerrain.standY(at[0], at[1]) + 0.2, at[1], Set.of(), q.getYRot(), q.getXRot(), true);
		}
	}

	/** Before the eyes open: the ambulance again, on the last blocks of its way. @return false where it cannot be: one is at the door already */
	private boolean ripresa(ServerLevel city, ServerPlayer p, long now) {
		if (corsa.mezzo() != null) {
			if (now - buio >= BUIO) {
				buio = Long.MIN_VALUE;
				rifiuta = true;
				viaggio = new Trasporto.Viaggio(60, 10, 0, viaggio.minuti(), true);
				da = now;
			}
			return true;
		}
		if (rampa == null || !corsa.parte(city, rampa.ultimi(60), rampa.corsia(), mezzo.codice().sirena(), "GS", 0)) {
			return now - buio < BUIO + 60;
		}
		barella = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		VehicleEntity v = ambulanza();
		if (barella == null || v == null) {
			return false;
		}
		barella.snapTo(v.getX(), v.getY() + 0.8, v.getZ(), v.getYRot(), 0);
		barella.come(BarellaEntity.Come.BASSA);
		barella.copri(true);
		city.addFreshEntity(barella);
		barella.startRiding(v, true, true);
		p.startRiding(barella, true, true);
		sguardo(p);
		for (ServerPlayer q : tutti(city)) {
			if (q != p) {
				q.startRiding(v, true, true);
			}
		}
		return true;
	}

	/** At the ramp: the doors open, the stretcher comes out and goes in at the door of the emergency department. */
	private void arrivati(ServerLevel city, long now) {
		VehicleEntity v = ambulanza();
		int[] ps = dove.verso().ps();
		inOspedale = true;
		if (v == null || rampa == null) {
			consegna(city);
			passa(Fase.RIENTRO, now);
			return;
		}
		corsa.ferma(city, rampa.stop(), false);
		corsa.porte(city, true);
		piano = Discesa.scegli(v.getX(), v.getZ(), v.getYRot(), 2, ps[0], ps[1], false, (cx, cz) -> libero(city, cx, cz));
		congedati = false;
		corsa.equipaggio("");
		passa(Fase.SBARCO, now);
	}

	private void sbarco(ServerLevel city, Entity who, long now) {
		if (now - da == Intervento.PORTE - 8 && barella != null) {
			barella.stopRiding();
			barella.come(BarellaEntity.Come.ALTA);
			for (ServerPlayer q : tutti(city)) {
				if (q != who) {
					q.stopRiding();
				}
			}
		}
		if (now - da >= Intervento.PORTE - 8) {
			tiene(city, who);
			muovi(city, now, Math.max(0, now - da - Intervento.PORTE) * Intervento.CARICA, false);
		}
		if (now - da >= dura) {
			consegna(city);
			passa(Fase.RIENTRO, now);
		}
	}

	private void consegna(ServerLevel city) {
		ServerPlayer p = player(city);
		if (barella != null) {
			barella.ejectPassengers();
			barella.discard();
			barella = null;
		}
		if (p != null && !finito) {
			finito = true;
			Accoglienza.arriva(p, this, false);
		}
	}

	// ------------------------------------------------------------------ the crew

	/** Where the k-th of them is while they are off the ambulance: two at the ends of the stretcher, the third beside it with the rucksack. */
	private void squadra(ServerLevel city, Entity who, long now) {
		boolean off = (fase == Fase.DISCESA || fase == Fase.VALUTAZIONE || fase == Fase.CARICO || fase == Fase.RITORNO || fase == Fase.SBARCO || fase == Fase.RIENTRO && now - da < 60) && !congedati && piano != null;
		if (!off) {
			return;
		}
		int[] from = piano.cammino().getFirst();
		int many = Math.max(2, quanti() - piano.resta().size());
		Volontari.tiene(city, key(), from[0], from[1], many, true, (e, k) -> {
			double[] at = accantoA(k);
			if (e.distanceToSqr(at[0], e.getY(), at[1]) > 0.9) {
				e.setTarget(Mth.floor(at[0]), Mth.floor(at[1]), e.activity(), 0);
			}
			boolean busy = fase == Fase.VALUTAZIONE || fase == Fase.CARICO;
			CitizenAccessories.part(e, Abito.SOCCORRITORE, null, k == 2 || busy && k == 1 ? Accessorio.ZAINO_SOCCORSO : null, null, busy ? k == 2 ? Gesto.SCRIVE : Gesto.SOCCORRE : k == 2 ? null : Gesto.SPINGE);
			if (barella != null) {
				e.getLookControl().setLookAt(who != null && busy ? who.getX() : barella.getX(), who != null && busy ? who.getY() + 0.3 : e.getEyeY() - 0.4, who != null && busy ? who.getZ() : barella.getZ());
			}
		});
		if (auto != null && fase == Fase.VALUTAZIONE && who != null) {
			var doctor = it.trapanimafia.realestate.InServizio.tiene(city, key() + "/medico", Mth.floor(who.getX()) + 1, Mth.floor(who.getZ()) + 1, Abito.MEDICO, Accessorio.TACCUINO);
			if (doctor != null) {
				CitizenAccessories.part(doctor, Abito.MEDICO, null, null, null, Gesto.SOCCORRE);
			}
		}
	}

	private double[] accantoA(int k) {
		if (barella == null) {
			int[] c = piano.cammino().getFirst();
			return new double[] {c[0] + 0.5 + (k == 1 ? 1 : 0), c[1] + 0.5 + (k == 2 ? 1 : 0)};
		}
		double a = Math.toRadians(barella.getYRot()), fx = -Math.sin(a), fz = Math.cos(a), ahead = k == 0 ? 1.5 : k == 1 ? -1.5 : 0.2, side = k == 2 ? 1.3 : 0;
		if (fase == Fase.VALUTAZIONE && k < 2) { // bent over who lies there
			return new double[] {x + fx * (k == 0 ? 0.9 : -0.5) - fz * (k == 0 ? 0.9 : -0.9), z + fz * (k == 0 ? 0.9 : -0.5) + fx * (k == 0 ? 0.9 : -0.9)};
		}
		return new double[] {barella.getX() + fx * ahead - fz * side, barella.getZ() + fz * ahead + fx * side};
	}

	/** One of the crew says something: in the dialect, the Italian under it. */
	private void dice(ServerLevel city, String what, int n) {
		String key = "trapani_mafia.sanita.voce." + what + "." + (n + (what.equals("arrivano") ? id % 3 : 0));
		List<UUID> crew = Volontari.chi(key());
		CittadinoEntity e = crew.isEmpty() ? null : ResidentsFeature.director().entityOf(crew.get(n % crew.size()));
		if (e != null) {
			e.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 80);
		}
		ServerPlayer p = player(city);
		if (p != null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.dice", Component.translatable(key)).withStyle(ChatFormatting.AQUA));
		}
	}

	/** Everything of it goes. */
	void chiudi(ServerLevel city) {
		if (trasferta != null) {
			trasferta.togli();
			trasferta = null;
		}
		Volontari.sparisce(key());
		if (barella != null) {
			barella.ejectPassengers();
			barella.discard();
			barella = null;
		}
		for (Corsa c : new Corsa[] {corsa, auto}) {
			if (c != null) {
				c.togli();
			}
		}
		insieme.clear();
	}
}
