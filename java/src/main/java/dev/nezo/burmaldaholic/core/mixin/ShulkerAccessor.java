package dev.nezo.burmaldaholic.core.mixin;

import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 1.20.1 keeps the shulker's synched peek amount and attach face private, so a stand-in shulker posed for the casino
 * staff cannot be opened. 26.x exposes them on the render state.
 */
@Mixin(Shulker.class)
public interface ShulkerAccessor {
	@Accessor("DATA_PEEK_ID")
	EntityDataAccessor<Byte> burmaldaholic$peekId();

	@Accessor("DATA_ATTACH_FACE_ID")
	EntityDataAccessor<Direction> burmaldaholic$attachFaceId();
}
