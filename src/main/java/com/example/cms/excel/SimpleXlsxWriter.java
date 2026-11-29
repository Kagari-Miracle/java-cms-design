package com.example.cms.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 极简 XLSX 写出器。
 * <p>
 * 课程约束不引入 Spring Boot，也不额外增加 Apache POI 依赖，
 * 这里直接按 Office Open XML 规范拼装必要部件（Content Types、关系、工作簿、工作表、样式），
 * 生成 Excel 2007+ 可直接打开的单工作表文件。
 * <p>
 * 仅支持字符串与数字两类单元格：导出场景足够，且避免公式注入风险。
 */
public final class SimpleXlsxWriter {

    private static final int MAX_CELL_LENGTH = 32767;
    private static final int MAX_COLUMN_WIDTH = 50;

    private SimpleXlsxWriter() {
    }

    /**
     * 生成 xlsx 字节数组。
     *
     * @param sheetName 工作表名称，超过 31 字符会被截断
     * @param headers   表头
     * @param rows      数据行，null 单元格按空字符串处理
     */
    public static byte[] write(String sheetName, List<String> headers, List<List<Object>> rows) {
        List<List<Object>> dataRows = rows == null ? List.of() : rows;
        int columnCount = headers == null ? 0 : headers.size();
        int rowCount = dataRows.size() + 1;

        StringBuilder sheet = new StringBuilder(4096);
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sheet.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sheet.append("<dimension ref=\"A1:").append(columnName(Math.max(0, columnCount - 1)))
                .append(Math.max(1, rowCount)).append("\"/>");
        sheet.append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" ")
                .append("activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>");
        sheet.append("<sheetFormatPr defaultRowHeight=\"16\"/>");
        sheet.append("<cols>");
        for (int i = 0; i < columnCount; i++) {
            sheet.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                    .append("\" width=\"").append(columnWidth(headers, dataRows, i))
                    .append("\" customWidth=\"1\"/>");
        }
        sheet.append("</cols><sheetData>");

        sheet.append("<row r=\"1\" ht=\"20\" customHeight=\"1\">");
        for (int i = 0; i < columnCount; i++) {
            sheet.append(cell(i, 1, headers.get(i), 1));
        }
        sheet.append("</row>");

        for (int rowIndex = 0; rowIndex < dataRows.size(); rowIndex++) {
            List<Object> row = dataRows.get(rowIndex);
            int excelRow = rowIndex + 2;
            sheet.append("<row r=\"").append(excelRow).append("\">");
            for (int i = 0; i < columnCount; i++) {
                Object value = row != null && i < row.size() ? row.get(i) : null;
                sheet.append(cell(i, excelRow, value, 0));
            }
            sheet.append("</row>");
        }
        sheet.append("</sheetData></worksheet>");

        String safeSheetName = safeSheetName(sheetName);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(out)) {
            put(zip, "[Content_Types].xml", contentTypes());
            put(zip, "_rels/.rels", rootRelations());
            put(zip, "xl/workbook.xml", workbook(safeSheetName));
            put(zip, "xl/_rels/workbook.xml.rels", workbookRelations());
            put(zip, "xl/styles.xml", styles());
            put(zip, "xl/worksheets/sheet1.xml", sheet.toString());
            zip.finish();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("生成 Excel 文件失败：" + ex.getMessage(), ex);
        }
    }

    private static String cell(int columnIndex, int rowNumber, Object value, int styleIndex) {
        String reference = columnName(columnIndex) + rowNumber;
        if (value instanceof Number) {
            return "<c r=\"" + reference + "\" s=\"" + styleIndex + "\"><v>" + value + "</v></c>";
        }
        String text = value == null ? "" : String.valueOf(value);
        if (text.length() > MAX_CELL_LENGTH) {
            text = text.substring(0, MAX_CELL_LENGTH);
        }
        return "<c r=\"" + reference + "\" s=\"" + styleIndex + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"
                + escape(text) + "</t></is></c>";
    }

    private static int columnWidth(List<String> headers, List<List<Object>> rows, int columnIndex) {
        int width = headers != null && columnIndex < headers.size()
                ? textWidth(headers.get(columnIndex)) : 10;
        int scanned = 0;
        for (List<Object> row : rows) {
            if (scanned++ >= 200) {
                break;
            }
            if (row != null && columnIndex < row.size()) {
                width = Math.max(width, textWidth(row.get(columnIndex)));
            }
        }
        return Math.min(MAX_COLUMN_WIDTH, Math.max(10, width));
    }

    private static int textWidth(Object value) {
        if (value == null) {
            return 8;
        }
        String text = String.valueOf(value);
        int length = 0;
        for (int i = 0; i < text.length() && i < 60; i++) {
            // 中文字符按 2 个宽度估算，英文按 1 个
            length += text.charAt(i) > 0x2E80 ? 2 : 1;
        }
        return Math.min(MAX_COLUMN_WIDTH, Math.max(8, length + 2));
    }

    /** 0 -> A，25 -> Z，26 -> AA。 */
    static String columnName(int columnIndex) {
        int value = Math.max(0, columnIndex) + 1;
        StringBuilder name = new StringBuilder();
        while (value > 0) {
            int remainder = (value - 1) % 26;
            name.insert(0, (char) ('A' + remainder));
            value = (value - 1) / 26;
        }
        return name.toString();
    }

    private static String safeSheetName(String sheetName) {
        String name = sheetName == null || sheetName.isBlank() ? "Sheet1" : sheetName.trim();
        name = name.replaceAll("[\\\\/*?:\\[\\]]", "_");
        return name.length() > 31 ? name.substring(0, 31) : name;
    }

    private static String escape(String text) {
        StringBuilder escaped = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&apos;");
                default -> {
                    // XML 1.0 不允许的控制字符直接剔除，避免 Excel 打开时报“文件已损坏”
                    if (ch >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') {
                        escaped.append(ch);
                    }
                }
            }
        }
        return escaped.toString();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String contentTypes() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                + "</Types>";
    }

    private static String rootRelations() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private static String workbook(String sheetName) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"" + escape(sheetName) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private static String workbookRelations() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "</Relationships>";
    }

    private static String styles() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"2\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "</fonts>"
                + "<fills count=\"3\">"
                + "<fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFEEF3FB\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "</fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"2\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyAlignment=\"1\">"
                + "<alignment vertical=\"center\"/></xf>"
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }
}
