package dev.nezo.burmaldaholic.core.net.compat;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Codec table shared by the server ({@code core.network.Net}) and client
 * ({@code client.net.ClientNet}) channel layers. One entry per registered payload channel.
 */
public final class PayloadRegistry {
	private PayloadRegistry() {}

	private static final Map<ResourceLocation, StreamCodec<ByteBuf, ?>> CODECS = new ConcurrentHashMap<>();

	@SuppressWarnings("unchecked")
	public static <T extends Payload> void put(ResourceLocation id, StreamCodec<?, T> codec) {
		CODECS.put(id, (StreamCodec<ByteBuf, T>) codec);
	}

	@SuppressWarnings("unchecked")
	public static <T extends Payload> void write(Payload payload, FriendlyByteBuf buf) {
		StreamCodec<ByteBuf, Payload> codec = (StreamCodec<ByteBuf, Payload>) CODECS.get(payload.type().id());
		if (codec == null) {
			throw new IllegalStateException("Unregistered payload channel " + payload.type().id());
		}
		codec.encode(buf, payload);
	}

	@SuppressWarnings("unchecked")
	public static <T extends Payload> T read(Payload.Type<T> type, FriendlyByteBuf buf) {
		StreamCodec<ByteBuf, T> codec = (StreamCodec<ByteBuf, T>) CODECS.get(type.id());
		if (codec == null) {
			throw new IllegalStateException("Unregistered payload channel " + type.id());
		}
		return codec.decode(buf);
	}

	public static boolean isRegistered(ResourceLocation id) {
		return CODECS.containsKey(id);
	}
}
