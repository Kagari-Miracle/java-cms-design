package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.AttachmentQueryDTO;
import com.example.cms.service.AttachmentService;
import com.example.cms.vo.AttachmentFile;
import com.example.cms.vo.AttachmentVO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 附件接口：分页查询、multipart 上传、下载与删除。
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping
    @RequirePermission("attachment:query")
    public Result<PageResult<AttachmentVO>> page(AttachmentQueryDTO query) {
        return Result.success(attachmentService.page(query));
    }

    @PostMapping
    @RequirePermission("attachment:upload")
    @LogOperation(module = "附件管理", value = "上传附件")
    public Result<Long> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam("articleId") Long articleId) {
        Long id = attachmentService.upload(file, articleId, PermissionAspect.currentUser());
        return Result.success("上传成功", id);
    }

    @GetMapping("/{id}/download")
    @RequirePermission("attachment:download")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id) {
        AttachmentFile file = attachmentService.prepareDownload(id);
        Resource resource = new FileSystemResource(file.getPath());
        String encodedName = URLEncoder.encode(file.getOriginalName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            mediaType = MediaType.parseMediaType(file.getContentType());
        } catch (RuntimeException ignored) {
            // 数据库中的 MIME 类型异常时回退为二进制流，避免下载直接失败
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(file.getSize())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedName)
                .body(resource);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("attachment:delete")
    @LogOperation(module = "附件管理", value = "删除附件")
    public Result<Void> delete(@PathVariable("id") Long id) {
        attachmentService.delete(id, PermissionAspect.currentUser());
        return Result.success();
    }
}
