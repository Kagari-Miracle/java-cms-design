package com.example.cms.vo;

/**
 * 接口参数说明：路径变量、查询参数或请求体字段。
 */
public class ApiParameterVO {

    private String name;
    private String location;
    private boolean required;
    private String type;
    private String description;

    public ApiParameterVO() {
    }

    public ApiParameterVO(String name, String location, boolean required, String type, String description) {
        this.name = name;
        this.location = location;
        this.required = required;
        this.type = type;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
