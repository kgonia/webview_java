package co.casterlabs.rhs;

public interface HttpStatus {
    String description();

    int statusCode();

    default String statusLine() {
        return this.statusCode() + " " + this.description();
    }

    enum StandardHttpStatus implements HttpStatus {
        OK(200, "OK"),
        NOT_FOUND(404, "Not Found"),
        INTERNAL_ERROR(500, "Internal Server Error");

        private final int code;
        private final String description;

        StandardHttpStatus(int code, String description) {
            this.code = code;
            this.description = description;
        }

        @Override
        public String description() {
            return this.description;
        }

        @Override
        public int statusCode() {
            return this.code;
        }
    }
}

