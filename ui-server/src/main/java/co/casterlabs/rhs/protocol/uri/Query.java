package co.casterlabs.rhs.protocol.uri;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Query {
    public static final Query EMPTY = new Query(Collections.emptyMap());

    private final Map<String, String> values;

    public Query(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public Map<String, String> values() {
        return this.values;
    }
}

