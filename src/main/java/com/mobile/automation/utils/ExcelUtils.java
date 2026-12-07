package com.mobile.automation.utils;

import com.mobile.automation.constants.FrameworkConstants;
import com.mobile.automation.exceptions.FrameworkException;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads test data from Excel ({@code .xlsx} / {@code .xls}) files in {@code src/test/resources/testdata}.
 *
 * <p>Sheet layout: row 1 holds the column names, each following row is one data set.
 * An optional {@code Execute} column controls which rows run (Y/YES = run, anything else = skip;
 * rows without the column always run).</p>
 *
 * <pre>
 * | TestCase | username | password | Execute |
 * | TC01     | user1    | pass1    | Y       |
 * | TC02     | user2    | pass2    | N       |   &lt;- skipped
 * </pre>
 */
public final class ExcelUtils {

    /** Utility class: not meant to be instantiated. */
    private ExcelUtils() {
    }

    /**
     * Reads every executable row of a sheet. Cells are returned as the text Excel displays,
     * so numbers and dates keep their formatting (e.g. {@code 00123} stays {@code "00123"}).
     *
     * @param fileName  workbook name inside the testdata folder, e.g. {@code "testdata.xlsx"}
     * @param sheetName sheet to read
     * @return rows as header -> value maps, in sheet order
     * @throws FrameworkException if the file cannot be opened or the sheet does not exist
     */
    public static List<Map<String, String>> getRows(String fileName, String sheetName) {
        File file = new File(FrameworkConstants.TEST_DATA_DIR, fileName);
        DataFormatter formatter = new DataFormatter();
        List<Map<String, String>> rows = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file, null, true)) {
            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new FrameworkException("Sheet '" + sheetName + "' not found in " + file.getName());
            }
            Row header = sheet.getRow(0);
            if (header == null) {
                throw new FrameworkException("Sheet '" + sheetName + "' in " + file.getName() + " has no header row");
            }
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                Map<String, String> data = new LinkedHashMap<>();
                for (int c = 0; c < header.getLastCellNum(); c++) {
                    String column = formatter.formatCellValue(header.getCell(c)).trim();
                    if (!column.isEmpty()) {
                        data.put(column, formatter.formatCellValue(row.getCell(c)).trim());
                    }
                }
                // Formatted-but-empty rows still count in getLastRowNum(); they are not test data
                if (data.values().stream().allMatch(String::isEmpty)) {
                    continue;
                }
                String execute = data.getOrDefault("Execute", "Y");
                if (execute.equalsIgnoreCase("Y") || execute.equalsIgnoreCase("YES")) {
                    rows.add(data);
                }
            }
        } catch (IOException e) {
            throw new FrameworkException("Unable to read " + file.getAbsolutePath(), e);
        }
        return rows;
    }

    /**
     * Reads a sheet in TestNG {@code @DataProvider} format; the test method takes a
     * single {@code Map<String, String>} parameter and runs once per executable row.
     *
     * @param fileName  workbook name inside the testdata folder
     * @param sheetName sheet to read
     * @return one row per invocation
     * @throws FrameworkException if the file or sheet cannot be read
     */
    public static Object[][] asDataProvider(String fileName, String sheetName) {
        return JsonDataReader.toDataProvider(getRows(fileName, sheetName));
    }
}
