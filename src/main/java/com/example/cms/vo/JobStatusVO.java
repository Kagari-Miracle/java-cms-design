package com.example.cms.vo;

/**
 * 定时任务运行状态。任务定义在代码中，运行指标保存在内存注册表，
 * 容器重启后重新计时。
 */
public class JobStatusVO {

    private String id;
    private String name;
    private String description;
    private String schedule;
    private boolean enabled;
    private boolean running;

    private String lastStartTime;
    private String lastEndTime;
    private long lastDurationMs;
    private String lastResult;
    private String lastResultText;
    private String lastMessage;

    private long runCount;
    private long failCount;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSchedule() {
        return schedule;
    }

    public void setSchedule(String schedule) {
        this.schedule = schedule;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public String getLastStartTime() {
        return lastStartTime;
    }

    public void setLastStartTime(String lastStartTime) {
        this.lastStartTime = lastStartTime;
    }

    public String getLastEndTime() {
        return lastEndTime;
    }

    public void setLastEndTime(String lastEndTime) {
        this.lastEndTime = lastEndTime;
    }

    public long getLastDurationMs() {
        return lastDurationMs;
    }

    public void setLastDurationMs(long lastDurationMs) {
        this.lastDurationMs = lastDurationMs;
    }

    public String getLastResult() {
        return lastResult;
    }

    public void setLastResult(String lastResult) {
        this.lastResult = lastResult;
    }

    public String getLastResultText() {
        return lastResultText;
    }

    public void setLastResultText(String lastResultText) {
        this.lastResultText = lastResultText;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public long getRunCount() {
        return runCount;
    }

    public void setRunCount(long runCount) {
        this.runCount = runCount;
    }

    public long getFailCount() {
        return failCount;
    }

    public void setFailCount(long failCount) {
        this.failCount = failCount;
    }
}
