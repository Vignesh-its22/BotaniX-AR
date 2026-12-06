package com.botanix.services;

import com.botanix.models.FlowerModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Provides the curated catalog of 10 distinct 3D AR flower models and fast lookups
 * by flower ID, name, or associated OpenCV fiducial marker code.
 */
public class FlowerCatalogService {

    private final List<FlowerModel> flowers;
    private final Map<String, FlowerModel> byId = new LinkedHashMap<>();

    public FlowerCatalogService() {
        List<FlowerModel> list = new ArrayList<>();
        list.add(new FlowerModel("hibiscus", "Hibiscus", "Hibiscus rosa-sinensis",
                "#E91E63", "#FFC107", "MK-HIB-03",
                "Five-petaled crimson-pink trumpet bloom with golden staminal anthers."));
        list.add(new FlowerModel("rose", "Rose", "Rosa chinensis",
                "#D81B60", "#FFB300", "MK-ROS-02",
                "Layered velvety crimson-pink rosette with thorny stem and compound leaves."));
        list.add(new FlowerModel("sunflower", "Sunflower", "Helianthus annuus",
                "#FFB300", "#4E342E", "MK-SUN-01",
                "Radiant golden ray florets framing a dark textured seed disc."));
        list.add(new FlowerModel("lotus", "Lotus", "Nelumbo nucifera",
                "#F06292", "#FDD835", null,
                "Sacred multi-tiered pink cupped bloom with a flat golden seed receptacle and lily pad."));
        list.add(new FlowerModel("tulip", "Tulip", "Tulipa gesneriana",
                "#E53935", "#FFB300", null,
                "Tall chalice-shaped coral-red goblet bloom framed by sheathing strap leaves."));
        list.add(new FlowerModel("jasmine", "Jasmine", "Jasminum sambac",
                "#F5F5F5", "#FFC107", null,
                "Fragrant cluster of ivory star-shaped blooms with golden centers."));
        list.add(new FlowerModel("orchid", "Orchid", "Phalaenopsis aphrodite",
                "#9C27B0", "#E91E63", null,
                "Symmetrical violet moth-orchid blossom with flared wings and ruffled lip."));
        list.add(new FlowerModel("marigold", "Marigold", "Tagetes erecta",
                "#FF6D00", "#E65100", null,
                "Dense ruffled tangerine-gold pom-pom bloom with feathery green foliage."));
        list.add(new FlowerModel("lily", "Lily", "Lilium orientalis",
                "#F48FB1", "#6D4C41", null,
                "Six-pointed flared trumpet lily with curving stamens and dark anthers."));
        list.add(new FlowerModel("daisy", "Daisy", "Leucanthemum vulgare",
                "#F5F5F5", "#FFD600", null,
                "Crisp white radiating ray petals surrounding a sunny golden dome."));

        this.flowers = Collections.unmodifiableList(list);
        for (FlowerModel fm : list) {
            byId.put(fm.getId(), fm);
        }
    }

    public List<FlowerModel> getAllFlowers() {
        return flowers;
    }

    public Optional<FlowerModel> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(id.trim().toLowerCase()));
    }

    public Optional<FlowerModel> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String norm = name.trim().toLowerCase();
        return flowers.stream().filter(f -> f.getName().toLowerCase().equals(norm)).findFirst();
    }

    public Optional<FlowerModel> findByMarkerCode(String markerCode) {
        if (markerCode == null) {
            return Optional.empty();
        }
        String code = markerCode.trim().toUpperCase();
        return flowers.stream()
                .filter(f -> f.getLinkedMarkerCode() != null && f.getLinkedMarkerCode().equalsIgnoreCase(code))
                .findFirst();
    }
}
