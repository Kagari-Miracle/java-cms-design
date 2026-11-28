package com.example.cms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.common.BusinessException;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.AttachmentQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysArticle;
import com.example.cms.entity.SysAttachment;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysAttachmentMapper;
import com.example.cms.service.AttachmentService;
import com.example.cms.vo.AttachmentFile;
import com.example.cms.vo.AttachmentVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 附件服务实现。
 * 文件按 yyyy/MM/dd 分目录、以 UUID 命名落盘，数据库只保存相对路径与元数据。
 */
@Service
public class AttachmentServiceImpl implements AttachmentService {

    private static final Logger log = LoggerFactory.getLogger(AttachmentServiceImpl.class);

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_ORIGINAL_NAME_LENGTH = 255;
    private static final DateTimeFormatter DIR_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    /** 上传类型白名单，扩展名统一转小写后比对。 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "zip", "txt");

    private final SysAttachmentMapper attachmentMapper;
    private final SysArticleMapper articleMapper;
    private final Path uploadRoot;

    public AttachmentServiceImpl(SysAttachmentMapper attachmentMapper, SysArticleMapper articleMapper) {
        this.attachmentMapper = attachmentMapper;
        this.articleMapper = articleMapper;
        this.uploadRoot = Paths.get(System.getProperty("cms.upload.dir",
                        System.getProperty("user.home") + File.separator + "cms-uploads"))
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public PageResult<AttachmentVO> page(AttachmentQueryDTO query) {
        if (query == null) {
            query = new AttachmentQueryDTO();
        }
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        query.setKeyword(trimToNull(query.getKeyword()));
        Page<AttachmentVO> page = new Page<>(pageNum, pageSize);
        return PageResult.of(attachmentMapper.selectAttachmentPage(page, query));
    }

    @Override
    @Transactional
    public Long upload(MultipartFile file, Long articleId, LoginUser current) {
        requireLogin(current);
        if (articleId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择附件所属文章");
        }
        SysArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "单个附件不能超过 10MB");
        }

        String originalName = normalizeOriginalName(file.getOriginalFilename());
        String extension = resolveExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "不支持的文件类型，仅允许：" + String.join("/", ALLOWED_EXTENSIONS));
        }

        String dateDir = LocalDate.now().format(DIR_FORMATTER);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        String relativePath = dateDir + "/" + storedName;
        Path target = uploadRoot.resolve(relativePath).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "附件路径不合法");
        }

        try {
            Files.createDirectories(target.getParent());
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            log.error("附件落盘失败：{}", target, ex);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "附件保存失败，请稍后重试");
        }

        SysAttachment attachment = new SysAttachment();
        attachment.setArticleId(articleId);
        attachment.setOriginalName(originalName);
        attachment.setStoredName(storedName);
        attachment.setFilePath(relativePath);
        attachment.setFileSize(file.getSize());
        attachment.setContentType(normalizeContentType(file.getContentType()));
        attachment.setUploaderId(current.getUserId());
        attachment.setDownloadCount(0);
        try {
            attachmentMapper.insert(attachment);
        } catch (RuntimeException ex) {
            deleteQuietly(target);
            throw ex;
        }
        return attachment.getId();
    }

    @Override
    public AttachmentFile prepareDownload(Long id) {
        SysAttachment attachment = requireAttachment(id);
        Path target = resolvePath(attachment);
        if (!Files.exists(target)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "附件文件已丢失，请联系管理员");
        }
        attachmentMapper.increaseDownloadCount(id);
        String contentType = attachment.getContentType() == null
                ? "application/octet-stream" : attachment.getContentType();
        return new AttachmentFile(attachment.getOriginalName(), contentType,
                attachment.getFileSize() == null ? 0L : attachment.getFileSize(), target);
    }

    @Override
    @Transactional
    public void delete(Long id, LoginUser current) {
        requireLogin(current);
        SysAttachment attachment = requireAttachment(id);
        int rows = attachmentMapper.logicDelete(id);
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "附件已被删除或不存在");
        }
        deleteQuietly(resolvePath(attachment));
    }

    private SysAttachment requireAttachment(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "附件 ID 不能为空");
        }
        SysAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "附件不存在");
        }
        return attachment;
    }

    private Path resolvePath(SysAttachment attachment) {
        return uploadRoot.resolve(attachment.getFilePath()).normalize();
    }

    /** 去掉浏览器可能携带的路径，限制长度，避免路径穿越与超长文件名。 */
    private String normalizeOriginalName(String originalFilename) {
        String name = originalFilename == null ? "" : originalFilename.trim();
        name = name.replace("\\", "/");
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件名不能为空");
        }
        if (name.length() > MAX_ORIGINAL_NAME_LENGTH) {
            name = name.substring(name.length() - MAX_ORIGINAL_NAME_LENGTH);
        }
        return name;
    }

    private String resolveExtension(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件缺少扩展名，无法识别类型");
        }
        return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType) {
        String value = trimToNull(contentType);
        if (value == null) {
            return "application/octet-stream";
        }
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("附件磁盘文件删除失败：{}", path, ex);
        }
    }

    private void requireLogin(LoginUser current) {
        if (current == null || current.getUserId() == null) {
            throw new UnauthorizedException();
        }
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }
}
