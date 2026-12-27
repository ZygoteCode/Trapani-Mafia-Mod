package it.trapanimafia.quotidiano.sportelli;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Whoever has changed their residence is looked for at home (phase 32 [AD-10]): in the days after, at the hours when people are in, somebody of the municipal police stands at the door with a sheet and asks whether one lives there. If
 * nobody opens three times, a neighbour confirms it all, also what nobody had asked. Server thread.
 */
final class Accertamento implements DialogueOptions.Provider {
	/** The town of the last change, whether it is still to be looked at, how many times nobody was in, the day of the last time. */
	record Stato(String comune, boolean aperto, int vuoti, long ultimo) {
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("comune", "").forGetter(Stato::comune), Codec.BOOL.optionalFieldOf("aperto", false).forGetter(Stato::aperto),
				Codec.INT.optionalFieldOf("vuoti", 0).forGetter(Stato::vuoti), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Stato::ultimo)).apply(i, Stato::new));
		static final Stato NIENTE = new Stato("", false, 0, -1);
	}

	private static final String T = "trapani_mafia.accertamento.", KEY = "accertamento/";
	private static AttachmentType<Stato> stato;

	private Accertamento() {
	}

	static void register() {
		stato = AttachmentRegistry.create(TrapaniIds.id("accertamento"), b -> b.persistent(Stato.CODEC).copyOnDeath());
		DialogueOptions.register(new Accertamento());
	}

	/** The hours somebody may ring. Pure. */
	static boolean ora(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && (hour >= 9.5 && hour < 12 || hour >= 16.5 && hour < 18.5);
	}

	/** Every second or so. */
	static void tick(ServerLevel city, ServerPlayer p, long day, double hour) {
		Stato s = p.getAttachedOrElse(stato, Stato.NIENTE);
		String home = p.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO).residenza();
		if (!home.equals(s.comune)) {
			p.setAttached(stato, s = new Stato(home, !home.isEmpty(), 0, day));
		}
		if (!s.aperto || day <= s.ultimo) {
			return;
		}
		int[] door = casa(p, home);
		if (door == null) {
			return;
		}
		boolean in = Math.hypot(p.getX() - door[0], p.getZ() - door[1]) < 13;
		if (ora(day, hour) && in) {
			CityRepository.Loaded l = CityRepository.at(door[0], door[1]);
			int[] out = l == null ? null : CityTerrain.doorSide(l.data(), l.index(), door[0], door[1]);
			if (out != null) {
				boolean first = Custodi.chi(KEY + p.getUUID()) == null;
				CittadinoEntity e = Custodi.tiene(city, KEY + p.getUUID(), 9_000, r -> r.profession() == Profession.VIGILE && r.alive, out[0], CityTerrain.standY(out[0], out[1]), out[1],
						it.trapanimafia.armi.Largo.verso(door[0] - out[0], door[1] - out[1]), null, null, Accessorio.TACCUINO, Gesto.SCRIVE);
				if (e != null && first) {
					Vita.suona(p, QuotidianoSuoni.CAMPANELLO, 0.7f, 0.8f);
					Vita.scrive(p, ChatFormatting.AQUA, "accertamento.suona");
				}
			}
			return;
		}
		if (hour >= 18.6 && CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day)) { // nobody was in
			Stato now = new Stato(home, s.vuoti < 2, s.vuoti + 1, day);
			p.setAttached(stato, now);
			PhoneService.notify(p, Component.translatable(T + "mittente"), "comune", Component.translatable(T + "vuoto." + Math.min(2, s.vuoti)));
		}
	}

	private static int[] casa(ServerPlayer p, String comune) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().filter(e -> RealEstateService.casa(e.getValue())).filter(e -> {
			Comuni.Profilo c = Comuni.at(e.getValue().x(), e.getValue().z());
			return c != null && c.id().equals(comune);
		}).findFirst().map(e -> new int[] {e.getValue().x(), e.getValue().z()}).orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(Custodi.chi(KEY + p.getUUID()))) {
			out.add(new DialogueOptions.Option("accertamento/si", Component.translatable(T + "opzione.si"), 1));
			out.add(new DialogueOptions.Option("accertamento/caffe", Component.translatable(T + "opzione.caffe"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("accertamento/") || !r.id().equals(Custodi.chi(KEY + p.getUUID()))) {
			return null;
		}
		Stato s = p.getAttachedOrElse(stato, Stato.NIENTE);
		p.setAttached(stato, new Stato(s.comune, false, s.vuoti, Vita.giorno(p)));
		Custodi.lascia(KEY + p.getUUID());
		boolean coffee = id.endsWith("caffe");
		Vita.affetto(p, r, coffee ? 3 : 1);
		return new DialogueOptions.Reply(Spoken.key(T + (coffee ? "dice.caffe" : "dice.si")), true);
	}
}
