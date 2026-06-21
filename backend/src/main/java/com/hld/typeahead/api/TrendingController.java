package com.hld.typeahead.api;

import com.hld.typeahead.suggestion.GlobalTrendingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TrendingController {

    private final GlobalTrendingService trendingService;

    public TrendingController(GlobalTrendingService trendingService) {
        this.trendingService = trendingService;
    }

    @GetMapping("/trending")
    public TrendingResponse trending(@RequestParam(value = "limit", required = false) Integer limit) {
        return TrendingResponse.from(trendingService.trending(limit));
    }
}
