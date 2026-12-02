package dev.nezo.burmaldaholic.core.util;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/**
 * 26.x keys attribute modifiers by {@link ResourceLocation}; 1.20.1 keys them by {@link UUID} (plus a name).
 * The UUID is derived from the id's string, so a modifier keeps the same key across saves.
 */
public final class Modifiers {
	private Modifiers() {}

	public static UUID id(ResourceLocation location) {
		return UUID.nameUUIDFromBytes(location.toString().getBytes(StandardCharsets.UTF_8));
	}

	/** 1.21's {@code AttributeInstance#addOrReplacePermanentModifier}. */
	public static void setPermanent(net.minecraft.world.entity.ai.attributes.AttributeInstance instance,
			net.minecraft.world.entity.ai.attributes.AttributeModifier modifier) {
		instance.removeModifier(modifier.getId());
		instance.addPermanentModifier(modifier);
	}
}
