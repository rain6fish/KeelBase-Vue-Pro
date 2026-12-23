package cn.iocoder.yudao.module.pay.enums;

/**
 * Pay 模块的操作日志常量
 *
 * Operation-log constants for the pay module.
 */
public interface LogRecordConstants {

    // ======================= PAY_WALLET 钱包 =======================

    String PAY_WALLET_TYPE = "PAY 钱包";
    String PAY_WALLET_UPDATE_BALANCE_SUB_TYPE = "管理员调整钱包余额";
    String PAY_WALLET_UPDATE_BALANCE_SUCCESS = "管理员将钱包【{{#walletId}}】的余额{{#direction}} {{#amount}} 分（变动值 {{#price}} 分），变动后余额 {{#afterBalance}} 分";

    // ======================= PAY_WALLET_RECHARGE 钱包充值 =======================

    String PAY_WALLET_RECHARGE_TYPE = "PAY 钱包充值";
    String PAY_WALLET_RECHARGE_REFUND_SUB_TYPE = "发起钱包充值退款";
    String PAY_WALLET_RECHARGE_REFUND_SUCCESS = "对钱包充值单【{{#id}}】发起退款，退款支付金额 {{#refundPrice}} 分，冻结钱包余额 {{#freezePrice}} 分（钱包余额减少）";

    // ======================= PAY_DEMO_WITHDRAW 示例提现 =======================

    String PAY_DEMO_WITHDRAW_TYPE = "PAY 示例提现";
    String PAY_DEMO_WITHDRAW_TRANSFER_SUB_TYPE = "示例提现单转账";
    String PAY_DEMO_WITHDRAW_TRANSFER_SUCCESS = "对示例提现单【{{#id}}】发起转账，金额 {{#price}} 分（转出）";

    // ======================= PAY_DEMO_ORDER 示例订单 =======================

    String PAY_DEMO_ORDER_TYPE = "PAY 示例订单";
    String PAY_DEMO_ORDER_REFUND_SUB_TYPE = "发起示例订单退款";
    String PAY_DEMO_ORDER_REFUND_SUCCESS = "对示例订单【{{#id}}】发起退款，金额 {{#refundPrice}} 分（退回）";

}
