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

}
