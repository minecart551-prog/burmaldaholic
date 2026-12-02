package dev.nezo.burmaldaholic.core.net.compat;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 1.20.1 stand-in for vanilla's {@code net.minecraft.network.codec.StreamCodec} (added in 1.20.5).
 *
 * <p>Minecraft 1.20.1 has no stream-codec network layer: channels are identified by a
 * {@code ResourceLocation} and the payload is written to a buffer by hand. Keeping the same shape
 * here lets every payload record in the mod express its wire format declaratively, and confines the
 * actual 1.20.1 wiring to {@code core.network.Net} / {@code client.net.ClientNet}.
 *
 * <p>As in vanilla, {@code B} is the buffer type; the composite helpers accept
 * {@code StreamCodec<? super B, T>} so a codec written against {@link io.netty.buffer.ByteBuf} can
 * be reused in a {@code FriendlyByteBuf} payload.
 */
public interface StreamCodec<B, V> {

	V decode(B buf);

	void encode(B buf, V value);

	@FunctionalInterface
	interface Encoder<B, V> {
		void encode(B buf, V value);
	}

	@FunctionalInterface
	interface Decoder<B, V> {
		V decode(B buf);
	}

	/** A codec parameterised over the element codec it is applied to (vanilla's {@code CodecOperation}). */
	@FunctionalInterface
	interface CodecOperation<B, V, O> {
		StreamCodec<B, O> apply(StreamCodec<B, V> codec);
	}

	static <B, V> StreamCodec<B, V> of(Encoder<B, V> encoder, Decoder<B, V> decoder) {
		return new StreamCodec<>() {
			@Override
			public V decode(B buf) {
				return decoder.decode(buf);
			}

			@Override
			public void encode(B buf, V value) {
				encoder.encode(buf, value);
			}
		};
	}

	static <B, V> StreamCodec<B, V> unit(V value) {
		return of((buf, ignored) -> {}, buf -> value);
	}

	default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
		return new StreamCodec<>() {
			@Override
			public O decode(B buf) {
				return to.apply(StreamCodec.this.decode(buf));
			}

			@Override
			public void encode(B buf, O value) {
				StreamCodec.this.encode(buf, from.apply(value));
			}
		};
	}

	default <O> StreamCodec<B, O> apply(CodecOperation<B, V, O> operation) {
		return operation.apply(this);
	}

	/** Narrows the buffer parameter (vanilla's {@code cast}); safe because the wire format is unchanged. */
	@SuppressWarnings("unchecked")
	default <O extends B> StreamCodec<O, V> cast() {
		return (StreamCodec<O, V>) this;
	}

	// ---- composite (vanilla's arities) ---------------------------------------------------------

	static <B, C, T1> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			Function<T1, C> ctor) {
		return of(
				(buf, v) -> c1.encode(buf, g1.apply(v)),
				buf -> ctor.apply(c1.decode(buf)));
	}

	static <B, C, T1, T2> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			BiFunction<T1, T2, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf)));
	}

	static <B, C, T1, T2, T3> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			StreamCodec<? super B, T3> c3, Function<C, T3> g3,
			Function3<T1, T2, T3, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
					c3.encode(buf, g3.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf), c3.decode(buf)));
	}

	static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			StreamCodec<? super B, T3> c3, Function<C, T3> g3,
			StreamCodec<? super B, T4> c4, Function<C, T4> g4,
			Function4<T1, T2, T3, T4, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
					c3.encode(buf, g3.apply(v));
					c4.encode(buf, g4.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf), c3.decode(buf), c4.decode(buf)));
	}

	static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			StreamCodec<? super B, T3> c3, Function<C, T3> g3,
			StreamCodec<? super B, T4> c4, Function<C, T4> g4,
			StreamCodec<? super B, T5> c5, Function<C, T5> g5,
			Function5<T1, T2, T3, T4, T5, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
					c3.encode(buf, g3.apply(v));
					c4.encode(buf, g4.apply(v));
					c5.encode(buf, g5.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf), c3.decode(buf), c4.decode(buf), c5.decode(buf)));
	}

	static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			StreamCodec<? super B, T3> c3, Function<C, T3> g3,
			StreamCodec<? super B, T4> c4, Function<C, T4> g4,
			StreamCodec<? super B, T5> c5, Function<C, T5> g5,
			StreamCodec<? super B, T6> c6, Function<C, T6> g6,
			Function6<T1, T2, T3, T4, T5, T6, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
					c3.encode(buf, g3.apply(v));
					c4.encode(buf, g4.apply(v));
					c5.encode(buf, g5.apply(v));
					c6.encode(buf, g6.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf), c3.decode(buf), c4.decode(buf), c5.decode(buf),
						c6.decode(buf)));
	}

	static <B, C, T1, T2, T3, T4, T5, T6, T7> StreamCodec<B, C> composite(
			StreamCodec<? super B, T1> c1, Function<C, T1> g1,
			StreamCodec<? super B, T2> c2, Function<C, T2> g2,
			StreamCodec<? super B, T3> c3, Function<C, T3> g3,
			StreamCodec<? super B, T4> c4, Function<C, T4> g4,
			StreamCodec<? super B, T5> c5, Function<C, T5> g5,
			StreamCodec<? super B, T6> c6, Function<C, T6> g6,
			StreamCodec<? super B, T7> c7, Function<C, T7> g7,
			Function7<T1, T2, T3, T4, T5, T6, T7, C> ctor) {
		return of(
				(buf, v) -> {
					c1.encode(buf, g1.apply(v));
					c2.encode(buf, g2.apply(v));
					c3.encode(buf, g3.apply(v));
					c4.encode(buf, g4.apply(v));
					c5.encode(buf, g5.apply(v));
					c6.encode(buf, g6.apply(v));
					c7.encode(buf, g7.apply(v));
				},
				buf -> ctor.apply(c1.decode(buf), c2.decode(buf), c3.decode(buf), c4.decode(buf), c5.decode(buf),
						c6.decode(buf), c7.decode(buf)));
	}

	@FunctionalInterface
	interface Function3<A, B, C, R> {
		R apply(A a, B b, C c);
	}

	@FunctionalInterface
	interface Function4<A, B, C, D, R> {
		R apply(A a, B b, C c, D d);
	}

	@FunctionalInterface
	interface Function5<A, B, C, D, E, R> {
		R apply(A a, B b, C c, D d, E e);
	}

	@FunctionalInterface
	interface Function6<A, B, C, D, E, F, R> {
		R apply(A a, B b, C c, D d, E e, F f);
	}

	@FunctionalInterface
	interface Function7<A, B, C, D, E, F, G, R> {
		R apply(A a, B b, C c, D d, E e, F f, G g);
	}
}
