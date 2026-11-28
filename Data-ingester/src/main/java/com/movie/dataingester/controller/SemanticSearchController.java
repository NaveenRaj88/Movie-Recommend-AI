package com.movie.dataingester.controller;

import com.movie.dataingester.dao.MovieJdbcDao;
import com.movie.dataingester.model.Movie;
import com.movie.dataingester.model.SearchRequestBody;
import com.movie.dataingester.service.NomicTextEmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@Slf4j
@RestController
@RequiredArgsConstructor
public class SemanticSearchController {


    private final NomicTextEmbeddingService nomicTextEmbeddingService;

    private final MovieJdbcDao movieJdbcDao;

    @PostMapping("/semanticSearch")
    public ResponseEntity<List<Movie>>  searchMovies(@RequestBody(required = true) SearchRequestBody semanticSearchRequest){
        log.info("Received the request for semantic search with semantic text {}", semanticSearchRequest.getSearchText());
        float[] searchVector = nomicTextEmbeddingService.createSearchVector(semanticSearchRequest.getSearchText());
        List<Movie> semanticSearchResponses = movieJdbcDao.semanticSearch(searchVector);
        return ResponseEntity.of(Optional.ofNullable(semanticSearchResponses));
    }
}
