package interfaces;

/** Sesuatu yang dapat ditulis ke file CSV. */
public interface Exportable {
    String exportToCSV();

    String getExportFileName();
}
