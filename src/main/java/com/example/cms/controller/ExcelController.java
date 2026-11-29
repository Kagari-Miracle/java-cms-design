package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.service.ExcelService;
import com.example.cms.vo.ExcelFileVO;
import com.example.cms.vo.ImportResultVO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Excel 导入导出接口。
 * 导出直接返回文件流，不走统一 Result；导入返回逐行校验结果。
 */
@RestController
@RequestMapping("/api/excel")
public class ExcelController {

    private final ExcelService excelService;

    public ExcelController(ExcelService excelService) {
        this.excelService = excelService;
    }

    @GetMapping("/articles/template")
    @RequirePermission("article:import")
    public ResponseEntity<byte[]> articleTemplate() {
        return download(excelService.articleTemplate());
    }

    @GetMapping("/articles/export")
    @RequirePermission("article:export")
    @LogOperation(module = "文章管理", value = "导出文章 Excel")
    public ResponseEntity<byte[]> exportArticles(ArticleQueryDTO query) {
        return download(excelService.exportArticles(query));
    }

    @PostMapping("/articles/import")
    @RequirePermission("article:import")
    @LogOperation(module = "文章管理", value = "导入文章 Excel")
    public Result<ImportResultVO> importArticles(@RequestParam("file") MultipartFile file) {
        return Result.success(excelService.importArticles(file, PermissionAspect.currentUser()));
    }

    @GetMapping("/logs/operation/export")
    @RequirePermission("log:operation:export")
    @LogOperation(module = "日志中心", value = "导出操作日志")
    public ResponseEntity<byte[]> exportOperationLogs(LogQueryDTO query) {
        query.setLogType(1);
        return download(excelService.exportLogs(query));
    }

    @GetMapping("/logs/login/export")
    @RequirePermission("log:login:export")
    @LogOperation(module = "日志中心", value = "导出登录日志")
    public ResponseEntity<byte[]> exportLoginLogs(LogQueryDTO query) {
        query.setLogType(2);
        return download(excelService.exportLogs(query));
    }

    private ResponseEntity<byte[]> download(ExcelFileVO file) {
        String fileName = URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.getContentType()));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName);
        headers.setContentLength(file.getContent().length);
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(file.getContent(), headers, HttpStatus.OK);
    }
}
