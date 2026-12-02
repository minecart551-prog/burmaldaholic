package dev.nezo.burmaldaholic.core.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 keeps the weighted template list private; 26.x exposes {@code getTemplates()}. */
@Mixin(StructureTemplatePool.class)
public interface TemplatePoolAccessor {
	@Accessor("rawTemplates")
	List<Pair<StructurePoolElement, Integer>> burmaldaholic$templates();
}
