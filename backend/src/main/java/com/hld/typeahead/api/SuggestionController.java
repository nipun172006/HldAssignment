package com.hld.typeahead.api;

import com.hld.typeahead.suggestion.SuggestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SuggestionController {

    private final SuggestionService suggestionService;

    public SuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping("/suggest")
    public SuggestionResponse suggest(
            @RequestParam("q") String prefix,
            @RequestParam(value = "ranking", defaultValue = "overall") String ranking
    ) {
        return SuggestionResponse.from(suggestionService.suggest(prefix, ranking));
    }
}
