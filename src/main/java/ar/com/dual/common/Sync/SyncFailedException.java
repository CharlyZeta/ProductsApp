package ar.com.dual.common.Sync;


public class SyncFailedException extends RuntimeException {
    public SyncFailedException(String message) {
        super(message);
    }

    public SyncFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
