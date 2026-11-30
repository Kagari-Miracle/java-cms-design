package com.example.cms.service;

import com.example.cms.vo.ApiDocPageVO;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 接口文档服务：页面清单与 OpenAPI 文档生成。
 */
public interface ApiDocService {

    /** 按模块分组的接口清单。 */
    ApiDocPageVO page();

    /** OpenAPI 3.0.3 文档树。 */
    ObjectNode openApi();
}
