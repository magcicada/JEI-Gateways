package com.hp.jei_gateways.jei;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayLootRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawableStatic;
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
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// JEI 配方界面类别：展示 Gateway 战利品奖励列表。
public class GatewayLootCategory extends AbstractJeiCategory<GatewayLootRecipe> {
    public static final JeiRecipeKey<GatewayLootRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiGateways.MODID, "gateway_loot", GatewayLootRecipe.class);

    private static final int WIDTH = 180;
    private static final int HEIGHT = 138;
    private static final int MIN_HEIGHT = 96;
    private static final int SLOT_SIZE = 18;
    private static final int PEARL_X = 8;
    private static final int PEARL_Y = 8;
    private static final int HEADER_TEXT_X = 30;
    private static final int HEADER_NAME_Y = 10;
    private static final int HEADER_TEXT_MAX_WIDTH = WIDTH - HEADER_TEXT_X - 4;
    private static final int HEADER_LINE_HEIGHT = 9;
    private static final int HEADER_NAME_MAX_LINES = 2;
    private static final int CONTENT_X = 8;
    private static final int CONTENT_Y = 44;
    private static final int CONTENT_WIDTH = 160;
    private static final int CONTENT_BOTTOM_MARGIN = 12;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 8;
    private static final int GRID_COLUMNS = 7;

    private final IDrawableStatic emptySlotDrawable;

    public GatewayLootCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_gateways.gateway_loot"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
        this.emptySlotDrawable = guiHelper.getSlotDrawable();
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
    protected ResourceLocation getRecipeId(GatewayLootRecipe recipe) {
        return ResourceLocation.fromNamespaceAndPath(
                JeiGateways.MODID,
                "loot/" + recipe.gatewayId().getNamespace() + "/" + recipe.gatewayId().getPath() + "/" + recipe.pageIndex()
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GatewayLootRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.INPUT, PEARL_X, PEARL_Y).setSlotName("pearl"),
                recipe.pearl()
        ).addRichTooltipCallback((slot, tooltip) -> addPearlTooltip(recipe, tooltip));

        for (ItemStack output : recipe.outputs()) {
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.OUTPUT, CONTENT_X, CONTENT_Y).setStandardSlotBackground(),
                    output
            );
        }
    }

    @Override
    public void draw(GatewayLootRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        PanelRenderer.drawSlotFrame(guiGraphics, PEARL_X, PEARL_Y);
        int nameLines = TextWrapUtil.drawWrapped(
                guiGraphics,
                font,
                Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()),
                HEADER_TEXT_X,
                HEADER_NAME_Y,
                HEADER_TEXT_MAX_WIDTH,
                HEADER_LINE_HEIGHT,
                0xFF1F1F1F,
                HEADER_NAME_MAX_LINES
        );
        guiGraphics.drawString(
                font,
                Component.translatable("jei.jei_gateways.loot_total", recipe.totalOutputCount()),
                HEADER_TEXT_X,
                HEADER_NAME_Y + nameLines * HEADER_LINE_HEIGHT + 5,
                0xFF2A2A2A,
                false
        );
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, GatewayLootRecipe recipe, IFocusGroup focuses) {
        List<IRecipeSlotDrawable> outputSlots = JeiSlotCompat.collectSlotsExcludingNames(builder, Set.of("pearl"));
        List<SlotPlacement> placements = new ArrayList<>(outputSlots.size());
        for (int index = 0; index < outputSlots.size(); index++) {
            int x = GRID_X + (index % GRID_COLUMNS) * SLOT_SIZE + 1;
            int y = GRID_Y + (index / GRID_COLUMNS) * SLOT_SIZE + 1;
            placements.add(new SlotPlacement(x, y));
        }

        int viewportHeight = getHeight() - CONTENT_Y - CONTENT_BOTTOM_MARGIN;
        int visibleRows = Math.max(1, (viewportHeight - GRID_Y) / SLOT_SIZE);
        int itemRows = (outputSlots.size() + GRID_COLUMNS - 1) / GRID_COLUMNS;
        int slotCellCount = Math.max(visibleRows, itemRows) * GRID_COLUMNS;
        int contentHeight = GRID_Y + Math.max(1, itemRows) * SLOT_SIZE + 4;

        ScrollableSlotPanelWidget.builder(CONTENT_X, CONTENT_Y, CONTENT_WIDTH, viewportHeight)
                .contentHeight(contentHeight)
                .slots(outputSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    for (int index = outputSlots.size(); index < slotCellCount; index++) {
                        int slotX = GRID_X + (index % GRID_COLUMNS) * SLOT_SIZE;
                        int slotY = GRID_Y + (index / GRID_COLUMNS) * SLOT_SIZE;
                        emptySlotDrawable.draw(guiGraphics, slotX, slotY);
                    }
                })
                .build()
                .register(builder, outputSlots);
    }

    private static void addPearlTooltip(GatewayLootRecipe recipe, ITooltipBuilder tooltip) {
        tooltip.add(Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.loot_total", recipe.totalOutputCount()).withStyle(ChatFormatting.GRAY));
        if (recipe.pearlTooltipText() != null) {
            tooltip.add(recipe.pearlTooltipText().copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
