package ma.ensa.smartcampus.http;

/** A client-facing error. Only use messages that are safe to return to the caller. */
public final class HttpError extends RuntimeException {
    private final int status;

    public HttpError(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
