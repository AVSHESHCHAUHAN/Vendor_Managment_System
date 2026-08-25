package interfaces;

/**
 * ABSTRACTION:
 * Any service that can produce a summary report implements this.
 * The Main/UI layer only cares that generateReport() exists,
 * not how each service builds its report internally.
 */
public interface Reportable {
    String generateReport();
}
