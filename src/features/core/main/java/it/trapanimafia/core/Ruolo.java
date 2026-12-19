package it.trapanimafia.core;

import java.util.UUID;
import java.util.function.Function;

/**
 * The role of a resident inside the institution where they work (phase 13 [11]): the GIP and the prosecutor are both magistrates, the catturandi section
 * and the ROS are both police; the title shown in the dialogue and in the phone is the role's, when it has one. Set by justice.
 */
public final class Ruolo {
	/** The translation key of a resident's role, or null for the plain job. */
	public static volatile Function<UUID, String> of = id -> null;

	private Ruolo() {
	}

	/** The key to show for a resident: the role, or the job. */
	public static String title(UUID resident, String jobKey) {
		String role = of.apply(resident);
		return role == null ? jobKey : role;
	}
}
