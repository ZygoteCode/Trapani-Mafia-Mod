package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A hand with the telephone for somebody old (phase 32 [AD-12]): one of six has an errand to do on the net today and does not know where to begin. Three steps and a voice ({@link Aiuto}); what one learns is that a number is told to nobody. Server thread. */
final class Nipote implements DialogueOptions.Provider {
	static final String KIND = "nipote", T = "trapani_mafia.nipote.";
	private static final int ETA = 67;
	private static final Oggi FATTO = new Oggi("nipote");
	private static final Map<UUID, Aiuto> IN_CORSO = new HashMap<>();
	private static final Map<UUID, UUID> DI_CHI = new HashMap<>();
	private static final Map<UUID, String> DETTO = new HashMap<>();

	private Nipote() {
	}

	static void clear() {
		IN_CORSO.clear();
		DI_CHI.clear();
		DETTO.clear();
	}

	/** Whether somebody has an errand on the net on a day. Pure. */
	static boolean bisogno(UUID who, int age, long day) {
		return age >= ETA && Math.floorMod(CityHash.mix(who.getLeastSignificantBits() * 31 + day), 6L) == 0;
	}

	static void register() {
		DialogueOptions.register(new Nipote());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Aiuto a = IN_CORSO.get(p.getUUID());
				Resident r = a == null ? null : ResidentsFeature.resident(DI_CHI.get(p.getUUID()));
				return r == null ? null : Nipote.pagina(a, r.identity().firstName(), DETTO.get(p.getUUID()), p.level().getGameTime());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Aiuto a = IN_CORSO.get(p.getUUID());
				if (a != null) {
					fa(p, a, action);
				}
			}
		});
	}

	private static void fa(ServerPlayer p, Aiuto a, String what) {
		int step = a.passo;
		String how = a.fa(what, p.level().getGameTime());
		DETTO.put(p.getUUID(), how.equals("bene") ? null : step + "." + how);
		UUID who = DI_CHI.get(p.getUUID());
		CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
		if (how.equals("no") && e != null) {
			Vita.dice(e, "nipote.dice." + step + "." + (a.sbagli - 1) % 2);
		}
		if (!a.finito()) {
			return;
		}
		IN_CORSO.remove(p.getUUID());
		DI_CHI.remove(p.getUUID());
		Resident r = ResidentsFeature.resident(who);
		Vita.affetto(p, r, Math.max(3, 8 - a.sbagli));
		if (e != null) {
			e.gesture(Gesto.PIZZICA_GUANCIA);
			Vita.dice(e, "nipote.grazie." + (int) Math.floorMod(a.seme, 3L));
		}
		ItemStack sweet = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cassatella")));
		if (!p.getInventory().add(sweet)) {
			p.drop(sweet, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		Vita.scrive(p, ChatFormatting.GREEN, "nipote.fine");
		Pagine.chiudi(p);
	}

	/** The telephone, step by step. Pure. */
	static Pagina pagina(Aiuto a, String name, String said, long now) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(58).pieno(0, 0, w, 58, 0xEFE6D2).pieno(66, 2, 114, 58, 0x24262B).pieno(69, 7, 111, 52, 0xF4F7FA);
		if (a.passo == 1) {
			String code = a.codice();
			d.pieno(70, 14, 110, 34, a.scaduto(now) ? 0xC9CED6 : 0xBFE3C8).parola(74, 20, code.substring(0, 3) + " " + code.substring(3), 0x24262B);
		} else if (a.passo == 3) {
			d.pieno(80, 14, 100, 34, 0x3E8F52).parola(76, 38, "112?", 0x8A8F98);
		} else {
			for (int k = 0; k < 4; k++) {
				d.pieno(73, 12 + 10 * k, 107, 18 + 10 * k, k == 0 ? 0x2C5C94 : 0xD5DCE6);
			}
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo", name)).disegno(d).testo(Component.translatable(T + "passo." + a.passo + (a.passo == 0 ? "." + a.posto() : "")));
		if (said != null) {
			p.male(Component.translatable(T + "esito." + said));
		}
		switch (a.passo) {
			case 0 -> Aiuto.POSTI.forEach(k -> p.tasto(Component.translatable(T + "posto." + k), KIND + ":" + k));
			case 1 -> a.codiciSimili().forEach(k -> p.tasto(Component.literal(k.substring(0, 3) + " " + k.substring(3)), KIND + ":" + k));
			case 2 -> a.tasti().forEach(k -> p.tasto(Component.translatable(T + "tasto." + k), KIND + ":" + k));
			default -> Aiuto.RISPOSTE.forEach(k -> p.tasto(Component.translatable(T + "voce." + k), KIND + ":" + k));
		}
		return p.pagina(KIND);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Vita.giorno(p);
		if (r.profession() == Profession.PENSIONATO && r.faction.isEmpty() && bisogno(r.id(), r.identity().age(), day) && FATTO.getOrDefault(p.getUUID() + "/" + r.id(), -1L) != day) {
			out.add(new DialogueOptions.Option("nipote/telefono", Component.translatable(T + "opzione"), 24));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("nipote/telefono")) {
			return null;
		}
		long day = Vita.giorno(p);
		FATTO.put(p.getUUID() + "/" + r.id(), day);
		IN_CORSO.put(p.getUUID(), new Aiuto(CityHash.mix(r.id().getMostSignificantBits() ^ day * 97)));
		DI_CHI.put(p.getUUID(), r.id());
		DETTO.remove(p.getUUID());
		npc.face(p, 400);
		Pagine.mostra(p, KIND + ":");
		return new DialogueOptions.Reply(Spoken.key(T + "serve." + (int) Math.floorMod(r.id().getLeastSignificantBits() + day, 3L)), true);
	}
}
