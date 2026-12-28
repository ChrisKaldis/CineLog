package com.chris.kaldis.cinelog.tmdb;

public final class TmdbException extends RuntimeException {

    private TmdbException(String message, Throwable cause) {
        super(message, cause);
    }

    static TmdbException missingCredentials() {
        return new TmdbException(
                "TMDB lookup is unavailable because TMDB_ACCESS_TOKEN is not configured.", null);
    }

    static TmdbException invalidCredentials(Throwable cause) {
        return new TmdbException(
                "TMDB rejected the configured access token. Check that TMDB_ACCESS_TOKEN is valid.", cause);
    }

    static TmdbException rateLimited(Throwable cause) {
        return new TmdbException("TMDB is receiving too many requests. Please try again shortly.", cause);
    }

    static TmdbException serviceUnavailable(Throwable cause) {
        return new TmdbException("TMDB is temporarily unavailable. Please try again shortly.", cause);
    }

    static TmdbException timedOut(Throwable cause) {
        return new TmdbException("TMDB took too long to respond. Please try again.", cause);
    }

    static TmdbException unavailable(Throwable cause) {
        return new TmdbException("Could not reach TMDB. Please try again.", cause);
    }

    static TmdbException unexpectedResponse() {
        return unexpectedResponse(null);
    }

    static TmdbException unexpectedResponse(Throwable cause) {
        return new TmdbException("TMDB returned an unexpected response. Please try again.", cause);
    }
}
