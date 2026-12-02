package dev.nezo.burmaldaholic.core.network;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import dev.nezo.burmaldaholic.core.net.compat.ByteBufCodecs;
import dev.nezo.burmaldaholic.core.net.compat.StreamCodec;
import dev.nezo.burmaldaholic.core.net.compat.Payload;

/** Server -> client: full (viewer-specific) state of the table at {@code pos}. */
public record TableSyncPayload(BlockPos pos, CompoundTag state) implements Payload {
	public static Payload.Type<TableSyncPayload> TYPE;
	public static final StreamCodec<FriendlyByteBuf, TableSyncPayload> CODEC = StreamCodec.composite(
		dev.nezo.burmaldaholic.core.net.compat.NetCodecs.BLOCK_POS, TableSyncPayload::pos,
		ByteBufCodecs.COMPOUND_TAG, TableSyncPayload::state,
		TableSyncPayload::new);

	@Override
	public Type<TableSyncPayload> type() {
		return TYPE;
	}
}
