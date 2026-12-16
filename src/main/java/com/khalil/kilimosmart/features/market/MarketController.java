package com.khalil.kilimosmart.features.market;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/market/public")
@CrossOrigin(origins = "*")
public class MarketController {

    private final LumbesaProfitCalculatorService marketService;

    public MarketController(LumbesaProfitCalculatorService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/prices")
    public ResponseEntity<List<MarketPriceCatalog.MarketPriceRow>> getPrices(
            @RequestParam(required = false) String crop) {
        return ResponseEntity.ok(marketService.getMarketBoard(crop));
    }

    @PostMapping("/lumbesa-calculator")
    public ResponseEntity<Map<String, Object>> calculateLumbesa(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(marketService.evaluateDeal(body));
    }
}
