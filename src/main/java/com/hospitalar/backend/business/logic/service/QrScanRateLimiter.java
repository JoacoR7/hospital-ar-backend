package com.hospitalar.backend.business.logic.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class QrScanRateLimiter {
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int requestsPerMinute;
    private final Clock clock;

    @Autowired
    public QrScanRateLimiter(@Value("${hospital-ar.security.qr-scans-per-minute:30}") int requestsPerMinute) {
        this(requestsPerMinute, Clock.systemUTC());
    }

    QrScanRateLimiter(int requestsPerMinute, Clock clock) {
        this.requestsPerMinute = requestsPerMinute;
        this.clock = clock;
    }

    public void requireAllowed(String subject) {
        Instant now = clock.instant();
        Window window = windows.computeIfAbsent(subject, ignored -> new Window(now.truncatedTo(ChronoUnit.MINUTES)));
        synchronized (window) {
            Instant currentMinute = now.truncatedTo(ChronoUnit.MINUTES);
            if (!window.minute.equals(currentMinute)) { window.minute = currentMinute; window.count = 0; }
            if (++window.count > requestsPerMinute)
                throw new ErrorServiceException(HttpStatus.TOO_MANY_REQUESTS, "QR_SCAN_RATE_LIMIT", "Demasiadas consultas QR; intente nuevamente en un minuto");
        }
    }

    private static final class Window {
        private Instant minute;
        private int count;
        private Window(Instant minute) { this.minute = minute; }
    }
}
