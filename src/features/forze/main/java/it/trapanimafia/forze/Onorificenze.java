package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.Associazioni;
import it.trapanimafia.provincia.pompieri.Pompieri;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Curriculum;
import it.trapanimafia.sanita.Mestiere;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Who is thanked on the 2nd of June (phase 28 [FA-12]): six people of the town a year, all invented, for something small and long: the volunteer, who takes the medicines up the stairs, the teacher, who goes to sea, the grandfather of the crossing, who keeps a flower
 * bed that is not theirs. A handshake and a little box with a ribbon: no real order of merit. Whoever plays is called too, once for each thing they have done for the others.
 */
public final class Onorificenze {
	/** Why, and who can have done it. */
	record Motivo(String id, Predicate<Resident> chi) {
	}

	static final List<Motivo> MOTIVI = List.of(
			new Motivo("volontario", r -> r.identity().age() >= 24 && r.identity().age() <= 60 && Set.of(Profession.OPERAIO, Profession.MURATORE, Profession.IMPIEGATO, Profession.MECCANICO, Profession.ARTIGIANO).contains(r.profession())),
			new Motivo("medicine", r -> r.profession() == Profession.INFERMIERE || r.profession() == Profession.MEDICO || r.profession() == Profession.FARMACISTA),
			new Motivo("maestra", r -> r.profession() == Profession.INSEGNANTE),
			new Motivo("mare", r -> r.profession() == Profession.PESCATORE || r.profession() == Profession.PORTUALE),
			new Motivo("nonno", r -> r.profession() == Profession.PENSIONATO && r.identity().age() >= 68),
			new Motivo("aiuola", r -> r.identity().age() >= 45 && (r.profession() == Profession.CASALINGO || r.profession() == Profession.COMMERCIANTE)));

	/** Somebody and why. */
	public record Premiato(Resident chi, String motivo) {
	}

	/** What somebody who plays has done for the others, by its name, or null. */
	@FunctionalInterface
	public interface Merito {
		String di(ServerPlayer p);
	}

	private static final List<Merito> MERITI = new CopyOnWriteArrayList<>();
	/** For what each player has been thanked already. */
	private static AttachmentType<List<String>> dette;

	private Onorificenze() {
	}

	static void register() {
		dette = AttachmentRegistry.create(TrapaniIds.id("onorificenze"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
		merito(p -> Pompieri.volontario(p) ? "vigile_volontario" : null);
		merito(p -> {
			Curriculum c = it.trapanimafia.sanita.Carriere.di(p);
			return c != null && c.turni(Mestiere.SOCCORRITORE) >= 3 ? "soccorritore" : null;
		});
		merito(p -> p.getAttachedOrElse(Associazioni.SOCIO, Map.of()).values().stream().mapToInt(n -> n).sum() >= 5 ? "associazione" : null);
	}

	/** Another feature, or another part of this one, that knows of something worth a handshake: the first that answers with something new is read out. */
	public static void merito(Merito who) {
		MERITI.add(who);
	}

	/** What a player is to be thanked for, that nobody has yet, or null. */
	static String merito(ServerPlayer p) {
		List<String> gia = p.getAttachedOrElse(dette, List.of());
		return MERITI.stream().map(m -> m.di(p)).filter(why -> why != null && !gia.contains(why)).findFirst().orElse(null);
	}

	static void detta(ServerPlayer p, String why) {
		List<String> all = new ArrayList<>(p.getAttachedOrElse(dette, List.of()));
		all.add(why);
		p.setAttached(dette, List.copyOf(all));
	}

	/** The six of a year, one for each reason, never the same person twice, nor who had it in the four years before. Pure. */
	static List<Premiato> scegli(Collection<Resident> people, long year) {
		Set<UUID> before = new HashSet<>();
		List<Premiato> out = List.of();
		for (long y = Math.max(0, year - 4); y <= year; y++) {
			out = new ArrayList<>();
			for (int k = 0; k < MOTIVI.size(); k++) {
				Motivo m = MOTIVI.get(k);
				long salt = y * 0x9E3779B97F4A7C15L + k * 0x51ED27L;
				Resident r = people.stream().filter(q -> q.alive && q.faction.isEmpty() && m.chi.test(q) && !before.contains(q.id())).min(Comparator.comparingLong(q -> CityHash.mix(q.id().getLeastSignificantBits() ^ salt))).orElse(null);
				if (r != null) {
					out.add(new Premiato(r, m.id));
					before.add(r.id());
				}
			}
		}
		return List.copyOf(out);
	}
}
