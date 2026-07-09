package com.athoyinls.common.api;

import java.util.List;

public record ErrorData(
        List<FieldError> fieldErrors
) {
}

