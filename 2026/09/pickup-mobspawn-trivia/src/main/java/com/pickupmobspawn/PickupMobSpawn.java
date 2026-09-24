package com.pickupmobspawn;

import java.util.ArrayList;
import java.util.List;

import com.pickupmobspawn.trivia.PickupTrivia;
import com.pickupmobspawn.trivia.PickupTriviaCommand;

import net.fabricmc.api.ModInitializer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PickupMobSpawn implements ModInitializer {
	public static final String MOD_ID = "pickupmobspawn";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/**
	 * Every mob we are willing to spawn. Built once on the first pickup, because
	 * deciding what counts as a mob needs a world to build probe entities in.
	 */
	private static volatile List<EntityType<?>> spawnableMobs = null;

	/** Hard cap so a stack of 64 does not spawn an unbounded pile in one tick. */
	private static final int MAX_SPAWNS_PER_PICKUP = 64;

	@Override
	public void onInitialize() {
		LOGGER.info("Pickup Mob Spawn Trivia loaded - both features off by default; "
			+ "enable with /pickupmobspawn on and /pickuptrivia on");
		PickupMobSpawnCommand.register();

		PickupTrivia.init();
		PickupTriviaCommand.register();
	}

	/**
	 * Called once per item entity picked up, with the number of items that actually
	 * made it into the player's inventory.
	 */
	public static void onItemsPickedUp(Player player, Entity itemEntity, int count) {
		// The two features are independent, so each checks its own toggle.
		PickupTrivia.onPickup(player);

		if (!PickupMobSpawnCommand.isEnabled()) {
			return;
		}

		if (!(player.level() instanceof ServerLevel level) || count <= 0) {
			return;
		}

		List<EntityType<?>> mobs = getSpawnableMobs(level);
		if (mobs.isEmpty()) {
			return;
		}

		RandomSource random = level.getRandom();
		int spawns = Math.min(Math.min(count, MAX_SPAWNS_PER_PICKUP), mobs.size());
		BlockPos origin = itemEntity.blockPosition();

		// Draw without replacement so one pickup never spawns the same mob twice:
		// partially shuffle a scratch copy and take the first `spawns` entries.
		List<EntityType<?>> pool = new ArrayList<>(mobs);
		for (int i = 0; i < spawns; i++) {
			int pick = i + random.nextInt(pool.size() - i);
			EntityType<?> type = pool.set(pick, pool.get(i));
			BlockPos pos = spreadAround(origin, random);

			try {
				type.spawn(level, pos, EntitySpawnReason.EVENT);
			} catch (Exception e) {
				// Some mobs refuse to exist outside their own dimension or structure.
				// One bad mob should never break the pickup.
				LOGGER.warn("Could not spawn {}", BuiltInRegistries.ENTITY_TYPE.getKey(type), e);
			}
		}
	}

	/** Scatter spawns slightly so a big stack does not stack every mob in one block. */
	private static BlockPos spreadAround(BlockPos origin, RandomSource random) {
		return origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
	}

	private static List<EntityType<?>> getSpawnableMobs(ServerLevel level) {
		List<EntityType<?>> cached = spawnableMobs;
		if (cached != null) {
			return cached;
		}

		synchronized (PickupMobSpawn.class) {
			if (spawnableMobs != null) {
				return spawnableMobs;
			}

			List<EntityType<?>> mobs = new ArrayList<>();
			for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
				if (isMob(type, level)) {
					mobs.add(type);
				}
			}

			LOGGER.info("Found {} spawnable mobs.", mobs.size());
			spawnableMobs = List.copyOf(mobs);
			return spawnableMobs;
		}
	}

	/**
	 * A "mob" is anything living: this deliberately includes bosses like the ender
	 * dragon and the wither, and excludes non-living entities such as arrows, boats,
	 * item frames and the item entities themselves.
	 *
	 * <p>{@link EntityType#getBaseClass()} reports {@code Entity} for every type, so the
	 * only reliable test is to build one throwaway instance and look at what it is.
	 */
	private static boolean isMob(EntityType<?> type, ServerLevel level) {
		if (type == EntityTypes.PLAYER) {
			return false;
		}

		try {
			Entity probe = type.create(level, EntitySpawnReason.LOAD);
			if (probe == null) {
				return false;
			}

			boolean living = probe instanceof LivingEntity;
			probe.discard();
			return living;
		} catch (Exception e) {
			LOGGER.warn("Could not probe entity type {}", BuiltInRegistries.ENTITY_TYPE.getKey(type), e);
			return false;
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
