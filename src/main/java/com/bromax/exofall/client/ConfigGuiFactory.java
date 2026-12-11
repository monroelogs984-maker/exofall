package com.bromax.exofall.client;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The in-game config screen (Mods > BROMAX's Exofall > Config). */
public class ConfigGuiFactory implements IModGuiFactory {
    @Override
    public void initialize(Minecraft mc) {}

    @Override
    public boolean hasConfigGui() {
        return true;
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parent) {
        List<IConfigElement> elements = new ArrayList<>();
        for (String cat : ExofallConfig.config().getCategoryNames()) {
            if (!cat.contains(".")) elements.add(new ConfigElement(ExofallConfig.config().getCategory(cat)));
        }
        return new GuiConfig(parent, elements, Exofall.MOD_ID, false, false, "BROMAX's Exofall");
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return null;
    }
}
