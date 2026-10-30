package com.brewanything.mixin;

import com.brewanything.Brewing;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin {
	// Slots 0-2 are bottles, 3 is the ingredient.
	@Inject(method = "isBrewable", at = @At("RETURN"), cancellable = true)
	private static void brewanything$brewAnything(ServerLevel level, BrewingStandBlockEntity entity, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			return;
		}
		NonNullList<ItemStack> items = ((BrewingStandAccessor) entity).brewanything$getItems();
		ItemStack ingredient = items.get(3);
		for (int i = 0; i < 3; i++) {
			if (!Brewing.brew(items.get(i), ingredient).isEmpty()) {
				cir.setReturnValue(true);
				return;
			}
		}
	}

	@Inject(method = "doBrew", at = @At("HEAD"), cancellable = true)
	private static void brewanything$doBrew(ServerLevel level, BlockPos pos, BrewingStandBlockEntity entity, CallbackInfo ci) {
		NonNullList<ItemStack> items = ((BrewingStandAccessor) entity).brewanything$getItems();
		ItemStack ingredient = items.get(3);
		ItemStack[] results = new ItemStack[3];
		boolean ours = false;
		for (int i = 0; i < 3; i++) {
			ItemStack container = items.get(i);
			BrewingInput input = new BrewingInput(container, ingredient);
			Optional<RecipeHolder<BrewingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.BREWING, input, level);
			if (recipe.isPresent()) {
				results[i] = recipe.get().value().assemble(input);
			} else {
				ItemStack custom = Brewing.brew(container, ingredient);
				ours |= !custom.isEmpty();
				results[i] = custom.isEmpty() ? container : custom;
			}
		}
		if (!ours) {
			return;
		}
		// Same as vanilla from here, just with our results mixed in.
		for (int i = 0; i < 3; i++) {
			items.set(i, results[i]);
		}
		ItemStackTemplate remainder = ingredient.getItem().getCraftingRemainder();
		ingredient.shrink(1);
		if (remainder != null) {
			if (ingredient.isEmpty()) {
				ingredient = remainder.create();
			} else {
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder.create());
			}
		}
		items.set(3, ingredient);
		level.levelEvent(1035, pos, 0);
		ci.cancel();
	}

	@Inject(method = "canPlaceItem", at = @At("RETURN"), cancellable = true)
	private void brewanything$acceptAnything(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (slot == 3 && !cir.getReturnValueZ() && Brewing.isReagent(stack)) {
			cir.setReturnValue(true);
		}
	}
}
