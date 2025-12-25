package com.ho.hoecommerce.catalog.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

public final class ProductTagsCodec {
    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();
    private static final TypeReference<List<String>> LIST_STRING = new TypeReference<>() {
    };

    private ProductTagsCodec() {
    }

    public static String encode(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(tags);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static List<String> decode(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(tagsJson, LIST_STRING);
        } catch (Exception ignored) {
            return List.of();
        }
    }
}

