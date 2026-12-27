package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Carriere;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Mestiere;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * The other side of the desk (phase 30 [DD-32]): who works at the public service takes the armchair for four hours. Somebody comes in, sits down, says three things while the time one has given them goes by; then one settles what comes
 * after. One armchair, one player at a time. How it is paid is the business of the trades of the health service. Server thread.
 */
final class TurnoServizio implements Carriere.Altrove {
	static final String T = "trapani_mafia.ombre.turno.", PERSONA = "servizio/persona";
	/** How near the door one must be to begin; how far from the armchairs one may be while somebody talks. */
	private static final double PORTA = 24, VICINO = 9;
	/** A minute of a talk, in ticks: an hour of the town is a thousand. */
	private static final double MINUTO = 1_000 / 60.0;
	private static final int FRASI = 3;

	private static UUID chi;
	private static Mestiere mestiere;
	private static Colloqui turno;
	/** Since which tick somebody has been talking, or -1; how many of their lines have been said; for how long one has been away. */
	private static long da = -1;
	private static int frasi, lontano;

	static void clear() {
		chi = null;
		mestiere = null;
		turno = null;
		da = -1;
		frasi = 0;
		lontano = 0;
	}

	static void register() {
		TurnoServizio t = new TurnoServizio();
		Carriere.servizio = t;
		Serd.occupata = id -> chi != null && id.equals("trapani");
		Pagine.register("turno", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return p.getUUID().equals(chi) && turno != null && !turno.finito() && da < 0 ? PaginaStrada.turno(turno) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (p.getUUID().equals(chi) && turno != null) {
					preme(p, action);
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	@Override
	public boolean luogo(ServerPlayer p) {
		Serd.Sede s = Serd.sedi().getFirst();
		return Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < PORTA && Serd.aperto(Ombre.giorno(p), Taccuino.ora(p));
	}

	@Override
	public boolean inTurno(UUID who) {
		return who.equals(chi);
	}

	@Override
	public void inizia(ServerPlayer p, ServerLevel city, Mestiere m) {
		if (chi != null) {
			p.sendSystemMessage(t("occupato").copy().withStyle(ChatFormatting.GRAY));
			return;
		}
		chi = p.getUUID();
		mestiere = m;
		turno = Colloqui.nuovo(p.getUUID().getLeastSignificantBits(), Ombre.giorno(p), m.quanti());
		da = -1;
		lontano = 0;
		p.sendSystemMessage(t("comincia", turno.casi().size()).copy().withStyle(ChatFormatting.AQUA));
		Pagine.mostra(p, "turno:");
	}

	@Override
	public void smette(ServerPlayer p) {
		if (p.getUUID().equals(chi)) {
			p.sendSystemMessage(t("smette").copy().withStyle(ChatFormatting.GRAY));
			via();
		}
	}

	private static void via() {
		Custodi.lascia(PERSONA);
		clear();
	}

	private static void preme(ServerPlayer p, String action) {
		if (da >= 0 || turno.finito()) {
			return;
		}
		if (action.startsWith("tempo/") && turno.dati() == 0) {
			int k = action.charAt(6) - '0';
			if (k >= 0 && k < Colloqui.TEMPI.length && (turno.puo(Colloqui.TEMPI[k]) || k == 0)) {
				turno = turno.da(Colloqui.TEMPI[k]);
				da = p.level().getGameTime();
				frasi = 0;
				lontano = 0;
				Pagine.chiudi(p);
			}
		} else if (action.startsWith("dopo/")) {
			turno = turno.dopo(action.charAt(5) - '0');
			Pagine.apri(p, "turno:");
		} else if (action.equals("avanti") && turno.scelto() >= 0) {
			Custodi.lascia(PERSONA);
			turno = turno.avanti();
			if (turno.finito()) {
				int how = turno.voto();
				Mestiere m = mestiere;
				Pagine.chiudi(p);
				via();
				Carriere.smonta(p, m, how);
			} else {
				Pagine.apri(p, "turno:");
			}
		}
	}

	/** Every second: who has come sits there, and talks as long as one has said. */
	static void tick(ServerLevel city, long day, double hour) {
		if (chi == null) {
			return;
		}
		MinecraftServer server = city.getServer();
		ServerPlayer p = server.getPlayerList().getPlayer(chi);
		if (p == null) {
			via(); // gone: nobody is paid for a door
			return;
		}
		if (turno.finito()) {
			return;
		}
		int[] at = Serd.punto(ServizioDipendenze.PARLA);
		double y = CityTerrain.standY(Serd.sedi().getFirst().x(), Serd.sedi().getFirst().z());
		int who = turno.caso();
		CittadinoEntity e = Custodi.tiene(city, PERSONA, 60_000, r -> Custodi.ADULTI.test(r) && Cammino.di(r, day) != null && Cammino.di(r, day) != Cammino.Punto.GUARITO, at[0], y, at[1], at[2], null, null, null,
				da < 0 ? Gesto.GINOCCHIA : (city.getGameTime() / 100) % 2 == 0 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA);
		if (da < 0) {
			return;
		}
		long gone = city.getGameTime() - da;
		double all = turno.dati() * MINUTO;
		lontano = Math.hypot(p.getX() - at[0], p.getZ() - at[1]) > VICINO ? lontano + 1 : 0;
		if (frasi < FRASI && gone >= all * (0.12 + 0.32 * frasi)) {
			if (e != null) {
				Spoken.key(T + "caso." + who + ".dice." + frasi).aloud(e, 120);
			}
			p.sendSystemMessage(t("caso." + who + ".dice." + frasi).copy().withStyle(ChatFormatting.ITALIC));
			frasi++;
		}
		p.sendOverlayMessage(t("minuti", Math.max(0, turno.dati() - (int) (gone / MINUTO))));
		if (lontano > 5) { // one has got up and gone out
			turno = turno.interrotto((int) (gone / MINUTO));
			p.sendSystemMessage(t("alzato").copy().withStyle(ChatFormatting.GRAY));
			da = -1;
			Pagine.mostra(p, "turno:");
		} else if (gone >= all) {
			da = -1;
			Pagine.mostra(p, "turno:");
		}
	}
}
