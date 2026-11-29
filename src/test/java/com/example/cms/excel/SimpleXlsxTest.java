package com.example.cms.excel;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleXlsxTest {

    @Test
    void columnNameShouldSupportBeyondZ() {
        assertEquals("A", SimpleXlsxWriter.columnName(0));
        assertEquals("Z", SimpleXlsxWriter.columnName(25));
        assertEquals("AA", SimpleXlsxWriter.columnName(26));
        assertEquals("AB", SimpleXlsxWriter.columnName(27));
        assertEquals("BA", SimpleXlsxWriter.columnName(52));
    }

    @Test
    void columnIndexShouldParseCellReference() {
        assertEquals(0, SimpleXlsxReader.columnIndex("A1", 99));
        assertEquals(27, SimpleXlsxReader.columnIndex("AB12", 99));
        assertEquals(99, SimpleXlsxReader.columnIndex("", 99));
    }

    @Test
    void writtenWorkbookShouldBeReadable() {
        List<String> headers = Arrays.asList("ID", "标题", "正文");
        List<List<Object>> rows = Arrays.asList(
                Arrays.asList(1, "第一篇", "包含 <标签> & 引号\" 与\n换行"),
                Arrays.asList(2, "第二篇", "普通内容")
        );

        byte[] content = SimpleXlsxWriter.write("文章", headers, rows);
        assertTrue(content.length > 0);

        List<List<String>> read = SimpleXlsxReader.read(new ByteArrayInputStream(content));
        assertEquals(3, read.size());
        assertEquals(Arrays.asList("ID", "标题", "正文"), read.get(0));
        assertEquals("1", read.get(1).get(0));
        assertEquals("第一篇", read.get(1).get(1));
        assertTrue(read.get(1).get(2).contains("<标签> & 引号\""));
        assertEquals("第二篇", read.get(2).get(1));
        assertFalse(read.get(2).isEmpty());
    }

    @Test
    void emptyWorkbookShouldStillContainHeaderRow() {
        byte[] content = SimpleXlsxWriter.write("导入模板",
                Arrays.asList("标题", "摘要", "正文", "分类ID"),
                List.of());

        List<List<String>> read = SimpleXlsxReader.read(new ByteArrayInputStream(content));
        assertEquals(1, read.size());
        assertEquals("分类ID", read.get(0).get(3));
    }
}
