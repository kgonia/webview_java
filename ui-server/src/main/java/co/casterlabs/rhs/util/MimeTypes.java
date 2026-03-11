package co.casterlabs.rhs.util;

import java.io.File;
import java.net.URLConnection;

public class MimeTypes {
    public static String getMimeForType(String type) {
        if (type == null || type.isBlank()) {
            return "application/octet-stream";
        }

        String mime = URLConnection.guessContentTypeFromName("file." + type);
        return mime == null ? "application/octet-stream" : mime;
    }

    public static String getMimeForFile(File file) {
        if (file == null) {
            return "application/octet-stream";
        }

        String mime = URLConnection.guessContentTypeFromName(file.getName());
        return mime == null ? "application/octet-stream" : mime;
    }
}

