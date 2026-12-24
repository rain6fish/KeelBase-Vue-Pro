package cn.iocoder.yudao.module.ai.enums;

/**
 * AI 模块的操作日志常量
 *
 * Operation-log constants for the ai module.
 */
public interface LogRecordConstants {

    // ======================= AI_API_KEY API 密钥 =======================

    String AI_API_KEY_TYPE = "AI 密钥";
    String AI_API_KEY_CREATE_SUB_TYPE = "创建 API 密钥";
    String AI_API_KEY_CREATE_SUCCESS = "创建了 API 密钥【{{#createReqVO.name}}】（平台 {{#createReqVO.platform}}，编号 {{#newId}}）";
    String AI_API_KEY_UPDATE_SUB_TYPE = "更新 API 密钥";
    String AI_API_KEY_UPDATE_SUCCESS = "更新了 API 密钥【{{#updateReqVO.name}}】（平台 {{#updateReqVO.platform}}，编号 {{#updateReqVO.id}}）";
    String AI_API_KEY_DELETE_SUB_TYPE = "删除 API 密钥";
    String AI_API_KEY_DELETE_SUCCESS = "删除了 API 密钥【{{#apiKeyName}}】（编号 {{#id}}）";

    // ======================= AI_TOOL 工具 =======================

    String AI_TOOL_TYPE = "AI 工具";
    String AI_TOOL_CREATE_SUB_TYPE = "创建 AI 工具";
    String AI_TOOL_CREATE_SUCCESS = "创建了 AI 工具【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI_TOOL_UPDATE_SUB_TYPE = "更新 AI 工具";
    String AI_TOOL_UPDATE_SUCCESS = "更新了 AI 工具【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI_TOOL_DELETE_SUB_TYPE = "删除 AI 工具";
    String AI_TOOL_DELETE_SUCCESS = "删除了 AI 工具（编号 {{#id}}）";

    // ======================= AI_MODEL 模型 =======================

    String AI_MODEL_TYPE = "AI 模型";
    String AI_MODEL_CREATE_SUB_TYPE = "创建 AI 模型";
    String AI_MODEL_CREATE_SUCCESS = "创建了 AI 模型【{{#createReqVO.name}}】（标识 {{#createReqVO.model}}，编号 {{#newId}}）";
    String AI_MODEL_UPDATE_SUB_TYPE = "更新 AI 模型";
    String AI_MODEL_UPDATE_SUCCESS = "更新了 AI 模型【{{#updateReqVO.name}}】（标识 {{#updateReqVO.model}}，编号 {{#updateReqVO.id}}）";
    String AI_MODEL_DELETE_SUB_TYPE = "删除 AI 模型";
    String AI_MODEL_DELETE_SUCCESS = "删除了 AI 模型【{{#modelName}}】（编号 {{#id}}）";

    // ======================= AI_WORKFLOW 工作流 =======================

    String AI_WORKFLOW_TYPE = "AI 工作流";
    String AI_WORKFLOW_CREATE_SUB_TYPE = "创建 AI 工作流";
    String AI_WORKFLOW_CREATE_SUCCESS = "创建了 AI 工作流【{{#createReqVO.name}}】（编码 {{#createReqVO.code}}，编号 {{#newId}}）";
    String AI_WORKFLOW_UPDATE_SUB_TYPE = "更新 AI 工作流";
    String AI_WORKFLOW_UPDATE_SUCCESS = "更新了 AI 工作流【{{#updateReqVO.name}}】（编码 {{#updateReqVO.code}}，编号 {{#updateReqVO.id}}）";
    String AI_WORKFLOW_DELETE_SUB_TYPE = "删除 AI 工作流";
    String AI_WORKFLOW_DELETE_SUCCESS = "删除了 AI 工作流【{{#workflowName}}】（编号 {{#id}}）";

    // ======================= AI_CHAT_CONVERSATION 对话 =======================

    String AI_CHAT_CONVERSATION_TYPE = "AI 对话";
    String AI_CHAT_CONVERSATION_CREATE_SUB_TYPE = "创建对话";
    String AI_CHAT_CONVERSATION_CREATE_SUCCESS = "与角色【{{#createReqVO.roleId}}】创建了对话【{{#newId}}】";
    String AI_CHAT_CONVERSATION_UPDATE_SUB_TYPE = "修改对话";
    String AI_CHAT_CONVERSATION_UPDATE_SUCCESS = "修改了对话【{{#updateReqVO.id}}】的标题为【{{#updateReqVO.title}}】";
    String AI_CHAT_CONVERSATION_DELETE_SUB_TYPE = "删除对话";
    String AI_CHAT_CONVERSATION_DELETE_SUCCESS = "删除了对话【{{#id}}】";
    String AI_CHAT_CONVERSATION_DELETE_ADMIN_SUB_TYPE = "管理员删除对话";
    String AI_CHAT_CONVERSATION_DELETE_ADMIN_SUCCESS = "管理员删除了对话【{{#id}}】";
    String AI_CHAT_CONVERSATION_DELETE_UNPINNED_SUB_TYPE = "清理未置顶对话";
    String AI_CHAT_CONVERSATION_DELETE_UNPINNED_SUCCESS = "清理了当前用户未置顶的对话";

    // ======================= AI_CHAT_MESSAGE 消息 =======================

    String AI_CHAT_MESSAGE_TYPE = "AI 消息";
    String AI_CHAT_MESSAGE_SEND_SUB_TYPE = "发送消息";
    String AI_CHAT_MESSAGE_SEND_SUCCESS = "在对话【{{#sendReqVO.conversationId}}】中发送了消息";
    String AI_CHAT_MESSAGE_SEND_STREAM_SUB_TYPE = "流式发送消息";
    String AI_CHAT_MESSAGE_SEND_STREAM_SUCCESS = "在对话【{{#sendReqVO.conversationId}}】中发起了流式对话";
    String AI_CHAT_MESSAGE_DELETE_SUB_TYPE = "删除消息";
    String AI_CHAT_MESSAGE_DELETE_SUCCESS = "删除了消息【{{#id}}】";
    String AI_CHAT_MESSAGE_DELETE_CONVERSATION_SUB_TYPE = "按对话删除消息";
    String AI_CHAT_MESSAGE_DELETE_CONVERSATION_SUCCESS = "删除了对话【{{#conversationId}}】下的消息";
    String AI_CHAT_MESSAGE_DELETE_ADMIN_SUB_TYPE = "管理员删除消息";
    String AI_CHAT_MESSAGE_DELETE_ADMIN_SUCCESS = "管理员删除了消息【{{#id}}】";

    // ======================= AI_CHAT_ROLE 角色 =======================

    String AI_CHAT_ROLE_TYPE = "AI 角色";
    String AI_CHAT_ROLE_CREATE_SUB_TYPE = "创建角色";
    String AI_CHAT_ROLE_CREATE_SUCCESS = "创建了角色【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI_CHAT_ROLE_UPDATE_SUB_TYPE = "修改角色";
    String AI_CHAT_ROLE_UPDATE_SUCCESS = "修改了角色【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI_CHAT_ROLE_DELETE_SUB_TYPE = "删除角色";
    String AI_CHAT_ROLE_DELETE_SUCCESS = "删除了角色【{{#id}}】";

    // ======================= AI_IMAGE 图片 =======================

    String AI_IMAGE_TYPE = "AI 图片";
    String AI_IMAGE_DRAW_SUB_TYPE = "绘制图片";
    String AI_IMAGE_DRAW_SUCCESS = "绘制了图片（编号 {{#newId}}），比例 {{#drawReqVO.width}}x{{#drawReqVO.height}}";
    String AI_IMAGE_UPDATE_SUB_TYPE = "修改图片";
    String AI_IMAGE_UPDATE_SUCCESS = "修改了图片【{{#updateReqVO.id}}】的公开状态为 {{#updateReqVO.publicStatus}}";
    String AI_IMAGE_DELETE_SUB_TYPE = "删除图片";
    String AI_IMAGE_DELETE_SUCCESS = "删除了图片【{{#id}}】";
    String AI_IMAGE_DELETE_MY_SUB_TYPE = "删除我的图片";
    String AI_IMAGE_DELETE_MY_SUCCESS = "删除了我的图片【{{#id}}】";
    String AI_IMAGE_MIDJOURNEY_IMAGINE_SUB_TYPE = "Midjourney 绘图";
    String AI_IMAGE_MIDJOURNEY_IMAGINE_SUCCESS = "发起 Midjourney 绘图，任务【{{#newId}}】";
    String AI_IMAGE_MIDJOURNEY_ACTION_SUB_TYPE = "Midjourney 操作";
    String AI_IMAGE_MIDJOURNEY_ACTION_SUCCESS = "对 Midjourney 任务【{{#reqVO.id}}】执行了操作";
    String AI_IMAGE_MIDJOURNEY_NOTIFY_SUB_TYPE = "Midjourney 回调";
    String AI_IMAGE_MIDJOURNEY_NOTIFY_SUCCESS = "收到了 Midjourney 回调";

    // ======================= AI_KNOWLEDGE 知识库 =======================

    String AI_KNOWLEDGE_TYPE = "AI 知识库";
    String AI_KNOWLEDGE_CREATE_SUB_TYPE = "创建知识库";
    String AI_KNOWLEDGE_CREATE_SUCCESS = "创建了知识库【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI_KNOWLEDGE_UPDATE_SUB_TYPE = "修改知识库";
    String AI_KNOWLEDGE_UPDATE_SUCCESS = "修改了知识库【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI_KNOWLEDGE_DELETE_SUB_TYPE = "删除知识库";
    String AI_KNOWLEDGE_DELETE_SUCCESS = "删除了知识库【{{#id}}】";

    // ======================= AI_KNOWLEDGE_DOCUMENT 知识库文档 =======================

    String AI_KNOWLEDGE_DOCUMENT_TYPE = "AI 知识库文档";
    String AI_KNOWLEDGE_DOCUMENT_CREATE_SUB_TYPE = "创建知识库文档";
    String AI_KNOWLEDGE_DOCUMENT_CREATE_SUCCESS = "在知识库【{{#createReqVO.knowledgeId}}】中创建了文档【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI_KNOWLEDGE_DOCUMENT_CREATE_LIST_SUB_TYPE = "批量创建知识库文档";
    String AI_KNOWLEDGE_DOCUMENT_CREATE_LIST_SUCCESS = "向知识库【{{#createListReqVO.knowledgeId}}】批量创建了文档";
    String AI_KNOWLEDGE_DOCUMENT_UPDATE_SUB_TYPE = "修改知识库文档";
    String AI_KNOWLEDGE_DOCUMENT_UPDATE_SUCCESS = "修改了知识库文档【{{#reqVO.id}}】";
    String AI_KNOWLEDGE_DOCUMENT_UPDATE_STATUS_SUB_TYPE = "更新知识库文档状态";
    String AI_KNOWLEDGE_DOCUMENT_UPDATE_STATUS_SUCCESS = "把知识库文档【{{#reqVO.id}}】的状态改为 {{#reqVO.status}}";
    String AI_KNOWLEDGE_DOCUMENT_DELETE_SUB_TYPE = "删除知识库文档";
    String AI_KNOWLEDGE_DOCUMENT_DELETE_SUCCESS = "删除了知识库文档【{{#id}}】";

    // ======================= AI_KNOWLEDGE_SEGMENT 知识库段落 =======================

    String AI_KNOWLEDGE_SEGMENT_TYPE = "AI 知识库段落";
    String AI_KNOWLEDGE_SEGMENT_CREATE_SUB_TYPE = "创建知识库段落";
    String AI_KNOWLEDGE_SEGMENT_CREATE_SUCCESS = "为文档【{{#createReqVO.documentId}}】创建了段落（编号 {{#newId}}）";
    String AI_KNOWLEDGE_SEGMENT_UPDATE_SUB_TYPE = "修改知识库段落";
    String AI_KNOWLEDGE_SEGMENT_UPDATE_SUCCESS = "修改了知识库段落【{{#reqVO.id}}】";
    String AI_KNOWLEDGE_SEGMENT_UPDATE_STATUS_SUB_TYPE = "更新知识库段落状态";
    String AI_KNOWLEDGE_SEGMENT_UPDATE_STATUS_SUCCESS = "把知识库段落【{{#reqVO.id}}】的状态改为 {{#reqVO.status}}";
    String AI_KNOWLEDGE_SEGMENT_DELETE_SUB_TYPE = "删除知识库段落";
    String AI_KNOWLEDGE_SEGMENT_DELETE_SUCCESS = "删除了知识库段落【{{#id}}】";

    // ======================= AI_MIND_MAP 思维导图 =======================

    String AI_MIND_MAP_TYPE = "AI 思维导图";
    String AI_MIND_MAP_GENERATE_SUB_TYPE = "生成思维导图";
    String AI_MIND_MAP_GENERATE_SUCCESS = "发起了思维导图生成";
    String AI_MIND_MAP_DELETE_SUB_TYPE = "删除思维导图";
    String AI_MIND_MAP_DELETE_SUCCESS = "删除了思维导图【{{#id}}】";

    // ======================= AI_MUSIC 音乐 =======================

    String AI_MUSIC_TYPE = "AI 音乐";
    String AI_MUSIC_GENERATE_SUB_TYPE = "生成音乐";
    String AI_MUSIC_GENERATE_SUCCESS = "发起了音乐生成（模式 {{#reqVO.generateMode}}）";
    String AI_MUSIC_UPDATE_SUB_TYPE = "修改音乐";
    String AI_MUSIC_UPDATE_SUCCESS = "修改了音乐【{{#updateReqVO.id}}】的公开状态为 {{#updateReqVO.publicStatus}}";
    String AI_MUSIC_DELETE_SUB_TYPE = "删除音乐";
    String AI_MUSIC_DELETE_SUCCESS = "删除了音乐【{{#id}}】";
    String AI_MUSIC_DELETE_MY_SUB_TYPE = "删除我的音乐";
    String AI_MUSIC_DELETE_MY_SUCCESS = "删除了我的音乐【{{#id}}】";

    // ======================= AI_WORKFLOW 工作流（补充动作） =======================

    String AI_WORKFLOW_TEST_SUB_TYPE = "测试 AI 工作流";
    String AI_WORKFLOW_TEST_SUCCESS = "测试了 AI 工作流【{{#testReqVO.id}}】";

    // ======================= AI_WRITE 写作 =======================

    String AI_WRITE_TYPE = "AI 写作";
    String AI_WRITE_GENERATE_SUB_TYPE = "生成写作内容";
    String AI_WRITE_GENERATE_SUCCESS = "发起了写作生成，类型 {{#generateReqVO.type}}";
    String AI_WRITE_DELETE_SUB_TYPE = "删除写作记录";
    String AI_WRITE_DELETE_SUCCESS = "删除了写作记录【{{#id}}】";

}
