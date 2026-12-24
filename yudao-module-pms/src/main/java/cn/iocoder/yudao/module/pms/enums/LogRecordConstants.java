package cn.iocoder.yudao.module.pms.enums;

/**
 * PMS operate log constants.
 * A single place for audit strings, so services do not carry ad-hoc literals.
 *
 * PMS 操作日志常量。
 * 集中管理审计文案，避免 Service 里散落字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= PMS_KNOWLEDGE_CONTENT_PERMISSION 知识内容协作权限 =======================

    String PMS_KNOWLEDGE_CONTENT_PERMISSION_TYPE = "PMS 知识内容协作权限";
    String PMS_KNOWLEDGE_CONTENT_PERMISSION_UPDATE_SUB_TYPE = "更新知识内容协作权限";
    String PMS_KNOWLEDGE_CONTENT_PERMISSION_UPDATE_SUCCESS = "更新了协作权限【{{#updateReqVO.id}}】：公开={{#updateReqVO.openStatus}}，协作者 {{#updateReqVO.members.size()}} 人";

    // ======================= PMS_KNOWLEDGE_DOCUMENT 知识库文档 =======================

    String PMS_KNOWLEDGE_DOCUMENT_TYPE = "PMS 知识库文档";
    String PMS_KNOWLEDGE_DOCUMENT_CREATE_SUB_TYPE = "创建知识文档";
    String PMS_KNOWLEDGE_DOCUMENT_CREATE_SUCCESS = "在知识库【{{#createReqVO.libraryId}}】创建了文档【{{#createReqVO.title}}】，类型={{#createReqVO.type}}";
    String PMS_KNOWLEDGE_DOCUMENT_UPDATE_SUB_TYPE = "更新知识文档";
    String PMS_KNOWLEDGE_DOCUMENT_UPDATE_SUCCESS = "更新了知识文档【{{#updateReqVO.id}}】，新标题【{{#updateReqVO.title}}】";
    String PMS_KNOWLEDGE_DOCUMENT_DELETE_SUB_TYPE = "删除知识文档";
    String PMS_KNOWLEDGE_DOCUMENT_DELETE_SUCCESS = "将知识文档【{{#id}}】移入回收站";

    // ======================= PMS_KNOWLEDGE_LIBRARY 知识库 =======================

    String PMS_KNOWLEDGE_LIBRARY_TYPE = "PMS 知识库";
    String PMS_KNOWLEDGE_LIBRARY_CREATE_SUB_TYPE = "创建知识库";
    String PMS_KNOWLEDGE_LIBRARY_CREATE_SUCCESS = "创建了知识库【{{#saveReqVO.name}}】，公开={{#saveReqVO.openStatus}}，管理员 {{#adminCount}} 人，成员 {{#memberCount}} 人";
    String PMS_KNOWLEDGE_LIBRARY_UPDATE_SUB_TYPE = "更新知识库";
    String PMS_KNOWLEDGE_LIBRARY_UPDATE_SUCCESS = "更新了知识库【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】，公开={{#saveReqVO.openStatus}}";
    String PMS_KNOWLEDGE_LIBRARY_DELETE_SUB_TYPE = "删除知识库";
    String PMS_KNOWLEDGE_LIBRARY_DELETE_SUCCESS = "将知识库【{{#id}}】移入回收站";

    // ======================= PMS_KNOWLEDGE_FOLDER 知识库文件夹 =======================

    String PMS_KNOWLEDGE_FOLDER_TYPE = "PMS 知识库文件夹";
    String PMS_KNOWLEDGE_FOLDER_CREATE_SUB_TYPE = "创建知识文件夹";
    String PMS_KNOWLEDGE_FOLDER_CREATE_SUCCESS = "在知识库【{{#saveReqVO.libraryId}}】创建了文件夹【{{#saveReqVO.title}}】，父目录【{{#saveReqVO.parentId}}】";
    String PMS_KNOWLEDGE_FOLDER_UPDATE_SUB_TYPE = "更新知识文件夹";
    String PMS_KNOWLEDGE_FOLDER_UPDATE_SUCCESS = "更新了文件夹【{{#saveReqVO.id}}】的标题为【{{#saveReqVO.title}}】";
    String PMS_KNOWLEDGE_FOLDER_DELETE_SUB_TYPE = "删除知识文件夹";
    String PMS_KNOWLEDGE_FOLDER_DELETE_SUCCESS = "将文件夹【{{#id}}】及其内容移入回收站";
    String PMS_KNOWLEDGE_FOLDER_MOVE_SUB_TYPE = "移动知识文件夹";
    String PMS_KNOWLEDGE_FOLDER_MOVE_SUCCESS = "将文件夹【{{#moveReqVO.id}}】移动到知识库【{{#moveReqVO.targetLibraryId}}】的父目录【{{#moveReqVO.targetParentId}}】";

    // ======================= PMS_KNOWLEDGE_LIBRARY_MEMBER 知识库成员 =======================

    String PMS_KNOWLEDGE_LIBRARY_MEMBER_TYPE = "PMS 知识库成员";
    String PMS_KNOWLEDGE_LIBRARY_MEMBER_UPDATE_SUB_TYPE = "更新知识库成员";
    String PMS_KNOWLEDGE_LIBRARY_MEMBER_UPDATE_SUCCESS = "更新了知识库【{{#updateReqVO.libraryId}}】的成员：共 {{#memberCount}} 项，其中管理员 {{#adminCount}} 项";

}
