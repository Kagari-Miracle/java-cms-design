package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.dto.AttachmentQueryDTO;
import com.example.cms.entity.SysAttachment;
import com.example.cms.vo.AttachmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 附件持久层。文件本身存磁盘，表只保存元数据与相对路径。
 */
@Mapper
public interface SysAttachmentMapper extends BaseMapper<SysAttachment> {

    /** 附件分页，联表带出文章标题与上传人昵称。 */
    IPage<AttachmentVO> selectAttachmentPage(Page<AttachmentVO> page,
                                             @Param("query") AttachmentQueryDTO query);

    /** 下载计数 +1。 */
    int increaseDownloadCount(@Param("id") Long id);

    /** 逻辑删除附件元数据。 */
    int logicDelete(@Param("id") Long id);
}
