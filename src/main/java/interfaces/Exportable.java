package interfaces;

/** Something that can be written to a CSV file. */
public interface Exportable {
    String exportToCSV();

    String getExportFileName();
}
