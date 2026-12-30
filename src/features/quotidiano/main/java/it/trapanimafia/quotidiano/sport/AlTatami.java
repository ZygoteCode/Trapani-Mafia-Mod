package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.quotidiano.sport.Judo.Fatto;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The judo of the gym (phase 32 [NC3-110]): on the mat, in the evening, whoever teaches has a pupil of the quarter; one takes the place of either. One bows before and after. Nobody is hurt: who is thrown knows how to fall. Off the mat nothing
 * of this can be done. The colour of the belt is for the bouts one has won, and nobody sells it.
 */
final class AlTatami extends Incontro {
	private static final double PRESA = 0.62;
	private Judo gioco;

	AlTatami(Campi.Voce voce, Campo campo) {
		super(voce, campo, 2);
		gioco = new Judo(1, 0.5, 0);
	}

	/** The middle of the mat nearest to a player, when there is one within some steps; null otherwise. */
	static BlockPos tappeto(ServerPlayer p) {
		ServerLevel level = (ServerLevel) p.level();
		BlockPos at = p.blockPosition();
		if (!it.trapanimafia.world.Arrivo.intorno(p, 8)) {
			return null;
		}
		for (BlockPos q : BlockPos.betweenClosed(at.offset(-7, -1, -7), at.offset(7, 1, 7))) {
			BlockState s = level.getBlockState(q);
			if (!s.isAir() && BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().equals("tatami")) {
				// a piece of nine: its middle is the one with a mat on all its sides
				boolean middle = true;
				for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
					middle &= level.getBlockState(q.relative(d)).is(s.getBlock());
				}
				if (middle) {
					return q.immutable();
				}
			}
		}
		return null;
	}

	/** The bout on a mat, if somebody teaches there at this hour. */
	static Campi.Voce voce(BlockPos at, BlockState mat) {
		boolean turned = mat.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && mat.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == net.minecraft.core.Direction.Axis.X;
		return new Campi.Voce("tatami/" + at.getX() + "," + at.getY() + "," + at.getZ(), Sport.JUDO, at.getX() + 0.5, at.getZ() + 0.5, turned ? 1 : 0, turned ? 0 : 1, 1.5, 1.5, true, "");
	}

	@Override
	double piano(double x, double z) {
		return campo.y();
	}

	@Override
	void avvia(ServerLevel city, long now) {
		gioco = new Judo(city.getRandom().nextLong(), grado(conGiocatori() && posti[0].p != null ? 1 : 0), now);
		for (Posto p : posti) {
			gioco.persona[p.n] = p.p != null;
			fa(p.n, Gesto.SALUTO_TATAMI);
		}
	}

	@Override
	void passo(ServerLevel city, long now) {
		for (Posto p : posti) {
			gioco.persona[p.n] = p.p != null;
		}
		gioco.tick(now);
		for (Fatto f : gioco.fatti()) {
			boolean ours = posti[f.chi()].p != null;
			switch (f.cosa()) {
				case BUONA -> parola(now, ours ? "judo.buona" : "judo.barcolli");
				case META -> parola(now, ours ? "judo.meta" : "judo.tieniti");
				case SBAGLIATA -> parola(now, ours ? "judo.sbagliata" : "judo.scoperto");
				case PROIEZIONE -> {
					fa(f.chi(), Gesto.PROIETTA);
					fa(1 - f.chi(), Gesto.CADE);
					suona(city, QuotidianoSuoni.TATAMI, 0, 0, 1, 1);
					parola(now, "judo.proiezione." + f.quanto());
				}
				case SALUTO -> {
					fa(0, Gesto.SALUTO_TATAMI);
					fa(1, Gesto.SALUTO_TATAMI);
				}
			}
		}
		for (Posto p : posti) {
			tiene(p.n, gioco.fermi(now) ? null : Gesto.PRESA);
		}
	}

	@Override
	double[] dove(int n, long now) {
		double[] at = campo.mondo(n == 0 ? -PRESA : PRESA, 0);
		Posto other = posti[1 - n];
		if (other.p != null && sul(other.p)) { // they keep at arm's length from whoever they hold
			double dx = at[0] - other.p.getX(), dz = at[1] - other.p.getZ(), d = Math.max(0.1, Math.hypot(dx, dz));
			at[0] = other.p.getX() + dx / d * PRESA * 2;
			at[1] = other.p.getZ() + dz / d * PRESA * 2;
			return new double[] {at[0], campo.y(), at[1], (float) Math.toDegrees(Math.atan2(at[0] - other.p.getX(), other.p.getZ() - at[1]))};
		}
		return new double[] {at[0], campo.y(), at[1], campo.verso(n == 0 ? 1 : -1, 0)};
	}

	private boolean sul(ServerPlayer p) {
		double[] at = campo.campo(p.getX(), p.getZ());
		return Math.abs(at[0]) < 1.7 && Math.abs(at[1]) < 1.7;
	}

	@Override
	double[] casa(int n) {
		return new double[] {n == 0 ? -PRESA : PRESA, 0};
	}

	@Override
	int vince() {
		return gioco.vince;
	}

	@Override
	int parte(int n) {
		return n;
	}

	@Override
	String punti(int side) {
		return gioco.punti[side] + " · " + Math.max(0, (int) Math.round(gioco.equilibrio[side]));
	}

	@Override
	Quadro quadro(int n, long now) {
		if (posti[n].p != null && !sul(posti[n].p)) {
			parola(now, "judo.torna");
			return quadro(n, Fare.NIENTE, now, 0, 0, 0, 0);
		}
		return quadro(n, gioco.fermi(now) ? Fare.NIENTE : Fare.TIRA, now, 0, 0, gioco.da, gioco.giro);
	}

	@Override
	void tasto(int n, Filo.Tasto key, long now) {
		if (key.mossa() == Filo.Mossa.PREME && posti[n].p != null && sul(posti[n].p)) {
			gioco.tira(n, now);
		}
	}

	@Override
	Abito abito(int n) {
		return n == 0 ? Abito.MAESTRO_JUDO : Abito.JUDOKA;
	}

	@Override
	boolean adatto(Resident r) {
		return super.adatto(r) && r.identity().age() >= 18;
	}

	@Override
	void dopo(ServerPlayer p, boolean won) {
		int wins = Carriera.di(p).vinte("judo"), now = Judo.cintura(wins);
		if (won && now > Judo.cintura(wins - 1)) {
			Vita.scrive(p, ChatFormatting.GOLD, "sport.judo.cintura", Component.translatable("trapani_mafia.sport.judo.cintura." + Judo.COLORI[now]), wins);
			Vita.suona(p, QuotidianoSuoni.APPLAUSI, 0.5f, 1);
			if (now == Judo.COLORI.length - 1) {
				Vita.scrive(p, ChatFormatting.GRAY, "sport.judo.nera");
			}
		}
	}
}
