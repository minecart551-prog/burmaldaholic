package dev.nezo.burmaldaholic.core.net.compat;

import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.1 stand-in for vanilla's {@code Payload} (1.20.5+). A payload names its channel;
 * the wire format lives in the codec registered for that channel (see
 * {@link dev.nezo.burmaldaholic.core.network.Net}).
 */
public interface Payload {

	Type<?> type();

	record Type<T extends Payload>(ResourceLocation id) {}
}
