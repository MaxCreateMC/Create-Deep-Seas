package com.maxenonyme.createsubmarine.submarine.system;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ArmorDepth {

    private record TagDepth(TagKey<Item> tag, double depth) {
    }

    private static final Map<Item, Double> CACHE = new ConcurrentHashMap<>();
    private static volatile List<? extends String> source;
    private static volatile Map<ResourceLocation, Double> byId = Map.of();
    private static volatile List<TagDepth> byTag = List.of();

    public static double of(ItemStack stack) {
        if (stack.isEmpty())
            return 0.0;
        refresh();
        return CACHE.computeIfAbsent(stack.getItem(), ArmorDepth::resolve);
    }

    private static void refresh() {
        if (!SubmarineConfig.SERVER_SPEC.isLoaded())
            return;
        List<? extends String> entries = SubmarineConfig.DEPTH_VALUES.get();
        if (entries == source)
            return;
        Map<ResourceLocation, Double> ids = new HashMap<>();
        List<TagDepth> tags = new ArrayList<>();
        for (String entry : entries) {
            int eq = entry.lastIndexOf('=');
            if (eq <= 0)
                continue;
            String key = entry.substring(0, eq).trim();
            double depth;
            try {
                depth = Double.parseDouble(entry.substring(eq + 1).trim());
            } catch (NumberFormatException e) {
                CreateSubmarine.LOGGER.warn("Ignoring armor depth '{}': not a number", entry);
                continue;
            }
            if (!Double.isFinite(depth) || depth < 0)
                continue;
            boolean tag = key.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tag ? key.substring(1) : key);
            if (id == null) {
                CreateSubmarine.LOGGER.warn("Ignoring armor depth '{}': bad id", entry);
                continue;
            }
            if (tag)
                tags.add(new TagDepth(TagKey.create(Registries.ITEM, id), depth));
            else
                ids.put(id, depth);
        }
        byId = ids;
        byTag = tags;
        CACHE.clear();
        source = entries;
    }

    private static double resolve(Item item) {
        Double direct = byId.get(BuiltInRegistries.ITEM.getKey(item));
        if (direct != null)
            return direct;
        for (TagDepth t : byTag) {
            if (item.builtInRegistryHolder().is(t.tag()))
                return t.depth();
        }
        return 0.0;
    }
}
