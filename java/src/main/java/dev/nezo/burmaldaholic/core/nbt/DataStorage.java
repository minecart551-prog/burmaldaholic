package dev.nezo.burmaldaholic.core.nbt;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.jspecify.annotations.Nullable;

/**
 * 1.20.1 access to a world's saved data. 26.x resolves a {@code SavedDataType} directly; 1.20.1 needs
 * the loader factory, the constructor and a file name.
 */
public final class DataStorage {
	private DataStorage() {}

	public static <T extends SavedData> T get(MinecraftServer server, SavedDataType<T> type) {
		return server.overworld().getDataStorage().computeIfAbsent(type::load, type::create, type.id().getPath());
	}

	/**
	 * 26.x {@code storage.get(type)} for the running server's storage: null when the world has no such file yet.
	 * Never creates it — unlike {@link #get(MinecraftServer, SavedDataType)} — so a start-up reader (the worldgen
	 * gate runs while the dimensions are created) cannot make a never-saved value look like a stored one.
	 */
	public static <T extends SavedData> @Nullable T peek(MinecraftServer server, SavedDataType<T> type) {
		ServerLevel overworld = server.overworld();
		return overworld == null ? null : get(overworld.getDataStorage(), type);
	}

	/** 26.x {@code storage.computeIfAbsent(type)}: 1.20.1 needs the loader/factory/name triple. */
	public static <T extends SavedData> T computeIfAbsent(DimensionDataStorage storage, SavedDataType<T> type) {
		return storage.computeIfAbsent(type::load, type::create, type.id().getPath());
	}

	/** 26.x {@code storage.get(type)}; null when the file is absent. */
	public static <T extends SavedData> T get(DimensionDataStorage storage, SavedDataType<T> type) {
		return storage.get(type::load, type.id().getPath());
	}
}
