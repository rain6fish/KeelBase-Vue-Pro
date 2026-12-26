package cn.iocoder.yudao.module.report.enums;

/**
 * 报表操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 */
public interface LogRecordConstants {

    // ======================= REPORT_GO_VIEW_PROJECT GoView 项目 =======================

    String REPORT_GO_VIEW_PROJECT_TYPE = "报表 GoView 项目";
    String REPORT_GO_VIEW_PROJECT_CREATE_SUB_TYPE = "创建项目";
    String REPORT_GO_VIEW_PROJECT_CREATE_SUCCESS = "创建了 GoView 项目【{{#projectId}}】";
    String REPORT_GO_VIEW_PROJECT_UPDATE_SUB_TYPE = "更新项目";
    String REPORT_GO_VIEW_PROJECT_UPDATE_SUCCESS = "更新了 GoView 项目【{{#updateReqVO.id}}】";
    String REPORT_GO_VIEW_PROJECT_DELETE_SUB_TYPE = "删除 GoView 项目";
    String REPORT_GO_VIEW_PROJECT_DELETE_SUCCESS = "删除了 GoView 项目【{{#id}}】";

}
