package com.example.cms.vo;

/**
 * 看板概览卡片数据。所有计数均排除逻辑删除数据。
 */
public class DashboardOverviewVO {

    private long totalArticles;
    private long publishedArticles;
    private long pendingArticles;
    private long draftArticles;
    private long offlineArticles;
    private long rejectedArticles;

    private long totalComments;
    private long pendingComments;

    private long totalUsers;
    private long enabledUsers;

    private long totalCategories;
    private long totalTags;
    private long totalAttachments;

    private long todayArticles;
    private long todayComments;
    private long todayUsers;

    private long totalViews;
    private long totalCommentCount;

    public long getTotalArticles() {
        return totalArticles;
    }

    public void setTotalArticles(long totalArticles) {
        this.totalArticles = totalArticles;
    }

    public long getPublishedArticles() {
        return publishedArticles;
    }

    public void setPublishedArticles(long publishedArticles) {
        this.publishedArticles = publishedArticles;
    }

    public long getPendingArticles() {
        return pendingArticles;
    }

    public void setPendingArticles(long pendingArticles) {
        this.pendingArticles = pendingArticles;
    }

    public long getDraftArticles() {
        return draftArticles;
    }

    public void setDraftArticles(long draftArticles) {
        this.draftArticles = draftArticles;
    }

    public long getOfflineArticles() {
        return offlineArticles;
    }

    public void setOfflineArticles(long offlineArticles) {
        this.offlineArticles = offlineArticles;
    }

    public long getRejectedArticles() {
        return rejectedArticles;
    }

    public void setRejectedArticles(long rejectedArticles) {
        this.rejectedArticles = rejectedArticles;
    }

    public long getTotalComments() {
        return totalComments;
    }

    public void setTotalComments(long totalComments) {
        this.totalComments = totalComments;
    }

    public long getPendingComments() {
        return pendingComments;
    }

    public void setPendingComments(long pendingComments) {
        this.pendingComments = pendingComments;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getEnabledUsers() {
        return enabledUsers;
    }

    public void setEnabledUsers(long enabledUsers) {
        this.enabledUsers = enabledUsers;
    }

    public long getTotalCategories() {
        return totalCategories;
    }

    public void setTotalCategories(long totalCategories) {
        this.totalCategories = totalCategories;
    }

    public long getTotalTags() {
        return totalTags;
    }

    public void setTotalTags(long totalTags) {
        this.totalTags = totalTags;
    }

    public long getTotalAttachments() {
        return totalAttachments;
    }

    public void setTotalAttachments(long totalAttachments) {
        this.totalAttachments = totalAttachments;
    }

    public long getTodayArticles() {
        return todayArticles;
    }

    public void setTodayArticles(long todayArticles) {
        this.todayArticles = todayArticles;
    }

    public long getTodayComments() {
        return todayComments;
    }

    public void setTodayComments(long todayComments) {
        this.todayComments = todayComments;
    }

    public long getTodayUsers() {
        return todayUsers;
    }

    public void setTodayUsers(long todayUsers) {
        this.todayUsers = todayUsers;
    }

    public long getTotalViews() {
        return totalViews;
    }

    public void setTotalViews(long totalViews) {
        this.totalViews = totalViews;
    }

    public long getTotalCommentCount() {
        return totalCommentCount;
    }

    public void setTotalCommentCount(long totalCommentCount) {
        this.totalCommentCount = totalCommentCount;
    }
}
