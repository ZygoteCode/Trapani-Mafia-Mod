package it.trapanimafia.silvestro;

import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * «Notte a Bassa Voce» (phase 31 [CB-44]): some people of San Pietro, where the lanes are narrow and half the old people of the town live, ask theirs for a New Year with lanterns and music and without bangs. One signs, one goes and asks the
 * neighbours; when there are enough of them the whole quarter keeps to it, and the year after there is a plaque on the wall. Server thread, but for the rules.
 */
final class Comitato implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.comitato.", KIND = "bassa_voce", FAR = SetUps.FAR + "bassavoce/";
	/** The quarter, and its middle. */
	private static final Quartiere DOVE = Quartiere.SAN_PIETRO;
	private static final int LANTERNE = 16;
	private static DelMondo<Adesioni> firme;

	static void register() {
		firme = new DelMondo<>("silvestro_bassavoce", Adesioni.CODEC, Adesioni.NESSUNA);
		DialogueOptions.register(new Comitato());
		SetUps.register(Comitato::intorno);
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = Libretto.giorno(p);
				Adesioni a = di(p.level(), day);
				return Comitato.pagina(a.firme(SanSilvestro.vigilia(day), Libretto.ora(p)), a.giocatori().contains(p.getUUID().toString()), a.portate() / Adesioni.SCALA, a.vinti().contains(a.anno()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("firma")) {
					long day = Libretto.giorno(p);
					Adesioni a = di(p.level(), day);
					if (!a.giocatori().contains(p.getUUID().toString())) {
						salva(p.level(), a.firma(p.getUUID().toString()));
						Annali.stima(p, 1);
					}
				} else {
					Pagine.chiudi(p);
				}
			}
		});
	}

	private static Adesioni di(ServerLevel city, long day) {
		return firme.di(city.getServer()).del(day);
	}

	private static void salva(ServerLevel city, Adesioni a) {
		firme.salva(city.getServer(), a);
	}

	/** Whether they sit at their table. Pure. */
	static boolean alBanco(long day, double hour) {
		return SanSilvestro.stagione(day) && hour >= 9 && hour < (SanSilvestro.vigilia(day) ? 18 : 20);
	}

	private static Adesioni noto(long day) {
		return firme == null ? Adesioni.NESSUNA.del(day) : firme.noto().del(day);
	}

	/** Whether the quarter won that night, for the paper of the first. */
	static boolean vinto(long day) {
		return SanSilvestro.di(day) == Fase.PRIMO && noto(day).vinti().contains(Diario.anno(day));
	}

	/** Whether at a point nobody lets off what bangs: in the quarter, on the nights on which enough of them have signed. */
	static boolean quieto(double x, double z, long day) {
		return Palchi.giorno(day) && noto(day).vinti().contains(Diario.anno(day)) && Quartiere.at(x, z) == DOVE;
	}

	// ------------------------------------------------------------------ what stands there

	static List<SetUp> intorno(long day, int x0, int z0, int side) {
		int half = DOVE.reach;
		if (!SanSilvestro.feste(day) && !noto(day).vinti().contains(Diario.anno(day) - 1) || DOVE.x + half < x0 || DOVE.x - half >= x0 + side || DOVE.z + half < z0 || DOVE.z - half >= z0 + side) {
			return List.of();
		}
		CityRepository.Loaded l = CityRepository.ready(DOVE.x, DOVE.z);
		if (l == null) {
			return null;
		}
		List<SetUp> out = new ArrayList<>();
		double[] about = {DOVE.x + 0.5, DOVE.z + 0.5};
		if (SanSilvestro.stagione(day)) {
			out.add(FestaPaese.vicino(FAR + "banco", "banchetto_firme", about, 2, 46, 9, SanSilvestro.vigilia(day) ? 18 : 20));
		}
		if (Palchi.giorno(day) && noto(day).vinti().contains(Diario.anno(day))) { // lanterns along the lanes
			for (int[] q : lanterne(l)) {
				out.add(new SetUp(FAR + "lanterna/" + q[0] + "_" + q[1], q[0], q[1], SanSilvestro.vigilia(day) ? 17 : 0, SanSilvestro.vigilia(day) ? 24 : 7, () -> new Pieces().add("lanterna_quiete", q[0], CityTerrain.standY(q[0], q[1]), q[1], q[2]).blocks()).vicino(2));
			}
		}
		int[] wall = noto(day).vinti().isEmpty() ? null : muro(l);
		if (wall != null) {
			out.add(new SetUp(FAR + "targa", wall[0], wall[1], 0, 24, () -> new Pieces().add("targa_quiete", wall[0], CityTerrain.standY(wall[0], wall[1]) + 1, wall[1], wall[2]).blocks()));
		}
		out.removeIf(s -> s.x() < x0 || s.x() >= x0 + side || s.z() < z0 || s.z() >= z0 + side);
		return out;
	}

	/** Against the walls of the lanes, one every fifteen steps or so. Pure on the map. */
	static List<int[]> lanterne(CityRepository.Loaded l) {
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < 600 && out.size() < LANTERNE; k++) {
			double a = k * 2.399963, r = 6 + 4.2 * Math.sqrt(k); // a sunflower, from the middle outwards
			int x = DOVE.x + (int) Math.round(Math.cos(a) * r), z = DOVE.z + (int) Math.round(Math.sin(a) * r);
			int walls = Nascondiglio.muri(l.data(), l.index(), x, z);
			if (walls >= 1 && OpenGround.free(l.data(), l.index(), x, z, OpenGround.Where.PEOPLE) && out.stream().allMatch(o -> Math.hypot(o[0] - x, o[1] - z) > 13)) {
				int way = CityTerrain.built(l.data(), l.index(), x, z - 1) ? 2 : CityTerrain.built(l.data(), l.index(), x, z + 1) ? 0 : CityTerrain.built(l.data(), l.index(), x - 1, z) ? 1 : 3;
				out.add(new int[] {x, z, way});
			}
		}
		return List.copyOf(out);
	}

	/** Where the plaque hangs: beside the door nearest the middle; x, z and the way out of the wall. Pure on the map. */
	static int[] muro(CityRepository.Loaded l) {
		int[] best = null;
		double least = 80;
		for (int b : l.index().buildings(DOVE.x - 60, DOVE.z - 60, DOVE.x + 60, DOVE.z + 60)) {
			for (var lot : l.data().buildings().get(b).lots()) {
				double far = Math.hypot(lot.doorX() - DOVE.x, lot.doorZ() - DOVE.z);
				int[] out = far < least ? CityTerrain.doorSide(l.data(), l.index(), lot.doorX(), lot.doorZ()) : null;
				if (out == null) {
					continue;
				}
				int[] at = Esposti.accanto(new int[] {out[0], out[1], it.trapanimafia.armi.Largo.verso(out[0] - lot.doorX(), out[1] - lot.doorZ())}, 2);
				int bx = at[2] == 1 ? -1 : at[2] == 3 ? 1 : 0, bz = at[2] == 2 ? -1 : at[2] == 0 ? 1 : 0;
				if (CityTerrain.built(l.data(), l.index(), at[0] + bx, at[1] + bz) && !CityTerrain.built(l.data(), l.index(), at[0], at[1])) {
					least = far;
					best = at;
				}
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ who is there

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		BlockPos at = alBanco(day, hour) ? SetUps.posto(FAR + "banco") : null;
		if (at != null) {
			for (int k = 0; k < 2; k++) {
				int x = at.getX() + (k == 0 ? 1 : -1), z = at.getZ() + 1;
				boolean woman = k == 0;
				Custodi.tiene(city, "bassavoce/" + k, 420, r -> Custodi.ADULTI.test(r) && woman == r.identity().female(), x, CityTerrain.standY(x, z), z, 2, null, null, null, k == 0 ? Gesto.CHIACCHIERA : Gesto.SCRIVE);
			}
		}
		Adesioni a = di(city, day);
		if (SanSilvestro.stagione(day) && !a.vinti().contains(a.anno()) && a.firme(SanSilvestro.vigilia(day), hour) >= Adesioni.SERVONO) {
			salva(city, a.vinto());
			SetUps.again(); // the lanterns go up
			for (ServerPlayer p : city.players()) {
				if (a.giocatori().contains(p.getUUID().toString())) {
					PhoneService.notify(p, Component.translatable(T + "nome"), "bassavoce", Component.translatable(T + "vinto"));
					Annali.stima(p, 3);
				}
			}
		}
	}

	/** The sheet of the signatures. Pure. */
	static Pagina pagina(int signed, boolean mine, int stairs, boolean won) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0x17203A);
		for (int k = 0; k < 9; k++) { // a lane with its windows and its lanterns
			d.pieno(4 + 20 * k, 14 + k % 3 * 5, 20 + 20 * k, 64, k % 2 == 0 ? 0x4A4038 : 0x5A4C40).pieno(8 + 20 * k, 26 + k % 3 * 4, 12 + 20 * k, 32 + k % 3 * 4, 0xF2C868).pieno(14 + 20 * k, 40, 17 + 20 * k, 45, 0x2C3348);
		}
		for (int k = 0; k < Math.min(12, signed * 12 / Adesioni.SERVONO); k++) {
			int x = 9 + 14 * k, y = 8 + (k % 2 == 0 ? 0 : 4);
			d.linea(0x8A8272, x, 2, x, y).pieno(x - 3, y, x + 3, y + 8, 0xF9E7B0).pieno(x - 3, y + 3, x + 3, y + 4, 0xE0A92E);
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(d).testo(Component.translatable(T + "testo"));
		p.dato(Component.translatable(T + "firme"), Component.literal(signed + " / " + Adesioni.SERVONO)).dato(Component.translatable(T + "scale"), Component.literal(Integer.toString(stairs)));
		if (won) {
			return p.buono(Component.translatable(T + "raggiunte")).pagina("bassa_voce");
		}
		return (mine ? p.piccolo(Component.translatable(T + "giro")) : p.tasto(Component.translatable(T + "firma"), KIND + ":firma")).pagina("bassa_voce");
	}

	private static boolean delQuartiere(Resident r) {
		return Quartiere.at(r.home().doorX(), r.home().doorZ()) == DOVE && r.identity().age() >= 18;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Libretto.giorno(p);
		if (!SanSilvestro.stagione(day)) {
			return;
		}
		if (Custodi.ruolo(r.id()).equals("bassavoce")) {
			out.add(new DialogueOptions.Option("bassavoce/foglio", Component.translatable(T + "foglio"), 0));
			return;
		}
		Adesioni a = di(p.level(), day);
		if (delQuartiere(r) && a.giocatori().contains(p.getUUID().toString()) && !a.chiesti().contains(r.id().toString()) && !a.vinti().contains(a.anno())) {
			out.add(new DialogueOptions.Option("bassavoce/chiede", Component.translatable(T + "chiede"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("bassavoce/foglio") && Custodi.ruolo(r.id()).equals("bassavoce")) {
			it.trapanimafia.core.TrapaniScheduler.later(8, server -> Pagine.mostra(p, KIND + ":"));
			return new DialogueOptions.Reply(Spoken.key(T + "foglio.ecco"), true);
		}
		if (!id.equals("bassavoce/chiede") || !delQuartiere(r)) {
			return null;
		}
		Adesioni a = di(p.level(), Libretto.giorno(p));
		boolean dog = Cani.haCane(r.home().doorX(), r.home().doorZ()), children = r.family().children().stream().map(c -> ResidentsFeature.census().get(c)).anyMatch(c -> c != null && c.identity().age() < 10);
		int roll = (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ a.anno() * 31), 100L);
		boolean yes = Adesioni.dice(r.identity().age(), children, dog, roll);
		salva(p.level(), a.chiesto(r.id().toString(), yes));
		r.relation(p.getUUID()).changeAffinity(yes ? 2 : 0);
		npc.gesture(yes ? Gesto.STRETTA_DI_MANO : Gesto.NZU);
		return DialogueOptions.Reply.of(Spoken.key(T + (yes ? dog ? "si.cane" : r.identity().age() >= 62 ? "si.anziano" : children ? "si.bimbi" : "si" : "no." + roll % 2)));
	}
}
