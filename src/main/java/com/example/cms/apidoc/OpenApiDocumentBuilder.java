package com.example.cms.apidoc;

import com.example.cms.vo.ApiEndpointVO;
import com.example.cms.vo.ApiParameterVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 依据接口清单生成 OpenAPI 3.0.3 文档。
 * <p>
 * 不引入 swagger 依赖，直接用 Jackson 组装 JSON，便于 Apifox / Postman
 * 通过 URL 导入后直接调试；统一返回结构与 Cookie 会话鉴权也在文档中声明。
 */
@Component
public class OpenApiDocumentBuilder {

    private static final String TITLE = "CMS 内容管理系统接口文档";
    private static final String VERSION = "1.0.0";
    private static final String RESULT_SCHEMA = "#/components/schemas/Result";

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ObjectNode build(List<ApiEndpointVO> endpoints) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("openapi", "3.0.3");

        ObjectNode info = root.putObject("info");
        info.put("title", TITLE);
        info.put("version", VERSION);
        info.put("description", "基于 Spring 6 + Spring MVC + MyBatis-Plus 的课程设计项目接口。"
                + "所有业务接口统一返回 code / message / data 结构，鉴权使用 Servlet 会话 Cookie。");

        ArrayNode servers = root.putArray("servers");
        ObjectNode server = servers.addObject();
        server.put("url", "http://localhost:8080/cms");
        server.put("description", "本地 Tomcat 10.1（war 上下文 /cms）");

        ArrayNode tags = root.putArray("tags");
        for (String module : modules(endpoints)) {
            ObjectNode tag = tags.addObject();
            tag.put("name", module);
            tag.put("description", module + "相关接口");
        }

        ObjectNode paths = root.putObject("paths");
        for (ApiEndpointVO endpoint : endpoints) {
            appendOperation(paths, endpoint);
        }

        ObjectNode components = root.putObject("components");
        ObjectNode securitySchemes = components.putObject("securitySchemes");
        ObjectNode cookieAuth = securitySchemes.putObject("cookieAuth");
        cookieAuth.put("type", "apiKey");
        cookieAuth.put("in", "cookie");
        cookieAuth.put("name", "JSESSIONID");
        cookieAuth.put("description", "登录成功后由服务端写入的会话 Cookie");

        ObjectNode schemas = components.putObject("schemas");
        ObjectNode result = schemas.putObject("Result");
        result.put("type", "object");
        result.put("description", "统一响应结构");
        ObjectNode properties = result.putObject("properties");
        properties.putObject("code").put("type", "integer").put("format", "int32")
                .put("description", "业务码，200 表示成功");
        properties.putObject("message").put("type", "string").put("description", "提示信息");
        properties.putObject("data").put("nullable", true).put("description", "业务数据，失败时为 null");
        return root;
    }

    private void appendOperation(ObjectNode paths, ApiEndpointVO endpoint) {
        ObjectNode pathItem = paths.has(endpoint.getPath())
                ? (ObjectNode) paths.get(endpoint.getPath())
                : paths.putObject(endpoint.getPath());

        ObjectNode operation = pathItem.putObject(endpoint.getMethod().toLowerCase());
        operation.putArray("tags").add(endpoint.getModule());
        operation.put("summary", endpoint.getName());
        operation.put("description", endpoint.getDescription());
        operation.put("operationId", operationId(endpoint));
        operation.put("x-apifox-folder", endpoint.getModule());
        if (!endpoint.getPermission().isEmpty()) {
            operation.put("x-cms-permission", endpoint.getPermission());
        }

        appendParameters(operation, endpoint);
        appendRequestBody(operation, endpoint);
        appendResponses(operation, endpoint);
    }

    private void appendParameters(ObjectNode operation, ApiEndpointVO endpoint) {
        if (endpoint.getParameters().isEmpty()) {
            return;
        }
        ArrayNode parameters = operation.putArray("parameters");
        for (ApiParameterVO parameter : endpoint.getParameters()) {
            ObjectNode node = parameters.addObject();
            node.put("name", parameter.getName());
            node.put("in", parameter.getLocation());
            node.put("required", parameter.isRequired());
            node.put("description", parameter.getDescription());
            node.putObject("schema").put("type", parameter.getType());
        }
    }

    private void appendRequestBody(ObjectNode operation, ApiEndpointVO endpoint) {
        if (!endpoint.isHasBody()) {
            return;
        }
        ObjectNode requestBody = operation.putObject("requestBody");
        requestBody.put("required", true);
        ObjectNode content = requestBody.putObject("content");

        if (endpoint.isMultipart()) {
            ObjectNode media = content.putObject("multipart/form-data");
            ObjectNode schema = media.putObject("schema");
            schema.put("type", "object");
            ObjectNode properties = schema.putObject("properties");
            ArrayNode required = schema.putArray("required");
            for (String field : endpoint.getRequestExample().split(";")) {
                String[] pair = field.trim().split("=", 2);
                if (pair.length == 0 || pair[0].isEmpty()) {
                    continue;
                }
                String name = pair[0].trim();
                ObjectNode property = properties.putObject(name);
                if ("file".equals(name)) {
                    property.put("type", "string");
                    property.put("format", "binary");
                } else {
                    property.put("type", "string");
                }
                required.add(name);
            }
            return;
        }

        ObjectNode media = content.putObject("application/json");
        ObjectNode schema = media.putObject("schema");
        schema.put("type", "object");
        JsonNode example = parseExample(endpoint.getRequestExample());
        if (example != null) {
            media.set("example", example);
            if (example.isObject()) {
                ObjectNode properties = schema.putObject("properties");
                example.fieldNames().forEachRemaining(name -> {
                    JsonNode value = example.get(name);
                    ObjectNode property = properties.putObject(name);
                    property.put("type", jsonType(value));
                });
            }
        }
    }

    private void appendResponses(ObjectNode operation, ApiEndpointVO endpoint) {
        ObjectNode responses = operation.putObject("responses");
        responses.putObject("200").put("description", "请求成功")
                .putObject("content").putObject("application/json")
                .putObject("schema").put("$ref", RESULT_SCHEMA);
        responses.putObject("400").put("description", "参数校验失败")
                .putObject("content").putObject("application/json")
                .putObject("schema").put("$ref", RESULT_SCHEMA);
        if (!endpoint.isOpen()) {
            responses.putObject("401").put("description", "未登录或会话过期")
                    .putObject("content").putObject("application/json")
                    .putObject("schema").put("$ref", RESULT_SCHEMA);
            responses.putObject("403").put("description", "缺少接口权限")
                    .putObject("content").putObject("application/json")
                    .putObject("schema").put("$ref", RESULT_SCHEMA);
        }

        ArrayNode security = operation.putArray("security");
        if (!endpoint.isOpen()) {
            security.addObject().putArray("cookieAuth");
        }
    }

    private JsonNode parseExample(String example) {
        if (example == null || example.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(example);
        } catch (Exception ex) {
            return objectMapper.getNodeFactory().textNode(example);
        }
    }

    private String jsonType(JsonNode value) {
        if (value == null || value.isNull()) {
            return "string";
        }
        if (value.isBoolean()) {
            return "boolean";
        }
        if (value.isIntegralNumber()) {
            return "integer";
        }
        if (value.isNumber()) {
            return "number";
        }
        if (value.isArray()) {
            return "array";
        }
        if (value.isObject()) {
            return "object";
        }
        return "string";
    }

    private Set<String> modules(List<ApiEndpointVO> endpoints) {
        Set<String> modules = new LinkedHashSet<>();
        endpoints.forEach(endpoint -> modules.add(endpoint.getModule()));
        return modules;
    }

    /** 生成稳定的 operationId，如 GET /api/articles/{id} -> getApiArticlesId。 */
    String operationId(ApiEndpointVO endpoint) {
        StringBuilder builder = new StringBuilder(endpoint.getMethod().toLowerCase());
        for (String part : endpoint.getPath().split("[^A-Za-z0-9]+")) {
            if (part.isEmpty()) {
                continue;
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }
}
