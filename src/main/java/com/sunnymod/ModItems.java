package com.sunnymod;

import com.sunnymod.item.SunMedallionItem;
import com.sunnymod.item.SunStaffItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

public final class ModItems {
    private ModItems() {
    }

    public static Item SUN_SHARD;
    public static Item SUN_MEDALLION;
    public static Item SUNNY_COOKIE;
    public static Item SUN_STAFF;
    public static Item SUN_HEART;

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SunnyMod.id(name));
        T item = factory.apply(props.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void register() {
        SUN_SHARD = register("sun_shard", Item::new, new Item.Properties());
        SUN_MEDALLION = register("sun_medallion", SunMedallionItem::new,
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
        SUNNY_COOKIE = register("sunny_cookie", Item::new, new Item.Properties().food(
                new FoodProperties.Builder().nutrition(3).saturationModifier(0.4f).alwaysEdible().build()));
        SUN_STAFF = register("sun_staff", SunStaffItem::new,
                new Item.Properties().stacksTo(1).durability(120).rarity(Rarity.UNCOMMON));
        SUN_HEART = register("sun_heart", Item::new,
                new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));

        ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, SunnyMod.id("main"));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey,
                CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                        .title(Component.translatable("itemGroup.sunny.main"))
                        .icon(() -> new ItemStack(SUN_MEDALLION))
                        .displayItems((params, output) -> {
                            output.accept(SUN_MEDALLION);
                            output.accept(SUN_SHARD);
                            output.accept(SUNNY_COOKIE);
                            output.accept(SUN_STAFF);
                            output.accept(SUN_HEART);
                        })
                        .build());
    }
}
