package com.khalil.kilimosmart.features.market;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Single Responsibility: maintains Tanzanian wholesale market benchmark prices across major hubs.
 */
@Component
public class MarketPriceCatalog {

    public record MarketPriceRow(
            String marketName,
            String region,
            String cropSw,
            String cropEn,
            String standardUnit,
            int standardUnitKg,
            int wholesalePriceTzs,
            int pricePerKgTzs,
            String trend,
            String storageTipSw,
            String storageTipEn
    ) {}

    private final List<MarketPriceRow> benchmarkPrices = List.of(
            new MarketPriceRow("Kibaigwa International Grain Market", "Dodoma", "Mahindi", "Maize", "Gunia Halali (100 kg)", 100, 86000, 860, "UP",
                    "Kausha hadi unyevu <13.5% na hifadhi kwenye mifuko ya PICS; bei hupanda +20-28% miezi 2 baada ya mavuno.",
                    "Dry below 13.5% moisture into airtight PICS bags; Kibaigwa prices typically rise 20-28% post-glut."),
            new MarketPriceRow("Kariakoo / Tandale", "Dar es Salaam", "Mahindi", "Maize", "Gunia Halali (100 kg)", 100, 95000, 950, "UP",
                    "Unganisha mzigo na wakulima wenzako (AMCOS) kupunguza gharama ya lori kwenda Dar.",
                    "Pool bags via AMCOS cooperative transport to capture Dar es Salaam wholesale margins."),
            new MarketPriceRow("Soweto / Sido", "Mbeya", "Mahindi", "Maize", "Gunia Halali (100 kg)", 100, 76000, 760, "STABLE",
                    "Epuka kuuza kwa kipimo cha Lumbesa (kilo 130+); pima kwa mizani ya kilo!",
                    "Refuse Lumbesa overpacked sacks (130kg+); insist on calibrated kg scale weighing!"),
            new MarketPriceRow("Kilombero", "Arusha", "Mahindi", "Maize", "Gunia Halali (100 kg)", 100, 89000, 890, "UP",
                    "Soko la mipakani lina uhitaji mkubwa wa mahindi yasiyo na Sumukuvu (Aflatoxin).",
                    "Cross-border demand rewards clean, aflatoxin-free maize dried on tarpaulins."),
            new MarketPriceRow("Kariakoo", "Dar es Salaam", "Maharage (Njano/Soya)", "Beans (Yellow)", "Gunia Halali (100 kg)", 100, 265000, 2650, "UP",
                    "Maharage ya Njano yana soko kubwa; hifadhi kwenye PICS kuzuia wadudu bila kutumia dawa ya vumbi.",
                    "High urban demand for Yellow Beans; hermetic PICS bags prevent bruchid beetles chemical-free."),
            new MarketPriceRow("Kilombero", "Arusha", "Maharage (Njano/Soya)", "Beans (Yellow)", "Gunia Halali (100 kg)", 100, 245000, 2450, "STABLE",
                    "Chambua mawe na punje zilizovunjika kupata bei ya Daraja la Kwanza.",
                    "Sort broken grains and stones to command Grade-1 wholesale pricing."),
            new MarketPriceRow("Soweto / Uyole", "Mbeya", "Maharage (Njano/Soya)", "Beans (Yellow)", "Gunia Halali (100 kg)", 100, 230000, 2300, "UP",
                    "Uza kupitia kikundi au AMCOS badala ya dalali wa kijijini.",
                    "Aggregate at ward level via AMCOS for direct buyer pickup."),
            new MarketPriceRow("Kariakoo / Tandale", "Dar es Salaam", "Mchele (Super)", "Milled Rice", "Gunia Halali (100 kg)", 100, 240000, 2400, "UP",
                    "Kukoboa mpunga kwenye mashine za kisasa huongeza faida kuliko kuuza mpunga ghafi kwa Lumbesa.",
                    "Milling and grading paddy yields higher margins than selling raw paddy in Lumbesa sacks."),
            new MarketPriceRow("Mwaloni / Kirumba", "Mwanza", "Mchele (Super)", "Milled Rice", "Gunia Halali (100 kg)", 100, 225000, 2250, "STABLE",
                    "Stakabadhi Ghalani inalinda dhidi ya bei ndogo wakati wa mavuno.",
                    "Warehouse Receipt storage protects against harvest-glut price drops."),
            new MarketPriceRow("Mabibo Sokoni", "Dar es Salaam", "Viazi Mviringo", "Irish Potatoes", "Gunia Halali (100 kg)", 100, 115000, 1150, "UP",
                    "TAHADHARI KUU YA LUMBESA: Madalali wa viazi mara nyingi hushindilia hadi kilo 140-150! Kataa lumbesa.",
                    "SEVERE LUMBESA ALERT: Potato brokers often stuff sacks to 140-150kg! Demand 100kg standard flat-stitched bags."),
            new MarketPriceRow("Soweto / Uyole", "Mbeya", "Viazi Mviringo", "Irish Potatoes", "Gunia Halali (100 kg)", 100, 82000, 820, "STABLE",
                    "Vuna viazi vilivyokomaa ngozi ngumu ili visichubuke njiani.",
                    "Allow potato skins to cure firmly before harvesting to prevent transit rot."),
            new MarketPriceRow("Mabibo Sokoni", "Dar es Salaam", "Nyanya", "Tomatoes", "Kreti ya Plastiki (40 kg)", 40, 58000, 1450, "UP",
                    "Tumia kreti za plastiki (sio tenga za mianzi zinazoponda 30% ya nyanya chini).",
                    "Pack in stackable plastic crates instead of woven baskets that crush 30% of bottom tomatoes."),
            new MarketPriceRow("Kilombero", "Arusha", "Nyanya", "Tomatoes", "Kreti ya Plastiki (40 kg)", 40, 48000, 1200, "STABLE",
                    "Chuma nyanya zikiwa zimeanza kubadilika rangi (breaker stage) kwa safari ndefu.",
                    "Harvest at breaker stage for long-distance transport durability."),
            new MarketPriceRow("Mabibo / Buguruni", "Dar es Salaam", "Muhogo Mkavu (Makopa)", "Dried Cassava", "Gunia Halali (100 kg)", 100, 78000, 780, "STABLE",
                    "Kukausha muhogo kuwa Makopa masafi kunazuia kuoza ndani ya saa 48.",
                    "Processing fresh cassava into clean dried Makopa chips eliminates 48-hour spoilage risk.")
    );

    public List<MarketPriceRow> findByCrop(String cropFilter) {
        if (cropFilter == null || cropFilter.isBlank() || "ALL".equalsIgnoreCase(cropFilter)) {
            return benchmarkPrices;
        }
        String f = cropFilter.trim().toLowerCase(Locale.ROOT);
        return benchmarkPrices.stream()
                .filter(r -> r.cropSw().toLowerCase(Locale.ROOT).contains(f)
                        || r.cropEn().toLowerCase(Locale.ROOT).contains(f))
                .toList();
    }
}
