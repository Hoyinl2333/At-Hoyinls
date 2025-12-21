package com.ho.hoecommerce.common.trace;

import org.slf4j.MDC;

public final class TraceIdContext {
    public static final String MDC_KEY = "traceId";
    public static final String HEADER = "X-Trace-Id";

    private TraceIdContext() {
    }

    public static String currentTraceIdOrNull() {
        return MDC.get(MDC_KEY);
    }
}
