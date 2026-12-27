package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Prodotto;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What is let off is told here, once, and whoever cares listens (phase 31): the patrols, the dogs, those who count for the paper of the morning. Server thread. */
public final class Botti {
	/** Somebody has lit something. */
	@FunctionalInterface
	public interface Acceso {
		void acceso(ServerPlayer p, Prodotto what, Vec3 at);
	}

	/** Something has banged: how loud, from 1 to 5, and who had lit it, when it was a player. */
	@FunctionalInterface
	public interface Scoppio {
		void scoppia(ServerLevel city, Vec3 at, int loud, @Nullable ServerPlayer by);
	}

	/** Somebody has burnt their fingers. */
	@FunctionalInterface
	public interface Scottato {
		void scottato(ServerPlayer p);
	}

	private static final List<Acceso> ACCESI = new ArrayList<>();
	private static final List<Scoppio> SCOPPI = new ArrayList<>();
	private static final List<Scottato> SCOTTATI = new ArrayList<>();

	private Botti() {
	}

	static void quandoAcceso(Acceso a) {
		ACCESI.add(a);
	}

	static void quandoScoppia(Scoppio s) {
		SCOPPI.add(s);
	}

	static void quandoScottato(Scottato s) {
		SCOTTATI.add(s);
	}

	static void acceso(ServerPlayer p, Prodotto what, Vec3 at) {
		ACCESI.forEach(a -> a.acceso(p, what, at));
	}

	static void scoppia(ServerLevel city, Vec3 at, int loud, @Nullable ServerPlayer by) {
		SCOPPI.forEach(s -> s.scoppia(city, at, loud, by));
	}

	static void scottato(ServerPlayer p) {
		SCOTTATI.forEach(s -> s.scottato(p));
	}
}
