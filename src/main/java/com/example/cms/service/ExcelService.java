package com.example.cms.service;

import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.vo.ExcelFileVO;
import com.example.cms.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * Excel 导入导出服务。
 * <p>
 * 导出复用列表查询条件；导入采用“整批校验 + 整批入库”策略，
 * 任意一行不合法时全部不入库，并返回逐行错误报告。
 */
public interface ExcelService {

    /** 按筛选条件导出文章。 */
    ExcelFileVO exportArticles(ArticleQueryDTO query);

    /** 下载文章导入模板（仅表头）。 */
    ExcelFileVO articleTemplate();

    /** 导入文章，成功时全部以草稿状态归属当前登录人。 */
    ImportResultVO importArticles(MultipartFile file, LoginUser current);

    /** 导出操作日志（logType=1）或登录日志（logType=2）。 */
    ExcelFileVO exportLogs(LogQueryDTO query);
}
