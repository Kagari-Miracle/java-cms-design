package com.example.cms.excel;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 极简 XLSX 读取器：只解析第一个工作表，返回按行组织的字符串矩阵。
 * <p>
 * 兼容 Excel 常见的共享字符串（t="s"）与内联字符串（t="inlineStr"），
 * 数字单元格保留原始文本，由业务层做类型与范围校验。
 * 解析时禁用 DOCTYPE 与外部实体，避免 XXE。
 */
public final class SimpleXlsxReader {

    private static final int MAX_ROWS = 10000;
    private static final int MAX_COLUMNS = 100;
    private static final long MAX_ENTRY_BYTES = 30L * 1024 * 1024;

    private SimpleXlsxReader() {
    }

    /**
     * 读取第一个工作表。
     *
     * @return 行列表，单元格为空时对应空字符串
     */
    public static List<List<String>> read(InputStream inputStream) {
        if (inputStream == null) {
            throw new IllegalArgumentException("Excel 输入流不能为空");
        }
        try {
            Map<String, byte[]> entries = unzip(inputStream);
            List<String> sharedStrings = parseSharedStrings(entries.get("xl/sharedStrings.xml"));
            byte[] sheet = findSheet(entries);
            List<List<String>> rows = parseSheet(sheet, sharedStrings);
            padColumns(rows);
            return rows;
        } catch (IOException ex) {
            throw new IllegalStateException("读取 Excel 文件失败：" + ex.getMessage(), ex);
        }
    }

    private static Map<String, byte[]> unzip(InputStream inputStream) throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        long total = 0L;
        try (ZipInputStream zip = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                int length;
                while ((length = zip.read(buffer)) > 0) {
                    out.write(buffer, 0, length);
                    total += length;
                    if (total > MAX_ENTRY_BYTES) {
                        throw new IOException("文件解压后超过 30MB，已拒绝处理");
                    }
                }
                entries.put(entry.getName(), out.toByteArray());
            }
        }
        return entries;
    }

    private static byte[] findSheet(Map<String, byte[]> entries) throws IOException {
        byte[] direct = entries.get("xl/worksheets/sheet1.xml");
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
            String name = entry.getKey();
            if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")) {
                return entry.getValue();
            }
        }
        throw new IOException("未找到工作表，请确认文件为 .xlsx 格式");
    }

    private static List<String> parseSharedStrings(byte[] content) {
        List<String> strings = new ArrayList<>();
        if (content == null || content.length == 0) {
            return strings;
        }
        Document document = parse(content);
        NodeList items = document.getElementsByTagName("si");
        for (int i = 0; i < items.getLength(); i++) {
            strings.add(textOf((Element) items.item(i)));
        }
        return strings;
    }

    private static List<List<String>> parseSheet(byte[] content, List<String> sharedStrings) {
        Document document = parse(content);
        NodeList rowNodes = document.getElementsByTagName("row");
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < rowNodes.getLength() && rows.size() < MAX_ROWS; i++) {
            Element row = (Element) rowNodes.item(i);
            List<String> values = new ArrayList<>();
            NodeList children = row.getChildNodes();
            int fallbackIndex = 0;
            for (int j = 0; j < children.getLength(); j++) {
                Node node = children.item(j);
                if (!(node instanceof Element cell) || !"c".equals(cell.getTagName())) {
                    continue;
                }
                int columnIndex = columnIndex(cell.getAttribute("r"), fallbackIndex);
                fallbackIndex = columnIndex + 1;
                if (columnIndex >= MAX_COLUMNS) {
                    continue;
                }
                while (values.size() <= columnIndex) {
                    values.add("");
                }
                values.set(columnIndex, cellValue(cell, sharedStrings));
            }
            rows.add(values);
        }
        return rows;
    }

    private static String cellValue(Element cell, List<String> sharedStrings) {
        String type = cell.getAttribute("t");
        if ("inlineStr".equals(type)) {
            return textOf(cell);
        }
        String raw = firstText(cell, "v");
        if ("s".equals(type)) {
            try {
                int index = Integer.parseInt(raw == null ? "" : raw.trim());
                return index >= 0 && index < sharedStrings.size() ? sharedStrings.get(index) : "";
            } catch (NumberFormatException ex) {
                return "";
            }
        }
        if ("b".equals(type)) {
            return "1".equals(raw) ? "TRUE" : "FALSE";
        }
        return raw == null ? "" : raw;
    }

    /** A1 -> 0，AB12 -> 27。引用缺失时使用出现顺序。 */
    static int columnIndex(String reference, int fallback) {
        if (reference == null || reference.isEmpty()) {
            return fallback;
        }
        int index = 0;
        boolean hasLetter = false;
        for (int i = 0; i < reference.length(); i++) {
            char ch = reference.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                hasLetter = true;
                index = index * 26 + (ch - 'A' + 1);
            } else if (ch >= 'a' && ch <= 'z') {
                hasLetter = true;
                index = index * 26 + (ch - 'a' + 1);
            } else {
                break;
            }
        }
        return hasLetter ? index - 1 : fallback;
    }

    /** 读取元素下所有 t 节点，兼容富文本多段拼接。 */
    private static String textOf(Element element) {
        StringBuilder text = new StringBuilder();
        NodeList nodes = element.getElementsByTagName("t");
        for (int i = 0; i < nodes.getLength(); i++) {
            text.append(nodes.item(i).getTextContent());
        }
        return text.toString();
    }

    private static String firstText(Element element, String tagName) {
        NodeList nodes = element.getElementsByTagName(tagName);
        if (nodes.getLength() == 0) {
            return null;
        }
        return nodes.item(0).getTextContent();
    }

    private static Document parse(byte[] content) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new ByteArrayInputStream(content));
        } catch (Exception ex) {
            throw new IllegalStateException("Excel 内容不是有效的 XML：" + ex.getMessage(), ex);
        }
    }

    private static void padColumns(List<List<String>> rows) {
        int max = 0;
        for (List<String> row : rows) {
            max = Math.max(max, row.size());
        }
        for (List<String> row : rows) {
            while (row.size() < max) {
                row.add("");
            }
        }
    }
}
