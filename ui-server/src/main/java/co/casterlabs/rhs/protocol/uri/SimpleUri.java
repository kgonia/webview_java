package co.casterlabs.rhs.protocol.uri;

public class SimpleUri {
    public final String host;
    public final String path;
    public final Query query;
    public final String rawPath;

    public SimpleUri(String host, String path, Query query, String rawPath) {
        this.host = host;
        this.path = path;
        this.query = query;
        this.rawPath = rawPath;
    }

    public static SimpleUri from(String host, String pathAndQuery) {
        int idx = pathAndQuery.indexOf('?');
        if (idx == -1) {
            return new SimpleUri(host, pathAndQuery, Query.EMPTY, pathAndQuery);
        }

        return new SimpleUri(host, pathAndQuery.substring(0, idx), Query.EMPTY, pathAndQuery);
    }

    @Override
    public String toString() {
        return this.host + this.rawPath;
    }
}

