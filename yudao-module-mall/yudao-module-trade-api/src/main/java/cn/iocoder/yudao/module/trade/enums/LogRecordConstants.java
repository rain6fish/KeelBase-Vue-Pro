package cn.iocoder.yudao.module.trade.enums;

/**
 * TRADE operate log constants.
 * Keeping the strings in one place avoids ad-hoc literals scattered through the services.
 *
 * TRADE 操作日志常量。
 * 集中管理，减少 Service 里散落的字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= TRADE_ORDER 交易订单 =======================

    String TRADE_ORDER_TYPE = "TRADE 交易订单";
    String TRADE_ORDER_DELIVERY_SUB_TYPE = "订单发货";
    String TRADE_ORDER_DELIVERY_SUCCESS = "订单【{{#deliveryReqVO.id}}】已发货，物流编号 {{#deliveryReqVO.logisticsId}}";
    String TRADE_ORDER_UPDATE_REMARK_SUB_TYPE = "更新订单备注";
    // 备注是管理员自拟的措辞，只记操作本身。
    // The remark is free text written by the admin; only the action itself is recorded.
    String TRADE_ORDER_UPDATE_REMARK_SUCCESS = "更新了订单【{{#reqVO.id}}】的商家备注";
    String TRADE_ORDER_UPDATE_PRICE_SUB_TYPE = "订单调价";
    String TRADE_ORDER_UPDATE_PRICE_SUCCESS = "调整了订单【{{#reqVO.id}}】的价格，调价 {{#reqVO.adjustPrice}} 分";
    String TRADE_ORDER_UPDATE_ADDRESS_SUB_TYPE = "修改订单收货地址";
    // 收货地址是个人信息，只记改过，不记地址内容。
    // The shipping address is personal data; only the change itself is recorded.
    String TRADE_ORDER_UPDATE_ADDRESS_SUCCESS = "修改了订单【{{#reqVO.id}}】的收货地址";
    String TRADE_ORDER_PICK_UP_SUB_TYPE = "自提订单核销";
    String TRADE_ORDER_PICK_UP_SUCCESS = "核销了自提订单【{{#order.id}}】";

    // ======================= TRADE_AFTER_SALE 交易售后 =======================

    String TRADE_AFTER_SALE_TYPE = "TRADE 交易售后";
    String TRADE_AFTER_SALE_AGREE_SUB_TYPE = "同意售后申请";
    String TRADE_AFTER_SALE_AGREE_SUCCESS = "同意了售后【{{#id}}】的申请";
    String TRADE_AFTER_SALE_DISAGREE_SUB_TYPE = "驳回售后申请";
    // 审批理由不记原文。
    // The audit reason is not recorded verbatim.
    String TRADE_AFTER_SALE_DISAGREE_SUCCESS = "驳回了售后【{{#auditReqVO.id}}】的申请";
    String TRADE_AFTER_SALE_RECEIVE_SUB_TYPE = "确认收到退货";
    String TRADE_AFTER_SALE_RECEIVE_SUCCESS = "确认收到了售后【{{#id}}】的退货";
    String TRADE_AFTER_SALE_REFUSE_SUB_TYPE = "拒收售后退货";
    // 拒绝理由不记原文。
    // The refusal reason is not recorded verbatim.
    String TRADE_AFTER_SALE_REFUSE_SUCCESS = "拒绝了售后【{{#refuseReqVO.id}}】的退货";
    String TRADE_AFTER_SALE_REFUND_SUB_TYPE = "发起售后退款";
    String TRADE_AFTER_SALE_REFUND_SUCCESS = "为售后【{{#id}}】发起了退款";

    // ======================= TRADE_DELIVERY_EXPRESS 快递公司 =======================

    String TRADE_DELIVERY_EXPRESS_TYPE = "TRADE 快递公司";
    String TRADE_DELIVERY_EXPRESS_CREATE_SUB_TYPE = "创建快递公司";
    String TRADE_DELIVERY_EXPRESS_CREATE_SUCCESS = "创建了快递公司【{{#createReqVO.name}}】，编码 {{#createReqVO.code}}";
    String TRADE_DELIVERY_EXPRESS_UPDATE_SUB_TYPE = "更新快递公司";
    String TRADE_DELIVERY_EXPRESS_UPDATE_SUCCESS = "更新了快递公司【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String TRADE_DELIVERY_EXPRESS_DELETE_SUB_TYPE = "删除快递公司";
    String TRADE_DELIVERY_EXPRESS_DELETE_SUCCESS = "删除了快递公司【{{#id}}】";

    // ======================= TRADE_DELIVERY_EXPRESS_TEMPLATE 运费模板 =======================

    String TRADE_DELIVERY_EXPRESS_TEMPLATE_TYPE = "TRADE 运费模板";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_CREATE_SUB_TYPE = "创建运费模板";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_CREATE_SUCCESS = "创建了运费模板【{{#createReqVO.name}}】";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_UPDATE_SUB_TYPE = "更新运费模板";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_UPDATE_SUCCESS = "更新了运费模板【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_DELETE_SUB_TYPE = "删除运费模板";
    String TRADE_DELIVERY_EXPRESS_TEMPLATE_DELETE_SUCCESS = "删除了运费模板【{{#id}}】";

    // ======================= TRADE_DELIVERY_PICK_UP_STORE 自提点 =======================

    String TRADE_DELIVERY_PICK_UP_STORE_TYPE = "TRADE 自提点";
    String TRADE_DELIVERY_PICK_UP_STORE_CREATE_SUB_TYPE = "创建自提点";
    String TRADE_DELIVERY_PICK_UP_STORE_CREATE_SUCCESS = "创建了自提点【{{#createReqVO.name}}】";
    String TRADE_DELIVERY_PICK_UP_STORE_UPDATE_SUB_TYPE = "更新自提点";
    String TRADE_DELIVERY_PICK_UP_STORE_UPDATE_SUCCESS = "更新了自提点【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】";
    String TRADE_DELIVERY_PICK_UP_STORE_DELETE_SUB_TYPE = "删除自提点";
    String TRADE_DELIVERY_PICK_UP_STORE_DELETE_SUCCESS = "删除了自提点【{{#id}}】";
    String TRADE_DELIVERY_PICK_UP_STORE_BIND_SUB_TYPE = "更新自提点核销员";
    String TRADE_DELIVERY_PICK_UP_STORE_BIND_SUCCESS = "更新了自提点【{{#bindReqVO.id}}】的核销员，共 {{#verifyUserCount}} 人";

    // ======================= TRADE_BROKERAGE_USER 分销用户 =======================

    String TRADE_BROKERAGE_USER_TYPE = "TRADE 分销用户";
    String TRADE_BROKERAGE_USER_CREATE_SUB_TYPE = "开通分销资格";
    String TRADE_BROKERAGE_USER_CREATE_SUCCESS = "为会员【{{#createReqVO.userId}}】开通了分销资格，上级【{{#createReqVO.bindUserId}}】";
    String TRADE_BROKERAGE_USER_BIND_SUB_TYPE = "更新分销上下级";
    String TRADE_BROKERAGE_USER_BIND_SUCCESS = "分销用户【{{#id}}】：{{#bindAction}}";
    String TRADE_BROKERAGE_USER_ENABLE_SUB_TYPE = "更新分销资格状态";
    String TRADE_BROKERAGE_USER_ENABLE_SUCCESS = "把分销用户【{{#id}}】的分销资格改为 {{#enabled}}";

    // ======================= TRADE_BROKERAGE_WITHDRAW 分销提现 =======================

    String TRADE_BROKERAGE_WITHDRAW_TYPE = "TRADE 分销提现";
    String TRADE_BROKERAGE_WITHDRAW_AUDIT_SUB_TYPE = "审核分销提现";
    // 审核理由不记原文。
    // The audit reason is not recorded verbatim.
    String TRADE_BROKERAGE_WITHDRAW_AUDIT_SUCCESS = "审核了分销提现【{{#id}}】，结果状态 {{#status}}";

    // ======================= TRADE_CONFIG 交易配置 =======================

    String TRADE_CONFIG_TYPE = "TRADE 交易配置";
    String TRADE_CONFIG_SAVE_SUB_TYPE = "保存交易配置";
    // 整份配置没有单一实体，bizNo 取哨兵 0。
    // The whole config has no single entity, so bizNo uses the 0 sentinel.
    String TRADE_CONFIG_SAVE_SUCCESS = "保存了交易配置";

}
