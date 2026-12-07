package com.ihu.escapehub.source;

import java.util.List;

public interface BookSource {

    List<BookInfo> searchBooks(String query);
}
