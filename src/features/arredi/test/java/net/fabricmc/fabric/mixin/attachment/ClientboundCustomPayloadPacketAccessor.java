package net.fabricmc.fabric.mixin.attachment;

/** Without the game nobody weaves the mixins of Fabric: in the tests this stands in for one of them, so that what is kept with the world can be loaded. */
public interface ClientboundCustomPayloadPacketAccessor {
	static int getMaxPayloadSize() {
		return 1_048_576;
	}
}
