package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.ombre.Serata.Offerte;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** What goes on round somebody, kept with them (phase 30): who offers, what is owed, what the master and those at home have said, what one has found and not yet handed in. Server thread. */
final class Taccuino {
	private static AttachmentType<Offerte> offerte;
	private static AttachmentType<Conti> conti;
	private static AttachmentType<Richiami> richiami;
	private static AttachmentType<Pensieri> pensieri;
	private static AttachmentType<Tasca> tasca;
	private static AttachmentType<Procedimento> procedimento;

	private Taccuino() {
	}

	private static <T> AttachmentType<T> di(String name, Codec<T> codec) {
		return AttachmentRegistry.create(TrapaniIds.id("ombre_" + name), b -> b.persistent(codec).copyOnDeath());
	}

	static void register() {
		offerte = di("offerte", Offerte.CODEC);
		conti = di("conti", Conti.CODEC);
		richiami = di("richiami", Richiami.CODEC);
		pensieri = di("pensieri", Pensieri.CODEC);
		tasca = di("tasca", Tasca.CODEC);
		procedimento = di("procedimento", Procedimento.CODEC);
	}

	static double ora(ServerPlayer p) {
		return CityCalendar.hour(Ombre.ora(p));
	}

	static Offerte offerte(ServerPlayer p) {
		return p.getAttachedOrElse(offerte, Offerte.NESSUNA);
	}

	static void salva(ServerPlayer p, Offerte o) {
		p.setAttached(offerte, o);
		Pagine.rinfresca(p, "aiuto");
	}

	static Conti conti(ServerPlayer p) {
		return p.getAttachedOrElse(conti, Conti.NIENTE);
	}

	static void salva(ServerPlayer p, Conti c) {
		p.setAttached(conti, c);
		Pagine.rinfresca(p, "aiuto");
	}

	static Richiami richiami(ServerPlayer p) {
		return p.getAttachedOrElse(richiami, Richiami.NESSUNO);
	}

	static void salva(ServerPlayer p, Richiami r) {
		p.setAttached(richiami, r);
		Pagine.rinfresca(p, "aiuto");
	}

	static Pensieri pensieri(ServerPlayer p) {
		return p.getAttachedOrElse(pensieri, Pensieri.NESSUNO);
	}

	static void salva(ServerPlayer p, Pensieri t) {
		p.setAttached(pensieri, t);
	}

	static Procedimento procedimento(ServerPlayer p) {
		return p.getAttachedOrElse(procedimento, Procedimento.NESSUNO);
	}

	static void salva(ServerPlayer p, Procedimento q) {
		p.setAttached(procedimento, q);
		Pagine.rinfresca(p, "aiuto");
	}

	static Tasca tasca(ServerPlayer p) {
		return p.getAttachedOrElse(tasca, Tasca.VUOTA);
	}

	static void salva(ServerPlayer p, Tasca t) {
		p.setAttached(tasca, t);
		Pagine.rinfresca(p, "aiuto");
	}
}
