package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who is at the station, and what they do there (phase 26 [VF-39, VF-41, VF-42]): the change of the shifts in the yard at eight and at twenty, the trucks looked over, lunch, the gymnasium, the workshop; two are always in the operations room.
 * They are people of the neighbourhood, who live there and work here. The hours are pure.
 */
final class VitaCaserma {
	/** One of them: a name for the place, where, towards what they look, what they do with their hands, whether they have the helmet on. */
	record Chi(String posto, int x, int z, double gx, double gz, Gesto gesto, boolean elmo) {
	}

	/** Which part of the day it is at the headquarters. */
	enum Ora {
		NOTTE, CAFFE, CAMBIO, CONTROLLI, ADDESTRAMENTO, PRANZO, OFFICINA, PALESTRA, SERA, CENA
	}

	/** Who holds one of the places where somebody is spoken to about the career, by the citizen. */
	private static final Map<UUID, PaginaCarriera.Davanti> RUOLI = new HashMap<>();

	private VitaCaserma() {
	}

	static void clear() {
		RUOLI.clear();
	}

	/** Whether a citizen examines, holds the watch or commands now; null for anybody else. */
	static PaginaCarriera.Davanti ruolo(UUID who) {
		return RUOLI.get(who);
	}

	/** Where one of them is: {x, z}. */
	static int[] dove(PaginaCarriera.Davanti who) {
		return switch (who) {
			case BACHECA -> new int[] {Sedi.di("comando").bx(), Sedi.di("comando").bz()};
			case ESAMINATORE -> new int[] {5722, 797};
			case ISTRUTTORE -> Percorso.ISTRUTTORE;
			case COMANDANTE -> new int[] {5661, 822};
		};
	}

	static Ora ora(double hour) {
		return hour < 6.6 ? Ora.NOTTE : hour < 7.7 ? Ora.CAFFE : hour < 8.4 ? Ora.CAMBIO : hour < 10.2 ? Ora.CONTROLLI : hour < 12.4 ? Ora.ADDESTRAMENTO : hour < 14 ? Ora.PRANZO : hour < 16.2 ? Ora.OFFICINA : hour < 18.4 ? Ora.PALESTRA
				: hour < 19.7 ? Ora.SERA : hour < 20.4 ? Ora.CAMBIO : hour < 21.8 ? Ora.CENA : Ora.NOTTE;
	}

	/** Who is where at the headquarters at an hour. */
	static List<Chi> comando(double hour) {
		List<Chi> out = new ArrayList<>();
		// always: who answers and who sends
		out.add(new Chi("sala/0", 5694, 823, 5694, 824, Gesto.BATTE_A_MACCHINA, false));
		out.add(new Chi("sala/1", 5688, 823, 5688, 824, hour < 7 || hour > 22 ? Gesto.LEGGE : Gesto.BATTE_A_MACCHINA, false));
		Ora now = ora(hour);
		if (now != Ora.NOTTE) {
			out.add(new Chi("ingresso", 5698, 811, 5698, 808, Gesto.SCRIVE, false));
			if (hour >= 8 && hour < 13.5) { // the desk of the prevention
				out.add(new Chi("prevenzione", 5670, 822, 5670, 820, Gesto.TIMBRA, false));
			}
		}
		for (PaginaCarriera.Davanti who : PaginaCarriera.Davanti.values()) { // who examines, who holds the watch, who commands
			if (who != PaginaCarriera.Davanti.BACHECA && PaginaCarriera.riceve(who, hour)) {
				int[] at = dove(who);
				out.add(switch (who) {
					case ESAMINATORE -> new Chi(who.name(), at[0], at[1], 5728, 797, Gesto.LEGGE, false);
					case ISTRUTTORE -> new Chi(who.name(), at[0], at[1], Percorso.VIA[0], 858, Gesto.SCRIVE, true);
					default -> new Chi(who.name(), at[0], at[1], 5661, 819, Gesto.SCRIVE, false);
				});
			}
		}
		switch (now) {
			case NOTTE -> out.add(new Chi("guardia", 5712, 818, 5726, 818, Gesto.MANI_DIETRO, false));
			case CAFFE -> {
				for (int k = 0; k < 3; k++) {
					out.add(new Chi("caffe/" + k, 5660 + k * 2, 845, 5662, 847, k == 1 ? Gesto.SERVE : Gesto.CHIACCHIERA, false));
				}
			}
			case CAMBIO -> {
				for (int k = 0; k < 6; k++) { // two rows that look at each other: who goes home, who begins
					boolean first = k < 3;
					out.add(new Chi("cambio/" + k, 5722 + k % 3 * 2, first ? 821 : 825, 5722 + k % 3 * 2, first ? 825 : 821, k == 1 ? Gesto.LEGGE : k == 4 ? Gesto.SCRIVE : Gesto.MANI_DIETRO, !first));
				}
			}
			case CONTROLLI -> {
				out.add(new Chi("mezzi/0", 5709, 818, 5706, 818, Gesto.ASCIUGA, false));
				out.add(new Chi("mezzi/1", 5703, 824, 5706, 824, Gesto.SCRIVE, false));
				out.add(new Chi("mezzi/2", 5709, 830, 5706, 830, Gesto.TIRA_CORDA, false));
				out.add(new Chi("mezzi/3", 5702, 846, 5706, 846, Gesto.ASCIUGA, false));
			}
			case ADDESTRAMENTO -> {
				// by the sides of the course: nobody stands in the way of who runs it
				out.add(new Chi("torre/0", 5694, 850, 5692, 850, Gesto.REGGE, true));
				out.add(new Chi("torre/1", 5690, 862, 5692, 862, Gesto.IN_SPALLA, true));
				out.add(new Chi("torre/2", 5694, 843, 5692, 839, Gesto.INDICA, true));
			}
			case PRANZO, CENA -> {
				for (int k = 0; k < 6; k++) {
					int x = 5661 + 5 * (k / 2), z = 830;
					out.add(new Chi("mensa/" + k, x + k % 2, z - 1, x + k % 2, z, Gesto.GINOCCHIA, false));
				}
				out.add(new Chi("cucina", 5662, 846, 5662, 847, Gesto.ASCIUGA, false));
			}
			case OFFICINA -> {
				out.add(new Chi("officina/0", 5698, 803, 5698, 804, Gesto.SPALA, false));
				out.add(new Chi("officina/1", 5702, 803, 5702, 804, Gesto.SCRIVE, false));
				out.add(new Chi("bombole", 5689, 797, 5689, 795, Gesto.ASCIUGA, false));
			}
			case PALESTRA -> {
				out.add(new Chi("palestra/0", 5665, 868, 5670, 868, Gesto.TIRA_CORDA, false));
				out.add(new Chi("palestra/1", 5677, 864, 5678, 864, Gesto.REGGE, false));
				out.add(new Chi("palestra/2", 5652, 879, 5652, 880, Gesto.REGGE, false));
			}
			case SERA -> {
				out.add(new Chi("sera/0", 5718, 820, 5720, 820, Gesto.CHIACCHIERA, false));
				out.add(new Chi("sera/1", 5720, 820, 5718, 820, Gesto.CHIACCHIERA, false));
			}
			default -> {
			}
		}
		return out;
	}

	/** At the other stations: one before the board by day, two at the change of the shifts. */
	static List<Chi> altre(Sedi.Sede s, long day, double hour) {
		List<Chi> in = dentro(s, hour);
		if (hour < 7.6 || hour > 20.6) {
			return in;
		}
		int dx = s.way() == 1 ? 1 : s.way() == 3 ? -1 : 0, dz = s.way() == 0 ? -1 : s.way() == 2 ? 1 : 0;
		List<Chi> out = new ArrayList<>(in);
		boolean change = ora(hour) == Ora.CAMBIO;
		out.add(new Chi("bacheca/0", s.bx() + dx * 2, s.bz() + dz * 2, change ? s.bx() + dx * 2 - dz * 2 : s.bx() + dx * 9, change ? s.bz() + dz * 2 + dx * 2 : s.bz() + dz * 9, change ? Gesto.CHIACCHIERA : Gesto.MANI_DIETRO, false));
		if (change) {
			out.add(new Chi("bacheca/1", s.bx() + dx * 2 - dz * 2, s.bz() + dz * 2 + dx * 2, s.bx() + dx * 2, s.bz() + dz * 2, Gesto.SCRIVE, false));
		}
		if (s.id().equals("pantelleria") && Rinforzi.presenti(day)) { // two of the summer crew by their pick-up
			double a = Math.toRadians(s.yaw());
			int x = (int) Math.floor(s.mx() + Math.sin(a) * 9), z = (int) Math.floor(s.mz() - Math.cos(a) * 9);
			out.add(new Chi("rinforzi/0", x + 3 * dx, z + 3 * dz, x, z, Gesto.SCRIVE, false));
			out.add(new Chi("rinforzi/1", x + 3 * dx - dz * 2, z + 3 * dz + dx * 2, x, z, Gesto.TIRA_CORDA, true));
		}
		return out;
	}

	/** Who is inside another station: at the radio day and night, at the desk by day; in a yard one in the cabin. */
	static List<Chi> dentro(Sedi.Sede s, double hour) {
		List<Chi> out = new ArrayList<>();
		Modulo.Dove cabin = s.mappa() ? null : Modulo.di(s);
		if (cabin != null) {
			int[] at = Modulo.radio(cabin);
			out.add(new Chi("modulo", at[0], at[1], at[2], at[3], hour < 7 || hour > 22 ? Gesto.LEGGE : Gesto.SCRIVE, false));
			return out;
		}
		boolean desk = false, radio = false;
		for (Edifici.Posto p : s.mappa() ? Edifici.posti(s) : List.<Edifici.Posto>of()) {
			boolean first = switch (p.stanza()) {
				case INGRESSO -> !desk && hour >= 7 && hour < 21;
				case RADIO -> !radio;
				default -> false;
			};
			if (!first) {
				continue;
			}
			boolean receives = p.stanza() == it.trapanimafia.world.gen.interior.Caserma.Stanza.INGRESSO;
			desk |= receives;
			radio |= !receives;
			int dx = p.way() == 1 ? 1 : p.way() == 3 ? -1 : 0, dz = p.way() == 0 ? -1 : p.way() == 2 ? 1 : 0;
			out.add(new Chi(receives ? "banco" : "radio", p.x(), p.z(), p.x() + 3 * dx, p.z() + 3 * dz, receives ? Gesto.SCRIVE : hour < 7 || hour > 22 ? Gesto.LEGGE : Gesto.BATTE_A_MACCHINA, false));
		}
		return out;
	}

	/** Who works at the truck that is in the workshop, by day. */
	static List<Chi> ponte(double hour) {
		return hour < 8.4 || hour > 18.4 || ora(hour) == Ora.PRANZO ? List.of() : List.of(new Chi("ponte/0", 5705, 793, 5708, 793, Gesto.TIRA_CORDA, false), new Chi("ponte/1", 5704, 797, 5708, 796, Gesto.SCRIVE, false));
	}

	/** The class in the hall, for a written test: eight more who bite their pens. */
	static List<Chi> aula() {
		List<Chi> out = new ArrayList<>();
		for (int k = 0; k < 8; k++) {
			out.add(new Chi("aula/" + k, 5724 + 2 * (k * 5 % 6), k % 2 == 0 ? 791 + k / 2 : 799 + k / 2, 5720, 797, Gesto.GINOCCHIA, false));
		}
		return out;
	}

	/** Every two seconds. */
	static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		if (PaginaCarriera.riceve(PaginaCarriera.Davanti.ESAMINATORE, hour) && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - 5722, p.getZ() - 797) < 60 && PaginaCarriera.chi(Carriere.di(p), day) == PaginaCarriera.Davanti.ESAMINATORE)) {
			for (Chi c : aula()) {
				CittadinoEntity e = InServizio.tiene(city, "caserma/comando/" + c.posto(), c.x(), c.z(), null, null);
				if (e != null) {
					CitizenAccessories.part(e, null, null, null, null, c.gesto());
					e.getLookControl().setLookAt(c.gx() + 0.5, e.getEyeY() - 0.8, c.gz() + 0.5);
				}
			}
		}
		for (Sedi.Sede s : Sedi.all()) {
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - s.bx(), p.getZ() - s.bz()) < 130)) {
				continue;
			}
			List<Chi> who = new ArrayList<>(s.id().equals("comando") ? comando(hour) : altre(s, day, hour));
			if (s.id().equals("comando") && Manutenzione.officina(s, day) >= 0) {
				who.addAll(ponte(hour));
			}
			for (Chi c : who) {
				CittadinoEntity e = InServizio.tiene(city, "caserma/" + s.id() + "/" + c.posto(), c.x(), c.z(), null, null);
				if (e != null) {
					for (PaginaCarriera.Davanti role : PaginaCarriera.Davanti.values()) {
						if (c.posto().equals(role.name())) {
							RUOLI.values().remove(role);
							RUOLI.put(e.residentId(), role);
						}
					}
					CitizenAccessories.part(e, Abito.POMPIERE, c.elmo() ? Accessorio.ELMO_POMPIERE : null, null, null, c.gesto());
					e.getLookControl().setLookAt(c.gx() + 0.5, e.getEyeY() - 0.4, c.gz() + 0.5);
				}
			}
		}
	}
}
