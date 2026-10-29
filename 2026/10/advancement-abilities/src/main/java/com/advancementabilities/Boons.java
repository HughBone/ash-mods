package com.advancementabilities;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Everything boons do that isn't a mixin. */
public final class Boons {
	private static final int EXTRA_LIFE_COOLDOWN = 20 * 60 * 10;
	private static final int MAX_TREE = 128;
	private static final int MAX_VEIN = 48;

	// kept across reconnects so logging out doesn't recharge it
	private static final Map<UUID, Integer> extraLifeUsedAt = new ConcurrentHashMap<>();
	private static boolean chaining;

	private Boons() {}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Boons::tick);
		PlayerBlockBreakEvents.AFTER.register(Boons::afterBreak);
		ServerLivingEntityEvents.ALLOW_DEATH.register(Boons::allowDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(Boons::afterDeath);
	}

	private static void tick(MinecraftServer server) {
		boolean second = server.getTickCount() % 20 == 0;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (!p.isAlive()) {
				continue;
			}
			if (second) {
				// also catches game mode switches, milk buckets and anything else that strips a boon
				apply(p);
				rechargeExtraLife(p, server.getTickCount());
			}
			if (Unlocks.has(p, Ability.MAGNET)) {
				magnet(p);
			}
			if (Unlocks.has(p, Ability.FROST_WALKER)) {
				frostWalk(p);
			}
		}
		Reveal.tick(server);
	}

	/** Brings attribute modifiers and permanent effects in line with what the player has rolled. */
	public static void apply(ServerPlayer p) {
		for (Ability a : Ability.values()) {
			int level = Unlocks.level(p, a);
			for (int i = 0; i < a.mods.size(); i++) {
				Ability.Mod mod = a.mods.get(i);
				AttributeInstance inst = p.getAttribute(mod.attribute());
				if (inst == null) {
					continue;
				}
				Identifier id = AdvancementAbilities.id(a.name().toLowerCase(Locale.ROOT) + "_" + i);
				AttributeModifier existing = inst.getModifier(id);
				double amount = mod.amountPerLevel() * level;
				if (level == 0) {
					if (existing != null) {
						inst.removeModifier(id);
					}
				} else if (existing == null || existing.amount() != amount) {
					// permanent so max health is already raised when the saved health is loaded
					inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount, mod.operation()));
				}
			}
		}
		if (p.getHealth() > p.getMaxHealth()) {
			p.setHealth(p.getMaxHealth());
		}
		permanentEffect(p, Ability.CAT_EYES, MobEffects.NIGHT_VISION);
		permanentEffect(p, Ability.FIREPROOF, MobEffects.FIRE_RESISTANCE);
	}

	private static void permanentEffect(ServerPlayer p, Ability a, Holder<MobEffect> effect) {
		MobEffectInstance current = p.getEffect(effect);
		if (Unlocks.has(p, a)) {
			if (current == null) {
				p.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
			}
		} else if (current != null && current.isInfiniteDuration() && current.isAmbient() && !current.isVisible()) {
			p.removeEffect(effect);
		}
	}

	private static void magnet(ServerPlayer p) {
		Vec3 target = p.position().add(0, p.getBbHeight() / 2, 0);
		for (ItemEntity item : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(7), e -> e.isAlive() && e.getOwner() != p)) {
			Vec3 to = target.subtract(item.position());
			if (to.lengthSqr() < 0.5) {
				continue;
			}
			item.setDeltaMovement(item.getDeltaMovement().scale(0.5).add(to.normalize().scale(0.25)));
			item.needsSync = true;
		}
	}

	private static void frostWalk(ServerPlayer p) {
		if (!p.onGround() || p.isInWater()) {
			return;
		}
		ServerLevel level = p.level();
		BlockState ice = Blocks.FROSTED_ICE.defaultBlockState();
		BlockPos center = p.blockPosition().below();
		int r = 3;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) {
			if (pos.distToCenterSqr(p.getX(), pos.getY() + 0.5, p.getZ()) < r * r
				&& level.getBlockState(pos.above()).isAir()
				&& level.getBlockState(pos).is(Blocks.WATER)
				&& level.getFluidState(pos).isSource()
				&& level.getEntities(null, new AABB(pos)).isEmpty()) {
				level.setBlockAndUpdate(pos, ice);
			}
		}
	}

	private static void rechargeExtraLife(ServerPlayer p, int now) {
		Integer used = extraLifeUsedAt.get(p.getUUID());
		if (used != null && now - used >= EXTRA_LIFE_COOLDOWN) {
			extraLifeUsedAt.remove(p.getUUID());
			if (Unlocks.has(p, Ability.EXTRA_LIFE)) {
				p.sendSystemMessage(Component.literal("Your Extra Life has recharged.").withStyle(ChatFormatting.GOLD));
				p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
			}
		}
	}

	private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer p) || !Unlocks.has(p, Ability.EXTRA_LIFE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		int now = p.level().getServer().getTickCount();
		if (extraLifeUsedAt.containsKey(p.getUUID())) {
			return true;
		}
		extraLifeUsedAt.put(p.getUUID(), now);
		p.setHealth(p.getMaxHealth() / 2);
		p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
		p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
		p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
		p.level().broadcastEntityEvent(p, EntityEvent.PROTECTED_FROM_DEATH);
		p.sendSystemMessage(Component.literal("Extra Life used! It recharges in 10 minutes.").withStyle(ChatFormatting.GOLD));
		return false;
	}

	private static void afterDeath(LivingEntity entity, DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer p && p != entity && Unlocks.has(p, Ability.VAMPIRE) && p.isAlive()) {
			p.heal(2.0F);
			p.level().sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + p.getBbHeight() + 0.3, p.getZ(), 2, 0.3, 0.1, 0.3, 0.0);
		}
	}

	public static void doubleJumped(ServerPlayer p) {
		if (!Unlocks.has(p, Ability.DOUBLE_JUMP)) {
			return;
		}
		p.resetFallDistance();
		p.level().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 8, 0.3, 0.05, 0.3, 0.02);
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.5F, 1.2F);
	}

	// Timber! and Vein Miner

	private static void afterBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (chaining || !(player instanceof ServerPlayer sp) || sp.isShiftKeyDown()) {
			return;
		}
		boolean timber = state.is(BlockTags.LOGS) && Unlocks.has(sp, Ability.TIMBER);
		boolean vein = state.is(BlockTags.ORES) && Unlocks.has(sp, Ability.VEIN_MINER) && sp.hasCorrectToolForDrops(state);
		if (!timber && !vein) {
			return;
		}
		List<BlockPos> blocks = connected(level, pos, state.getBlock(), timber ? MAX_TREE : MAX_VEIN);
		// leave log cabins alone: a tree has to have natural leaves on it
		if (timber && !touchesNaturalLeaves(level, pos, blocks)) {
			return;
		}
		chaining = true;
		try {
			for (BlockPos b : blocks) {
				ItemStack tool = sp.getMainHandItem();
				if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 1) {
					break;
				}
				sp.gameMode.destroyBlock(b);
			}
		} finally {
			chaining = false;
		}
	}

	private static List<BlockPos> connected(Level level, BlockPos start, Block block, int max) {
		List<BlockPos> found = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		seen.add(start);
		queue.add(start);
		while (!queue.isEmpty() && found.size() < max) {
			BlockPos cur = queue.poll();
			for (BlockPos n : BlockPos.betweenClosed(cur.offset(-1, -1, -1), cur.offset(1, 1, 1))) {
				if (found.size() >= max) {
					break;
				}
				BlockPos next = n.immutable();
				if (seen.add(next) && level.getBlockState(next).is(block)) {
					found.add(next);
					queue.add(next);
				}
			}
		}
		return found;
	}

	private static boolean touchesNaturalLeaves(Level level, BlockPos start, List<BlockPos> logs) {
		List<BlockPos> all = new ArrayList<>(logs);
		all.add(start);
		for (BlockPos log : all) {
			for (BlockPos n : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
				BlockState s = level.getBlockState(n);
				if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT) || s.is(BlockTags.WART_BLOCKS)) {
					return true;
				}
			}
		}
		return false;
	}

	// Molten Touch

	public static List<ItemStack> smelt(ServerLevel level, List<ItemStack> drops) {
		List<ItemStack> out = new ArrayList<>(drops.size());
		for (ItemStack stack : drops) {
			SingleRecipeInput input = new SingleRecipeInput(stack);
			out.add(level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
				.map(holder -> holder.value().assemble(input).copyWithCount(stack.getCount()))
				.filter(result -> !result.isEmpty())
				.orElse(stack));
		}
		return out;
	}

	static void clear() {
		extraLifeUsedAt.clear();
	}
}
