package com.movie.dataingester.controller;


import com.movie.dataingester.dao.MovieJdbcDao;
import com.movie.dataingester.model.Movie;
import com.movie.dataingester.model.SearchRequestBody;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@RestController
public class HybridSearch {

    private final MovieJdbcDao movieJdbcDao;

    private final SemanticSearchController semanticSearchController;

    @PostMapping("/HybridMovieSearch")
    public ResponseEntity<List<Movie>> getMovieWithHybridSearch(@RequestBody SearchRequestBody requestBody) {

        log.info("received the hybrid search request with text {}", requestBody.getSearchText());
        // fts search
        Map<Long, Movie> ftsMovieMap = movieJdbcDao.fullTextSearch(requestBody.getSearchText());
        //Semantic search
        ResponseEntity<List<Movie>> response = semanticSearchController.searchMovies(requestBody);
        List<Movie> semanticSearchList = response.getBody();

        Map<Long, Double> rrfScores = new HashMap<>();
        AtomicInteger rank = new AtomicInteger(1);
        ftsMovieMap.forEach((k, v) -> {
            double score = 1.0 / (60 + rank.getAndIncrement());
            rrfScores.merge(k, score, Double::sum);
        });
        rank.set(1);
        semanticSearchList.stream().forEach(
                e -> {
                    double score = 1.0 / (60 + rank.getAndIncrement());
                    rrfScores.merge(e.id(), score, Double::sum);
                }
        );

        Map<Long, Double> sortedMap = rrfScores.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(
                        e -> e.getKey(),
                        e -> e.getValue(),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));


        List<Movie> movies = sortedMap.keySet().stream().map(k ->
        {
            Movie movie = getMatchingMovieById(semanticSearchList, k);
            return movie != null ? movie : ftsMovieMap.get(k);
        }).toList();

        return ResponseEntity.of(Optional.of(movies));
    }

    private Movie getMatchingMovieById(List<Movie> movies, Long id) {
        if (movies == null || id == null) {
            return null;
        }
        return movies.stream().filter(m -> id.equals(m.id())).findFirst().orElse(null);
    }
}
