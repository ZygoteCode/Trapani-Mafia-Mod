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
import java.util.List;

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

	private VitaCaserma() {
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
				out.add(new Chi("torre/0", 5692, 844, 5692, 839, Gesto.REGGE, true));
				out.add(new Chi("torre/1", 5690, 845, 5692, 839, Gesto.TIRA_CORDA, true));
				out.add(new Chi("torre/2", 5692, 848, 5692, 839, Gesto.INDICA, true));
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
		if (hour < 7.6 || hour > 20.6) {
			return List.of();
		}
		int dx = s.way() == 1 ? 1 : s.way() == 3 ? -1 : 0, dz = s.way() == 0 ? -1 : s.way() == 2 ? 1 : 0;
		List<Chi> out = new ArrayList<>();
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

	/** Every two seconds. */
	static void tick(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		for (Sedi.Sede s : Sedi.all()) {
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - s.bx(), p.getZ() - s.bz()) < 130)) {
				continue;
			}
			for (Chi c : s.id().equals("comando") ? comando(hour) : altre(s, day, hour)) {
				CittadinoEntity e = InServizio.tiene(city, "caserma/" + s.id() + "/" + c.posto(), c.x(), c.z(), null, null);
				if (e != null) {
					CitizenAccessories.part(e, Abito.POMPIERE, c.elmo() ? Accessorio.ELMO_POMPIERE : null, null, null, c.gesto());
					e.getLookControl().setLookAt(c.gx() + 0.5, e.getEyeY() - 0.4, c.gz() + 0.5);
				}
			}
		}
	}
}
