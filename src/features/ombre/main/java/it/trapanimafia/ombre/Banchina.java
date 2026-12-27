package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.ombre.Casse.Dentro;
import it.trapanimafia.ombre.Fiuto.Dove;
import it.trapanimafia.ombre.Fiuto.Turno;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Two mornings a week on the quay of the containers (phase 30 [DD-40]): one of them open, six crates in a row, a table with a register, two of the Guardia di Finanza, somebody of the customs, and Bruma who does the work. Whoever plays may
 * say which crate it is; nobody is told what is in it but that it goes no farther. Server thread; what there is and where is pure.
 */
final class Banchina {
	static final String T = "trapani_mafia.ombre.banchina.";
	/** The row of the crates: the first, how far apart, on which line; where she stands before them; who holds the lead; the van: x, z, which way. */
	private static final int CASSE_X = 530, CASSE_Z = 600, PASSO = 2, NASO_Z = 602;
	static final int[] CONDUTTORE = {544, 602};
	static final double[] FURGONE = {523.5, 603.5, 0};
	private static final int[] CONTAINER = {533, 606}, TAVOLO = {546, 604}, BOX = {527, 602}, DOGANIERE = {546, 606}, SECONDO = {538, 605};
	private static final Oggi DETTO = new Oggi("ombre_cassa");
	/** Before which crate a player stands; what she has made of each today, by crate. */
	private static final Map<UUID, Integer> DAVANTI = new HashMap<>();
	private static final Map<Integer, Dentro> VISTE = new HashMap<>();
	private static long viste = Long.MIN_VALUE, trovataDi = Long.MIN_VALUE;

	private Banchina() {
	}

	static void clear() {
		DAVANTI.clear();
		VISTE.clear();
		viste = trovataDi = Long.MIN_VALUE;
	}

	private static boolean mattina(long day) {
		Turno t = Fiuto.turno(day, 9);
		return t != null && t.dove() == Dove.BANCHINA;
	}

	/** Who holds the lead, then where she puts her nose, crate after crate: x, y, z, the way one looks. */
	static List<int[]> giro() {
		List<int[]> out = new ArrayList<>();
		out.add(new int[] {CONDUTTORE[0], CityTerrain.standY(CONDUTTORE[0], CONDUTTORE[1]), CONDUTTORE[1], 3});
		for (int k = 0; k < Casse.QUANTE; k++) {
			int x = CASSE_X + PASSO * k;
			out.add(new int[] {x, CityTerrain.standY(x, NASO_Z), NASO_Z, 0});
		}
		return out;
	}

	/** What is put up on a morning. Pure, but for the ground. */
	static List<SetUps.SetUp> roba(long day) {
		if (!mattina(day)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		double from = 8.2, to = 12.4;
		out.add(new SetUps.SetUp("banchina/" + day + "/container", CONTAINER[0], CONTAINER[1], from, to, () -> new Pieces().add("container_aperto", CONTAINER[0], CityTerrain.standY(CONTAINER[0], CONTAINER[1]), CONTAINER[1], 0).blocks()));
		out.add(new SetUps.SetUp("banchina/" + day + "/tavolo", TAVOLO[0], TAVOLO[1], from, to, () -> new Pieces().add("tavolo_dogana", TAVOLO[0], CityTerrain.standY(TAVOLO[0], TAVOLO[1]), TAVOLO[1], 0).blocks()));
		out.add(new SetUps.SetUp("banchina/" + day + "/box", BOX[0], BOX[1], from, to, () -> new Pieces().add("trasportino", BOX[0], CityTerrain.standY(BOX[0], BOX[1]), BOX[1], 0).blocks()));
		for (int k = 0; k < Casse.QUANTE; k++) {
			int x = CASSE_X + PASSO * k, what = Casse.scritta(day, k);
			out.add(new SetUps.SetUp("banchina/" + day + "/cassa" + k, x, CASSE_Z, from, to, () -> new Pieces().add("cassa_banchina_" + what, x, CityTerrain.standY(x, CASSE_Z), CASSE_Z, 2).blocks()));
		}
		return out;
	}

	static void register() {
		SetUps.register((SetUps.Provider) day -> Regole.permesso(Cosa.CONTROLLI) ? roba(day) : List.of());
		Custodi.veduta("banchina", 90, 40);
		NewsDesk.addSpecial(day -> trovataDi == day - 1 ? "trapani_mafia.news.special.ombre.banchina" : null);
		Usi.on((p, city, pos, state) -> {
			long day = Ombre.giorno(p);
			for (int k = 0; k < Casse.QUANTE && mattina(day); k++) {
				BlockPos at = SetUps.dove("banchina/" + day + "/cassa" + k);
				if (at != null && at.distManhattan(pos) <= 1) {
					DAVANTI.put(p.getUUID(), k);
					Pagine.mostra(p, "banchina:");
					return true;
				}
			}
			return false;
		}, "cassa_banchina_0", "cassa_banchina_1", "cassa_banchina_2");
		Pagine.register("banchina", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Integer k = DAVANTI.get(p.getUUID());
				long day = Ombre.giorno(p);
				if (k == null || !mattina(day)) {
					return null;
				}
				return about.isEmpty() ? PaginaControlli.cassa(k, Casse.scritta(day, k), viste == day ? VISTE.get(k) : null, DETTO.getOrDefault(p.getUUID(), -1L) == day) : PaginaControlli.aperta(k, Casse.dentro(day, k), Casse.trovata(day) < 0);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Integer k = DAVANTI.get(p.getUUID());
				long day = Ombre.giorno(p);
				if (!action.equals("questa") || k == null || !mattina(day) || DETTO.getOrDefault(p.getUUID(), -1L) == day) {
					return;
				}
				DETTO.put(p.getUUID(), day);
				p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.8f, 0.8f);
				if (Casse.dentro(day, k) == Dentro.TROVATA) {
					trovataDi = day;
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
					PhoneService.notify(p, Component.translatable(T + "finanza"), "caserma", Component.translatable(T + "sms"));
				}
				Pagine.apri(p, "banchina:aperta");
			}
		});
	}

	/** She has done with a crate. @return for how many ticks she sits there */
	static int annusato(ServerLevel city, long day, int crate) {
		if (viste != day) {
			viste = day;
			VISTE.clear();
		}
		Dentro what = Casse.dentro(day, crate);
		VISTE.put(crate, what);
		if (what == Dentro.TROVATA) {
			trovataDi = day; // whoever plays or not, it goes no farther
		}
		return what == Dentro.TROVATA ? 160 : what == Dentro.FORMAGGIO ? 70 : 0;
	}

	/** Every second: those who are there with her. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!mattina(day) || hour < 8.4 || hour >= 12.2 || !Regole.permesso(Cosa.CONTROLLI)) {
			return;
		}
		Custodi.tiene(city, "banchina/doganiere", 60_000, r -> r.profession() == Profession.IMPIEGATO && r.faction.isEmpty(), DOGANIERE[0], CityTerrain.standY(DOGANIERE[0], DOGANIERE[1]), DOGANIERE[1], 0, Abito.ABITO_SCURO, null, Accessorio.FASCICOLO, Gesto.SCRIVE);
		Custodi.tiene(city, "banchina/finanziere", 60_000, r -> r.profession() == Profession.FINANZIERE, SECONDO[0], CityTerrain.standY(SECONDO[0], SECONDO[1]), SECONDO[1], 0, null, null, null, Gesto.MANI_DIETRO);
	}
}
