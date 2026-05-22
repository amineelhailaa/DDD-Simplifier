package com.yourname.dddplugin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TemplateRenderResult {
    private final List<String> directories;
    private final Map<String, String> files;

    public TemplateRenderResult(List<String> directories, Map<String, String> files) {
        this.directories = Collections.unmodifiableList(new ArrayList<>(directories));
        this.files = Collections.unmodifiableMap(new LinkedHashMap<>(files));
    }

    public List<String> directories() {
        return directories;
    }

    public Map<String, String> files() {
        return files;
    }
}
