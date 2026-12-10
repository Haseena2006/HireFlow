package com.hireflow.web;

import com.hireflow.dto.SearchDtos.SearchResponse;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public SearchResponse search(@AuthenticationPrincipal UserPrincipal actor, @RequestParam String q) {
        return searchService.search(actor, q);
    }
}
