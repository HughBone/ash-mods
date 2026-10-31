package com.brewanything.test;

import com.brewanything.Brew;
import com.brewanything.Brewing;
import com.brewanything.Brews;
import com.brewanything.Effects;
import com.brewanything.brews.Body;
import com.brewanything.brews.Mayhem;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BrewTests {
	private static final Logger LOGGER = LoggerFactory.getLogger("brewanything-test");

	@GameTest(maxTicks = 1200)
	public void brewingStandBrewsAnything(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = (BrewingStandBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		helper.assertTrue(stand != null, "no brewing stand");
		stand.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		stand.setItem(1, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.THICK));
		// Awkward + sugar is vanilla Swiftness and must stay that way.
		stand.setItem(2, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		helper.assertTrue(stand.canPlaceItem(3, new ItemStack(Items.BEDROCK)), "bedrock rejected from the ingredient slot");
		stand.setItem(3, new ItemStack(Items.BEDROCK));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		helper.succeedWhen(() -> {
			ItemStack a = stand.getItem(0);
			ItemStack b = stand.getItem(1);
			helper.assertTrue(Brewing.ingredient(a) == Items.BEDROCK && a.is(Items.POTION), "slot 0 not brewed: " + a);
			helper.assertTrue(Brewing.ingredient(b) == Items.BEDROCK && b.is(Items.SPLASH_POTION), "slot 1 not brewed: " + b);
			helper.assertTrue(stand.getItem(2).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER), "water bottle changed");
			helper.assertTrue(stand.getItem(3).isEmpty(), "ingredient not used up");
			LOGGER.info("Brewed {}", a.getHoverName().getString());
		});
	}

	@GameTest(maxTicks = 1200)
	public void vanillaRecipesStillWin(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = (BrewingStandBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		stand.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		stand.setItem(1, PotionContents.createItemStack(Items.POTION, Potions.THICK));
		stand.setItem(3, new ItemStack(Items.SUGAR));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		helper.succeedWhen(() -> {
			helper.assertTrue(stand.getItem(0).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SWIFTNESS), "awkward + sugar should be swiftness");
			helper.assertTrue(Brewing.ingredient(stand.getItem(1)) == null, "thick + sugar should not make a custom potion");
		});
	}

	@GameTest
	public void vanillaReagentsAreNeverOverridden(GameTestHelper helper) {
		for (var holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
			if (holder.value() instanceof BrewingRecipe recipe) {
				for (Item item : BuiltInRegistries.ITEM) {
					if (recipe.getReagent().test(new ItemStack(item))) {
						helper.assertTrue(Brewing.isVanillaReagent(item), item + " is a vanilla brewing ingredient but can make a custom potion");
						helper.assertTrue(!Brewing.isReagent(new ItemStack(item)), item + " still counts as a custom reagent");
					}
				}
			}
		}
		helper.assertTrue(Brewing.brew(PotionContents.createItemStack(Items.POTION, Potions.THICK), new ItemStack(Items.SUGAR)).isEmpty(), "thick + sugar brewed something");
		helper.succeed();
	}

	@GameTest(maxTicks = 1200)
	public void gunpowderMakesSplash(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = (BrewingStandBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		stand.setItem(0, Brewing.create(Items.POTION, Items.TNT));
		stand.setItem(3, new ItemStack(Items.GUNPOWDER));
		stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
		helper.succeedWhen(() -> {
			ItemStack s = stand.getItem(0);
			helper.assertTrue(s.is(Items.SPLASH_POTION) && Brewing.ingredient(s) == Items.TNT, "not a splash potion of tnt: " + s);
		});
	}

	@GameTest
	public void drinkingApplies(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		ItemStack potion = Brewing.create(Items.POTION, Items.FEATHER);
		potion.finishUsingItem(helper.getLevel(), player);
		helper.assertTrue(Effects.has(player, Body.FEATHER), "drinking did not start the brew");
		Effects.endAll(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void windChargeArrowsFlyStraight(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		Brewing.create(Items.POTION, Items.WIND_CHARGE).finishUsingItem(helper.getLevel(), player);
		helper.assertTrue(Effects.has(player, Mayhem.LASER), "wind charge did not give laser arrows");
		Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), null);
		arrow.setPos(player.getX(), player.getY() + 10, player.getZ());
		arrow.shoot(1, 0, 0, 0.5f, 0);
		helper.getLevel().addFreshEntity(arrow);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(arrow.isNoGravity(), "arrow still has gravity");
			helper.assertTrue(Math.abs(arrow.getDeltaMovement().y) < 0.01, "arrow is dropping: " + arrow.getDeltaMovement());
			arrow.discard();
			Effects.endAll(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void splashApplies(GameTestHelper helper) {
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
		zombie.setNoAi(true);
		Vec3 above = zombie.position().add(0, 3, 0);
		ThrownSplashPotion thrown = new ThrownSplashPotion(helper.getLevel(), above.x, above.y, above.z, Brewing.create(Items.SPLASH_POTION, Items.FEATHER));
		thrown.setDeltaMovement(0, -0.5, 0);
		helper.getLevel().addFreshEntity(thrown);
		helper.succeedWhen(() -> helper.assertTrue(Effects.has(zombie, Body.FEATHER), "splash did not apply"));
	}

	@GameTest(maxTicks = 2400)
	public void everyItemBrewsAndNothingCrashes(GameTestHelper helper) {
		Map<Brew, Item> brews = new LinkedHashMap<>();
		int items = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			Brew brew = Brews.forItem(item);
			if (brew == null) {
				continue;
			}
			items++;
			ItemStack potion = Brewing.create(Items.POTION, item);
			helper.assertTrue(!potion.isEmpty() && Brewing.ingredient(potion) == item, "could not brew " + item);
			brews.putIfAbsent(brew, item);
		}
		LOGGER.info("{} items brew into {} distinct brews", items, brews.size());
		int failuresBefore = Effects.failures();
		ServerLevel level = helper.getLevel();
		int delay = 0;
		for (Map.Entry<Brew, Item> e : brews.entrySet()) {
			Brew brew = e.getKey();
			Item item = e.getValue();
			helper.runAfterDelay(delay += 4, () -> {
				LOGGER.info("Trying {} ({})", brew.id, BuiltInRegistries.ITEM.getKey(item));
				Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
				zombie.setNoAi(true);
				ServerPlayer player = helper.makeMockServerPlayerInLevel();
				player.snapTo(helper.absoluteVec(new Vec3(2.5, 2, 2.5)));
				for (LivingEntity target : new LivingEntity[] {zombie, player}) {
					Effects.apply(target, brew, new ItemStack(item), player);
				}
				// Poke the event hooks too.
				for (var a : Effects.on(player)) {
					a.brew.attack(a, zombie);
					a.brew.useEntity(a, zombie);
					a.brew.allowDamage(a, level.damageSources().generic(), 1);
				}
				zombie.hurtServer(level, player.damageSources().playerAttack(player), 1);
				player.hurtServer(level, zombie.damageSources().mobAttack(zombie), 1);
			});
		}
		helper.runAfterDelay(delay + 200, () -> {
			Effects.endEverything();
			int failed = Effects.failures() - failuresBefore;
			helper.assertTrue(failed == 0, failed + " brew hooks threw, see the log");
			helper.succeed();
		});
	}
}
