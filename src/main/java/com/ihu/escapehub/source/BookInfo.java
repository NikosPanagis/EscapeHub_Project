package com.ihu.escapehub.source;

public record BookInfo(String title, String author, int firstPublishYear) {

    public static final String UNKNOWN_AUTHOR = "Unknown author";
}
