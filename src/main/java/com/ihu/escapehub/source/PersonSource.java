package com.ihu.escapehub.source;

import java.util.List;

public interface PersonSource {

    List<PersonInfo> findPerson(String name);
}
