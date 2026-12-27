package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * «Buongiorno Marina» (phase 31 [CB-36]): on the first of January, from nine to half past twelve, some people with gloves and sacks clean the sea front, and there is coffee for whoever helps. An association that does not exist, for a thing
 * that many do. Never for money. Server thread, but for the page.
 */
final class Marina implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.marina.", KIND = "marina_pulita", BANCO = SetUps.FAR + "marina/banco";
	static final double DALLE = 9, ALLE = 12.5;
	/** So many pieces make a sack: then there is a coffee. */
	static final int SACCO = 12;
	private static final Oggi GIA = new Oggi("marina_pulita");
	private static final java.util.Map<java.util.UUID, Integer> PORTATI = new java.util.HashMap<>();

	static void clear() {
		PORTATI.clear();
	}

	/** Where: by the beach at the beginning of the Lungomare, from where everybody watched; null before the map is there. */
	static int[] dove() {
		return CityRepository.get() == null ? null : new int[] {Cordone.X + 30, Cordone.Z + 18};
	}

	static void register() {
		DialogueOptions.register(new Marina());
		SetUps.register(Marina::intorno);
		Agenda.register((p, from, to, out) -> {
			for (long d = from; d <= to; d++) {
				if (Mattino.giorno(d)) {
					out.accept(new Agenda.Impegno(d, DALLE, Agenda.Tipo.FESTA, Component.translatable(T + "agenda")));
				}
			}
		});
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Marina.pagina(PORTATI.getOrDefault(p.getUUID(), 0), Bilancio.di(p.level().getServer(), Libretto.giorno(p)).raccolti());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.chiudi(p);
			}
		});
	}

	/** The table and two sacks. */
	static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		if (!Mattino.giorno(day)) {
			return List.of();
		}
		int[] at = dove();
		if (at == null) {
			return null;
		}
		if (at[0] < x0 || at[0] >= x0 + side || at[1] < z0 || at[1] >= z0 + side) {
			return List.of();
		}
		double[] about = {at[0] + 0.5, at[1] + 0.5};
		return List.of(FestaPaese.vicino(BANCO, "banchetto_marina", about, 3, 40, DALLE, ALLE), FestaPaese.vicino(SetUps.FAR + "marina/sacco", "sacco_resti", about, 5, 40, DALLE + 0.4, ALLE + 0.5),
				FestaPaese.vicino(SetUps.FAR + "marina/sacco2", "sacco_resti", about, 7, 40, DALLE + 1.4, ALLE + 0.5));
	}

	/** Every second: who is at the table and who bends down along the shore. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!Mattino.giorno(day) || hour < DALLE || hour >= ALLE) {
			return;
		}
		BlockPos at = SetUps.posto(BANCO);
		if (at == null) {
			return;
		}
		int step = (int) (city.getGameTime() / 260 % 4);
		int[][] walk = {{4, 3}, {7, 1}, {5, -3}, {2, 5}};
		for (int k = 0; k < 4; k++) {
			int[] w = walk[(step + k) % 4];
			int x = at.getX() + (k == 0 ? 1 : k % 2 == 0 ? w[0] : -w[0]), z = at.getZ() + (k == 0 ? 1 : w[1]);
			Custodi.tiene(city, "marina/" + k, 3_000, Custodi.ADULTI, x, CityTerrain.standY(x, z), z, k == 0 ? 2 : k, k == 0 ? Abito.VOLONTARIO_COOPERATIVA : null, null, k == 0 ? null : Accessorio.SACCO_CARTONI, k == 0 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA);
		}
	}

	/** How it is going. Pure. */
	static Pagina pagina(int mine, int all) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(62).pieno(0, 0, w, 26, 0xBFE3F2).pieno(0, 26, w, 40, 0x3E86B4).pieno(0, 40, w, 62, 0xE6D3A4);
		for (int k = 0; k < 5; k++) {
			d.linea(0xE8F6FB, 8 + 36 * k, 30 + k % 2 * 4, 26 + 36 * k, 30 + k % 2 * 4);
		}
		for (int k = 0; k < Math.max(0, 14 - mine); k++) { // what is still lying about
			d.pieno(12 + k * 47 % 150, 44 + k * 7 % 14, 16 + k * 47 % 150, 46 + k * 7 % 14, new int[] {0xC8362E, 0xE8B23A, 0x3F78B8, 0xF6F2E6}[k % 4]);
		}
		int full = Math.min(26, 26 * mine / SACCO); // the sack
		d.poligono(0xF4EFE0, 74, 58, 78, 28, 106, 28, 110, 58).pieno(77, 58 - full, 107, 58, 0xB98A54).pieno(80, 25, 104, 29, 0xE07B2C);
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(d).testo(Component.translatable(T + "testo"));
		p.dato(Component.translatable(T + "tuoi"), Component.literal(Math.min(mine, SACCO) + " / " + SACCO)).dato(Component.translatable(T + "tutti"), Component.literal(Integer.toString(all)));
		return (mine >= SACCO ? p.buono(Component.translatable(T + "fatto")) : p.piccolo(Component.translatable(T + "come"))).tasto(Component.translatable(T + "va_bene"), KIND + ":va").pagina("marina_pulita");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Custodi.ruolo(r.id()).equals("marina")) {
			if (Mattino.porta(p)) {
				out.add(new DialogueOptions.Option("marina/tenete", Component.translatable(T + "tenete"), 0));
			}
			out.add(new DialogueOptions.Option("marina/mano", Component.translatable(T + "mano"), 1));
			out.add(new DialogueOptions.Option("marina/chi", Component.translatable(T + "chi"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("marina/") || !Custodi.ruolo(r.id()).equals("marina")) {
			return null;
		}
		switch (id.substring(7)) {
			case "tenete" -> {
				int had = PORTATI.getOrDefault(p.getUUID(), 0), now = PORTATI.merge(p.getUUID(), Mattino.consegna(p), Integer::sum);
				long year = Diario.anno(Libretto.giorno(p));
				if (now < SACCO || GIA.getOrDefault(p.getUUID(), -1L) == year) {
					return DialogueOptions.Reply.of(Spoken.key(T + "tenete.grazie"));
				}
				GIA.put(p.getUUID(), year); // a coffee, and the good opinion of the quarter
				Annali.stima(p, 3);
				r.relation(p.getUUID()).changeAffinity(8);
				it.trapanimafia.residents.ResidentsFeature.markDirty();
				ItemStack coffee = new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id("caffe")));
				if (!p.getInventory().add(coffee)) {
					p.drop(coffee, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				npc.gesture(Gesto.PORGE);
				return DialogueOptions.Reply.of(Spoken.key(T + "tenete.caffe"));
			}
			case "mano" -> {
				it.trapanimafia.core.TrapaniScheduler.later(8, server -> Pagine.mostra(p, KIND + ":"));
				return new DialogueOptions.Reply(Spoken.key(T + "mano.si"), true);
			}
			default -> {
				return DialogueOptions.Reply.of(Spoken.key(T + "chi.siamo"));
			}
		}
	}
}
