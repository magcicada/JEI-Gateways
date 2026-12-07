package com.hp.jei_gateways.jei;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayEntityRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// JEI 配方界面类别：展示 Gateway 实体珍珠每波包含的刷怪蛋和波次修饰符。
public class GatewayEntityCategory extends AbstractJeiCategory<GatewayEntityRecipe> {
    public static final JeiRecipeKey<GatewayEntityRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiGateways.MODID, "gateway_entities", GatewayEntityRecipe.class);

    private static final int WIDTH = 200;
    private static final int HEIGHT = 200;

    private static final int HEADER_BOX_X = 6;
    private static final int HEADER_BOX_Y = 14;
    private static final int HEADER_BOX_WIDTH = 188;
    private static final int HEADER_BOX_HEIGHT = 46;

    private static final int HEADER_TEXT_X = 34;
    private static final int HEADER_NAME_Y = 8;
    private static final int HEADER_TEXT_MAX_WIDTH = HEADER_BOX_WIDTH - HEADER_TEXT_X - 4;
    private static final int HEADER_LINE_HEIGHT = 9;
    private static final int HEADER_MAX_LINES = 3;
    private static final int HEADER_TOOLTIP_GAP = 5;
    private static final int HEADER_BOTTOM_PADDING = 3;
    private static final int HEADER_SLOT_X = 10;
    private static final int HEADER_SLOT_Y = 8;

    private static final int CONTENT_X = 6;
    private static final int CONTENT_Y = 64;
    private static final int CONTENT_WIDTH = 188;
    private static final int CONTENT_BOTTOM_MARGIN = 6;
    private static final int MIN_CONTENT_HEIGHT = 50;
    private static final int MIN_HEIGHT = CONTENT_Y + MIN_CONTENT_HEIGHT + CONTENT_BOTTOM_MARGIN;

    private static final int EGG_GRID_X = 10;
    private static final int EGG_GRID_Y = 38;
    private static final int EGG_GRID_COLUMNS = 7;
    private static final int SLOT_SPACING = 18;
    private static final int SCROLL_TEXT_WIDTH = CONTENT_WIDTH - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH;

    public GatewayEntityCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_gateways.gateway_entities"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(HEIGHT, MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(GatewayEntityRecipe recipe) {
        return ResourceLocation.fromNamespaceAndPath(
                JeiGateways.MODID,
                recipe.gatewayId().getNamespace() + "/" + recipe.gatewayId().getPath() + "/wave_" + recipe.waveLevel()
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GatewayEntityRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.RENDER_ONLY, HEADER_BOX_X + HEADER_SLOT_X, HEADER_BOX_Y + HEADER_SLOT_Y)
                        .setStandardSlotBackground()
                        .setSlotName("pearl"),
                recipe.pearl()
        ).addRichTooltipCallback((slot, tooltip) -> addPearlTooltip(recipe, tooltip));

        int eggIndex = 0;
        for (GatewayEntityRecipe.LinkedEntity entity : recipe.waveEntities()) {
            int x = EGG_GRID_X + (eggIndex % EGG_GRID_COLUMNS) * SLOT_SPACING;
            int y = EGG_GRID_Y + (eggIndex / EGG_GRID_COLUMNS) * SLOT_SPACING;
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.RENDER_ONLY, x, y).setStandardSlotBackground(),
                    entity.spawnEgg()
            ).addRichTooltipCallback((slot, tooltip) -> addWaveEntityTooltip(entity, tooltip));
            eggIndex++;
        }

        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.INPUT, recipe.pearl());
        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.OUTPUT, recipe.pearl());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.spawnEggs());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.spawnEggs());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.relatedItems());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.relatedItems());
    }

    @Override
    public void draw(GatewayEntityRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        drawFixedHeader(recipe, guiGraphics, HEADER_BOX_X, HEADER_BOX_Y, HEADER_BOX_WIDTH);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, GatewayEntityRecipe recipe, IFocusGroup focuses) {
        List<IRecipeSlotDrawable> eggSlots = JeiSlotCompat.collectSlotsExcludingNames(builder, Set.of("pearl"));
        List<SlotPlacement> placements = new ArrayList<>(eggSlots.size());
        for (int index = 0; index < eggSlots.size(); index++) {
            int x = EGG_GRID_X + (index % EGG_GRID_COLUMNS) * SLOT_SPACING + 1;
            int y = EGG_GRID_Y + (index / EGG_GRID_COLUMNS) * SLOT_SPACING + 1;
            placements.add(new SlotPlacement(x, y));
        }
        int contentHeight = getHeight() - CONTENT_Y - CONTENT_BOTTOM_MARGIN;
        int modifierStartY = getModifierStartY(recipe);
        ScrollableSlotPanelWidget.builder(CONTENT_X, CONTENT_Y, CONTENT_WIDTH, contentHeight)
                .contentHeight(getContentHeight(recipe))
                .slots(eggSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) ->
                        drawScrollableContents(recipe, guiGraphics, 0, 0, SCROLL_TEXT_WIDTH, modifierStartY))
                .build()
                .register(builder, eggSlots);
    }

    private static void drawFixedHeader(GatewayEntityRecipe recipe, GuiGraphics guiGraphics, int x, int y, int width) {
        Font font = Minecraft.getInstance().font;
        PanelRenderer.drawPanel(guiGraphics, x, y, width, HEADER_BOX_HEIGHT);
        int textX = x + HEADER_TEXT_X;
        int nameLines = TextWrapUtil.drawWrapped(
                guiGraphics,
                font,
                Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()),
                textX,
                y + HEADER_NAME_Y,
                HEADER_TEXT_MAX_WIDTH,
                HEADER_LINE_HEIGHT,
                0xFF1F1F1F,
                HEADER_MAX_LINES
        );
        if (recipe.pearlTooltipText() != null) {
            int tooltipY = HEADER_NAME_Y + nameLines * HEADER_LINE_HEIGHT + HEADER_TOOLTIP_GAP;
            int tooltipLines = (HEADER_BOX_HEIGHT - HEADER_BOTTOM_PADDING - tooltipY) / HEADER_LINE_HEIGHT;
            TextWrapUtil.drawWrapped(guiGraphics, font, recipe.pearlTooltipText(), textX, y + tooltipY, HEADER_TEXT_MAX_WIDTH, HEADER_LINE_HEIGHT, 0xFF4A4A4A, tooltipLines);
        }
    }

    private static void addPearlTooltip(GatewayEntityRecipe recipe, mezz.jei.api.gui.builder.ITooltipBuilder tooltip) {
        tooltip.add(Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.wave_level", recipe.waveLevel(), recipe.waveCount()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.entity_count", recipe.entityCount()).withStyle(ChatFormatting.GRAY));
        if (recipe.pearlTooltipText() != null) {
            tooltip.add(recipe.pearlTooltipText().copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addWaveEntityTooltip(GatewayEntityRecipe.LinkedEntity entity, mezz.jei.api.gui.builder.ITooltipBuilder tooltip) {
        tooltip.add(entity.displayName().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.entity_stack_count", entity.count()).withStyle(ChatFormatting.GRAY));
        for (Component modifier : entity.modifiers()) {
            tooltip.add(modifier.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private static void drawScrollableContents(GatewayEntityRecipe recipe, GuiGraphics guiGraphics, int x, int y, int width, int modifierStartY) {
        Font font = Minecraft.getInstance().font;
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_level", recipe.waveLevel(), recipe.waveCount()), x + 4, y + 6, 0xFF1F1F1F, false);
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_entities"), x + 4, y + 20, 0xFF2A2A2A, false);
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_modifiers"), x + 4, y + modifierStartY, 0xFF2A2A2A, false);

        int lineY = y + modifierStartY + 12;
        if (recipe.waveModifiers().isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.no_wave_modifiers"), x + 4, lineY, 0xFF666666, false);
            return;
        }
        int textWidth = width - 8;
        for (Component modifier : recipe.waveModifiers()) {
            int modifierLines = TextWrapUtil.drawWrapped(guiGraphics, font, modifier, x + 4, lineY, textWidth, 10, 0xFF1F1F1F, Integer.MAX_VALUE);
            lineY += modifierLines * 10;
        }
    }

    private static int getContentHeight(GatewayEntityRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int textWidth = SCROLL_TEXT_WIDTH - 8;
        int modifierLines = Math.max(1, recipe.waveModifiers().stream()
                .mapToInt(modifier -> TextWrapUtil.lineCount(font, modifier, textWidth))
                .sum());
        return getModifierStartY(recipe) + 12 + modifierLines * 10 + 8;
    }

    private static int getModifierStartY(GatewayEntityRecipe recipe) {
        int rows = (recipe.waveEntities().size() + EGG_GRID_COLUMNS - 1) / EGG_GRID_COLUMNS;
        return EGG_GRID_Y + rows * SLOT_SPACING + 4;
    }
}
