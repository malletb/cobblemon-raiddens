package com.necro.raid.dens.common.compat.jade;

import com.necro.raid.dens.common.blocks.block.RaidCrystalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.JadeIds;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.ui.IBoxElement;
import snownee.jade.api.ui.IElement;

import java.util.List;

@WailaPlugin
public class RaidDensJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(RaidCrystalComponents.INSTANCE, RaidCrystalBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockIcon(RaidCrystalComponents.INSTANCE, RaidCrystalBlock.class);
        registration.registerBlockComponent(RaidCrystalComponents.INSTANCE, RaidCrystalBlock.class);
        registration.addTooltipCollectedCallback(1000, (box, accessor) -> {
            if (!(accessor instanceof BlockAccessor blockAccessor)) return;
            BlockEntity blockEntity = blockAccessor.getBlockEntity();
            if (blockEntity == null || blockEntity.getBlockState() == null) return;
            if (!(blockEntity.getBlockState().getBlock() instanceof RaidCrystalBlock)) return;

            IBoxElement boxElement = box;
            var tooltip = boxElement.getTooltip();
            List<IElement> title = tooltip.get(JadeIds.CORE_OBJECT_NAME);
            List<IElement> modName = tooltip.get(JadeIds.CORE_MOD_NAME);

            tooltip.clear();
            if (title != null) tooltip.add(title);
            RaidCrystalComponents.INSTANCE.appendCompactTooltip(tooltip, blockAccessor);
            if (modName != null) tooltip.add(modName);
        });
    }
}
