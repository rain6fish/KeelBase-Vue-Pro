package cn.iocoder.yudao.module.infra.enums;

/**
 * Operate-log constants for the infra module.
 *
 * Infra 模块的操作日志常量。
 */
public interface LogRecordConstants {

    // ======================= INFRA_DATA_SOURCE_CONFIG 数据源 =======================

    String INFRA_DATA_SOURCE_CONFIG_TYPE = "INFRA 数据源";
    String INFRA_DATA_SOURCE_CONFIG_CREATE_SUB_TYPE = "创建数据源配置";
    String INFRA_DATA_SOURCE_CONFIG_CREATE_SUCCESS = "创建数据源配置【{{#config.name}}】";
    String INFRA_DATA_SOURCE_CONFIG_UPDATE_SUB_TYPE = "更新数据源配置";
    String INFRA_DATA_SOURCE_CONFIG_UPDATE_SUCCESS = "更新数据源配置【{{#updateReqVO.name}}】";
    String INFRA_DATA_SOURCE_CONFIG_DELETE_SUB_TYPE = "删除数据源配置";
    String INFRA_DATA_SOURCE_CONFIG_DELETE_SUCCESS = "删除数据源配置【{{#id}}】";
    String INFRA_DATA_SOURCE_CONFIG_DELETE_LIST_SUB_TYPE = "批量删除数据源配置";
    String INFRA_DATA_SOURCE_CONFIG_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个数据源配置，首个编号为 {{#ids[0]}}";

    // ======================= INFRA_FILE_CONFIG 文件配置 =======================

    String INFRA_FILE_CONFIG_TYPE = "INFRA 文件配置";
    String INFRA_FILE_CONFIG_CREATE_SUB_TYPE = "创建文件配置";
    String INFRA_FILE_CONFIG_CREATE_SUCCESS = "创建文件配置【{{#fileConfig.name}}】，存储器编号为 {{#fileConfig.storage}}";
    String INFRA_FILE_CONFIG_UPDATE_SUB_TYPE = "更新文件配置";
    String INFRA_FILE_CONFIG_UPDATE_SUCCESS = "更新文件配置【{{#updateReqVO.name}}】，存储器编号为 {{#updateReqVO.storage}}";
    String INFRA_FILE_CONFIG_UPDATE_MASTER_SUB_TYPE = "更新文件配置为主配置";
    String INFRA_FILE_CONFIG_UPDATE_MASTER_SUCCESS = "将文件配置【{{#id}}】设为主配置";
    String INFRA_FILE_CONFIG_DELETE_SUB_TYPE = "删除文件配置";
    String INFRA_FILE_CONFIG_DELETE_SUCCESS = "删除文件配置【{{#id}}】";
    String INFRA_FILE_CONFIG_DELETE_LIST_SUB_TYPE = "批量删除文件配置";
    String INFRA_FILE_CONFIG_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个文件配置，首个编号为 {{#ids[0]}}";

    // ======================= INFRA_CODEGEN 代码生成 =======================

    String INFRA_CODEGEN_TYPE = "INFRA 代码生成";
    String INFRA_CODEGEN_CREATE_LIST_SUB_TYPE = "导入代码生成表定义";
    String INFRA_CODEGEN_CREATE_LIST_SUCCESS = "从数据源【{{#reqVO.dataSourceConfigId}}】导入了 {{#reqVO.tableNames.size()}} 张表的代码生成定义";
    String INFRA_CODEGEN_UPDATE_SUB_TYPE = "更新代码生成表定义";
    String INFRA_CODEGEN_UPDATE_SUCCESS = "更新代码生成表定义【{{#updateReqVO.table.id}}】（表名 {{#updateReqVO.table.tableName}}）";
    String INFRA_CODEGEN_SYNC_SUB_TYPE = "从数据库同步代码生成表定义";
    String INFRA_CODEGEN_SYNC_SUCCESS = "从数据库同步代码生成表定义【{{#tableId}}】";
    String INFRA_CODEGEN_DELETE_SUB_TYPE = "删除代码生成表定义";
    String INFRA_CODEGEN_DELETE_SUCCESS = "删除代码生成表定义【{{#tableId}}】";
    String INFRA_CODEGEN_DELETE_LIST_SUB_TYPE = "批量删除代码生成表定义";
    String INFRA_CODEGEN_DELETE_LIST_SUCCESS = "批量删除了 {{#tableIds.size()}} 个代码生成表定义，首个编号为 {{#tableIds[0]}}";

    // ======================= INFRA_JOB 定时任务 =======================

    String INFRA_JOB_TYPE = "INFRA 定时任务";
    String INFRA_JOB_CREATE_SUB_TYPE = "创建定时任务";
    String INFRA_JOB_CREATE_SUCCESS = "创建定时任务【{{#job.name}}】，处理器为 {{#job.handlerName}}";
    String INFRA_JOB_UPDATE_SUB_TYPE = "更新定时任务";
    String INFRA_JOB_UPDATE_SUCCESS = "更新定时任务【{{#updateReqVO.name}}】，处理器为 {{#updateReqVO.handlerName}}";
    String INFRA_JOB_UPDATE_STATUS_SUB_TYPE = "更新定时任务状态";
    String INFRA_JOB_UPDATE_STATUS_SUCCESS = "把定时任务【{{#id}}】的状态从 {{#oldStatus}} 改为 {{#status}}";
    String INFRA_JOB_TRIGGER_SUB_TYPE = "触发定时任务";
    String INFRA_JOB_TRIGGER_SUCCESS = "触发定时任务【{{#id}}】，处理器为 {{#handlerName}}";
    String INFRA_JOB_SYNC_SUB_TYPE = "同步定时任务";
    String INFRA_JOB_SYNC_SUCCESS = "同步了 {{#jobCount}} 个定时任务到 Quartz";
    String INFRA_JOB_DELETE_SUB_TYPE = "删除定时任务";
    String INFRA_JOB_DELETE_SUCCESS = "删除定时任务【{{#id}}】";
    String INFRA_JOB_DELETE_LIST_SUB_TYPE = "批量删除定时任务";
    String INFRA_JOB_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个定时任务，首个编号为 {{#ids[0]}}";

    // ======================= INFRA_CONFIG 参数配置 =======================

    String INFRA_CONFIG_TYPE = "INFRA 参数配置";
    String INFRA_CONFIG_CREATE_SUB_TYPE = "创建参数配置";
    String INFRA_CONFIG_CREATE_SUCCESS = "创建参数配置【{{#config.name}}】，键名为 {{#config.configKey}}";
    String INFRA_CONFIG_UPDATE_SUB_TYPE = "更新参数配置";
    String INFRA_CONFIG_UPDATE_SUCCESS = "更新参数配置【{{#updateReqVO.name}}】，键名为 {{#updateReqVO.key}}";
    String INFRA_CONFIG_DELETE_SUB_TYPE = "删除参数配置";
    String INFRA_CONFIG_DELETE_SUCCESS = "删除参数配置【{{#id}}】";
    String INFRA_CONFIG_DELETE_LIST_SUB_TYPE = "批量删除参数配置";
    String INFRA_CONFIG_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个参数配置，首个编号为 {{#ids[0]}}";

    // ======================= INFRA_API_ERROR_LOG 接口错误日志 =======================

    String INFRA_API_ERROR_LOG_TYPE = "INFRA 接口错误日志";
    String INFRA_API_ERROR_LOG_PROCESS_SUB_TYPE = "处理接口错误日志";
    String INFRA_API_ERROR_LOG_PROCESS_SUCCESS = "把错误日志【{{#id}}】的处理状态改为 {{#processStatus}}";

    // ======================= INFRA_FILE 文件 =======================

    String INFRA_FILE_TYPE = "INFRA 文件";
    String INFRA_FILE_CREATE_SUB_TYPE = "上传文件";
    String INFRA_FILE_CREATE_SUCCESS = "上传了文件【{{#createReqVO.name}}】（路径 {{#createReqVO.path}}）";
    String INFRA_FILE_UPLOAD_SUCCESS = "上传了文件【{{#fileName}}】（编号 {{#newId}}）";
    String INFRA_FILE_DELETE_SUB_TYPE = "删除文件";
    String INFRA_FILE_DELETE_SUCCESS = "删除了文件【{{#id}}】";
    String INFRA_FILE_DELETE_LIST_SUB_TYPE = "批量删除文件";
    String INFRA_FILE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个文件，首个编号为 {{#ids[0]}}";

    // ======================= INFRA_DEMO01_CONTACT 示例联系人 =======================

    String INFRA_DEMO01_CONTACT_TYPE = "INFRA 示例联系人";
    String INFRA_DEMO01_CONTACT_CREATE_SUB_TYPE = "创建示例联系人";
    String INFRA_DEMO01_CONTACT_CREATE_SUCCESS = "创建了示例联系人【{{#createReqVO.name}}】";
    String INFRA_DEMO01_CONTACT_UPDATE_SUB_TYPE = "更新示例联系人";
    String INFRA_DEMO01_CONTACT_UPDATE_SUCCESS = "更新了示例联系人【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String INFRA_DEMO01_CONTACT_DELETE_SUB_TYPE = "删除示例联系人";
    String INFRA_DEMO01_CONTACT_DELETE_SUCCESS = "删除了示例联系人【{{#id}}】";
    String INFRA_DEMO01_CONTACT_DELETE_LIST_SUB_TYPE = "批量删除示例联系人";
    String INFRA_DEMO01_CONTACT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个示例联系人";

    // ======================= INFRA_DEMO02_CATEGORY 示例分类 =======================

    String INFRA_DEMO02_CATEGORY_TYPE = "INFRA 示例分类";
    String INFRA_DEMO02_CATEGORY_CREATE_SUB_TYPE = "创建示例分类";
    String INFRA_DEMO02_CATEGORY_CREATE_SUCCESS = "创建了示例分类【{{#createReqVO.name}}】";
    String INFRA_DEMO02_CATEGORY_UPDATE_SUB_TYPE = "更新示例分类";
    String INFRA_DEMO02_CATEGORY_UPDATE_SUCCESS = "更新了示例分类【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String INFRA_DEMO02_CATEGORY_DELETE_SUB_TYPE = "删除示例分类";
    String INFRA_DEMO02_CATEGORY_DELETE_SUCCESS = "删除了示例分类【{{#id}}】";

    // ======================= INFRA_DEMO03 示例学生/课程/成绩 =======================

    String INFRA_DEMO03_STUDENT_TYPE = "INFRA 示例学生";
    String INFRA_DEMO03_STUDENT_CREATE_SUB_TYPE = "创建示例学生";
    String INFRA_DEMO03_STUDENT_CREATE_SUCCESS = "创建了示例学生【{{#createReqVO.name}}】";
    String INFRA_DEMO03_STUDENT_UPDATE_SUB_TYPE = "更新示例学生";
    String INFRA_DEMO03_STUDENT_UPDATE_SUCCESS = "更新了示例学生【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String INFRA_DEMO03_STUDENT_DELETE_SUB_TYPE = "删除示例学生";
    String INFRA_DEMO03_STUDENT_DELETE_SUCCESS = "删除了示例学生【{{#id}}】";
    String INFRA_DEMO03_STUDENT_DELETE_LIST_SUB_TYPE = "批量删除示例学生";
    String INFRA_DEMO03_STUDENT_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个示例学生";

    String INFRA_DEMO03_COURSE_TYPE = "INFRA 示例课程";
    String INFRA_DEMO03_COURSE_CREATE_SUB_TYPE = "创建示例课程";
    String INFRA_DEMO03_COURSE_CREATE_SUCCESS = "创建了示例课程【{{#demo03Course.name}}】";
    String INFRA_DEMO03_COURSE_UPDATE_SUB_TYPE = "更新示例课程";
    String INFRA_DEMO03_COURSE_UPDATE_SUCCESS = "更新了示例课程【{{#demo03Course.name}}】（编号 {{#demo03Course.id}}）";
    String INFRA_DEMO03_COURSE_DELETE_SUB_TYPE = "删除示例课程";
    String INFRA_DEMO03_COURSE_DELETE_SUCCESS = "删除了示例课程【{{#id}}】";
    String INFRA_DEMO03_COURSE_DELETE_LIST_SUB_TYPE = "批量删除示例课程";
    String INFRA_DEMO03_COURSE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个示例课程";

    String INFRA_DEMO03_GRADE_TYPE = "INFRA 示例成绩";
    String INFRA_DEMO03_GRADE_CREATE_SUB_TYPE = "创建示例成绩";
    String INFRA_DEMO03_GRADE_CREATE_SUCCESS = "创建了示例成绩，学生 {{#demo03Grade.studentId}}";
    String INFRA_DEMO03_GRADE_UPDATE_SUB_TYPE = "更新示例成绩";
    String INFRA_DEMO03_GRADE_UPDATE_SUCCESS = "更新了示例成绩【{{#demo03Grade.id}}】";
    String INFRA_DEMO03_GRADE_DELETE_SUB_TYPE = "删除示例成绩";
    String INFRA_DEMO03_GRADE_DELETE_SUCCESS = "删除了示例成绩【{{#id}}】";
    String INFRA_DEMO03_GRADE_DELETE_LIST_SUB_TYPE = "批量删除示例成绩";
    String INFRA_DEMO03_GRADE_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个示例成绩";

}
