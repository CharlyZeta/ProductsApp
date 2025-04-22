package ar.com.dual.ProductsApp.Exceptions;

public class SyncFailedException extends RuntimeException {
    public SyncFailedException(String message) {
        super(message);
    }
}
