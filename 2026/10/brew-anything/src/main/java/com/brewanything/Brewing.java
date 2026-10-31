package com.brewanything;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/** Turning ingredients into potions, and reading them back. */
public final class Brewing {
	private static final String TAG = "brewanything:ingredient";

	private Brewing() {
	}

	/** Every reagent in a vanilla brewing recipe. These always keep their vanilla potions, whatever the base. */
	private static final Set<Item> VANILLA_REAGENTS = Set.of(
		Items.NETHER_WART, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.FERMENTED_SPIDER_EYE, Items.GUNPOWDER, Items.DRAGON_BREATH,
		Items.SUGAR, Items.RABBIT_FOOT, Items.GLISTERING_MELON_SLICE, Items.SPIDER_EYE, Items.PUFFERFISH, Items.MAGMA_CREAM,
		Items.GOLDEN_CARROT, Items.BLAZE_POWDER, Items.GHAST_TEAR, Items.TURTLE_HELMET, Items.PHANTOM_MEMBRANE,
		Items.BREEZE_ROD, Items.SLIME_BLOCK, Items.STONE, Items.COBWEB);

	public static boolean isVanillaReagent(Item item) {
		return VANILLA_REAGENTS.contains(item);
	}

	/** Anything that can sit in the brewing stand's ingredient slot. */
	public static boolean isReagent(ItemStack stack) {
		return !stack.isEmpty() && !isVanillaReagent(stack.getItem()) && Brews.forItem(stack.getItem()) != null;
	}

	private static boolean isBottle(ItemStack stack) {
		return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
	}

	/** Awkward and Thick potions (any bottle shape) take any ingredient. */
	public static boolean isBase(ItemStack stack) {
		if (!isBottle(stack) || ingredient(stack) != null) {
			return false;
		}
		PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		return contents.is(Potions.AWKWARD) || contents.is(Potions.THICK);
	}

	/** What brewing {@code reagent} into {@code input} makes, or empty if nothing. Vanilla recipes are checked first by the caller. */
	public static ItemStack brew(ItemStack input, ItemStack reagent) {
		if (input.isEmpty() || reagent.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Item made = ingredient(input);
		if (made != null) {
			if (reagent.is(Items.GUNPOWDER) && input.is(Items.POTION)) {
				return create(Items.SPLASH_POTION, made);
			}
			if (reagent.is(Items.DRAGON_BREATH) && input.is(Items.SPLASH_POTION)) {
				return create(Items.LINGERING_POTION, made);
			}
			return ItemStack.EMPTY;
		}
		if (isBase(input) && isReagent(reagent)) {
			return create(input.getItem(), reagent.getItem());
		}
		return ItemStack.EMPTY;
	}

	public static ItemStack create(Item bottle, Item ingredient) {
		Brew brew = Brews.forItem(ingredient);
		if (brew == null) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = new ItemStack(bottle);
		ItemStack ingredientStack = new ItemStack(ingredient);
		Active preview = new Active(brew, null, ingredientStack, null);
		stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(0xFF000000 | brew.color(preview)), List.of(), Optional.empty()));
		String prefix = bottle == Items.SPLASH_POTION ? "Splash Potion" : bottle == Items.LINGERING_POTION ? "Lingering Potion" : "Potion";
		// Potion items ignore ITEM_NAME, so this has to be a custom name.
		stack.set(DataComponents.CUSTOM_NAME, potionName(ingredient, prefix).withStyle(s -> s.withItalic(false)));

		List<Component> lore = new ArrayList<>();
		for (String line : wrap(brew.description(preview), 38)) {
			lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
		}
		int seconds = brew.duration / 20;
		if (seconds >= 2) {
			lore.add(Component.literal("Lasts " + formatSeconds(seconds)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY)));
		}
		if (bottle != Items.POTION) {
			lore.add(Component.literal("Hits everything it splashes").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY)));
		}
		stack.set(DataComponents.LORE, new ItemLore(lore));
		// The vanilla "No Effects" line would be misleading.
		stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.POTION_CONTENTS, true));

		CompoundTag tag = new CompoundTag();
		tag.putString(TAG, BuiltInRegistries.ITEM.getKey(ingredient).toString());
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	public static MutableComponent potionName(Item ingredient, String prefix) {
		return Component.literal(prefix + " of ").append(new ItemStack(ingredient).getItemName());
	}

	/** The ingredient a brewed potion was made from, or null for any other item. */
	public static @Nullable Item ingredient(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !isBottle(stack)) {
			return null;
		}
		Optional<String> id = data.copyTag().getString(TAG);
		if (id.isEmpty()) {
			return null;
		}
		Identifier key = Identifier.tryParse(id.get());
		return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
	}

	private static String formatSeconds(int seconds) {
		if (seconds < 60) {
			return seconds + " seconds";
		}
		int m = seconds / 60;
		int s = seconds % 60;
		return s == 0 ? m + (m == 1 ? " minute" : " minutes") : m + "m " + s + "s";
	}

	private static List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (line.length() > 0 && line.length() + word.length() + 1 > width) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		return lines;
	}
}
