package it.trapanimafia.dialogue;

import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Optional;
import java.util.UUID;

/**
 * Phone calls to the contacts of the phone: the resident answers with a line of the "phone_call" topic chosen for the
 * hour and the relationship (in Sicilian, with subtitles), or does not answer at night or when busy. A call a day
 * makes the relationship a little warmer; a call on the contact's name day, with the wishes, warmer still.
 */
final class PhoneCalls {
	private PhoneCalls() {
	}

	static void register() {
		PhoneService.onCall(PhoneCalls::call);
	}

	static void call(ServerPlayer p, String residentId) {
		PhoneData phone = PhoneService.data(p);
		PhoneData.Contact contact = phone.contacts().stream().filter(c -> c.residentId().equals(residentId)).findFirst().orElse(null);
		if (contact == null) {
			return; // only numbers in the phone can be called
		}
		p.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_BIT, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(),
				0.6f, 1.2f, p.getRandom().nextLong()));
		// the useful numbers answer with something that really comes (phase 16)
		var special = it.trapanimafia.core.Numeri.CALLS.get(residentId);
		if (special != null) {
			String said = special.apply(p);
			String main = it.trapanimafia.phone.PhoneService.inLanguageOf(p, net.minecraft.network.chat.Component.translatable(said));
			ServerPlayNetworking.send(p, new PhoneFeature.CallView(contact.name(), "answered", main,
					it.trapanimafia.core.ModLang.text("it_it", said), it.trapanimafia.core.ModLang.text("en_us", said)));
			return;
		}
		Resident r;
		try {
			r = ResidentsFeature.resident(UUID.fromString(residentId));
		} catch (IllegalArgumentException e) {
			r = null;
		}
		// the dead, and who is away under protection: their number no longer answers
		if (r == null || !r.alive || it.trapanimafia.core.Assenti.away.test(r.id())) {
			ServerPlayNetworking.send(p, new PhoneFeature.CallView(contact.name(), "unreachable", "", "", ""));
			return;
		}
		long clock = p.level().getOverworldClockTime();
		double hour = RoutinePlanner.hour(clock);
		long day = RoutinePlanner.day(clock);
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		int affinity = rel == null ? 0 : rel.affinity;
		boolean known = rel != null && rel.knowsName;
		// at night most people do not pick up; those who like the player answer, half asleep
		boolean night = hour >= 23 || hour < 6;
		if (night && affinity < 40 && p.getRandom().nextInt(3) != 0) {
			ServerPlayNetworking.send(p, new PhoneFeature.CallView(contact.name(), "no_answer", "", "", ""));
			return;
		}
		// on their name day the call is for the wishes
		boolean wishes = NameDayWishes.canWish(r, rel, day);
		Optional<DialogueLine> line = DialogueLibrary.get().pick(wishes ? "name_day_call" : "phone_call", r, affinity, known, hour,
				r.activity, p.getRandom());
		if (line.isEmpty()) {
			ServerPlayNetworking.send(p, new PhoneFeature.CallView(contact.name(), "no_answer", "", "", ""));
			return;
		}
		Spoken s = Spoken.of(line.get(), Spoken.vars(r, p.getGameProfile().name(), null));
		Resident.Relation relation = r.relation(p.getUUID());
		if (wishes) {
			NameDayWishes.wish(relation, day);
			relation.lastMetDay = day;
		} else if (relation.lastMetDay != day) {
			relation.changeAffinity(1);
			relation.lastMetDay = day;
		}
		ServerPlayNetworking.send(p, new PhoneFeature.CallView(contact.name(), "answered", s.main(), s.it(), s.en()));
	}
}
