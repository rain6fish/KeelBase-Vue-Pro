package cn.iocoder.yudao.module.ai1.enums;

/**
 * AI1 模块的操作日志常量
 *
 * Operation-log constants for the ai1 module.
 */
public interface LogRecordConstants {

    // ======================= AI1_PROVIDER 供应商 =======================

    String AI1_PROVIDER_TYPE = "AI1 供应商";
    String AI1_PROVIDER_CREATE_SUB_TYPE = "创建 AI1 供应商";
    String AI1_PROVIDER_CREATE_SUCCESS = "创建了 AI1 供应商【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_PROVIDER_UPDATE_SUB_TYPE = "更新 AI1 供应商";
    String AI1_PROVIDER_UPDATE_SUCCESS = "更新了 AI1 供应商【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}，API 密钥{{#apiKeyAction}}）";
    String AI1_PROVIDER_DELETE_SUB_TYPE = "删除 AI1 供应商";
    String AI1_PROVIDER_DELETE_SUCCESS = "删除了 AI1 供应商【{{#providerName}}】（编号 {{#id}}）";
    String AI1_PROVIDER_DELETE_LIST_SUB_TYPE = "批量删除 AI1 供应商";
    String AI1_PROVIDER_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI1 供应商，首个编号为 {{#ids[0]}}";

    // ======================= AI1_MCP MCP 连接 =======================

    String AI1_MCP_TYPE = "AI1 MCP";
    String AI1_MCP_CREATE_SUB_TYPE = "创建 MCP 连接";
    String AI1_MCP_CREATE_SUCCESS = "创建了 MCP 连接【{{#createReqVO.name}}】（传输方式 {{#createReqVO.transport}}，编号 {{#newId}}）";
    String AI1_MCP_UPDATE_SUB_TYPE = "更新 MCP 连接";
    String AI1_MCP_UPDATE_SUCCESS = "更新了 MCP 连接【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_MCP_DELETE_SUB_TYPE = "删除 MCP 连接";
    String AI1_MCP_DELETE_SUCCESS = "删除了 MCP 连接【{{#mcpName}}】（编号 {{#id}}）";
    String AI1_MCP_DELETE_LIST_SUB_TYPE = "批量删除 MCP 连接";
    String AI1_MCP_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 MCP 连接，首个编号为 {{#ids[0]}}";

    // ======================= AI1_SKILL 技能 =======================

    String AI1_SKILL_TYPE = "AI1 技能";
    String AI1_SKILL_CREATE_SUB_TYPE = "创建 AI 技能";
    String AI1_SKILL_CREATE_SUCCESS = "创建了 AI 技能【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_SKILL_UPDATE_SUB_TYPE = "更新 AI 技能";
    String AI1_SKILL_UPDATE_SUCCESS = "更新了 AI 技能【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_SKILL_DELETE_SUB_TYPE = "删除 AI 技能";
    String AI1_SKILL_DELETE_SUCCESS = "删除了 AI 技能【{{#skillName}}】（编号 {{#id}}）";
    String AI1_SKILL_DELETE_LIST_SUB_TYPE = "批量删除 AI 技能";
    String AI1_SKILL_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI 技能，首个编号为 {{#ids[0]}}";

    // ======================= AI1_MODEL 模型 =======================

    String AI1_MODEL_TYPE = "AI1 模型";
    String AI1_MODEL_CREATE_SUB_TYPE = "创建 AI1 模型";
    String AI1_MODEL_CREATE_SUCCESS = "创建了 AI1 模型【{{#createReqVO.name}}】（标识 {{#createReqVO.model}}，编号 {{#newId}}）";
    String AI1_MODEL_UPDATE_SUB_TYPE = "更新 AI1 模型";
    String AI1_MODEL_UPDATE_SUCCESS = "更新了 AI1 模型【{{#updateReqVO.name}}】（标识 {{#updateReqVO.model}}，编号 {{#updateReqVO.id}}）";
    String AI1_MODEL_DELETE_SUB_TYPE = "删除 AI1 模型";
    String AI1_MODEL_DELETE_SUCCESS = "删除了 AI1 模型【{{#modelName}}】（编号 {{#id}}）";
    String AI1_MODEL_DELETE_LIST_SUB_TYPE = "批量删除 AI1 模型";
    String AI1_MODEL_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI1 模型，首个编号为 {{#ids[0]}}";

    // ======================= AI1_SKILL_FILE 技能文件 =======================

    String AI1_SKILL_FILE_TYPE = "AI1 技能文件";
    String AI1_SKILL_FILE_CREATE_SUB_TYPE = "创建技能文件";
    String AI1_SKILL_FILE_CREATE_SUCCESS = "创建了技能文件【{{#createReqVO.name}}】（SKILL {{#createReqVO.skillId}}，编号 {{#newId}}）";
    String AI1_SKILL_FILE_RENAME_SUB_TYPE = "重命名技能文件";
    String AI1_SKILL_FILE_RENAME_SUCCESS = "将技能文件【{{#oldName}}】重命名为【{{#renameReqVO.name}}】（编号 {{#renameReqVO.id}}）";
    String AI1_SKILL_FILE_MOVE_SUB_TYPE = "移动技能文件";
    String AI1_SKILL_FILE_MOVE_SUCCESS = "移动了技能文件【{{#skillFileName}}】到目录 {{#moveReqVO.parentId}}（编号 {{#moveReqVO.id}}）";
    String AI1_SKILL_FILE_UPDATE_CONTENT_SUB_TYPE = "保存技能文件内容";
    String AI1_SKILL_FILE_UPDATE_CONTENT_SUCCESS = "保存了技能文件【{{#skillFileName}}】的内容，共 {{#contentLength}} 字符（编号 {{#contentReqVO.id}}）";
    String AI1_SKILL_FILE_DELETE_SUB_TYPE = "删除技能文件";
    String AI1_SKILL_FILE_DELETE_SUCCESS = "删除了技能文件【{{#skillFileName}}】及其后代，共 {{#deletedCount}} 个节点（编号 {{#id}}）";

    // ======================= AI1_AGENT 智能体 =======================

    String AI1_AGENT_TYPE = "AI1 智能体";
    String AI1_AGENT_CREATE_SUB_TYPE = "创建智能体";
    String AI1_AGENT_CREATE_SUCCESS = "创建了智能体【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_AGENT_UPDATE_SUB_TYPE = "更新智能体";
    String AI1_AGENT_UPDATE_SUCCESS = "更新了智能体【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_AGENT_DELETE_SUB_TYPE = "删除智能体";
    String AI1_AGENT_DELETE_SUCCESS = "删除了智能体【{{#agentName}}】（编号 {{#id}}）";
    String AI1_AGENT_DELETE_LIST_SUB_TYPE = "批量删除智能体";
    String AI1_AGENT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个智能体，首个编号为 {{#ids[0]}}";
    String AI1_AGENT_UPDATE_STATUS_SUB_TYPE = "更新智能体状态";
    String AI1_AGENT_UPDATE_STATUS_SUCCESS = "把智能体【{{#agentName}}】的状态从 {{#oldStatus}} 改为 {{#newStatus}}（编号 {{#id}}）";

    // ======================= AI1_KNOWLEDGE_BASE 知识库 =======================

    String AI1_KNOWLEDGE_BASE_TYPE = "AI1 知识库";
    String AI1_KNOWLEDGE_BASE_CREATE_SUB_TYPE = "创建知识库";
    String AI1_KNOWLEDGE_BASE_CREATE_SUCCESS = "创建了知识库【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_KNOWLEDGE_BASE_UPDATE_SUB_TYPE = "更新知识库";
    String AI1_KNOWLEDGE_BASE_UPDATE_SUCCESS = "更新了知识库【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_KNOWLEDGE_BASE_DELETE_SUB_TYPE = "删除知识库";
    String AI1_KNOWLEDGE_BASE_DELETE_SUCCESS = "删除了知识库【{{#knowledgeBaseName}}】及其下全部文档（编号 {{#id}}）";
    String AI1_KNOWLEDGE_BASE_DELETE_LIST_SUB_TYPE = "批量删除知识库";
    String AI1_KNOWLEDGE_BASE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个知识库及其下全部文档，首个编号为 {{#ids[0]}}";

    // ======================= AI1_KNOWLEDGE_DOCUMENT 知识文档 =======================

    String AI1_KNOWLEDGE_DOCUMENT_TYPE = "AI1 知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_CREATE_SUB_TYPE = "创建知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_CREATE_SUCCESS = "创建了知识文档【{{#createReqVO.name}}】（知识库 {{#createReqVO.knowledgeBaseId}}，编号 {{#newId}}）";
    String AI1_KNOWLEDGE_DOCUMENT_UPLOAD_SUB_TYPE = "上传知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_UPLOAD_SUCCESS = "上传了知识文档【{{#fileName}}】（知识库 {{#knowledgeBaseId}}，编号 {{#newId}}）";
    String AI1_KNOWLEDGE_DOCUMENT_UPDATE_SUB_TYPE = "更新知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_UPDATE_SUCCESS = "更新了知识文档【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_KNOWLEDGE_DOCUMENT_DELETE_SUB_TYPE = "删除知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_DELETE_SUCCESS = "删除了知识文档【{{#documentName}}】（编号 {{#id}}）";
    String AI1_KNOWLEDGE_DOCUMENT_DELETE_LIST_SUB_TYPE = "批量删除知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个知识文档，首个编号为 {{#ids[0]}}";
    String AI1_KNOWLEDGE_DOCUMENT_VECTORIZE_SUB_TYPE = "向量化知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_VECTORIZE_SUCCESS = "向量化了知识文档【{{#documentName}}】，生成 {{#_ret}} 个分片（编号 {{#id}}）";
    String AI1_KNOWLEDGE_DOCUMENT_VECTORIZE_ALL_SUB_TYPE = "批量向量化知识文档";
    String AI1_KNOWLEDGE_DOCUMENT_VECTORIZE_ALL_SUCCESS = "向量化了知识库 {{#knowledgeBaseId}} 的文档：成功 {{#successCount}} 篇、失败 {{#failureCount}} 篇";

    // ======================= AI1_MODEL_IMPORT 模型导入 =======================

    String AI1_MODEL_IMPORT_SUB_TYPE = "导入 AI1 模型";
    String AI1_MODEL_IMPORT_SUCCESS = "从供应商 {{#importReqVO.providerId}} 导入了 {{#_ret}} 个 AI1 模型";

    // ======================= AI1_SESSION 会话 =======================

    String AI1_SESSION_TYPE = "AI1 会话";
    String AI1_SESSION_CREATE_SUB_TYPE = "创建我的会话";
    String AI1_SESSION_CREATE_SUCCESS = "创建了会话 {{#newId}}（智能体 {{#createReqVO.agentId}}）";
    String AI1_SESSION_UPDATE_SUB_TYPE = "更新我的会话标题";
    // The title is the user's own wording; only its length is recorded.
    // 标题是用户自己的措辞，只记长度。
    String AI1_SESSION_UPDATE_SUCCESS = "更新了会话 {{#updateReqVO.id}} 的标题（{{#titleLength}} 个字符）";
    String AI1_SESSION_DELETE_SUB_TYPE = "删除我的会话";
    String AI1_SESSION_DELETE_SUCCESS = "删除了会话 {{#id}} 及其 {{#messageCount}} 条消息";

    // ======================= AI1_SESSION_MESSAGE 会话消息 =======================

    String AI1_SESSION_MESSAGE_TYPE = "AI1 会话消息";
    String AI1_SESSION_MESSAGE_SEND_STREAM_SUB_TYPE = "发起流式对话";
    String AI1_SESSION_MESSAGE_SEND_STREAM_SUCCESS = "在会话【{{#session.id}}】中提交了流式对话，已写入用户消息与助手占位";
    String AI1_SESSION_MESSAGE_RESUME_SUB_TYPE = "恢复流式对话";
    String AI1_SESSION_MESSAGE_RESUME_SUCCESS = "恢复了消息【{{#messageId}}】的流式输出";

}
