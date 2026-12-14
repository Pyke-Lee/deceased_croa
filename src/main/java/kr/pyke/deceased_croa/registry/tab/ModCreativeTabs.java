package kr.pyke.deceased_croa.registry.tab;

import kr.pyke.deceased_croa.DeceasedCroa;
import kr.pyke.deceased_croa.client.cache.ClientCache;
import kr.pyke.deceased_croa.registry.item.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {
    public static final CreativeModeTab GENERAL = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        new ResourceLocation(DeceasedCroa.MOD_ID, "general"),
        FabricItemGroup.builder()
            .title(Component.literal("크로아"))
            .icon(() -> new ItemStack(ModItems.CROA_COIN))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.CROA_COIN);
                output.accept(ModItems.GALIC_BREAD);
                output.accept(ModItems.TICKET);
            })
            .build()
    );

    public static final CreativeModeTab TELEPORT_RUNE = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        new ResourceLocation(DeceasedCroa.MOD_ID, "teleport_rune"),
        FabricItemGroup.builder()
            .title(Component.literal("이동의 룬"))
            .icon(() -> new ItemStack(ModItems.GREEN_RUNE))
            .displayItems((parameters, output) -> {
                for (String id : ClientCache.getTeleportEntries().keySet()) {
                    ItemStack stack = new ItemStack(ModItems.GREEN_RUNE);
                    stack.getOrCreateTag().putString("teleport_id", id);

                    output.accept(stack);
                }
                output.accept(ModItems.RED_RUNE);
                output.accept(ModItems.YELLOW_RUNE);
            })
            .build()
    );

    private ModCreativeTabs() { }

    public static void register() { }
}