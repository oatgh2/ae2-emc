package com.ae2emc.integration.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeHolder;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IUniversalRecipeTransferHandler;

import appeng.api.stacks.GenericStack;
import appeng.integration.modules.itemlists.EncodingHelper;
import appeng.menu.me.items.PatternEncodingTermMenu;

/**
 * "+" button in JEI recipes while AE2's Pattern Encoding Terminal is open: crafting / stonecutting / smithing recipes
 * fill the crafting grid (switching mode), anything else is encoded as a processing pattern. Uses AE2's own
 * client-side {@link EncodingHelper} (the same code its EMI/REI integrations use).
 */
class EncodingTerminalTransferHandler implements IUniversalRecipeTransferHandler<PatternEncodingTermMenu> {
    private static final int CRAFTING_GRID_SLOTS = 9;

    private final IRecipeTransferHandlerHelper helper;

    EncodingTerminalTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    @Override
    public Class<? extends PatternEncodingTermMenu> getContainerClass() {
        return PatternEncodingTermMenu.class;
    }

    @Override
    public Optional<MenuType<PatternEncodingTermMenu>> getMenuType() {
        // The terminal exists as several menu types (part, wireless terminals...); match by class instead.
        return Optional.empty();
    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(PatternEncodingTermMenu menu, Object recipe,
            IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        var inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
        var holder = recipe instanceof RecipeHolder<?> h ? h : null;
        boolean crafting = holder != null && EncodingHelper.isSupportedCraftingRecipe(holder.value());

        if (crafting && inputs.size() > CRAFTING_GRID_SLOTS) {
            return helper.createUserErrorWithTooltip(Component.translatable("ae2emc.jei.recipe_too_large"));
        }

        var inputStacks = toGenericStacks(inputs);
        if (inputStacks.stream().allMatch(List::isEmpty)) {
            return helper.createUserErrorWithTooltip(Component.translatable("ae2emc.jei.no_ingredients"));
        }

        if (!doTransfer) {
            return null; // transfer possible
        }

        if (crafting) {
            EncodingHelper.encodeCraftingRecipe(menu, holder, inputStacks, stack -> true);
        } else {
            var outputs = toGenericStacks(slots.getSlotViews(RecipeIngredientRole.OUTPUT)).stream()
                    .filter(list -> !list.isEmpty())
                    .map(List::getFirst)
                    .toList();
            EncodingHelper.encodeProcessingRecipe(menu, inputStacks, outputs);
        }
        return null;
    }

    /** One list of alternatives per slot (items and fluids), in slot order. */
    private static List<List<GenericStack>> toGenericStacks(List<IRecipeSlotView> slots) {
        var result = new ArrayList<List<GenericStack>>(slots.size());
        for (var slot : slots) {
            var alternatives = new ArrayList<GenericStack>();
            slot.getIngredients(VanillaTypes.ITEM_STACK)
                    .filter(stack -> !stack.isEmpty())
                    .map(GenericStack::fromItemStack)
                    .forEach(alternatives::add);
            slot.getIngredients(NeoForgeTypes.FLUID_STACK)
                    .filter(stack -> !stack.isEmpty())
                    .map(GenericStack::fromFluidStack)
                    .forEach(alternatives::add);
            // Prefer the ingredient JEI is currently displaying (what the player sees)
            slot.getDisplayedIngredient(VanillaTypes.ITEM_STACK)
                    .filter(stack -> !stack.isEmpty())
                    .map(GenericStack::fromItemStack)
                    .ifPresent(shown -> {
                        alternatives.remove(shown);
                        alternatives.addFirst(shown);
                    });
            alternatives.removeIf(java.util.Objects::isNull);
            result.add(alternatives);
        }
        return result;
    }
}
