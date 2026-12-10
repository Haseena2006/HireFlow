package com.hireflow.service;

import com.hireflow.dto.SearchDtos.SearchResponse;
import com.hireflow.security.UserPrincipal;

public interface SearchService {
    SearchResponse search(UserPrincipal actor, String q);
}
