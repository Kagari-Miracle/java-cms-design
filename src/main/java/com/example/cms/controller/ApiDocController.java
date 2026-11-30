package com.example.cms.controller;

import com.example.cms.common.Result;
import com.example.cms.service.ApiDocService;
import com.example.cms.vo.ApiDocPageVO;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 接口文档接口。
 * <p>
 * 清单接口登录即可访问；OpenAPI 端点直接输出文档 JSON，供 Apifox
 * 通过 URL 导入，因此不套统一 Result 结构。
 */
@RestController
@RequestMapping("/api/api-docs")
public class ApiDocController {

    private final ApiDocService apiDocService;

    public ApiDocController(ApiDocService apiDocService) {
        this.apiDocService = apiDocService;
    }

    @GetMapping
    public Result<ApiDocPageVO> page() {
        return Result.success(apiDocService.page());
    }

    @GetMapping(value = "/openapi.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ObjectNode> openApi() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cms-openapi.json\"");
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(apiDocService.openApi(), headers, HttpStatus.OK);
    }
}
