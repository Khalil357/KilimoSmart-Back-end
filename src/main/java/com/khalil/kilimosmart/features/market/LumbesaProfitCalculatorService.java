package com.khalil.kilimosmart.features.market;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Single Responsibility: computes Lumbesa overpacking losses and 6-week PICS hermetic bag storage ROI.
 */
@Service
public class LumbesaProfitCalculatorService {

    private final MarketPriceCatalog marketPriceCatalog;

    public LumbesaProfitCalculatorService(MarketPriceCatalog marketPriceCatalog) {
        this.marketPriceCatalog = marketPriceCatalog;
    }

    public List<MarketPriceCatalog.MarketPriceRow> getMarketBoard(String cropFilter) {
        return marketPriceCatalog.findByCrop(cropFilter);
    }

    public Map<String, Object> evaluateDeal(Map<String, Object> req) {
        String crop = String.valueOf(req.getOrDefault("crop", "Mahindi"));
        int bagCount = parseInt(req.get("bagCount"), 20);
        int dalaliOfferPerBagTzs = parseInt(req.get("dalaliOfferPerBagTzs"), 60000);
        int lumbesaWeightKg = parseInt(req.get("lumbesaWeightKg"), 135);
        int transportPerBagTzs = parseInt(req.get("transportPerBagTzs"), 8000);
        String targetMarketName = String.valueOf(req.getOrDefault("targetMarket", ""));

        List<MarketPriceCatalog.MarketPriceRow> matching = marketPriceCatalog.findByCrop(crop);
        MarketPriceCatalog.MarketPriceRow benchmark = matching.isEmpty()
                ? marketPriceCatalog.findByCrop("ALL").get(0)
                : matching.get(0);
        if (!targetMarketName.isBlank()) {
            for (MarketPriceCatalog.MarketPriceRow row : matching) {
                if (row.marketName().toLowerCase(Locale.ROOT).contains(targetMarketName.toLowerCase(Locale.ROOT))) {
                    benchmark = row;
                    break;
                }
            }
        }

        int standardKg = benchmark.standardUnitKg();
        long totalHarvestKg = (long) bagCount * lumbesaWeightKg;
        double trueStandardUnits = (double) totalHarvestKg / standardKg;
        long dalaliGrossTzs = (long) bagCount * dalaliOfferPerBagTzs;
        long effectiveDalaliPerKg = totalHarvestKg > 0 ? Math.round((double) dalaliGrossTzs / totalHarvestKg) : 0;

        int excessKgPerBag = Math.max(0, lumbesaWeightKg - standardKg);
        long totalStolenKg = (long) excessKgPerBag * bagCount;
        double stolenEquivalentBags = (double) totalStolenKg / standardKg;
        long stolenLumbesaValueAtMarketTzs = totalStolenKg * benchmark.pricePerKgTzs();

        long benchmarkGrossTzs = totalHarvestKg * benchmark.pricePerKgTzs();
        long totalTransportTzs = Math.round(trueStandardUnits * transportPerBagTzs);
        long benchmarkNetTzs = benchmarkGrossTzs - totalTransportTzs;
        long extraGainOverDalaliTzs = benchmarkNetTzs - dalaliGrossTzs;

        boolean storable = standardKg == 100 && !crop.toLowerCase(Locale.ROOT).contains("nyanya");
        int picsBagsNeeded = (int) Math.ceil(trueStandardUnits);
        long picsCostTzs = storable ? (long) picsBagsNeeded * 5500L : 0L;
        long projected6WeekNetTzs = storable
                ? Math.round(benchmarkGrossTzs * 1.22) - totalTransportTzs - picsCostTzs
                : benchmarkNetTzs;
        long storageExtraGainOverDalaliTzs = projected6WeekNetTzs - dalaliGrossTzs;

        String verdictSw;
        String verdictEn;
        if (excessKgPerBag >= 10 || extraGainOverDalaliTzs > 50000) {
            verdictSw = String.format(Locale.US,
                    "ONYO LA UNYONYAJI WA LUMBESA: Dalali anachukua kilo %,d za BURE (sawa na magunia %.1f halali yenye thamani ya TZS %,d)! "
                            + "Ukiuza kwa uzito halali wa kilo %d kwenye soko la %s (au kupitia AMCOS), utapata TZS %,d ZAIDI hata baada ya kutoa usafiri.",
                    totalStolenKg, stolenEquivalentBags, stolenLumbesaValueAtMarketTzs,
                    standardKg, benchmark.marketName(), Math.max(0, extraGainOverDalaliTzs));
            verdictEn = String.format(Locale.US,
                    "LUMBESA EXPLOITATION ALERT: The broker's %dkg overpacking steals %,d kg for FREE (%.1f legal bags worth TZS %,d)! "
                            + "Selling by legal %dkg weight via %s / AMCOS earns TZS %,d MORE net of transport.",
                    lumbesaWeightKg, totalStolenKg, stolenEquivalentBags, stolenLumbesaValueAtMarketTzs,
                    standardKg, benchmark.marketName(), Math.max(0, extraGainOverDalaliTzs));
        } else {
            verdictSw = "Bei ya shambani inakaribiana na soko ukitoa usafiri, lakini HAKIKISHA unapima kwa mizani ya kilo (usiweke Lumbesa)!";
            verdictEn = "Farm-gate offer is competitive after transport costs, provided you weigh strictly by calibrated kg scale (zero Lumbesa)!";
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("crop", benchmark.cropSw() + " / " + benchmark.cropEn());
        res.put("benchmarkMarket", benchmark.marketName() + " (" + benchmark.region() + ")");
        res.put("standardUnitKg", standardKg);
        res.put("benchmarkPricePerUnitTzs", benchmark.wholesalePriceTzs());
        res.put("benchmarkPricePerKgTzs", benchmark.pricePerKgTzs());
        res.put("totalHarvestKg", totalHarvestKg);
        res.put("trueLegalBagCount", Math.round(trueStandardUnits * 10.0) / 10.0);
        res.put("totalStolenKgByLumbesa", totalStolenKg);
        res.put("stolenEquivalentBags", Math.round(stolenEquivalentBags * 10.0) / 10.0);
        res.put("stolenLumbesaValueTzs", stolenLumbesaValueAtMarketTzs);
        res.put("dalaliTotalPayoutTzs", dalaliGrossTzs);
        res.put("effectiveDalaliPerKgTzs", effectiveDalaliPerKg);
        res.put("benchmarkNetAfterTransportTzs", benchmarkNetTzs);
        res.put("extraProfitLegalSaleTzs", extraGainOverDalaliTzs);
        res.put("storableInPicsBags", storable);
        res.put("picsBagsNeeded", picsBagsNeeded);
        res.put("picsInvestmentTzs", picsCostTzs);
        res.put("projected6WeekStorageNetTzs", projected6WeekNetTzs);
        res.put("extraProfitWithPicsStorageTzs", storageExtraGainOverDalaliTzs);
        res.put("verdictSw", verdictSw);
        res.put("verdictEn", verdictEn);
        res.put("storageTipSw", benchmark.storageTipSw());
        res.put("storageTipEn", benchmark.storageTipEn());
        return res;
    }

    private int parseInt(Object val, int fallback) {
        if (val == null) return fallback;
        try {
            return (int) Math.round(Double.parseDouble(String.valueOf(val)));
        } catch (Exception e) {
            return fallback;
        }
    }
}
