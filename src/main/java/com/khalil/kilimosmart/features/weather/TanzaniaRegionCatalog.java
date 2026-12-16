package com.khalil.kilimosmart.features.weather;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Single Responsibility: holds Tanzanian agro-ecological region profiles, GPS coordinates, and soil pH baselines.
 */
@Component
public class TanzaniaRegionCatalog {

    public record RegionProfile(
            String name,
            String zone,
            double lat,
            double lon,
            String defaultSoil,
            double estimatedPh,
            String soilAdviceSw,
            String soilAdviceEn,
            List<String> recommendedVarieties
    ) {}

    private static final Map<String, RegionProfile> TZ_REGIONS = new LinkedHashMap<>();

    static {
        register("Morogoro", "Eastern Zone", -6.8278, 37.6591, "Loamy / Tifutifu", 6.1,
                "Udongo una rutuba nzuri (pH ~6.1), lakini unyevu mwingi huleta Bakajani kwenye nyanya. Tumia matandazo (mulching) na mifereji ya maji.",
                "Fertile alluvial loam (pH ~6.1); high humidity raises tomato blight risk. Ensure drainage ridges and mulching.",
                List.of("Mahindi: Staha / TARI Situka M1", "Nyanya: Tanya / Assila F1", "Mpunga: SARO 5 (TXD 306)"));
        register("Mbeya", "Southern Highlands", -8.9094, 33.4608, "Volcanic Loam", 5.3,
                "TAHADHARI YA TINDIKALI (pH ~5.3): Epuka kurudia DAP kila msimu bila Chokaa ya Kilimo (Lime). Tumia Minjingu Mazao au NPK + CAN.",
                "ACIDIC SOIL ALERT (pH ~5.3): Avoid repeated DAP without agricultural lime. Prefer Minjingu Mazao or NPK + CAN top-dressing.",
                List.of("Mahindi: UH6303 / H614D (Muda mrefu)", "Viazi Mviringo: Sherekea / Tengeru", "Maharage: Uyole Njano"));
        register("Iringa", "Southern Highlands", -7.7680, 35.6871, "Sandy-Clay Loam", 5.4,
                "Udongo una asidi kiasi (pH ~5.4). Changanya samadi iliyooza vizuri na tumia CAN badala ya Urea kwenye udongo wenye tindikali.",
                "Moderately acidic soil (pH ~5.4). Incorporate well-rotted manure and prefer CAN over Urea to protect soil pH.",
                List.of("Mahindi: UH615 / DK8031", "Nyanya: Imara F1 / Rio Grande", "Maharage: Lyamungu 90"));
        register("Njombe", "Southern Highlands", -9.3333, 34.7667, "Volcanic Loam", 5.2,
                "Udongo wenye tindikali (pH ~5.2). Weka Chokaa ya Kilimo (tani 1/ekari) kabla ya kupanda ili mbolea ifanye kazi kwa 100%.",
                "Acidic highland soil (pH ~5.2). Apply agricultural lime before planting so basal fertilizers are not locked in the soil.",
                List.of("Viazi Mviringo: Obama / Sherekea", "Mahindi: UH6303", "Maharage: Uyole 96"));
        register("Arusha", "Northern Zone", -3.3869, 36.6830, "Volcanic / Tifutifu", 6.3,
                "Udongo wa volkano wenye rutuba nzuri (pH ~6.3). Hifadhi unyevu wakati wa kiangazi na kagua Kantangaze (Tuta absoluta) kwenye nyanya.",
                "Rich volcanic loam (pH ~6.3). Conserve moisture and scout weekly for Tuta absoluta on tomatoes.",
                List.of("Maharage: Selian 97 / Lyamungu 85", "Nyanya: Anna F1 / Eden F1", "Mahindi: SeedCo SC627"));
        register("Kilimanjaro", "Northern Zone", -3.3349, 37.3404, "Volcanic Loam", 6.2,
                "Udongo mzuri wa volkano (pH ~6.2). Mseto wa mahindi na maharage unafaa sana kuhifadhi naitrojeni.",
                "Balanced volcanic loam (pH ~6.2). Maize-bean intercropping strongly improves nitrogen fixation.",
                List.of("Mahindi: Dekalb DK8031 / SC513", "Maharage: Jesca / Selian 94", "Nyanya: Tanya"));
        register("Dodoma", "Central Semi-Arid", -6.1630, 35.7516, "Sandy Loam / Kichanga", 6.6,
                "TAHADHARI YA MVUA ZA RASHARASHA: Eneo kavu (pH ~6.6). Chimba vijaruba/matuta ya kutunza maji na panda mbegu za muda mfupi.",
                "FALSE-RAIN RISK ZONE (pH ~6.6): Use water-harvesting tie-ridges and plant certified drought-tolerant early-maturing seeds.",
                List.of("Mahindi: Situka M1 / WEMA WE2109 (siku 90-105)", "Muhogo: Kiroba", "Maharage: Jesca (Muda mfupi)"));
        register("Mwanza", "Lake Zone", -2.5164, 32.9175, "Clay Loam / Mfinyanzi", 5.9,
                "Udongo wa mfinyanzi-tifutifu (pH ~5.9). Hakikisha mifereji ya kuondoa maji yanayotuama na panda muhogo uliothibitishwa dhidi ya batobato.",
                "Clay-loam profile (pH ~5.9). Prevent waterlogging and use CMD/CBSD-tolerant cassava cuttings from TARI.",
                List.of("Muhogo: Mkombozi / Taricass 4", "Mahindi: SC403 (Muda mfupi)", "Mpunga: SARO 5"));
        register("Ruvuma", "Southern Zone", -10.6833, 35.6500, "Red Loam", 5.5,
                "Udongo mwekundu wenye asidi kiasi (pH ~5.5). Tumia CAN wakati wa kukuzia na hifadhi mahindi kwenye mifuko ya PICS kuzuia Dumuzi.",
                "Slightly acidic red loam (pH ~5.5). Top-dress with CAN and store dry maize in PICS hermetic bags.",
                List.of("Mahindi: UH615 / SeedCo SC719", "Maharage: Uyole Njano", "Muhogo: Kiroba"));
        register("Dar es Salaam", "Coastal / Peri-Urban", -6.7924, 39.2083, "Sandy / Kichanga", 6.2,
                "Udongo wa kichanga (pH ~6.2) unapoteza maji na mbolea haraka. Ongeza mboji/samadi kwa wingi na mwagilia asubuhi au jioni.",
                "Coastal sandy soil (pH ~6.2) leaches nutrients rapidly. Enrich heavily with compost/manure and split fertilizer doses.",
                List.of("Nyanya: Assila F1 (Inavumilia mnyauko)", "Muhogo: Kiroba", "Maharage: Kunde / Maharage ya kawaida"));
        register("Tanga", "Coastal / Highland", -5.0689, 39.0988, "Sandy-Loam", 6.0,
                "Udongo mzuri kwa muhogo, mahindi na mbogamboga (pH ~6.0). Kagua Batobato ya Muhogo na Viwavijeshi mapema.",
                "Good coastal/highland profile (pH ~6.0). Scout early for Cassava Mosaic and Fall Armyworm.",
                List.of("Muhogo: Kiroba / Mkuranga 1", "Mahindi: Staha / TMV1", "Nyanya: Tanya"));
        register("Shinyanga", "Lake / Semi-Arid", -3.6620, 33.4211, "Clay-Sandy / Mbuga", 6.5,
                "Udongo wa mbuga hushika maji kwenye mabonde (mpunga) na hukauka haraka miinuko. Chagua mbegu zinazovumilia ukame.",
                "Vertisol/mbuga lowlands suit rice while uplands require drought-tolerant short-season maize/cassava.",
                List.of("Mpunga: SARO 5", "Mahindi: WEMA / SC403", "Muhogo: Mkombozi"));
    }

    private static void register(String name, String zone, double lat, double lon, String soil, double ph,
                                 String sw, String en, List<String> varieties) {
        TZ_REGIONS.put(name.toLowerCase(), new RegionProfile(name, zone, lat, lon, soil, ph, sw, en, varieties));
    }

    public List<RegionProfile> getAllRegions() {
        return new ArrayList<>(TZ_REGIONS.values());
    }

    public RegionProfile resolve(String regionName) {
        if (regionName == null || regionName.isBlank()) {
            return TZ_REGIONS.get("morogoro");
        }
        RegionProfile profile = TZ_REGIONS.get(regionName.trim().toLowerCase());
        return profile != null ? profile : TZ_REGIONS.get("morogoro");
    }
}
