package it.trapanimafia.sanita;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Personale.Ruolo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What one says to who stands before the hospital with a banner, by the gazebo of a feast, on a difficult afternoon, in a corridor where somebody is mourned (phase 27 [OS-43…OS-48]). */
final class OpzioniVoce implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.voce.";
	private static final Oggi FIORE = new Oggi("sanita_fiore");

	static void register() {
		DialogueOptions.register(new OpzioniVoce());
	}

	private static DialogueOptions.Option o(String id, int order) {
		return new DialogueOptions.Option("voce_" + id, Component.translatable(K + "opzione." + id), order);
	}

	private static DialogueOptions.Reply r(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.key(K + key, args));
	}

	private static ItemStack fiore(ServerPlayer p) {
		for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem())) {
			if (s.is(PersonaggiFeature.item(Accessorio.CRISANTEMI)) || net.minecraft.world.level.block.Block.byItem(s.getItem()) instanceof net.minecraft.world.level.block.FlowerBlock) {
				return s;
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return Custodi.ruolo(r.id()).equals("lutto");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		switch (Custodi.ruolo(r.id())) {
			case "camici" -> {
				out.add(o("perche", 0));
				out.add(o("firma", 1));
			}
			case "festa" -> {
				out.add(o("festa", 0));
				out.add(o("festa_aiuto", 1));
			}
			case "maxi" -> {
				out.add(o("maxi", 0));
				out.add(o("maxi_aiuto", 1));
			}
			case "cerca" -> out.add(o("cerca", 0));
			case "agente" -> {
				out.add(o("agente", 0));
				out.add(o("agente_dopo", 1));
			}
			case "lutto" -> {
				if (!SaluteServer.di(p).vuole(Tutela.SENZA_LUTTO)) {
					out.add(o("condoglianze", 0));
					if (!fiore(p).isEmpty()) {
						out.add(o("fiore", 1));
					}
				}
			}
			default -> {
				Ruolo who = Turni.ruolo(r.id());
				if (who == Ruolo.INFERMIERE || who == Ruolo.TRIAGE || who == Ruolo.MEDICO || who == Ruolo.OSSERVAZIONE) {
					out.add(o("quanti", 23));
				}
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("voce_")) {
			return null;
		}
		long day = Cure.giorno(p);
		int one = Math.floorMod(r.id().hashCode() + (int) day, 3);
		var server = p.level().getServer();
		switch (id.substring(5)) {
			case "perche" -> {
				return r("perche." + one);
			}
			case "firma" -> {
				boolean first = InPiazza.firma(p);
				npc.gesture(Gesto.PORGE);
				return r(first ? "firmato" : "firmato.gia", InPiazza.firme(server), InPiazza.meta());
			}
			case "festa" -> {
				return r("festa." + one);
			}
			case "festa_aiuto" -> {
				return r("festa.aiuto");
			}
			case "maxi" -> {
				Voce.Maxi m = Voce.maxi(day);
				return m == null ? null : r("maxi.che." + m.tipo().key(), m.feriti());
			}
			case "maxi_aiuto" -> {
				return r("maxi.aiuto");
			}
			case "cerca" -> {
				int had = InPiazza.aiuta(p, r.id());
				npc.gesture(Gesto.STRETTA_DI_MANO);
				return r("cerca." + one, had);
			}
			case "agente" -> {
				return r("agente");
			}
			case "agente_dopo" -> {
				return r("agente.dopo");
			}
			case "condoglianze" -> {
				if (InLutto.DETTO.getOrDefault(p.getUUID() + "/" + r.id(), Long.MIN_VALUE) != day) {
					InLutto.DETTO.put(p.getUUID() + "/" + r.id(), day);
					r.relation(p.getUUID()).changeAffinity(4);
				}
				return new DialogueOptions.Reply(Spoken.key(K + "lutto." + one), true);
			}
			case "fiore" -> {
				ItemStack flower = fiore(p);
				if (flower.isEmpty()) {
					return null;
				}
				flower.shrink(1);
				if (FIORE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
					FIORE.put(p.getUUID(), day);
					r.relation(p.getUUID()).changeAffinity(6);
				}
				return new DialogueOptions.Reply(Spoken.key(K + "lutto.fiore"), true);
			}
			case "quanti" -> {
				Presidio here = Turni.presidio(r.id());
				if (here == null) {
					return null;
				}
				Voce.Organico now = Voce.organico(here.id(), day, InPiazza.ottenuto(server, day));
				return r("quanti." + now.livello(), now.percento());
			}
			default -> {
				return null;
			}
		}
	}
}
