package it.trapanimafia.provincia.pompieri;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who is on the pumper of a shift (phase 26 [VF-49]): who drives, who is in charge, the others; a place no player has is somebody's of the station, so that one plays alone as well as in four. In charge is the highest rank aboard; between
 * equals, not the driver, who has the road to look at. Pure.
 */
public final class Equipaggio {
	public enum Ruolo {
		AUTISTA, CAPO, VIGILE
	}

	/** One of the players aboard, the driver first in every list: how high they are, 0 for a volunteer, 1 for one who leads a crew, from 2 up the ranks of who does it by trade. */
	public record Membro(UUID chi, String nome, int grado) {
	}

	/** How many go out with a pumper; how many of them may be players, for its seats. */
	public static final int UOMINI = 5, SEDILI = 4;

	private Equipaggio() {
	}

	/** How high somebody is. */
	static int grado(Volontario v, Carriera c) {
		return c != null && c.inServizio() ? 2 + c.grado().ordinal() : v != null && v.caposquadra() ? 1 : 0;
	}

	/** Whether somebody of a rank may be in charge. */
	static boolean guida(int grado) {
		return grado == 1 || grado >= 2 + Carriera.Grado.CAPO_SQUADRA.ordinal();
	}

	/** What each of the players does. The driver drives, and is also in charge when nobody else aboard may be and they may. */
	public static Map<UUID, Ruolo> ruoli(List<Membro> aboard) {
		Map<UUID, Ruolo> out = new LinkedHashMap<>();
		Membro chief = capo(aboard);
		for (Membro m : aboard) {
			out.put(m.chi, m == aboard.getFirst() ? Ruolo.AUTISTA : m == chief ? Ruolo.CAPO : Ruolo.VIGILE);
		}
		return out;
	}

	/** Who is in charge, among the players; null when it is one of the station. */
	public static Membro capo(List<Membro> aboard) {
		Membro best = null;
		for (int k = aboard.size() - 1; k >= 0; k--) { // the driver last: between equals it is not them
			Membro m = aboard.get(k);
			best = guida(m.grado) && (best == null || m.grado > best.grado || m.grado == best.grado && k > 0) ? m : best;
		}
		return best;
	}

	/** How many of the station fill the other places. */
	public static int colleghi(int players) {
		return Math.max(1, UOMINI - players);
	}

	/** Who takes the wheel when the driver is not there any more: the first of the others, or null. */
	public static Membro sostituto(List<Membro> aboard) {
		return aboard.size() > 1 ? aboard.get(1) : null;
	}

	/** Those aboard as one says them on the radio: a line each, by the key of the role and the name. */
	static List<String[]> appello(List<Membro> aboard) {
		List<String[]> out = new ArrayList<>();
		ruoli(aboard).forEach((who, role) -> out.add(new String[] {role.name().toLowerCase(java.util.Locale.ROOT), aboard.stream().filter(m -> m.chi.equals(who)).findFirst().orElseThrow().nome}));
		return out;
	}
}
