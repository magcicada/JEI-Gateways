package com.hp.jei_gateways.jei;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayEntityCache;
import com.hp.jei_gateways.gateway.GatewayEntityRecipe;
import com.hp.jei_gateways.gateway.GatewayLootCache;
import com.hp.jei_gateways.gateway.GatewayLootRecipe;
import dev.shadowsoffire.gateways.GatewayObjects;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.runtime.RuntimeRecipeSync;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

// 注册 JEI Gateways 的实体波次与战利品配方类别，并借助 HPSlib 托管运行时补注册。
@JeiPlugin
public class JeiGatewaysPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(JeiGateways.MODID, "jei_plugin");
    private static final RuntimeRecipeSync<GatewayEntityRecipe> ENTITY_SYNC = new RuntimeRecipeSync<>(GatewayEntityCategory.RECIPE_KEY);
    private static final RuntimeRecipeSync<GatewayLootRecipe> LOOT_SYNC = new RuntimeRecipeSync<>(GatewayLootCategory.RECIPE_KEY);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new GatewayEntityCategory(registration.getJeiHelpers().getGuiHelper(), new ItemStack(GatewayObjects.GATE_PEARL.get())),
                new GatewayLootCategory(registration.getJeiHelpers().getGuiHelper(), new ItemStack(GatewayObjects.GATE_PEARL.get()))
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<GatewayEntityRecipe> entityRecipes = GatewayEntityCache.getRecipes();
        List<GatewayLootRecipe> lootRecipes = GatewayLootCache.getRecipes();
        JeiGateways.LOGGER.info("JEI Gateways 注册了 {} 条 Gateway 实体珍珠配方。", entityRecipes.size());
        GatewayEntityCategory.RECIPE_KEY.registerRecipes(registration, entityRecipes);
        GatewayLootCategory.RECIPE_KEY.registerRecipes(registration, lootRecipes);
        ENTITY_SYNC.markRegistered(entityRecipes);
        LOOT_SYNC.markRegistered(lootRecipes);
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        GatewayEntityCategory.RECIPE_KEY.registerLookupPlugin(registration, new GatewayItemLookupPlugin());
        GatewayLootCategory.RECIPE_KEY.registerLookupPlugin(registration, new GatewayLootLookupPlugin());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        ENTITY_SYNC.onRuntimeAvailable(jeiRuntime);
        LOOT_SYNC.onRuntimeAvailable(jeiRuntime);
        if (ENTITY_SYNC.getRegisteredCount() > 0) {
            return;
        }

        GatewayEntityCache.clear();
        GatewayLootCache.clear();
        List<GatewayEntityRecipe> recipes = GatewayEntityCache.getRecipes();
        if (!recipes.isEmpty()) {
            JeiGateways.LOGGER.info("JEI Runtime 可用后补充注册了 {} 条 Gateway 实体珍珠配方。", recipes.size());
            ENTITY_SYNC.addRecipesIfEmpty(recipes);
            LOOT_SYNC.addRecipesIfEmpty(GatewayLootCache.getRecipes());
        } else {
            JeiGateways.LOGGER.warn("JEI Gateways 未找到可展示的 Gateway 实体珍珠配方。");
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        ENTITY_SYNC.onRuntimeUnavailable();
        LOOT_SYNC.onRuntimeUnavailable();
    }

    public static boolean hasOtherRecipePages(ItemStack stack) {
        IJeiRuntime jeiRuntime = ENTITY_SYNC.getRuntime().orElse(null);
        if (jeiRuntime == null) {
            return false;
        }

        IIngredientManager ingredientManager = jeiRuntime.getIngredientManager();
        Optional<IFocus<ItemStack>> focus = ingredientManager.createTypedIngredient(stack)
                .map(typed -> jeiRuntime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, typed))
                .flatMap(created -> created.checkedCast(VanillaTypes.ITEM_STACK));

        if (focus.isEmpty()) {
            return false;
        }

        Set<ResourceLocation> categoryIds = jeiRuntime.getRecipeManager()
                .createRecipeCategoryLookup()
                .limitFocus(List.of(focus.get()))
                .includeHidden()
                .get()
                .map(category -> category.getRecipeType().getUid())
                .filter(id -> !GatewayEntityCategory.RECIPE_KEY.id().equals(id))
                .filter(id -> !GatewayLootCategory.RECIPE_KEY.id().equals(id))
                .collect(Collectors.toSet());
        return !categoryIds.isEmpty();
    }

    private static final class GatewayItemLookupPlugin implements ISimpleRecipeManagerPlugin<GatewayEntityRecipe> {
        @Override
        public boolean isHandledInput(ITypedIngredient<?> ingredient) {
            return ingredient.getItemStack().isPresent();
        }

        @Override
        public boolean isHandledOutput(ITypedIngredient<?> ingredient) {
            return ingredient.getItemStack().isPresent();
        }

        @Override
        public List<GatewayEntityRecipe> getRecipesForInput(ITypedIngredient<?> ingredient) {
            return findMatchingRecipes(ingredient);
        }

        @Override
        public List<GatewayEntityRecipe> getRecipesForOutput(ITypedIngredient<?> ingredient) {
            return findMatchingRecipes(ingredient);
        }

        @Override
        public List<GatewayEntityRecipe> getAllRecipes() {
            return GatewayEntityCache.getRecipes();
        }

        private static List<GatewayEntityRecipe> findMatchingRecipes(ITypedIngredient<?> ingredient) {
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                return List.of();
            }
            List<GatewayEntityRecipe> directMatches = GatewayEntityCache.getRecipes(stack);
            if (directMatches.isEmpty()) {
                return List.of();
            }

            LinkedHashSet<GatewayEntityRecipe> expanded = new LinkedHashSet<>();
            for (GatewayEntityRecipe directMatch : directMatches) {
                for (GatewayEntityRecipe recipe : GatewayEntityCache.getRecipes()) {
                    if (recipe.gatewayId().equals(directMatch.gatewayId())
                            && ItemStack.isSameItemSameTags(recipe.pearl(), directMatch.pearl())) {
                        expanded.add(recipe);
                    }
                }
            }
            return List.copyOf(expanded);
        }
    }

    private static final class GatewayLootLookupPlugin implements ISimpleRecipeManagerPlugin<GatewayLootRecipe> {
        @Override
        public boolean isHandledInput(ITypedIngredient<?> ingredient) {
            return ingredient.getItemStack().isPresent();
        }

        @Override
        public boolean isHandledOutput(ITypedIngredient<?> ingredient) {
            return ingredient.getItemStack().isPresent();
        }

        @Override
        public List<GatewayLootRecipe> getRecipesForInput(ITypedIngredient<?> ingredient) {
            return findMatchingRecipes(ingredient);
        }

        @Override
        public List<GatewayLootRecipe> getRecipesForOutput(ITypedIngredient<?> ingredient) {
            return findMatchingRecipes(ingredient);
        }

        @Override
        public List<GatewayLootRecipe> getAllRecipes() {
            return GatewayLootCache.getRecipes();
        }

        private static List<GatewayLootRecipe> findMatchingRecipes(ITypedIngredient<?> ingredient) {
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                return List.of();
            }
            return GatewayLootCache.getRecipes(stack);
        }
    }
}
