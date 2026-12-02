package dev.nezo.burmaldaholic.core.net.compat;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 1.20.1 stand-in for vanilla's {@code net.minecraft.network.codec.ByteBufCodecs}, limited to the
 * primitives the mod's payloads use. Each codec is written against {@link ByteBuf} exactly as in
 * vanilla, so a payload typed {@code StreamCodec<FriendlyByteBuf, T>} can use them directly.
 */
public final class ByteBufCodecs {
	private ByteBufCodecs() {}

	public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(
			(buf, value) -> ((FriendlyByteBuf) buf).writeVarInt(value),
			buf -> ((FriendlyByteBuf) buf).readVarInt());
	public static final StreamCodec<ByteBuf, Long> VAR_LONG = StreamCodec.of(
			(buf, value) -> ((FriendlyByteBuf) buf).writeVarLong(value),
			buf -> ((FriendlyByteBuf) buf).readVarLong());
	public static final StreamCodec<ByteBuf, Integer> INT = StreamCodec.of(ByteBuf::writeInt, ByteBuf::readInt);
	public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
	public static final StreamCodec<ByteBuf, String> STRING_UTF8 = stringUtf8(32767);

	/**
	 * NBT tags only ever travel on a {@link FriendlyByteBuf} in practice; the cast keeps the codec
	 * usable from composites whose static buffer type is {@link ByteBuf}, as in vanilla.
	 */
	public static final StreamCodec<ByteBuf, CompoundTag> COMPOUND_TAG = StreamCodec.of(
			(buf, tag) -> ((FriendlyByteBuf) buf).writeNbt(tag),
			buf -> ((FriendlyByteBuf) buf).readNbt());

	public static final StreamCodec<ByteBuf, CompoundTag> TRUSTED_COMPOUND_TAG = COMPOUND_TAG;

	public static StreamCodec<ByteBuf, String> stringUtf8(int maxLength) {
		return StreamCodec.of(
				(buf, value) -> ((FriendlyByteBuf) buf).writeUtf(value, maxLength),
				buf -> ((FriendlyByteBuf) buf).readUtf(maxLength));
	}

	public static <B extends ByteBuf, T> StreamCodec.CodecOperation<B, T, List<T>> list(int maxSize) {
		return element -> new StreamCodec<>() {
			@Override
			public List<T> decode(B buf) {
				int n = Math.min(((FriendlyByteBuf) buf).readVarInt(), maxSize);
				List<T> out = new ArrayList<>(n);
				for (int i = 0; i < n; i++) {
					out.add(element.decode(buf));
				}
				return out;
			}

			@Override
			public void encode(B buf, List<T> value) {
				int n = Math.min(value.size(), maxSize);
				((FriendlyByteBuf) buf).writeVarInt(n);
				for (int i = 0; i < n; i++) {
					element.encode(buf, value.get(i));
				}
			}
		};
	}

	public static <B extends ByteBuf, T> StreamCodec<B, Optional<T>> optional(StreamCodec<? super B, T> element) {
		return StreamCodec.of(
				(buf, value) -> {
					buf.writeBoolean(value.isPresent());
					value.ifPresent(v -> element.encode(buf, v));
				},
				buf -> buf.readBoolean() ? Optional.ofNullable(element.decode(buf)) : Optional.empty());
	}
}
