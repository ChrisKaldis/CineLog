package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.tmdb.MovieLookup;
import com.chris.kaldis.cinelog.tmdb.TmdbLookupService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

/** Runs one TMDB lookup at a time per view and keeps UI updates on the UI thread. */
final class TmdbSearchRunner {

    private static final String ERROR_MESSAGE =
            "TMDB is unavailable right now. Please try again.";

    private final TmdbLookupService lookupService;
    private final ExecutorService executor;
    private long generation;

    TmdbSearchRunner(TmdbLookupService lookupService, ExecutorService executor) {
        this.lookupService = lookupService;
        this.executor = executor;
    }

    void search(String title, Integer year, Consumer<List<MovieLookup>> onResults,
                Consumer<String> onError) {
        UI ui = UI.getCurrent();
        if (ui == null) {
            onError.accept(ERROR_MESSAGE);
            return;
        }

        long currentGeneration = ++generation;
        CompletableFuture.supplyAsync(() -> lookupService.findMatches(title, year, 5), executor)
                .whenComplete((matches, failure) -> {
                    try {
                        ui.access(() -> {
                            if (currentGeneration != generation) {
                                return;
                            }
                            if (failure == null) {
                                onResults.accept(matches);
                            } else {
                                onError.accept(ERROR_MESSAGE);
                            }
                        });
                    } catch (UIDetachedException ignored) {
                        // The view may have been detached while the lookup was running.
                    }
                });
    }

    void cancel() {
        generation++;
    }
}
