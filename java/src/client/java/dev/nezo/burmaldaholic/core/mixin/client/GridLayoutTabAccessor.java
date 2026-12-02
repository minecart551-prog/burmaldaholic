package dev.nezo.burmaldaholic.core.mixin.client;

import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.layouts.GridLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** {@code GridLayoutTab.layout} is protected and has no getter; the create-world tab mixin needs it to tell its row helpers apart. */
@Mixin(GridLayoutTab.class)
public interface GridLayoutTabAccessor {
	@Accessor("layout")
	GridLayout burmaldaholic$layout();
}