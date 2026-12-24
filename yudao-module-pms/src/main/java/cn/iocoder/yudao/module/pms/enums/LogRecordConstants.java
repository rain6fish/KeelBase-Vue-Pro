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
    String PMS_KNOWLEDGE_DOCUMENT_MOVE_SUB_TYPE = "移动知识文档";
    String PMS_KNOWLEDGE_DOCUMENT_MOVE_SUCCESS = "将文档【{{#moveReqVO.id}}】移到知识库【{{#moveReqVO.targetLibraryId}}】，目标文件夹【{{#moveReqVO.targetFolderId}}】/父文档【{{#moveReqVO.targetParentId}}】，共移动 {{#movedCount}} 篇";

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
    String PMS_KNOWLEDGE_LIBRARY_MEMBER_EXIT_SUB_TYPE = "退出知识库";
    String PMS_KNOWLEDGE_LIBRARY_MEMBER_EXIT_SUCCESS = "退出了知识库【{{#libraryId}}】";

    // ======================= PMS_PROJECT 项目 =======================

    String PMS_PROJECT_TYPE = "PMS 项目";
    String PMS_PROJECT_CREATE_SUB_TYPE = "创建项目";
    String PMS_PROJECT_CREATE_SUCCESS = "创建了项目【{{#saveReqVO.name}}】，类型={{#saveReqVO.type}}，公开={{#saveReqVO.openStatus}}，成员 {{#memberCount}} 人";
    String PMS_PROJECT_UPDATE_SUB_TYPE = "更新项目";
    String PMS_PROJECT_UPDATE_SUCCESS = "更新了项目【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】，公开={{#saveReqVO.openStatus}}";
    String PMS_PROJECT_ARCHIVE_SUB_TYPE = "归档项目";
    String PMS_PROJECT_ARCHIVE_SUCCESS = "将项目【{{#id}}】归档";
    String PMS_PROJECT_RECYCLE_SUB_TYPE = "回收项目";
    String PMS_PROJECT_RECYCLE_SUCCESS = "将项目【{{#id}}】移入回收站";
    String PMS_PROJECT_RESTORE_SUB_TYPE = "恢复项目";
    String PMS_PROJECT_RESTORE_SUCCESS = "将项目【{{#id}}】恢复为进行中";
    String PMS_PROJECT_DELETE_SUB_TYPE = "删除项目";
    String PMS_PROJECT_DELETE_SUCCESS = "彻底删除项目【{{#id}}】，并级联删除其工作项、迭代、成员、公告与分组关系";

    // ======================= PMS_PROJECT_GROUP 项目分组 =======================

    String PMS_PROJECT_GROUP_TYPE = "PMS 项目分组";
    String PMS_PROJECT_GROUP_CREATE_SUB_TYPE = "创建项目分组";
    String PMS_PROJECT_GROUP_CREATE_SUCCESS = "创建了项目分组【{{#createReqVO.name}}】";
    String PMS_PROJECT_GROUP_UPDATE_SUB_TYPE = "更新项目分组";
    String PMS_PROJECT_GROUP_UPDATE_SUCCESS = "将项目分组【{{#updateReqVO.id}}】重命名为【{{#updateReqVO.name}}】";
    String PMS_PROJECT_GROUP_SORT_SUB_TYPE = "调整项目分组顺序";
    String PMS_PROJECT_GROUP_SORT_SUCCESS = "调整了 {{#groupCount}} 个项目分组的顺序";
    String PMS_PROJECT_GROUP_DELETE_SUB_TYPE = "删除项目分组";
    String PMS_PROJECT_GROUP_DELETE_SUCCESS = "删除了项目分组【{{#id}}】";
    String PMS_PROJECT_GROUP_MOVE_SUB_TYPE = "移动项目到分组";
    String PMS_PROJECT_GROUP_MOVE_SUCCESS = "将项目【{{#moveReqVO.projectId}}】移动到分组【{{#moveReqVO.groupId}}】";

    // ======================= PMS_PROJECT_MEMBER 项目成员 =======================

    String PMS_PROJECT_MEMBER_TYPE = "PMS 项目成员";
    String PMS_PROJECT_MEMBER_UPDATE_SUB_TYPE = "更新项目成员";
    String PMS_PROJECT_MEMBER_UPDATE_SUCCESS = "更新了项目【{{#saveReqVO.projectId}}】的成员：共 {{#memberCount}} 人，其中管理员 {{#adminCount}} 人";
    String PMS_PROJECT_MEMBER_DELETE_SUB_TYPE = "移除项目成员";
    String PMS_PROJECT_MEMBER_DELETE_SUCCESS = "将成员【{{#userId}}】移出项目【{{#projectId}}】";
    String PMS_PROJECT_MEMBER_EXIT_SUB_TYPE = "退出项目";
    String PMS_PROJECT_MEMBER_EXIT_SUCCESS = "退出了项目【{{#projectId}}】";

    // ======================= PMS_PROJECT_TEMPLATE 项目模板 =======================

    String PMS_PROJECT_TEMPLATE_TYPE = "PMS 项目模板";
    String PMS_PROJECT_TEMPLATE_CREATE_SUB_TYPE = "创建项目模板";
    String PMS_PROJECT_TEMPLATE_CREATE_SUCCESS = "创建了项目模板【{{#createReqVO.name}}】，项目类型={{#createReqVO.projectType}}，状态 {{#statusCount}} 个、看板列 {{#boardCount}} 个";
    String PMS_PROJECT_TEMPLATE_UPDATE_SUB_TYPE = "更新项目模板";
    String PMS_PROJECT_TEMPLATE_UPDATE_SUCCESS = "更新了项目模板【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String PMS_PROJECT_TEMPLATE_DELETE_SUB_TYPE = "删除项目模板";
    String PMS_PROJECT_TEMPLATE_DELETE_SUCCESS = "删除了项目模板【{{#id}}】";

    // ======================= PMS_PROJECT_ANNOUNCEMENT 项目公告 =======================

    String PMS_PROJECT_ANNOUNCEMENT_TYPE = "PMS 项目公告";
    String PMS_PROJECT_ANNOUNCEMENT_CREATE_SUB_TYPE = "发布项目公告";
    String PMS_PROJECT_ANNOUNCEMENT_CREATE_SUCCESS = "在项目【{{#saveReqVO.projectId}}】发布了公告【{{#announcementId}}】，附件 {{#fileCount}} 个";
    String PMS_PROJECT_ANNOUNCEMENT_UPDATE_SUB_TYPE = "更新项目公告";
    String PMS_PROJECT_ANNOUNCEMENT_UPDATE_SUCCESS = "更新了项目【{{#saveReqVO.projectId}}】的公告【{{#saveReqVO.id}}】，附件 {{#fileCount}} 个";
    String PMS_PROJECT_ANNOUNCEMENT_DELETE_SUB_TYPE = "删除项目公告";
    String PMS_PROJECT_ANNOUNCEMENT_DELETE_SUCCESS = "删除了项目公告【{{#id}}】";

    // ======================= PMS_ITERATION 迭代 =======================

    String PMS_ITERATION_TYPE = "PMS 迭代";
    String PMS_ITERATION_CREATE_SUB_TYPE = "创建迭代";
    String PMS_ITERATION_CREATE_SUCCESS = "在项目【{{#saveReqVO.projectId}}】创建了迭代【{{#saveReqVO.name}}】";
    String PMS_ITERATION_UPDATE_SUB_TYPE = "更新迭代";
    String PMS_ITERATION_UPDATE_SUCCESS = "更新了迭代【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】";
    String PMS_ITERATION_START_SUB_TYPE = "开始迭代";
    String PMS_ITERATION_START_SUCCESS = "开始了迭代【{{#startReqVO.id}}】";
    String PMS_ITERATION_COMPLETE_SUB_TYPE = "完成迭代";
    String PMS_ITERATION_COMPLETE_SUCCESS = "完成了迭代【{{#id}}】";
    String PMS_ITERATION_DELETE_SUB_TYPE = "删除迭代";
    String PMS_ITERATION_DELETE_SUCCESS = "删除了迭代【{{#id}}】，并解除其工作项的迭代关联";

    // ======================= PMS_WORK_ITEM 工作项 =======================

    String PMS_WORK_ITEM_TYPE = "PMS 工作项";
    String PMS_WORK_ITEM_CREATE_SUB_TYPE = "创建工作项";
    String PMS_WORK_ITEM_CREATE_SUCCESS = "在项目【{{#createReqVO.projectId}}】创建工作项【{{#createReqVO.name}}】（#{{#serialNumber}}），类型={{#createReqVO.type}}";
    String PMS_WORK_ITEM_UPDATE_SUB_TYPE = "更新工作项";
    String PMS_WORK_ITEM_UPDATE_SUCCESS = "更新了工作项【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】，负责人=【{{#saveReqVO.assigneeUserId}}】";
    String PMS_WORK_ITEM_NAME_UPDATE_SUB_TYPE = "更新工作项名称";
    String PMS_WORK_ITEM_NAME_UPDATE_SUCCESS = "将工作项【{{#updateReqVO.id}}】的名称由【{{#oldName}}】改为【{{#updateReqVO.name}}】";
    String PMS_WORK_ITEM_STATUS_UPDATE_SUB_TYPE = "更新工作项状态";
    String PMS_WORK_ITEM_STATUS_UPDATE_SUCCESS = "将工作项【{{#updateReqVO.id}}】的状态由【{{#oldStatusName}}】改为【{{#newStatusName}}】";
    String PMS_WORK_ITEM_ITERATION_UPDATE_SUB_TYPE = "更新工作项迭代";
    String PMS_WORK_ITEM_ITERATION_UPDATE_SUCCESS = "将工作项【{{#updateReqVO.id}}】的迭代由【{{#oldIterationId}}】改为【{{#updateReqVO.iterationId}}】";
    String PMS_WORK_ITEM_SORT_SUB_TYPE = "调整看板工作项顺序";
    String PMS_WORK_ITEM_SORT_SUCCESS = "调整了状态【{{#sortReqVO.statusId}}】下 {{#workItemCount}} 个工作项的顺序";
    String PMS_WORK_ITEM_PLANNING_SORT_SUB_TYPE = "调整待规划工作项顺序";
    String PMS_WORK_ITEM_PLANNING_SORT_SUCCESS = "调整了项目【{{#sortReqVO.projectId}}】的待规划顺序，迭代【{{#sortReqVO.iterationId}}】共 {{#workItemCount}} 项";
    String PMS_WORK_ITEM_ARCHIVE_SUB_TYPE = "归档工作项";
    String PMS_WORK_ITEM_ARCHIVE_SUCCESS = "将工作项【{{#id}}】归档";
    String PMS_WORK_ITEM_RECYCLE_SUB_TYPE = "回收工作项";
    String PMS_WORK_ITEM_RECYCLE_SUCCESS = "将工作项【{{#id}}】移入回收站";
    String PMS_WORK_ITEM_RESTORE_SUB_TYPE = "恢复工作项";
    String PMS_WORK_ITEM_RESTORE_SUCCESS = "将工作项【{{#id}}】恢复为正常";
    String PMS_WORK_ITEM_DELETE_SUB_TYPE = "删除工作项";
    String PMS_WORK_ITEM_DELETE_SUCCESS = "彻底删除工作项【{{#id}}】，并级联删除其评论、工时、动态与参与人关系";
    String PMS_WORK_ITEM_IMPORT_SUB_TYPE = "导入工作项";
    String PMS_WORK_ITEM_IMPORT_SUCCESS = "向项目【{{#projectId}}】导入了 {{#successCount}} 个工作项，失败 {{#failureCount}} 行";

    // ======================= PMS_WORK_ITEM_STATUS 工作项状态 =======================

    String PMS_WORK_ITEM_STATUS_TYPE = "PMS 工作项状态";
    String PMS_WORK_ITEM_STATUS_CREATE_SUB_TYPE = "创建工作项状态";
    String PMS_WORK_ITEM_STATUS_CREATE_SUCCESS = "在项目【{{#createReqVO.projectId}}】创建了状态【{{#createReqVO.name}}】";
    String PMS_WORK_ITEM_STATUS_CONFIG_SUB_TYPE = "更新工作项状态";
    String PMS_WORK_ITEM_STATUS_CONFIG_SUCCESS = "更新了状态【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】，语义状态={{#updateReqVO.statusType}}";
    String PMS_WORK_ITEM_STATUS_DEFAULT_SUB_TYPE = "设置初始状态";
    String PMS_WORK_ITEM_STATUS_DEFAULT_SUCCESS = "将状态【{{#id}}】设为当前工作项类型的初始状态";
    String PMS_WORK_ITEM_STATUS_SORT_SUB_TYPE = "调整工作项状态顺序";
    String PMS_WORK_ITEM_STATUS_SORT_SUCCESS = "调整了 {{#statusCount}} 个工作项状态的顺序";
    String PMS_WORK_ITEM_STATUS_BOARD_SUB_TYPE = "更新看板配置";
    String PMS_WORK_ITEM_STATUS_BOARD_SUCCESS = "更新了项目【{{#saveReqVO.projectId}}】工作项类型 {{#saveReqVO.workItemType}} 的看板配置，共 {{#boardCount}} 列";
    String PMS_WORK_ITEM_STATUS_DELETE_SUB_TYPE = "删除工作项状态";
    String PMS_WORK_ITEM_STATUS_DELETE_SUCCESS = "删除了状态【{{#deleteReqVO.id}}】，迁移 {{#workItemCount}} 个工作项到状态【{{#deleteReqVO.transferStatusId}}】";

    // ======================= PMS_WORK_ITEM_LABEL 工作项标签 =======================

    String PMS_WORK_ITEM_LABEL_TYPE = "PMS 工作项标签";
    String PMS_WORK_ITEM_LABEL_CREATE_SUB_TYPE = "创建工作项标签";
    String PMS_WORK_ITEM_LABEL_CREATE_SUCCESS = "创建了工作项标签【{{#saveReqVO.name}}】";
    String PMS_WORK_ITEM_LABEL_UPDATE_SUB_TYPE = "更新工作项标签";
    String PMS_WORK_ITEM_LABEL_UPDATE_SUCCESS = "更新了工作项标签【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】";
    String PMS_WORK_ITEM_LABEL_DELETE_SUB_TYPE = "删除工作项标签";
    String PMS_WORK_ITEM_LABEL_DELETE_SUCCESS = "删除了工作项标签【{{#id}}】";

    // ======================= PMS_WORK_ITEM_COMMENT 工作项评论 =======================

    String PMS_WORK_ITEM_COMMENT_TYPE = "PMS 工作项评论";
    String PMS_WORK_ITEM_COMMENT_CREATE_SUB_TYPE = "创建工作项评论";
    String PMS_WORK_ITEM_COMMENT_CREATE_SUCCESS = "在工作项【{{#saveReqVO.workItemId}}】发表了评论【{{#commentId}}】，回复主评论【{{#mainId}}】";
    String PMS_WORK_ITEM_COMMENT_UPDATE_SUB_TYPE = "更新工作项评论";
    String PMS_WORK_ITEM_COMMENT_UPDATE_SUCCESS = "更新了工作项评论【{{#saveReqVO.id}}】";
    String PMS_WORK_ITEM_COMMENT_DELETE_SUB_TYPE = "删除工作项评论";
    String PMS_WORK_ITEM_COMMENT_DELETE_SUCCESS = "删除了工作项评论【{{#id}}】，主评论会级联删除其回复";

    // ======================= PMS_WORK_ITEM_WORK_LOG 工作项工时 =======================

    String PMS_WORK_ITEM_WORK_LOG_TYPE = "PMS 工作项工时";
    String PMS_WORK_ITEM_WORK_LOG_CREATE_SUB_TYPE = "登记工作项工时";
    String PMS_WORK_ITEM_WORK_LOG_CREATE_SUCCESS = "在工作项【{{#saveReqVO.workItemId}}】登记了工时 {{#saveReqVO.actualHours}} 小时，剩余 {{#saveReqVO.remainingHours}} 小时";
    String PMS_WORK_ITEM_WORK_LOG_UPDATE_SUB_TYPE = "更新工作项工时";
    String PMS_WORK_ITEM_WORK_LOG_UPDATE_SUCCESS = "更新了工作项【{{#saveReqVO.workItemId}}】的工时记录【{{#saveReqVO.id}}】，实际 {{#saveReqVO.actualHours}} 小时";

    // ======================= PMS_KNOWLEDGE_GROUP 知识库分组 =======================

    String PMS_KNOWLEDGE_GROUP_TYPE = "PMS 知识库分组";
    String PMS_KNOWLEDGE_GROUP_CREATE_SUB_TYPE = "创建知识库分组";
    String PMS_KNOWLEDGE_GROUP_CREATE_SUCCESS = "创建了知识库分组【{{#saveReqVO.name}}】";
    String PMS_KNOWLEDGE_GROUP_UPDATE_SUB_TYPE = "更新知识库分组";
    String PMS_KNOWLEDGE_GROUP_UPDATE_SUCCESS = "将知识库分组【{{#saveReqVO.id}}】重命名为【{{#saveReqVO.name}}】";
    String PMS_KNOWLEDGE_GROUP_SORT_SUB_TYPE = "调整知识库分组顺序";
    String PMS_KNOWLEDGE_GROUP_SORT_SUCCESS = "调整了 {{#groupCount}} 个知识库分组的顺序";
    String PMS_KNOWLEDGE_GROUP_DELETE_SUB_TYPE = "删除知识库分组";
    String PMS_KNOWLEDGE_GROUP_DELETE_SUCCESS = "删除了知识库分组【{{#id}}】";
    String PMS_KNOWLEDGE_GROUP_MOVE_SUB_TYPE = "调整知识库分组归属";
    String PMS_KNOWLEDGE_GROUP_MOVE_SUCCESS = "将知识库【{{#moveReqVO.libraryId}}】移动到分组【{{#targetGroup}}】";

    // ======================= PMS_KNOWLEDGE_DOCUMENT_SHARE 知识文档分享 =======================

    String PMS_KNOWLEDGE_DOCUMENT_SHARE_TYPE = "PMS 知识文档分享";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_OPEN_SUB_TYPE = "开启文档分享";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_OPEN_SUCCESS = "开启了文档【{{#documentId}}】的分享，内部分享成员 {{#shareCount}} 人";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_UPDATE_SUB_TYPE = "更新文档分享成员";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_UPDATE_SUCCESS = "更新了文档【{{#documentId}}】的分享成员，共 {{#shareCount}} 人";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_CLOSE_SUB_TYPE = "关闭文档分享";
    String PMS_KNOWLEDGE_DOCUMENT_SHARE_CLOSE_SUCCESS = "关闭了文档【{{#documentId}}】的分享";

    // ======================= PMS_KNOWLEDGE_DOCUMENT_COMMENT 知识文档评论 =======================

    String PMS_KNOWLEDGE_DOCUMENT_COMMENT_TYPE = "PMS 知识文档评论";
    String PMS_KNOWLEDGE_DOCUMENT_COMMENT_CREATE_SUB_TYPE = "创建文档评论";
    String PMS_KNOWLEDGE_DOCUMENT_COMMENT_CREATE_SUCCESS = "在文档【{{#saveReqVO.documentId}}】发表了评论【{{#commentId}}】，回复主评论【{{#mainId}}】";
    String PMS_KNOWLEDGE_DOCUMENT_COMMENT_DELETE_SUB_TYPE = "删除文档评论";
    String PMS_KNOWLEDGE_DOCUMENT_COMMENT_DELETE_SUCCESS = "删除了文档【{{#documentId}}】下的评论【{{#id}}】，范围={{#deleteScope}}";

    // ======================= PMS_KNOWLEDGE_DOCUMENT_LABEL 知识文档标签 =======================

    String PMS_KNOWLEDGE_DOCUMENT_LABEL_TYPE = "PMS 知识文档标签";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_CREATE_SUB_TYPE = "创建文档标签";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_CREATE_SUCCESS = "创建了文档标签【{{#saveReqVO.name}}】，颜色={{#saveReqVO.color}}";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_UPDATE_SUB_TYPE = "更新文档标签";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_UPDATE_SUCCESS = "更新了文档标签【{{#saveReqVO.id}}】的名称为【{{#saveReqVO.name}}】，颜色={{#saveReqVO.color}}";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_DELETE_SUB_TYPE = "删除文档标签";
    String PMS_KNOWLEDGE_DOCUMENT_LABEL_DELETE_SUCCESS = "删除了文档标签【{{#id}}】";

    // ======================= PMS_KNOWLEDGE_LIBRARY_TEMPLATE 知识库模板 =======================

    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_TYPE = "PMS 知识库模板";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_CREATE_SUB_TYPE = "创建知识库模板";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_CREATE_SUCCESS = "创建了知识库模板【{{#createReqVO.name}}】，含文档 {{#templateDocCount}} 篇";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_UPDATE_SUB_TYPE = "更新知识库模板";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_UPDATE_SUCCESS = "更新了知识库模板【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】，含文档 {{#templateDocCount}} 篇";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_DELETE_SUB_TYPE = "删除知识库模板";
    String PMS_KNOWLEDGE_LIBRARY_TEMPLATE_DELETE_SUCCESS = "删除了知识库模板【{{#id}}】";

    // ======================= PMS_KNOWLEDGE_RECYCLE 知识库回收站 =======================

    String PMS_KNOWLEDGE_RECYCLE_TYPE = "PMS 知识库回收站";
    String PMS_KNOWLEDGE_RECYCLE_RESTORE_SUB_TYPE = "恢复回收站对象";
    String PMS_KNOWLEDGE_RECYCLE_RESTORE_SUCCESS = "恢复了知识库【{{#recycleLibraryId}}】回收站中的{{#recycleType}}对象【{{#recycleName}}】（记录 {{#recordId}}，实体 {{#recycleEntityId}}）";
    String PMS_KNOWLEDGE_RECYCLE_DELETE_SUB_TYPE = "彻底删除回收站对象";
    String PMS_KNOWLEDGE_RECYCLE_DELETE_SUCCESS = "彻底删除了知识库【{{#recycleLibraryId}}】回收站中的{{#recycleType}}对象【{{#recycleName}}】（记录 {{#recordId}}，实体 {{#recycleEntityId}}），并级联清理其内容";

    // ======================= PMS_KNOWLEDGE_INTERACTION 知识互动 =======================

    String PMS_KNOWLEDGE_INTERACTION_TYPE = "PMS 知识互动";
    String PMS_KNOWLEDGE_INTERACTION_LIKE_CREATE_SUB_TYPE = "点赞知识文档";
    String PMS_KNOWLEDGE_INTERACTION_LIKE_CREATE_SUCCESS = "点赞了知识文档【{{#documentId}}】";
    String PMS_KNOWLEDGE_INTERACTION_LIKE_DELETE_SUB_TYPE = "取消点赞知识文档";
    String PMS_KNOWLEDGE_INTERACTION_LIKE_DELETE_SUCCESS = "取消了知识文档【{{#documentId}}】的点赞";
    String PMS_KNOWLEDGE_INTERACTION_FAVORITE_CREATE_SUB_TYPE = "收藏知识对象";
    String PMS_KNOWLEDGE_INTERACTION_FAVORITE_CREATE_SUCCESS = "收藏了类型 {{#saveReqVO.type}} 的对象【{{#saveReqVO.entityId}}】，所属知识库【{{#libraryId}}】";
    String PMS_KNOWLEDGE_INTERACTION_FAVORITE_DELETE_SUB_TYPE = "取消收藏知识对象";
    String PMS_KNOWLEDGE_INTERACTION_FAVORITE_DELETE_SUCCESS = "取消了类型 {{#type}} 的对象【{{#entityId}}】的收藏";

    // ======================= PMS_PROJECT_FAVORITE 项目收藏 =======================

    String PMS_PROJECT_FAVORITE_TYPE = "PMS 项目收藏";
    String PMS_PROJECT_FAVORITE_CREATE_SUB_TYPE = "收藏项目";
    String PMS_PROJECT_FAVORITE_CREATE_SUCCESS = "收藏了项目【{{#projectId}}】";
    String PMS_PROJECT_FAVORITE_DELETE_SUB_TYPE = "取消收藏项目";
    String PMS_PROJECT_FAVORITE_DELETE_SUCCESS = "取消了项目【{{#projectId}}】的收藏";

}
