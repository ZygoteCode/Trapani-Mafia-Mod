package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Whose a shop window is: the shop, by its reference on the map, its kind, and the place of the window in the row. Written by the generator of the city; one that a player puts up belongs to nobody. */
public final class VetrinaEntity extends BlockEntity {
	/** The names of the fields, which the generator writes by itself. */
	public static final String ID = "trapani_mafia:vetrina", SHOP = "negozio", KIND = "tipo", PLACE = "posto";

	private long shop;
	private String kind = "";
	private int place;
	/** What the client has made of it. */
	public Object drawn;

	public VetrinaEntity(BlockPos pos, BlockState state) {
		super(ArrediFeature.VETRINA, pos, state);
	}

	/** The reference of the shop on the map, 0 for none. */
	public long shop() {
		return shop;
	}

	/** The kind of place (PoiKind), by its name. */
	public String kind() {
		return kind;
	}

	public int place() {
		return place;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shop = input.getLongOr(SHOP, 0);
		kind = input.getStringOr(KIND, "");
		place = input.getIntOr(PLACE, 0);
		drawn = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong(SHOP, shop);
		output.putString(KIND, kind);
		output.putInt(PLACE, place);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
