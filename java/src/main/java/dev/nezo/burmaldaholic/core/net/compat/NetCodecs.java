package dev.nezo.burmaldaholic.core.net.compat;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Element codecs that 26.x exposes as constants ({@code dev.nezo.burmaldaholic.core.net.compat.NetCodecs.BLOCK_POS},
 * {@code dev.nezo.burmaldaholic.core.net.compat.NetCodecs.UUID}) but 1.20.1 does not.
 */
public final class NetCodecs {
	private NetCodecs() {}

	public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(
			(buf, pos) -> ((FriendlyByteBuf) buf).writeBlockPos(pos),
			buf -> ((FriendlyByteBuf) buf).readBlockPos());

	public static final StreamCodec<ByteBuf, UUID> UUID = StreamCodec.of(
			(buf, id) -> ((FriendlyByteBuf) buf).writeUUID(id),
			buf -> ((FriendlyByteBuf) buf).readUUID());

	/**
	 * Chat components on the wire. 26.x has {@code dev.nezo.burmaldaholic.core.net.compat.NetCodecs.COMPONENT}; 1.20.1 has no
	 * component stream codec, so the JSON form is used (the same text vanilla serialises).
	 */
	/** 1.21's {@code dev.nezo.burmaldaholic.core.net.compat.NetCodecs.OPTIONAL_ITEM_STACK}. */
	public static final StreamCodec<ByteBuf, net.minecraft.world.item.ItemStack> OPTIONAL_ITEM_STACK = StreamCodec.of(
			(buf, stack) -> ((net.minecraft.network.FriendlyByteBuf) buf).writeItem(stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack),
			buf -> ((net.minecraft.network.FriendlyByteBuf) buf).readItem());

	public static final StreamCodec<ByteBuf, net.minecraft.network.chat.Component> COMPONENT = StreamCodec.of(
			(buf, component) -> ((net.minecraft.network.FriendlyByteBuf) buf).writeUtf(net.minecraft.network.chat.Component.Serializer.toJson(component)),
			buf -> net.minecraft.network.chat.Component.Serializer.fromJson(((net.minecraft.network.FriendlyByteBuf) buf).readUtf()));
}
