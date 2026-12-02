package dev.nezo.burmaldaholic.core.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 keeps {@code JigsawStructure#startPool} private; 26.x exposes it. */
@Mixin(JigsawStructure.class)
public interface JigsawStructureAccessor {
	@Accessor("startPool")
	Holder<StructureTemplatePool> burmaldaholic$startPool();
}
