package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.mare.Navigazione;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * A morning aboard the «Zefira» (phase 28 [FA-39]): the queue on the quay with the children in it, somebody of the crew at each thing there is to see, the round of six stops, with the bell to ring, the depth to read and the island to find
 * from the bridge. There is nothing on her that shoots: she draws the bottom of the sea. Server thread.
 */
final class VisitaNave implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.forze.nave.";
	private static final double VEDE = 110;

	/**
	 * One of the crew: where they stand, on which deck, which way they look (0 ahead, 1 to her right, 2 astern, 3 to her left), what they do.
	 */
	record Marinaio(String id, double destra, double avanti, int h, int verso, Gesto gesto, int da, int a) {
	}

	/** Those one meets in the order of the round; the last two are the one on the quay and the one who sees to the boats. */
	static final List<Marinaio> EQUIPAGGIO = List.of(new Marinaio("barcarizzo", -3.4, -11.4, 0, 3, Gesto.SULL_ATTENTI, 20, 30), new Marinaio("poppa", 0.2, -21.4, 0, 1, Gesto.INDICA, 24, 42), new Marinaio("cuoco", -0.6, -6.2, 0, 3, Gesto.INCOCCIA, 36, 58),
			new Marinaio("carte", 2.3, 7.4, 0, 3, Gesto.INDICA, 26, 45), new Marinaio("campana", 0.6, 13.6, 1, 1, null, 19, 28), new Marinaio("comandante", -1.4, 7.2, 3, 1, Gesto.MANI_DIETRO, 40, 56),
			new Marinaio("lance", 2.2, -3.4, 3, 2, null, 22, 36));
	/** The stops of the round, by who tells of them; the first is said again at the end. */
	static final int TAPPE = 6;
	/** Where who has come aboard to look stands, {right, ahead, deck}. */
	static final double[][] PASSEGGIO = {{2.4, -12.4, 0}, {-0.8, -24.4, 0}, {3.6, -20.2, 0}, {0.6, 9.4, 0}, {3.8, 2.2, 0}, {-3.8, 5.2, 0}, {-2.4, 15.2, 1}, {2.2, 18.2, 1}, {2.4, 1.2, 3}, {-2.4, -1.4, 3}, {1.6, 6.2, 3}, {3.6, -5.4, 0}};
	/** How many wait on the quay, and how many are aboard at a time. */
	static final int CODA = 11, A_BORDO = 7;
	/** Where the bell hangs. */
	private static final double[] CAMPANA = {2.1, 13};

	private static final Oggi PORTA = new Oggi("nave_porta"), RINTOCCO = new Oggi("nave_rintocco");

	private VisitaNave() {
	}

	static void register() {
		Navigazione.MARINA = NaveInPorto::oggi;
		DialogueOptions.register(new VisitaNave());
		SetUps.register((long day) -> CityRepository.get() != null && NaveInPorto.oggi(day) ? cose() : List.of());
		Usi.on((p, city, pos, state) -> suona(p, city, pos), "ponte_nave");
		Agenda.register((p, from, to, out) -> {
			for (long d = from; d <= to; d++) {
				if (NaveInPorto.oggi(d)) {
					out.accept(new Agenda.Impegno(d, NaveInPorto.orari()[0][0], Agenda.Tipo.FESTA, Component.translatable(K + "agenda")));
				}
			}
		});
		NewsDesk.addSpecial(day -> NaveInPorto.oggi(day) ? "trapani_mafia.news.special.nave_oggi" : NaveInPorto.oggi(day + 1) ? "trapani_mafia.news.special.nave" : null);
		TalkOfTheTown.register(day -> NaveInPorto.oggi(day) || NaveInPorto.oggi(day + 1) ? "forze_nave" : null);
	}

	static List<SetUps.SetUp> cose() {
		double in = Navigazione.MARINA_IN + 0.02, off = Navigazione.MARINA_OUT - 0.05;
		List<SetUps.SetUp> out = new ArrayList<>(Bordo.cose(in, off));
		double shut = in;
		int n = 0;
		for (double[] w : NaveInPorto.orari()) {
			out.add(Bordo.catena("" + n++, shut, w[0]));
			shut = w[1];
		}
		out.add(Bordo.catena("" + n, shut, off));
		return out;
	}

	/** Where the k-th of the queue stands: from the foot of the gangway along the quay, and then away from the water. */
	static double[] coda(int k) {
		double[] g = Bordo.passerella();
		return Bordo.punto(g[2] - 1.6 - (k < 5 ? 0 : 1.4), k < 5 ? g[0] - 1.5 * k - 1 : g[0] - 1.5 * (9 - k) - 1);
	}

	// ------------------------------------------------------------------ who is there

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!NaveInPorto.oggi(day) || hour < Navigazione.MARINA_IN || hour >= Navigazione.MARINA_OUT) {
			return;
		}
		boolean open = NaveInPorto.visite(day, hour);
		for (ServerPlayer p : List.copyOf(city.players())) {
			if (Bordo.aBordo(p.getX(), p.getY(), p.getZ()) && !p.isCreative() && !p.isSpectator()) {
				if (!open || Navigazione.MARINA_OUT - hour < 0.2) {
					aTerra(city, p, hour);
				}
			}
		}
		double[] g = Bordo.passerella(), gate = Bordo.punto(g[2], g[0]);
		if (SetUps.count("zefira/ponte/") == 0 || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - gate[0], p.getZ() - gate[1]) < VEDE)) {
			return;
		}
		for (Marinaio m : EQUIPAGGIO) {
			BlockPos at = Bordo.piedi(m.destra, m.avanti, m.h);
			if (at != null) {
				Custodi.tiene(city, "nave/" + m.id, 9_000, r -> r.faction.isEmpty() && r.identity().age() >= m.da && r.identity().age() <= m.a, at.getX(), at.getY(), at.getZ(), Bordo.verso(m.verso), m.id.equals("cuoco") ? Abito.CUOCO : Abito.MARINAIO, null, null,
						m.gesto);
			}
		}
		if (!open) {
			return;
		}
		double[] foot = Bordo.punto(g[2] - 1, g[0] + 1.6);
		tiene(city, "nave/nostromo", foot, Bordo.verso(3), r -> r.faction.isEmpty() && r.identity().age() >= 30 && r.identity().age() <= 52, Abito.MARINAIO, Accessorio.TACCUINO, null);
		long turn = (long) (hour / 0.3);
		for (int k = 0; k < CODA; k++) {
			int kind = k;
			tiene(city, "nave/coda/" + k, coda(k), Bordo.verso(k < 5 ? 0 : 2), gente(kind), null, null, k % 4 == 1 ? Gesto.CHIACCHIERA : k % 4 == 3 ? Gesto.INDICA : null);
		}
		for (int k = 0; k < A_BORDO; k++) {
			double[] at = PASSEGGIO[(int) Math.floorMod(k * 5L + turn * 7, (long) PASSEGGIO.length)];
			BlockPos feet = Bordo.piedi(at[0], at[1], (int) at[2]);
			if (feet != null) {
				Custodi.tiene(city, "nave/visita/" + k, 3_000, gente(k + 1), feet.getX(), feet.getY(), feet.getZ(), Bordo.verso((int) Math.floorMod(k + turn, 4L)), null, null, null, k % 3 == 0 ? Gesto.INDICA : k % 3 == 1 ? Gesto.FOTOGRAFA : null);
			}
		}
	}

	/** A child, the one who holds their hand, somebody by themselves. */
	private static Predicate<Resident> gente(int k) {
		return k % 3 == 0 ? r -> r.identity().age() >= 5 && r.identity().age() <= 13 : r -> r.faction.isEmpty() && r.identity().age() >= 24 && r.identity().age() <= 80;
	}

	private static void tiene(ServerLevel city, String key, double[] at, int way, Predicate<Resident> fit, Abito dress, Accessorio hand, Gesto habit) {
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
		Custodi.tiene(city, key, 3_000, fit, x, CityTerrain.standY(x, z), z, way, dress, null, hand, habit);
	}

	/** Whoever is aboard when there are no visits is walked down to the quay. */
	private static void aTerra(ServerLevel city, ServerPlayer p, double hour) {
		double[] g = Bordo.passerella(), foot = Bordo.punto(g[2] - 2.4, g[0]);
		if (InCorso.di(p) instanceof Giro) {
			InCorso.basta(p, true);
		}
		p.teleportTo(city, foot[0], CityTerrain.surfaceY(city, foot[0], foot[1]), foot[1], Set.of(), p.getYRot(), p.getXRot(), true);
		double next = NaveInPorto.prossima(hour);
		p.sendSystemMessage((next < 0 ? Component.translatable(K + "chiusa") : Component.translatable(K + "chiusa.dopo", CityCalendar.clock(next))).withStyle(ChatFormatting.GRAY));
	}

	/** The bell of the bow: anybody may ring it, once a visit; the one who watches it says why it is there. */
	private static boolean suona(ServerPlayer p, ServerLevel city, BlockPos pos) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (!NaveInPorto.oggi(day)) {
			return false;
		}
		double[] at = Bordo.nave(pos.getX() + 0.5, pos.getZ() + 0.5);
		if (Math.hypot(at[0] - CAMPANA[0], at[1] - CAMPANA[1]) > 1.5 || pos.getY() < Bordo.COPERTA + 1) {
			return false;
		}
		city.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.6f, 0.92f);
		if (InCorso.di(p) instanceof Giro g) {
			g.campana();
		} else if (RINTOCCO.getOrDefault(p.getUUID(), -1L) != day) {
			RINTOCCO.put(p.getUUID(), day);
			p.sendOverlayMessage(Component.translatable(K + "campana.una"));
		}
		return true;
	}

	// ------------------------------------------------------------------ the round

	/** Six stops, one after the other: one goes to who is there, listens, sometimes does something. */
	static final class Giro extends Lavoro {
		private int tappa, detto, giuste;
		private long prossima;
		private boolean arrivato, suonata;
		private Fogli foglio;

		Giro(ServerPlayer who) {
			super(who, Navigazione.ZEFIRA.x(), Navigazione.ZEFIRA.z(), 60);
			who.sendSystemMessage(Component.translatable(K + "giro").withStyle(ChatFormatting.AQUA));
		}

		@Override
		Fogli fogli() {
			return foglio;
		}

		void campana() {
			suonata = true;
		}

		/** How many lines are said at a stop. */
		static int battute(int stop) {
			return new int[] {2, 3, 3, 2, 2, 2}[stop];
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (tappa >= TAPPE) {
				return giuste >= 4 ? 2 : giuste >= 2 ? 1 : 0;
			}
			if (lontano() || now - da > 18_000) {
				return -2;
			}
			if (foglio != null) {
				int how = foglio.tick(city, now);
				if (how != -1) {
					giuste += Math.max(0, how) + 1;
					foglio = null;
					avanti(now);
				}
				return -1;
			}
			Marinaio m = EQUIPAGGIO.get(tappa);
			java.util.UUID id = Custodi.chi("nave/" + m.id);
			CittadinoEntity e = id == null ? null : ResidentsFeature.director().entityOf(id);
			if (e == null) {
				if (now % 20 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + "tappa." + m.id));
				}
				return -1;
			}
			if (!arrivato) {
				if (now % 5 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + "tappa", tappa + 1, TAPPE, Component.translatable(K + "tappa." + m.id)));
				}
				if (e.distanceTo(chi) < 3.4 && Math.abs(e.getY() - chi.getY()) < 1.6) {
					arrivato = true;
					detto = 0;
					prossima = now;
				}
				return -1;
			}
			if (detto < battute(tappa)) {
				if (now >= prossima) {
					e.face(chi, 90);
					Spoken.key(K + "dice." + m.id + "." + detto++).aloud(e, 86);
					prossima = now + 84;
				}
				return -1;
			}
			if (now < prossima) {
				return -1;
			}
			switch (m.id) {
				case "carte" -> apri(Serie.FONDALE);
				case "comandante" -> apri(Serie.ORIZZONTE);
				case "campana" -> {
					if (suonata) {
						Spoken.key(K + "dice.campana.fatto").aloud(e, 80);
						avanti(now);
					} else if (now % 10 == 0) {
						chi.sendOverlayMessage(Component.translatable(K + "campana.suona"));
					}
				}
				case "cuoco" -> {
					long day = CityCalendar.day(city.getOverworldClockTime());
					if (PORTA.getOrDefault(chi.getUUID(), -1L) != day) {
						PORTA.put(chi.getUUID(), day);
						dona(chi, "caffe");
					}
					avanti(now);
				}
				default -> avanti(now);
			}
			return -1;
		}

		private void apri(Serie s) {
			foglio = new Fogli(chi, chi.getX(), chi.getZ(), s, CityHash.mix(chi.getUUID().getLeastSignificantBits() ^ da));
			Pagine.apri(chi, "quesito:");
		}

		private void avanti(long now) {
			tappa++;
			arrivato = false;
			prossima = now;
			if (tappa < TAPPE) {
				chi.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, 1.4f);
			}
		}
	}

	private static void dona(ServerPlayer p, String item) {
		ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(item)));
		if (!p.getInventory().add(s)) {
			p.drop(s, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** The end of the round: the ribbon with her name, the first time; the thanks, always. */
	private static void fine(ServerPlayer p, ServerLevel city, Lavoro what, int vote, int points) {
		p.sendSystemMessage(Component.translatable(K + "fine." + vote).withStyle(ChatFormatting.AQUA));
		if (p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("nastro_zefira"))) == 0) {
			dona(p, "nastro_zefira");
			p.sendSystemMessage(Component.translatable(K + "nastro").withStyle(ChatFormatting.GRAY));
		}
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key == null || !key.startsWith("nave/")) {
			return;
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime();
		boolean open = NaveInPorto.visite(CityCalendar.day(clock), CityCalendar.hour(clock));
		if ((key.equals("nave/nostromo") || key.equals("nave/barcarizzo")) && open && !InCorso.occupato(p)) {
			out.add(new DialogueOptions.Option("nave_giro", Component.translatable(K + "chiedi.giro"), 0));
		}
		out.add(new DialogueOptions.Option("nave_parla", Component.translatable(K + "chiedi." + (key.startsWith("nave/coda") || key.startsWith("nave/visita") ? "gente" : "equipaggio")), 1));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String key = id.startsWith("nave_") ? Custodi.chiave(r.id()) : null;
		if (key == null || !key.startsWith("nave/")) {
			return null;
		}
		if (id.equals("nave_giro")) {
			if (!InCorso.occupato(p)) {
				InCorso.comincia(p, new Giro(p), VisitaNave::fine);
			}
			return new DialogueOptions.Reply(null, true);
		}
		long who = CityHash.mix(r.id().getLeastSignificantBits() ^ p.level().getGameTime() / 1_200);
		boolean people = key.startsWith("nave/coda") || key.startsWith("nave/visita");
		return DialogueOptions.Reply.of(Spoken.key(K + (people ? r.identity().age() < 15 ? "bimbo." + Math.floorMod(who, 4L) : "gente." + Math.floorMod(who, 6L) : "equipaggio." + Math.floorMod(who, 7L))));
	}
}
