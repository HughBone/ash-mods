package com.brewanything;

import com.brewanything.brews.Body;
import com.brewanything.brews.Catchall;
import com.brewanything.brews.Mayhem;
import com.brewanything.brews.Mobs;
import com.brewanything.brews.Travel;
import com.brewanything.brews.Terraform;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Which brew each item makes. */
public final class Brews {
	private static final Map<Item, Brew> EXPLICIT = new HashMap<>();

	private Brews() {
	}

	public static void register(Brew brew, Item... items) {
		for (Item item : items) {
			EXPLICIT.put(item, brew);
		}
	}

	static void bootstrap() {
		Body.register();
		Mayhem.register();
		Mobs.register();
		Travel.register();
		Terraform.register();
		Catchall.register();
	}

	public static @Nullable Brew forItem(Item item) {
		if (item == Items.AIR || item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION
			|| item == Items.GLASS_BOTTLE || item == Items.GUNPOWDER || item == Items.DRAGON_BREATH) {
			return null;
		}
		Brew brew = EXPLICIT.get(item);
		if (brew != null) {
			return brew;
		}
		ItemStack stack = new ItemStack(item);
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		if (item instanceof SpawnEggItem) {
			return Catchall.LAY_EGGS;
		}
		if (stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
			return Catchall.JUKEBOX;
		}
		if (stack.is(ItemTags.SAPLINGS) || path.endsWith("_propagule") || path.endsWith("_fungus")) {
			return Terraform.GIANT_TREE;
		}
		if (path.endsWith("_ore") || path.equals("ancient_debris")) {
			return Catchall.XRAY;
		}
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS)) {
			return Catchall.EXCAVATOR;
		}
		if (stack.is(ItemTags.AXES)) {
			return Catchall.TIMBER;
		}
		if (stack.is(ItemTags.HOES)) {
			return Terraform.HARVEST;
		}
		if (stack.is(ItemTags.SWORDS)) {
			return Mayhem.SWORD_STORM;
		}
		if (stack.is(ItemTags.BOATS) || stack.is(ItemTags.CHEST_BOATS)) {
			return Travel.ICE_ROAD;
		}
		if (item instanceof BlockItem) {
			return Catchall.DISGUISE;
		}
		return Catchall.ITEM_RAIN;
	}

	public static void drink(LivingEntity user, ItemStack potion) {
		Item ingredient = Brewing.ingredient(potion);
		Brew brew = ingredient == null ? null : forItem(ingredient);
		if (brew != null) {
			Effects.apply(user, brew, new ItemStack(ingredient), user);
		}
	}

	public static void splash(ServerLevel level, AbstractThrownPotion potion, HitResult hit) {
		Item ingredient = Brewing.ingredient(potion.getItem());
		Brew brew = ingredient == null ? null : forItem(ingredient);
		if (brew == null) {
			return;
		}
		Vec3 at = hit.getLocation();
		AABB box = potion.getBoundingBox().move(at.subtract(potion.position())).inflate(4.0, 2.0, 4.0);
		Entity owner = potion.getOwner();
		List<LivingEntity> hitEntities = level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e.distanceToSqr(at) < 16.0);
		for (LivingEntity e : hitEntities) {
			Effects.apply(e, brew, new ItemStack(ingredient), owner);
		}
	}
}
