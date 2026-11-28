package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.AttachmentQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.vo.AttachmentFile;
import com.example.cms.vo.AttachmentVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 附件服务：上传、下载、删除与按文章查询。
 */
public interface AttachmentService {

    /** 附件分页，支持按文章与关键字筛选。 */
    PageResult<AttachmentVO> page(AttachmentQueryDTO query);

    /** 上传附件，校验类型白名单与大小上限，UUID 落盘，返回主键。 */
    Long upload(MultipartFile file, Long articleId, LoginUser current);

    /** 准备下载：校验记录与磁盘文件，下载计数 +1。 */
    AttachmentFile prepareDownload(Long id);

    /** 逻辑删除附件并尽量删除磁盘文件。 */
    void delete(Long id, LoginUser current);
}
