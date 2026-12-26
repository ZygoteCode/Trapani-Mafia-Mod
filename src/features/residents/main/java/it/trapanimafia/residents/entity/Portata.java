package it.trapanimafia.residents.entity;

/**
 * What takes along people who are on their feet, and not sitting on it: the men under the poles of a vara, the rows that walk before it. They are its
 * passengers, so that nobody loses the step; their legs go as it says.
 */
public interface Portata {
	/** How far the step has gone, in the measure the game has for the legs of who walks. */
	float stride(float partial);

	/** How wide the step is: 0 for who stands still, 1 for who runs. */
	float width(float partial);

	/** The paving at a place, near the height of what carries them: each walks on it, up the steps and down, whatever the middle does. */
	static double suolo(net.minecraft.world.level.Level level, double x, double y, double z) {
		net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
		int near = net.minecraft.util.Mth.floor(y);
		for (int h = net.minecraft.util.Mth.floor(y + 1.05); h >= near - 2; h--) {
			at.set(net.minecraft.util.Mth.floor(x), h, net.minecraft.util.Mth.floor(z));
			net.minecraft.world.phys.shapes.VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
			if (!shape.isEmpty()) {
				double top = h + shape.max(net.minecraft.core.Direction.Axis.Y);
				if (top <= y + 1.1) {
					return top;
				}
			}
		}
		return y;
	}
}
