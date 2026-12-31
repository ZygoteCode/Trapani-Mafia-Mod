package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Befana and the end of it all (phase 31 [CB-39]): in the evening she sits in the square with her kerchief and her broom and asks one whether one has been good, in the morning there is a stocking at home; and at midnight the ordinance
 * ends and the last crackers go back to the storehouse. What is in the stocking is written in the {@link Diario}. Server thread, but for the rules.
 */
final class Befana implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.befana.", KIND = "calza";
	private static final Oggi CALZA = new Oggi("calza"), CHIESTO = new Oggi("befana");

	static void register() {
		DialogueOptions.register(new Befana());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Diario d = Annali.di(p);
				return calza(dentro(d), carbone(d));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pagine.chiudi(p);
			}
		});
	}

	/** Coal, for whoever has been fined or has burnt their fingers twice: it is sugar, as everybody knows. Pure. */
	static boolean carbone(Diario d) {
		return d.multe() > 0 || d.scottature() > 1;
	}

	/** What there is in a stocking, by the names of the items: more for who has brought a dog home or has cleaned a street. Pure. */
	static List<String> dentro(Diario d) {
		List<String> out = new ArrayList<>(List.of("arance", "torrone", "frutta_martorana"));
		if (carbone(d)) {
			out.add("carbone_dolce");
			out.add("carbone_dolce");
		}
		if (d.cani() > 0) {
			out.add("cannolo");
		}
		if (d.resti() >= Marina.SACCO) {
			out.add("cassatella");
			out.add("cassatella");
		}
		return List.copyOf(out);
	}

	/** Every five seconds, for each player: at home, or at their mother's, on that morning. */
	static void tick(ServerPlayer p, long day, double hour) {
		long year = Diario.anno(day);
		if (!SanSilvestro.befana(day, hour) || hour < 6 || hour >= 17 && !SanSilvestro.reale() || CALZA.getOrDefault(p.getUUID(), -1L) == year) {
			return;
		}
		int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		Resident mother = home == null ? Mamma.mother(p) : null;
		int[] door = home != null ? home : mother == null ? null : new int[] {mother.home().doorX(), mother.home().doorZ()};
		if (door == null) { // no door of one's own: somebody has thought of it anyway
			PhoneService.notify(p, Component.translatable(T + "chi"), "befana", Component.translatable(T + "senza_casa"));
		} else if (Math.hypot(p.getX() - door[0], p.getZ() - door[1]) > 14) {
			return;
		}
		CALZA.put(p.getUUID(), year);
		for (String one : dentro(Annali.di(p))) {
			ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(one)));
			if (!s.isEmpty() && !p.getInventory().add(s)) {
				p.drop(s, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		Pagine.quandoVuole(p, KIND + ":"); // nobody has asked for it: a line, and one opens it when one likes
	}

	/** Whether she sits in the square. Pure. */
	static boolean inPiazza(long day, double hour) {
		return SanSilvestro.befana(day, hour) && hour >= 17 && hour < 20.5;
	}

	/** Every second: she, and the bag beside her. */
	static void sera(ServerLevel city, long day, double hour) {
		if (!inPiazza(day, hour)) {
			return;
		}
		int[] at = Piazza.di("trapani") == null ? null : Palchi.luogo(Piazza.di("trapani"));
		if (at == null) {
			return;
		}
		List<int[]> room = it.trapanimafia.armi.Largo.di(at[0] + 6, at[1] + 8, 1, 16, it.trapanimafia.armi.Largo.mondo(city));
		if (!room.isEmpty()) {
			int[] q = room.getFirst();
			Custodi.tiene(city, "befana/piazza", 14_000, r -> r.identity().female() && r.identity().age() >= 58 && r.faction.isEmpty(), q[0], CityTerrain.standY(q[0], q[2]), q[2], 2, null, Accessorio.FAZZOLETTO_BEFANA, Accessorio.SCOPA, Gesto.CHIACCHIERA);
		}
	}

	/** The stocking, and what falls out of it. Pure. */
	static Pagina calza(List<String> in, boolean coal) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(72).pieno(0, 0, w, 72, 0x7A4A34).pieno(0, 58, w, 72, 0x5C3626).pieno(0, 56, w, 58, 0x93604A);
		d.pieno(20, 30, 70, 58, 0x2A1D18).poligono(0xE8792E, 34, 58, 45, 38, 56, 58).poligono(0xF7C95A, 39, 58, 45, 46, 51, 58).pieno(16, 26, 74, 31, 0xA87058); // the hearth
		d.poligono(0xC2342B, 100, 10, 118, 10, 118, 40, 110, 52, 90, 52, 86, 46, 90, 41, 100, 40).pieno(97, 6, 121, 14, 0xF6F2E6).pieno(104, 24, 111, 31, 0xE8B23A).pieno(107, 0, 109, 6, 0x3A2A20);
		int k = 0;
		for (String one : in) { // on the floor before it
			int x = 124 + k % 4 * 13, y = 60 - k / 4 * 9;
			d.pieno(x, y, x + 9, y + 7, switch (one) {
				case "arance" -> 0xE8892A;
				case "torrone" -> 0xF1E4C2;
				case "carbone_dolce" -> 0x1C1A20;
				case "cannolo", "cassatella" -> 0xC98A4A;
				default -> 0xD8574A;
			}).pieno(x + 2, y + 1, x + 4, y + 3, 0xFFFFFF);
			k++;
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(d).testo(Component.translatable(T + (coal ? "carbone" : "buono")));
		in.stream().distinct().forEach(one -> p.dato(Component.translatable("item.trapani_mafia." + one), Component.literal("× " + in.stream().filter(one::equals).count())));
		return p.riga().piccolo(Component.translatable(T + "fine")).tasto(Component.translatable(T + "grazie"), KIND + ":grazie").pagina("calza");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Custodi.ruolo(r.id()).equals("befana")) {
			out.add(new DialogueOptions.Option("befana/buono", Component.translatable(T + "chiedo"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("befana/buono") || !Custodi.ruolo(r.id()).equals("befana")) {
			return null;
		}
		Diario d = Annali.di(p);
		long year = Diario.anno(Libretto.giorno(p));
		if (CHIESTO.getOrDefault(p.getUUID(), -1L) != year) {
			CHIESTO.put(p.getUUID(), year);
			ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id(carbone(d) ? "carbone_dolce" : "torrone")));
			if (!s.isEmpty() && !p.getInventory().add(s)) {
				p.drop(s, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		npc.gesture(carbone(d) ? Gesto.INDICA : Gesto.PIZZICA_GUANCIA);
		return DialogueOptions.Reply.of(Spoken.key(T + "dice." + (d.multe() > 0 ? "multa" : d.scottature() > 1 ? "dita" : d.cani() > 0 ? "cane" : d.resti() >= Marina.SACCO ? "pulito" : "niente")));
	}
}
