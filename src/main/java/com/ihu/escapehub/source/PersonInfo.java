package com.ihu.escapehub.source;

public record PersonInfo(String wikidataId, String name, String description,
                         Integer birthYear, String birthPlace) {

    public static final String UNKNOWN_PLACE = "Unknown place";
}
