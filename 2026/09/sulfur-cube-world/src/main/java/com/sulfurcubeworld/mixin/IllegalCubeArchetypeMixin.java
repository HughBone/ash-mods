package com.sulfurcubeworld.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.SulfurCubeArchetype;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the "illegal" sulfur cubes something to behave like.
 *
 * <p>Vanilla only ever puts a block inside a sulfur cube if its item is in one of
 * the {@code sulfur_cube_archetype} tags, and the archetype is what supplies the
 * cube's whole feel - its friction, its bounciness, how far a hit throws it. This
 * mod wakes a cube around <em>every</em> block, so the ones vanilla would never
 * have allowed - flowers, torches, fences, all the blocks in none of those tags -
 * come up matching no archetype at all and therefore carrying no attribute
 * modifiers.
 *
 * <p>That is the worst of the options rather than a neutral one. The friction
 * modifier is an attribute on the cube itself, and with no archetype it keeps the
 * attribute's default of 1, which leaves the cube gripping the ground harder than
 * any real sulfur cube does - a flower cube would sit where it was hit while a
 * grass cube beside it slid away. Falling back to {@code regular}, the archetype
 * that already covers dirt and grass, gives them the ordinary loose slide instead,
 * which is the behaviour asked for and the one that reads as "a normal cube".
 *
 * <p>The fallback is applied at the one point where contents are turned into
 * archetypes, so everything downstream of it - attributes, knockback, sounds -
 * follows without needing to know any of this happened.
 */
@Mixin(SulfurCube.class)
public class IllegalCubeArchetypeMixin {
	/** The archetype an unrecognised block is treated as: the one holding dirt and grass. */
	private static final ResourceKey<SulfurCubeArchetype> FALLBACK = ResourceKey.create(
		Registries.SULFUR_CUBE_ARCHETYPE,
		Identifier.withDefaultNamespace("regular")
	);

	@Inject(
		method = "matchingArchetypes",
		at = @At("RETURN"),
		cancellable = true
	)
	private void sulfurcubeworld$fallBackToRegular(
		final ItemStack stack,
		final CallbackInfoReturnable<List<SulfurCubeArchetype>> callback
	) {
		// An empty stack is an empty cube, not an illegal one: it has swallowed
		// nothing, and vanilla's no-archetype state is the right one for it.
		if (stack.isEmpty() || !callback.getReturnValue().isEmpty()) {
			return;
		}

		SulfurCube cube = (SulfurCube)(Object)this;
		cube.level()
			.registryAccess()
			.lookupOrThrow(Registries.SULFUR_CUBE_ARCHETYPE)
			.get(FALLBACK)
			.ifPresent(archetype -> callback.setReturnValue(new ArrayList<>(List.of(archetype.value()))));
	}
}
