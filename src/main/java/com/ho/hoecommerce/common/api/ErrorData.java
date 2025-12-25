package com.ho.hoecommerce.common.api;

import java.util.List;

public record ErrorData(
        List<FieldError> fieldErrors
) {
}

