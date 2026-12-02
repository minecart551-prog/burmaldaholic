package dev.nezo.burmaldaholic.core.mixin.client;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.x's {@code AbstractWidget#setHeight(int)}; 1.20.1 only exposes the protected {@code height} field. */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("height")
	void burmaldaholic$setHeight(int height);

	@Accessor("height")
	int burmaldaholic$getHeight();
}
