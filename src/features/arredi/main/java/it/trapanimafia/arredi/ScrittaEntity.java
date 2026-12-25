package it.trapanimafia.arredi;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/** The words on a piece ({@link Scritto}): their lines, and the colour and the typeface when they are not those of the piece. */
public final class ScrittaEntity extends BlockEntity {
	/** The names of the fields, which the generator of the city writes by itself. */
	public static final String ID = "trapani_mafia:scritta", LINES = "righe", INK = "inchiostro", FONT = "carattere";
	/** More than any name of a street needs. */
	private static final int MOST = 6;

	private List<String> lines = List.of();
	private int ink;
	private String font = "";
	/** What the client has made of the words; thrown away when they change. */
	public Object drawn;

	/** Told of every piece with words that comes into a world, on the server: for who keeps some of them up to date (the speed displays, phase 19). */
	public static volatile java.util.function.Consumer<ScrittaEntity> nata = e -> {
	};

	@Override
	public void setLevel(Level level) {
		super.setLevel(level);
		if (!level.isClientSide()) {
			nata.accept(this);
		}
	}

	public ScrittaEntity(BlockPos pos, BlockState state) {
		super(ArrediFeature.SCRITTA, pos, state);
	}

	public List<String> lines() {
		return lines;
	}

	/** The colour of the words, 0 for that of the piece. */
	public int ink() {
		return ink;
	}

	/** The typeface, empty for that of the piece. */
	public String font() {
		return font;
	}

	/** Writes other words on it; those who see it get them at once. */
	public void write(List<String> words, int ink, String font) {
		this.lines = List.copyOf(words.subList(0, Math.min(MOST, words.size())));
		this.ink = ink;
		this.font = font;
		drawn = null;
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Whoever names the piece on an anvil and puts it down finds the name written on it; a line ends where they put a bar. */
	static void named(Level level, BlockPos pos, ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (name != null && !level.isClientSide() && level.getBlockEntity(pos) instanceof ScrittaEntity words) {
			words.write(List.of(name.getString().split("\\s*\\|\\s*")), 0, "");
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		lines = input.read(LINES, Codec.STRING.listOf()).orElse(List.of());
		lines = lines.size() > MOST ? List.copyOf(lines.subList(0, MOST)) : lines;
		ink = input.getIntOr(INK, 0);
		font = input.getStringOr(FONT, "");
		drawn = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(LINES, Codec.STRING.listOf(), lines);
		if (ink != 0) {
			output.putInt(INK, ink);
		}
		if (!font.isEmpty()) {
			output.putString(FONT, font);
		}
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
