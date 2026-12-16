package com.khalil.kilimosmart.features.weather;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Single Responsibility: translates ForecastSnapshot + RegionProfile into Safe-to-Spray, Fertilizer,
 * Masika/Vuli False-Rain, and Micro-Climate Pest Guard advisories.
 */
@Service
public class WeatherGuardService {

    private final TanzaniaRegionCatalog regionCatalog;
    private final WeatherForecastProvider forecastProvider;

    public WeatherGuardService(TanzaniaRegionCatalog regionCatalog,
                               WeatherForecastProvider forecastProvider) {
        this.regionCatalog = regionCatalog;
        this.forecastProvider = forecastProvider;
    }

    public List<TanzaniaRegionCatalog.RegionProfile> getSupportedRegions() {
        return regionCatalog.getAllRegions();
    }

    public TanzaniaRegionCatalog.RegionProfile resolveRegion(String regionName) {
        return regionCatalog.resolve(regionName);
    }

    public Map<String, Object> evaluateWeatherGuard(String regionName, Double customLat, Double customLon) {
        TanzaniaRegionCatalog.RegionProfile profile = regionCatalog.resolve(regionName);
        double lat = customLat != null ? customLat : profile.lat();
        double lon = customLon != null ? customLon : profile.lon();

        WeatherForecastProvider.ForecastSnapshot f = forecastProvider.fetchForecast(lat, lon);

        String sprayStatus;
        String sprayTitleSw;
        String sprayTitleEn;
        String sprayReasonSw;
        String sprayReasonEn;

        if (f.next6hMaxRainProb() >= 55 || f.next6hRainMm() >= 2.5) {
            sprayStatus = "RED";
            sprayTitleSw = "USIPULIZE DAWA SASA (Hatari ya Kuoshwa na Mvua)";
            sprayTitleEn = "DO NOT SPRAY NOW (Rain Wash-Off Risk)";
            sprayReasonSw = String.format("Uwezekano wa mvua ni %d%% ndani ya saa 6 zijazo. Ukipuliza dawa sasa utapoteza pesa zako bure!", (int) f.next6hMaxRainProb());
            sprayReasonEn = String.format("%d%% rain probability in the next 6 hours will wash off foliar pesticides/fungicides and waste money.", (int) f.next6hMaxRainProb());
        } else if (f.currentWindKmh() > 15.0) {
            sprayStatus = "RED";
            sprayTitleSw = "USIPULIZE DAWA SASA (Upepo Mkali " + Math.round(f.currentWindKmh()) + " km/h)";
            sprayTitleEn = "DO NOT SPRAY NOW (High Wind Drift " + Math.round(f.currentWindKmh()) + " km/h)";
            sprayReasonSw = "Upepo mkali utapeperusha dawa nje ya majani na kuleta madhara ya kiafya.";
            sprayReasonEn = "Strong wind causes chemical drift away from target leaves and inhalation hazard.";
        } else if (f.currentTempC() > 30.5 || f.next6hMaxRainProb() >= 35) {
            sprayStatus = "AMBER";
            sprayTitleSw = "TAHADHARI KABLA YA KUPULIZA (Joto/Mawingu)";
            sprayTitleEn = "CAUTION BEFORE SPRAYING";
            sprayReasonSw = "Joto ni " + Math.round(f.currentTempC()) + "°C au kuna uwezekano mdogo wa manyunyu. Puliza asubuhi mapema au jioni.";
            sprayReasonEn = "Temp is " + Math.round(f.currentTempC()) + "°C with moderate shower chance. Prefer early morning (06:30-09:30) or late afternoon.";
        } else {
            sprayStatus = "GREEN";
            sprayTitleSw = "SALAMA KUPULIZA DAWA SASA";
            sprayTitleEn = "SAFE TO SPRAY NOW";
            sprayReasonSw = "Hali ya hewa ni tulivu (Mvua " + (int) f.next6hMaxRainProb() + "%, Upepo " + Math.round(f.currentWindKmh()) + " km/h). Vaa vifaa kinga!";
            sprayReasonEn = "Calm conditions (Rain " + (int) f.next6hMaxRainProb() + "%, Wind " + Math.round(f.currentWindKmh()) + " km/h). Wear protective gear!";
        }

        String fertilizerStatus;
        String fertilizerAdviceSw;
        String fertilizerAdviceEn;
        if (f.next7dTotalRainMm() < 8.0) {
            fertilizerStatus = "RED";
            fertilizerAdviceSw = "USITIE UREA/CAN KWENYE UDONGO MKAVU: Mvua siku 7 zijazo ni chini ya 8mm—mbolea itapotea hewani (volatilization) na kuunguza mizizi.";
            fertilizerAdviceEn = "HOLD TOP-DRESSING: Less than 8mm rain forecast in 7 days—Urea will volatilize without soil moisture unless irrigated.";
        } else if (f.next6hRainMm() > 15.0) {
            fertilizerStatus = "RED";
            fertilizerAdviceSw = "SUBIRI MVUA KUBWA IPITE: Mvua kubwa inakuja leo na itasomba mbolea (leaching).";
            fertilizerAdviceEn = "HOLD FERTILIZER: Heavy downpour imminent; nutrients will leach away.";
        } else {
            fertilizerStatus = "GREEN";
            fertilizerAdviceSw = "WAKATI MZURI WA MBOLEA: Unyevu wa siku 7 (" + Math.round(f.next7dTotalRainMm()) + "mm) unatosha kuyeyusha mbolea vizuri.";
            fertilizerAdviceEn = "GOOD FERTILIZER WINDOW: 7-day moisture (" + Math.round(f.next7dTotalRainMm()) + "mm) supports healthy nutrient uptake.";
        }

        String plantingRainStatus;
        String plantingAdviceSw;
        String plantingAdviceEn;
        if (f.next7dTotalRainMm() >= 25.0 && f.wetDays7d() >= 3) {
            plantingRainStatus = "GREEN";
            plantingAdviceSw = "MVUA ZA KUAMINIKA KUPANDA: Mvua za siku 7 (" + Math.round(f.next7dTotalRainMm()) + "mm ndani ya siku " + f.wetDays7d() + ") zinatosha kuotesha mbegu bila kukauka.";
            plantingAdviceEn = "RELIABLE PLANTING ONSET: " + Math.round(f.next7dTotalRainMm()) + "mm across " + f.wetDays7d() + " wet days provides safe germination moisture.";
        } else if (f.next7dTotalRainMm() >= 10.0) {
            plantingRainStatus = "AMBER";
            plantingAdviceSw = "TAHADHARI YA MVUA ZA RASHARASHA: Mvua bado ni kiasi (" + Math.round(f.next7dTotalRainMm()) + "mm). Subiri udongo uloane sm 15 kabla ya kupanda mbegu ghali za chotara.";
            plantingAdviceEn = "FALSE-RAIN CAUTION: Moderate rainfall (" + Math.round(f.next7dTotalRainMm()) + "mm). Verify top 15cm soil moisture before planting expensive hybrid seed.";
        } else {
            plantingRainStatus = "RED";
            plantingAdviceSw = "USIPANDE BILA UMWAGILIAJI: Kipindi kikavu (" + Math.round(f.next7dTotalRainMm()) + "mm pekee siku 7). Ukipanda sasa mbegu zitakufa kwa jua.";
            plantingAdviceEn = "DRY SPELL — DO NOT DRY-PLANT: Only " + Math.round(f.next7dTotalRainMm()) + "mm over 7 days; rain-fed seeds risk germination failure.";
        }

        String pestAlertSw;
        String pestAlertEn;
        if (f.currentHumidityPct() >= 78 && f.currentTempC() >= 17 && f.currentTempC() <= 26) {
            pestAlertSw = "HATARI KUU YA UKUNGU / BAKAJANI (Late Blight): Unyevu ni " + Math.round(f.currentHumidityPct()) + "%. Kagua chini ya majani ya Nyanya, Viazi na Maharage leo.";
            pestAlertEn = "HIGH FUNGAL BLIGHT RISK: Humidity at " + Math.round(f.currentHumidityPct()) + "%. Scout underside of Tomato, Potato, and Bean leaves today.";
        } else if (f.currentTempC() >= 27 && f.next7dTotalRainMm() < 15) {
            pestAlertSw = "HATARI YA VIWAVIJESHI & KANTANGAZE (Fall Armyworm / Tuta absoluta): Joto na ukavu huongeza kasi ya kuzaliana kwa wadudu. Kagua katikati ya mmea asubuhi.";
            pestAlertEn = "HIGH FALL ARMYWORM & TUTA ABSOLUTA PRESSURE: Warm dry spells accelerate larva hatching. Scout maize whorls & tomato shoots early morning.";
        } else {
            pestAlertSw = "Kagua shamba mara 2 kwa wiki asubuhi kuona dalili za mwanzo za wadudu au upungufu wa virutubisho.";
            pestAlertEn = "Scout plots twice weekly in early morning for early pest or nutrient deficiency signs.";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("region", profile.name());
        result.put("zone", profile.zone());
        result.put("latitude", lat);
        result.put("longitude", lon);
        result.put("liveOpenMeteo", f.liveApi());
        result.put("currentTempC", Math.round(f.currentTempC() * 10.0) / 10.0);
        result.put("currentHumidityPct", (int) Math.round(f.currentHumidityPct()));
        result.put("currentWindKmh", Math.round(f.currentWindKmh() * 10.0) / 10.0);
        result.put("next6hRainProbPct", (int) Math.round(f.next6hMaxRainProb()));
        result.put("next7dRainMm", Math.round(f.next7dTotalRainMm() * 10.0) / 10.0);
        result.put("sprayStatus", sprayStatus);
        result.put("sprayTitleSw", sprayTitleSw);
        result.put("sprayTitleEn", sprayTitleEn);
        result.put("sprayReasonSw", sprayReasonSw);
        result.put("sprayReasonEn", sprayReasonEn);
        result.put("nextGreenWindowSw", f.nextGreenWindowSw());
        result.put("nextGreenWindowEn", f.nextGreenWindowEn());
        result.put("fertilizerStatus", fertilizerStatus);
        result.put("fertilizerAdviceSw", fertilizerAdviceSw);
        result.put("fertilizerAdviceEn", fertilizerAdviceEn);
        result.put("plantingRainStatus", plantingRainStatus);
        result.put("plantingAdviceSw", plantingAdviceSw);
        result.put("plantingAdviceEn", plantingAdviceEn);
        result.put("pestAlertSw", pestAlertSw);
        result.put("pestAlertEn", pestAlertEn);
        result.put("soilProfile", Map.of(
                "soilType", profile.defaultSoil(),
                "estimatedPh", profile.estimatedPh(),
                "adviceSw", profile.soilAdviceSw(),
                "adviceEn", profile.soilAdviceEn(),
                "recommendedVarieties", profile.recommendedVarieties()
        ));
        result.put("dailyOutlook", f.dailyOutlook());
        return result;
    }
}
