package com.khalil.kilimosmart.features.farmplot;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Single Responsibility: builds acreage-calibrated Tanzanian crop season task schedules.
 */
@Component
public class CropCalendarGenerator {

    public List<CalendarTask> buildTasks(FarmPlot plot) {
        LocalDate base = plot.getPlantingDate() != null ? plot.getPlantingDate() : LocalDate.now();
        double acres = plot.getSizeAcres() != null && plot.getSizeAcres() > 0 ? plot.getSizeAcres() : 1.0;
        String crop = plot.getPrimaryCrop() != null ? plot.getPrimaryCrop().trim().toLowerCase() : "maize";
        boolean acidic = plot.getEstimatedPh() != null && plot.getEstimatedPh() <= 5.5;

        List<CalendarTask> tasks = new ArrayList<>();

        if (crop.contains("tomato") || crop.contains("nyanya")) {
            int seedGrams = (int) Math.round(100 * acres);
            int basalKg = (int) Math.round(50 * acres);
            int topDressKg = (int) Math.round(50 * acres);
            tasks.add(makeTask(plot, 1, "LAND_PREP", base.minusDays(7),
                    "Maandalizi ya Kitalu & Matuta ya Nyanya", "Nursery & Raised Bed Preparation",
                    "Tengeneza matuta yaliyoinuka sm 20 kuzuia maji kutuama na changanya samadi iliyooza vizuri.",
                    "Prepare 20cm raised beds for drainage and incorporate well-decomposed farmyard manure.",
                    String.format(Locale.US, "Mbegu bora (TOSCI): ~%dg | Samadi: tani %.1f", seedGrams, 2.0 * acres)));
            tasks.add(makeTask(plot, 2, "PLANTING", base,
                    "Kupandikiza Miche Shambani (Nafasi sm 60 x 45)", "Transplanting Seedlings (60 x 45 cm)",
                    "Pandikiza jioni wakati jua limepoa. Tumia mbolea ya kupandia (YaraMila Winner / NPK / Minjingu).",
                    "Transplant late afternoon to avoid shock with basal phosphorus/NPK fertilizer.",
                    String.format(Locale.US, "Mbolea ya kupandia: %d kg kwa ekari %.1f", basalKg, acres)));
            tasks.add(makeTask(plot, 3, "SPRAY_SCOUT", base.plusDays(14),
                    "Ukaguzi wa Kantangaze (Tuta absoluta) & Bakajani", "Scout for Tuta absoluta & Early Blight",
                    "Weka mitego ya feromoni na kagua chini ya majani. USIPULIZE dawa kama Weather Guard inaonyesha RED!",
                    "Set pheromone traps and inspect lower leaves. Check Safe-to-Spray Guard before applying TPRI-approved fungicide.",
                    "Kipimo cha bomba (20L): Fuata lebo ya TPRI; kagua hali ya mvua kwanza"));
            tasks.add(makeTask(plot, 4, "FERTILIZER", base.plusDays(28),
                    "Mbolea ya Kukuzia & Kuweka Miti (Staking)", "Top-Dressing (CAN) & Staking",
                    "Weka CAN kuzunguka shina sm 10 kutoka kwenye mmea wakati udongo una unyevu na funga miche kwenye miti.",
                    "Side-dress CAN 10cm from stem in moist soil and stake plants off wet soil to cut fungal rot by 50%.",
                    String.format(Locale.US, "CAN / NPK ya kukuzia: %d kg kwa ekari %.1f", topDressKg, acres)));
            tasks.add(makeTask(plot, 5, "HARVEST", base.plusDays(75),
                    "Mavuno, Kupanga Madaraja & Kuepuka Hasara", "Harvesting, Crate Grading & Market Check",
                    "Chuma asubuhi, panga kwenye kreti ngumu (epuka tenga zinazoponda nyanya), na linganisha bei za Mabibo/Kilombero.",
                    "Harvest early morning into rigid plastic crates to prevent 35% bruising loss and compare Mabibo/Kilombero prices.",
                    "Tumia kreti za plastiki; zingatia siku za kusubiri baada ya dawa (PHI)"));
        } else {
            int seedKg = (int) Math.round(10 * acres);
            int basalKg = (int) Math.round(50 * acres);
            int topDressKg = (int) Math.round(50 * acres);
            int picsBags = Math.max(2, (int) Math.round(15 * acres));
            String basalFert = acidic ? "Minjingu Mazao / NPK (Epuka DAP kavu kwenye asidi)" : "DAP au Minjingu Mazao";
            String topFert = acidic ? "CAN (Inalinda pH ya udongo)" : "CAN au Urea";
            String intercropNoteSw = (plot.getIntercrop() != null && !plot.getIntercrop().isBlank())
                    ? " + Mseto wa " + plot.getIntercrop() + " katikati ya mistari kuongeza Naitrojeni." : "";
            String intercropNoteEn = (plot.getIntercrop() != null && !plot.getIntercrop().isBlank())
                    ? " + Intercrop " + plot.getIntercrop() + " between rows for nitrogen fixation." : "";

            tasks.add(makeTask(plot, 1, "LAND_PREP", base.minusDays(5),
                    "Maandalizi ya Shamba & Uhakiki wa Mbegu (TOSCI)", "Land Prep & TOSCI Seed Verification",
                    (acidic ? "Weka Chokaa ya Kilimo (Lime) kupunguza tindikali. " : "") + "Hakikisha lebo ya TOSCI kwenye mfuko wa mbegu kabla ya kupanda!",
                    (acidic ? "Apply agricultural lime to buffer soil acidity. " : "") + "Verify official TOSCI seed tag before opening seed packets!",
                    String.format(Locale.US, "Mbegu bora: ~%d kg kwa ekari %.1f", seedKg, acres)));
            tasks.add(makeTask(plot, 2, "PLANTING", base,
                    "Kupanda kwa Nafasi (sm 75 x 25-30) & Mbolea ya Kupandia", "Precision Planting (75 x 25-30 cm) & Basal Fertilizer",
                    "Panda tu baada ya Kizuizi cha Mvua za Rasharasha kuonyesha GREEN. Funika mbolea kwa udongo kidogo kabla ya kuweka mbegu." + intercropNoteSw,
                    "Plant once Masika/Vuli Rain Guard confirms reliable moisture. Cover basal fertilizer lightly with soil so it never burns the seed." + intercropNoteEn,
                    String.format(Locale.US, "%s: %d kg (kifuniko 1 cha soda kwa shimo)", basalFert, basalKg)));
            tasks.add(makeTask(plot, 3, "WEEDING", base.plusDays(18),
                    "Palizi ya Kwanza & Ukaguzi wa Viwavijeshi (Fall Armyworm)", "First Weeding & Early Fall Armyworm Scouting",
                    "Magugu yakichelewa wiki 3 hupunguza mavuno kwa 30%. Kagua katikati ya majani machanga kuona unga wa mbao au matundu.",
                    "Early weeding prevents 30% yield loss. Inspect inner whorls for window-pane feeding or frass from Fall Armyworm.",
                    "Ukiona dalili, piga picha kwenye Daktari wa Mazao AI mara moja"));
            tasks.add(makeTask(plot, 4, "FERTILIZER", base.plusDays(32),
                    "Mbolea ya Kukuzia (Top-Dressing — Goti la Mmea)", "Knee-High Top-Dressing Fertilizer",
                    "Weka mbolea sm 5-10 pembeni ya shina na ifukie wakati udongo una unyevu. Mfumo utasogeza tarehe kiotomatiki kama ni ukame au mvua kubwa!",
                    "Apply 5-10cm from stem and cover in moist soil. KilimoSmart auto-shifts this task if heavy rain or severe dry spell is forecast!",
                    String.format(Locale.US, "%s: %d kg kwa ekari %.1f", topFert, topDressKg, acres)));
            tasks.add(makeTask(plot, 5, "HARVEST", base.plusDays(105),
                    "Kuvuna, Kukausha (<13.5%) & Mifuko ya PICS (Kuzuia Lumbesa)", "Harvest, Dry (<13.5% Moisture) & PICS Bag Storage",
                    "Kausha kwenye turubai (sio chini kwenye udongo kuepuka Sumukuvu/Aflatoxin). Hifadhi kwenye mifuko isiyopitisha hewa ya PICS na kataa Lumbesa!",
                    "Dry on tarpaulins to prevent Aflatoxin, store in airtight PICS bags against Larger Grain Borer (Dumuzi), and check Kibaigwa prices before selling!",
                    String.format(Locale.US, "Andaa ~%d mifuko ya PICS (kilo 100 halali, si Lumbesa!)", picsBags)));
        }

        return tasks;
    }

    private CalendarTask makeTask(FarmPlot plot, int order, String type, LocalDate date,
                                  String titleSw, String titleEn, String descSw, String descEn, String dosage) {
        CalendarTask t = new CalendarTask();
        t.setFarmPlot(plot);
        t.setStageOrder(order);
        t.setTaskType(type);
        t.setScheduledDate(date);
        t.setTitleSw(titleSw);
        t.setTitleEn(titleEn);
        t.setDescriptionSw(descSw);
        t.setDescriptionEn(descEn);
        t.setDosageSummary(dosage);
        t.setCompleted(false);
        t.setWeatherShifted(false);
        return t;
    }
}
