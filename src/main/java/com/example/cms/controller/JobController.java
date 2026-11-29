package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.JobToggleDTO;
import com.example.cms.service.JobTaskService;
import com.example.cms.vo.JobStatusVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 定时任务管理接口：查询、启停、手动触发。
 * 任务定义在代码中，这里不提供新增/删除，避免运行期动态加载类带来的安全风险。
 */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobTaskService jobTaskService;

    public JobController(JobTaskService jobTaskService) {
        this.jobTaskService = jobTaskService;
    }

    @GetMapping
    @RequirePermission("job:query")
    public Result<List<JobStatusVO>> list() {
        return Result.success(jobTaskService.list());
    }

    @PutMapping("/{id}/status")
    @RequirePermission("job:edit")
    @LogOperation(module = "定时任务", value = "启停定时任务")
    public Result<JobStatusVO> toggle(@PathVariable("id") String id,
                                      @Valid @RequestBody JobToggleDTO dto) {
        return Result.success("任务状态已更新", jobTaskService.toggle(id, dto.getEnabled()));
    }

    @PostMapping("/{id}/run")
    @RequirePermission("job:run")
    @LogOperation(module = "定时任务", value = "手动执行定时任务")
    public Result<JobStatusVO> run(@PathVariable("id") String id) {
        return Result.success("任务已执行", jobTaskService.run(id));
    }
}
