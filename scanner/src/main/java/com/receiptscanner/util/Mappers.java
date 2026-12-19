package com.receiptscanner.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Creates the Jackson mappers used to convert objects to JSON and XML,
 * all configured the same way:
 * <ul>
 * <li>dates written as "2026-11-08" instead of a list of numbers</li>
 * <li>indented output, easy to read and to show in the report</li>
 * <li>unknown fields ignored when reading, so an older file still loads</li>
 * </ul>
 */
public final class Mappers {

    private Mappers() {
        // utility class, no instances
    }

    /**
     * Creates a mapper for JSON.
     *
     * @return a configured JSON mapper
     */
    public static ObjectMapper json() {
        return configure(new ObjectMapper());
    }

    /**
     * Creates a mapper for XML.
     *
     * @return a configured XML mapper
     */
    public static XmlMapper xml() {
        XmlMapper mapper = new XmlMapper();
        configure(mapper);
        return mapper;
    }

    /**
     * Applies the common settings to a mapper.
     *
     * @param <M>    the type of mapper (JSON or XML)
     * @param mapper the mapper to configure
     * @return the same mapper, configured
     */
    private static <M extends ObjectMapper> M configure(M mapper) {
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }
}
